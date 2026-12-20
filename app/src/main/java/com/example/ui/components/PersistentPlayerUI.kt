package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BoothConstants
import com.example.ui.player.BoothAudioPlayerManager
import com.example.ui.player.PlayerUiState
import com.example.ui.player.RepeatModeState
import com.example.ui.theme.BoothAccentPurple
import com.example.ui.theme.BoothBackground
import com.example.ui.theme.BoothCream
import com.example.ui.theme.BoothDimens
import com.example.ui.theme.BoothGlowPurple

@Composable
fun BoothMiniPlayerBar(
    playerState: PlayerUiState,
    playerManager: BoothAudioPlayerManager,
    modifier: Modifier = Modifier
) {
    val track = playerState.currentTrack ?: return
    val progress = (playerState.positionMs.toFloat() / playerState.durationMs.coerceAtLeast(1L).toFloat())
        .coerceIn(0f, 1f)

    Surface(
        color = Color(0xF017151D),
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, BoothAccentPurple.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .clickable { playerManager.setExpanded(true) }
            .testTag("mini_player_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(BoothBackground)
                ) {
                    if (!track.thumbnailData.isNullOrBlank()) {
                        BoothThumbnailImage(
                            thumbnailData = track.thumbnailData,
                            contentDescription = track.title,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_audio_artwork_1797525071702),
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = BoothCream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = playerState.errorMessage ?: "${track.authorName} • ${track.genre}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (playerState.errorMessage != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { playerManager.togglePlayPause() },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(BoothCream)
                        .testTag("mini_player_play_pause")
                ) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                        tint = BoothBackground
                    )
                }

                IconButton(
                    onClick = { playerManager.skipNext() },
                    modifier = Modifier.testTag("mini_player_next")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = BoothCream
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                color = BoothAccentPurple,
                trackColor = Color.White.copy(alpha = 0.08f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoothExpandedPlayerSheet(
    playerState: PlayerUiState,
    playerManager: BoothAudioPlayerManager,
    onOpenArtist: (String) -> Unit,
    onOpenFeedback: () -> Unit,
    onDismiss: () -> Unit
) {
    val track = playerState.currentTrack ?: return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF100E15),
        contentColor = BoothCream
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .background(
                    Brush.verticalGradient(
                        listOf(BoothGlowPurple.copy(alpha = 0.28f), Color.Transparent)
                    )
                )
                .padding(horizontal = BoothDimens.ScreenHorizontalPadding)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BOOTH HOSTED PLAYER",
                    style = MaterialTheme.typography.labelSmall,
                    color = BoothAccentPurple
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { playerManager.dismissPlayer() }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close player",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Artwork
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(BoothBackground)
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(22.dp))
            ) {
                if (!track.thumbnailData.isNullOrBlank()) {
                    BoothThumbnailImage(
                        thumbnailData = track.thumbnailData,
                        contentDescription = track.title,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_audio_artwork_1797525071702),
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Track Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = BoothCream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.authorName} (@${track.authorUsername}) • ${BoothConstants.trackTypeLabel(track.trackType)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable {
                            onDismiss()
                            onOpenArtist(track.authorId)
                        }
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = BoothAccentPurple.copy(alpha = 0.22f),
                    modifier = Modifier
                        .height(48.dp)
                        .border(1.dp, BoothAccentPurple.copy(alpha = 0.5f), CircleShape)
                        .clip(CircleShape)
                        .clickable {
                            onDismiss()
                            onOpenFeedback()
                        }
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Rate Track",
                            style = MaterialTheme.typography.labelMedium,
                            color = BoothCream
                        )
                    }
                }
            }

            AnimatedVisibility(visible = playerState.errorMessage != null) {
                Text(
                    text = playerState.errorMessage ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Seek Slider
            Column {
                Slider(
                    value = playerState.positionMs.toFloat(),
                    onValueChange = { playerManager.seekTo(it.toLong()) },
                    valueRange = 0f..playerState.durationMs.coerceAtLeast(1000L).toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = BoothCream,
                        activeTrackColor = BoothAccentPurple,
                        inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = BoothConstants.formatDuration(playerState.positionMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = BoothConstants.formatDuration(playerState.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Playback Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { playerManager.toggleShuffle() }) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playerState.isShuffle) BoothAccentPurple else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { playerManager.skipPrevious() }) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = BoothCream,
                        modifier = Modifier.size(32.dp)
                    )
                }
                IconButton(
                    onClick = { playerManager.togglePlayPause() },
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(BoothCream)
                ) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                        tint = BoothBackground,
                        modifier = Modifier.size(32.dp)
                    )
                }
                IconButton(onClick = { playerManager.skipNext() }) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = BoothCream,
                        modifier = Modifier.size(32.dp)
                    )
                }
                IconButton(onClick = { playerManager.cycleRepeatMode() }) {
                    Icon(
                        imageVector = if (playerState.repeatMode == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat mode",
                        tint = if (playerState.repeatMode != RepeatModeState.OFF) BoothAccentPurple else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Volume Control
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Volume",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Slider(
                    value = playerState.volume,
                    onValueChange = { playerManager.setVolume(it) },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = BoothCream,
                        activeTrackColor = BoothCream,
                        inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            if (playerState.queue.size > 1) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = BoothAccentPurple,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Up Next (${playerState.queue.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = BoothCream
                    )
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 150.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(playerState.queue, key = { it.id }) { qTrack ->
                        val active = qTrack.id == track.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) BoothAccentPurple.copy(alpha = 0.18f) else Color.Transparent)
                                .clickable { playerManager.playTrack(qTrack, playerState.queue) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = qTrack.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (active) BoothCream else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "@${qTrack.authorUsername}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = BoothConstants.formatDuration(qTrack.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
