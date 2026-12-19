package com.example.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.model.BoothConstants
import com.example.ui.theme.BoothAccentPurple
import com.example.ui.theme.BoothBackground
import com.example.ui.theme.BoothCream
import com.example.ui.theme.BoothDimens
import com.example.ui.theme.BoothGlowPurple
import kotlinx.coroutines.delay
import java.io.File

private fun isPlayableMediaUri(mediaUrl: String): Boolean {
    if (mediaUrl.isBlank()) return false
    if (mediaUrl.startsWith("http://") || mediaUrl.startsWith("https://")) return true
    if (mediaUrl.startsWith("file://")) {
        val path = Uri.parse(mediaUrl).path ?: return false
        return File(path).exists()
    }
    return mediaUrl.startsWith("content://")
}

private fun decodeThumbnailAspectRatio(thumbnailData: String?): Float? {
    if (thumbnailData.isNullOrBlank() || !thumbnailData.startsWith("data:image")) return null
    return runCatching {
        val base64Part = thumbnailData.substringAfter("base64,", "")
        if (base64Part.isEmpty()) return@runCatching null
        val bytes = Base64.decode(base64Part, Base64.DEFAULT)
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        if (opts.outWidth > 0 && opts.outHeight > 0) {
            (opts.outWidth.toFloat() / opts.outHeight.toFloat()).coerceIn(0.45f, 2.4f)
        } else null
    }.getOrNull()
}

