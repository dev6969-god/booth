package com.example.ui.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.model.MediaPost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

enum class RepeatModeState { OFF, ALL, ONE }

data class PlayerUiState(
    val currentTrack: MediaPost? = null,
    val queue: List<MediaPost> = emptyList(),
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val volume: Float = 1f,
    val isShuffle: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.OFF,
    val isExpanded: Boolean = false,
    val errorMessage: String? = null
)

/**
 * Persistent in-app Booth-hosted audio player controller backed by ExoPlayer.
 * Supports mini-player + expandable sheet, queue management, next/prev, seek, volume,
 * shuffle, repeat, and pauses cleanly whenever a separate YouTube embed or inline video plays.
 */
class BoothAudioPlayerManager(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    var onTrackStartedPlay: ((MediaPost) -> Unit)? = null

    private val exoPlayer: ExoPlayer = ExoPlayer.Builder(appContext).build().apply {
        addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.value = _state.value.copy(isPlaying = isPlaying)
                if (isPlaying) startProgressPolling() else stopProgressPolling()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && duration > 0L) {
                    _state.value = _state.value.copy(durationMs = duration, errorMessage = null)
                } else if (playbackState == Player.STATE_ENDED) {
                    handleTrackEnded()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                _state.value = _state.value.copy(
                    isPlaying = false,
                    errorMessage = "Audio file is stored on the uploader's device."
                )
            }
        })
    }

    private fun isPlayable(mediaUrl: String): Boolean {
        if (mediaUrl.isBlank()) return false
        if (mediaUrl.startsWith("http://") || mediaUrl.startsWith("https://")) return true
        if (mediaUrl.startsWith("file://")) {
            val path = Uri.parse(mediaUrl).path ?: return false
            return File(path).exists()
        }
        return mediaUrl.startsWith("content://")
    }

    fun playTrack(track: MediaPost, queueSource: List<MediaPost> = emptyList()) {
        val currentQueue = if (queueSource.isNotEmpty()) {
            queueSource.filter { it.mediaType == MediaPost.MEDIA_TYPE_AUDIO }
                .ifEmpty { listOf(track) }
        } else {
            val existing = _state.value.queue
            if (existing.any { it.id == track.id }) existing else existing + track
        }

        if (_state.value.currentTrack?.id == track.id && _state.value.errorMessage == null) {
            togglePlayPause()
            return
        }

        if (!isPlayable(track.mediaUrl)) {
            _state.value = _state.value.copy(
                currentTrack = track,
                queue = currentQueue,
                isPlaying = false,
                positionMs = 0L,
                durationMs = track.durationMs.coerceAtLeast(1000L),
                errorMessage = "This audio file lives locally on the uploader's device."
            )
            return
        }

        exoPlayer.stop()
        exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(track.mediaUrl)))
        exoPlayer.volume = _state.value.volume
        exoPlayer.prepare()
        exoPlayer.play()

        _state.value = _state.value.copy(
            currentTrack = track,
            queue = currentQueue,
            isPlaying = true,
            positionMs = 0L,
            durationMs = track.durationMs.coerceAtLeast(1000L),
            errorMessage = null
        )
        onTrackStartedPlay?.invoke(track)
    }

    fun addToQueue(track: MediaPost) {
        if (track.mediaType != MediaPost.MEDIA_TYPE_AUDIO) return
        val existing = _state.value.queue
        if (existing.none { it.id == track.id }) {
            _state.value = _state.value.copy(queue = existing + track)
        }
    }

    fun togglePlayPause() {
        val current = _state.value.currentTrack ?: return
        if (_state.value.errorMessage != null) {
            playTrack(current, _state.value.queue)
            return
        }
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            exoPlayer.play()
        }
    }

    fun pauseForExternalPlayback() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        }
    }

    fun seekTo(positionMs: Long) {
        val safePos = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1000L))
        exoPlayer.seekTo(safePos)
        _state.value = _state.value.copy(positionMs = safePos)
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        exoPlayer.volume = clamped
        _state.value = _state.value.copy(volume = clamped)
    }

    fun toggleShuffle() {
        _state.value = _state.value.copy(isShuffle = !_state.value.isShuffle)
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            RepeatModeState.OFF -> RepeatModeState.ALL
            RepeatModeState.ALL -> RepeatModeState.ONE
            RepeatModeState.ONE -> RepeatModeState.OFF
        }
        _state.value = _state.value.copy(repeatMode = next)
    }

    fun setExpanded(expanded: Boolean) {
        _state.value = _state.value.copy(isExpanded = expanded)
    }

    fun dismissPlayer() {
        exoPlayer.stop()
        stopProgressPolling()
        _state.value = PlayerUiState(volume = _state.value.volume)
    }

    fun skipNext() {
        val q = _state.value.queue
        val current = _state.value.currentTrack ?: return
        if (q.isEmpty()) return
        val nextTrack = if (_state.value.isShuffle && q.size > 1) {
            q.filter { it.id != current.id }.random()
        } else {
            val idx = q.indexOfFirst { it.id == current.id }
            val nextIdx = (idx + 1) % q.size
            q[nextIdx]
        }
        playTrack(nextTrack, q)
    }

    fun skipPrevious() {
        if (exoPlayer.currentPosition > 3500L) {
            seekTo(0L)
            return
        }
        val q = _state.value.queue
        val current = _state.value.currentTrack ?: return
        if (q.isEmpty()) return
        val idx = q.indexOfFirst { it.id == current.id }
        val prevIdx = if (idx <= 0) q.lastIndex else idx - 1
        playTrack(q[prevIdx], q)
    }

    private fun handleTrackEnded() {
        when (_state.value.repeatMode) {
            RepeatModeState.ONE -> {
                exoPlayer.seekTo(0L)
                exoPlayer.play()
            }
            RepeatModeState.ALL -> skipNext()
            RepeatModeState.OFF -> {
                val q = _state.value.queue
                val current = _state.value.currentTrack
                val idx = q.indexOfFirst { it.id == current?.id }
                if (idx in 0 until q.lastIndex) {
                    skipNext()
                } else {
                    exoPlayer.seekTo(0L)
                    exoPlayer.pause()
                    _state.value = _state.value.copy(isPlaying = false, positionMs = 0L)
                }
            }
        }
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (exoPlayer.isPlaying) {
                _state.value = _state.value.copy(
                    positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                )
                delay(250L)
            }
        }
    }

    private fun stopProgressPolling() {
        progressJob?.cancel()
        progressJob = null
    }

    fun release() {
        stopProgressPolling()
        exoPlayer.release()
    }
}