@Composable
fun BoothAudioPlayer(
    postId: String,
    mediaUrl: String,
    durationMs: Long,
    thumbnailData: String?,
    isActiveTrack: Boolean,
    onRequestPlay: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mediaPlayable = remember(mediaUrl) { isPlayableMediaUri(mediaUrl) }

    var isPlaying by remember(postId) { mutableStateOf(false) }
    var currentPosMs by remember(postId) { mutableLongStateOf(0L) }
    var totalDurationMs by remember(postId) { mutableLongStateOf(durationMs.coerceAtLeast(1000L)) }
    var playbackError by remember(postId) { mutableStateOf<String?>(null) }

    val exoPlayer = remember(postId, mediaUrl) {
        if (!mediaPlayable) null
        else ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(mediaUrl)))
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && exoPlayer != null && exoPlayer.duration > 0L) {
                    totalDurationMs = exoPlayer.duration
                } else if (playbackState == Player.STATE_ENDED) {
                    exoPlayer?.seekTo(0L)
                    exoPlayer?.pause()
                    isPlaying = false
                    currentPosMs = 0L
                    onRequestPlay(null)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                playbackError = "Audio unavailable on this device"
                isPlaying = false
            }
        }
        exoPlayer?.addListener(listener)
        onDispose {
            exoPlayer?.removeListener(listener)
            exoPlayer?.release()
        }
    }

    LaunchedEffect(isActiveTrack) {
        if (!isActiveTrack && exoPlayer?.isPlaying == true) {
            exoPlayer.pause()
        }
    }

    LaunchedEffect(isPlaying, exoPlayer) {
        while (isPlaying && exoPlayer != null) {
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            delay(250L)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "eq")
    val barPulse by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_pulse"
    )

    Surface(
        color = Color(0xFF1A1820),
        shape = RoundedCornerShape(BoothDimens.InnerCornerRadius),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (isPlaying) {
                    BoothAccentPurple.copy(alpha = 0.8f)
                } else {
                    Color.White.copy(alpha = 0.08f)
                },
                shape = RoundedCornerShape(BoothDimens.InnerCornerRadius)
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            BoothGlowPurple.copy(alpha = 0.32f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier.padding(BoothDimens.CardPadding),
                verticalArrangement = Arrangement.spacedBy(BoothDimens.ElementSpacing)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(BoothDimens.ElementSpacing),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(BoothBackground),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!thumbnailData.isNullOrBlank()) {
                            BoothThumbnailImage(
                                thumbnailData = thumbnailData,
                                contentDescription = "Track artwork",
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_audio_artwork_1797525071702),
                                contentDescription = "Track artwork",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(BoothDimens.IconTextGap)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Audiotrack,
                                contentDescription = null,
                                tint = BoothAccentPurple,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (playbackError != null) playbackError!! else if (isPlaying) "NOW PLAYING" else "ORIGINAL AUDIO",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (playbackError != null) MaterialTheme.colorScheme.error else BoothCream
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val barHeights = remember {
                                listOf(0.35f, 0.75f, 0.5f, 0.9f, 0.45f, 0.8f, 0.65f, 0.95f, 0.4f, 0.7f, 0.55f, 0.85f, 0.5f, 0.65f)
                            }
                            val progressFraction = (currentPosMs.toFloat() / totalDurationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                            barHeights.forEachIndexed { index, base ->
                                val frac = index.toFloat() / barHeights.size.toFloat()
                                val active = frac <= progressFraction
                                val dynamicFactor = if (isPlaying) {
                                    if (index % 2 == 0) barPulse else (1.25f - barPulse).coerceIn(0.25f, 1f)
                                } else 1f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height((20f * base * dynamicFactor).coerceIn(4f, 20f).dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(
                                            if (active) BoothCream
                                            else BoothAccentPurple.copy(alpha = if (isPlaying) 0.65f else 0.35f)
                                        )
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            if (exoPlayer == null) {
                                playbackError = "Stored on uploader's device"
                                return@IconButton
                            }
                            playbackError = null
                            if (isPlaying) {
                                exoPlayer.pause()
                                onRequestPlay(null)
                            } else {
                                onRequestPlay(postId)
                                exoPlayer.play()
                            }
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(BoothCream)
                            .testTag("audio_play_button_$postId")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause track" else "Play track",
                            tint = BoothBackground,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = BoothConstants.formatDuration(currentPosMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = currentPosMs.toFloat(),
                        onValueChange = { newValue ->
                            currentPosMs = newValue.toLong()
                            exoPlayer?.seekTo(currentPosMs)
                        },
                        valueRange = 0f..totalDurationMs.coerceAtLeast(1000L).toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = BoothCream,
                            activeTrackColor = BoothAccentPurple,
                            inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = BoothDimens.ElementSpacing)
                    )
                    Text(
                        text = BoothConstants.formatDuration(totalDurationMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun BoothVideoPlayer(
    postId: String,
    mediaUrl: String,
    durationMs: Long,
    thumbnailData: String?,
    initialAspectRatio: Double? = null,
    isActiveTrack: Boolean,
    onRequestPlay: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mediaPlayable = remember(mediaUrl) { isPlayableMediaUri(mediaUrl) }

    val fallbackRatio = remember(postId, initialAspectRatio, thumbnailData) {
        initialAspectRatio?.toFloat()?.coerceIn(0.45f, 2.4f)
            ?: decodeThumbnailAspectRatio(thumbnailData)
            ?: (16f / 9f)
    }

    var detectedAspectRatio by remember(postId) { mutableFloatStateOf(fallbackRatio) }
    val animatedRatio by animateFloatAsState(
        targetValue = detectedAspectRatio,
        animationSpec = tween(220),
        label = "video_ratio"
    )

    var hasStarted by remember(postId) { mutableStateOf(false) }
    var isPlaying by remember(postId) { mutableStateOf(false) }
    var isFullscreen by remember(postId) { mutableStateOf(false) }
    var currentPosMs by remember(postId) { mutableLongStateOf(0L) }
    var totalDurationMs by remember(postId) { mutableLongStateOf(durationMs.coerceAtLeast(1000L)) }
    var playbackError by remember(postId) { mutableStateOf<String?>(null) }

    val exoPlayer = remember(postId, mediaUrl, hasStarted) {
        if (!mediaPlayable || !hasStarted) null
        else ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(mediaUrl)))
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    val ratio = (videoSize.width.toFloat() * videoSize.pixelWidthHeightRatio) /
                        videoSize.height.toFloat()
                    if (ratio.isFinite() && ratio > 0f) {
                        detectedAspectRatio = ratio.coerceIn(0.45f, 2.4f)
                    }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && exoPlayer != null && exoPlayer.duration > 0L) {
                    totalDurationMs = exoPlayer.duration
                } else if (playbackState == Player.STATE_ENDED) {
                    exoPlayer?.seekTo(0L)
                    exoPlayer?.pause()
                    isPlaying = false
                    onRequestPlay(null)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                playbackError = "Video unavailable on this device"
                isPlaying = false
            }
        }
        exoPlayer?.addListener(listener)
        onDispose {
            exoPlayer?.removeListener(listener)
            exoPlayer?.release()
        }
    }

    LaunchedEffect(isActiveTrack) {
        if (!isActiveTrack && exoPlayer?.isPlaying == true) {
            exoPlayer.pause()
        }
    }

    LaunchedEffect(isPlaying, exoPlayer) {
        while (isPlaying && exoPlayer != null) {
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            delay(250L)
        }
    }

    val togglePlayAction: () -> Unit = {
        if (!mediaPlayable) {
            playbackError = "Video stored on uploader's device"
        } else {
            playbackError = null
            if (!hasStarted) {
                hasStarted = true
                onRequestPlay(postId)
            } else if (exoPlayer != null) {
                if (isPlaying) {
                    exoPlayer.pause()
                    onRequestPlay(null)
                } else {
                    onRequestPlay(postId)
                    exoPlayer.play()
                }
            }
        }
    }

    if (isFullscreen && exoPlayer != null && hasStarted) {
        Dialog(
            onDismissRequest = { isFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { view ->
                        view.player = exoPlayer
                        view.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    },
                    modifier = Modifier.fillMaxSize()
                )
                BoothFrostedCircleButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Exit fullscreen",
                    onClick = { isFullscreen = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(BoothDimens.ScreenHorizontalPadding)
                )
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(BoothDimens.InnerCornerRadius))
            .background(Color.Black)
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(BoothDimens.InnerCornerRadius))
    ) {
        // Automatically adapts container height & ratio to fit portrait, square, or landscape screens without clipping
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val maxVideoHeight = (maxWidth * 1.35f).coerceIn(220.dp, 480.dp)
            val targetHeight = (maxWidth / animatedRatio).coerceIn(170.dp, maxVideoHeight)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(targetHeight),
                contentAlignment = Alignment.Center
            ) {
                if (exoPlayer != null && hasStarted && !isFullscreen) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                        },
                        update = { view ->
                            view.player = exoPlayer
                            view.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    if (!thumbnailData.isNullOrBlank()) {
                        BoothThumbnailImage(
                            thumbnailData = thumbnailData,
                            contentDescription = "Video thumbnail",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            BoothGlowPurple,
                                            BoothBackground
                                        )
                                    )
                                )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.25f))
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(BoothDimens.ElementSpacing),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(BoothDimens.IconTextGap)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = null,
                                tint = BoothAccentPurple,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "MP4",
                                style = MaterialTheme.typography.labelMedium,
                                color = BoothCream
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = BoothConstants.formatDuration(totalDurationMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = BoothCream,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (hasStarted && exoPlayer != null) {
                            IconButton(
                                onClick = { isFullscreen = true },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .testTag("video_fullscreen_button_$postId")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fullscreen,
                                    contentDescription = "Fullscreen video",
                                    tint = BoothCream,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = togglePlayAction,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(BoothCream.copy(alpha = if (isPlaying) 0.65f else 0.94f))
                        .testTag("video_play_button_$postId")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause video" else "Play video",
                        tint = BoothBackground,
                        modifier = Modifier.size(28.dp)
                    )
                }

                if (playbackError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(BoothDimens.ElementSpacing)
                    ) {
                        Text(
                            text = playbackError!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        if (hasStarted && exoPlayer != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = BoothDimens.ElementSpacing, vertical = 4.dp)
            ) {
                Text(
                    text = BoothConstants.formatDuration(currentPosMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = currentPosMs.toFloat(),
                    onValueChange = { newValue ->
                        currentPosMs = newValue.toLong()
                        exoPlayer.seekTo(currentPosMs)
                    },
                    valueRange = 0f..totalDurationMs.coerceAtLeast(1000L).toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = BoothCream,
                        activeTrackColor = BoothAccentPurple,
                        inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = BoothDimens.ElementSpacing)
                )
                Text(
                    text = BoothConstants.formatDuration(totalDurationMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
