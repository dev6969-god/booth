package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BoothConstants
import com.example.ui.player.BoothAudioPlayerManager
import com.example.ui.player.PlayerUiState
import com.example.ui.player.RepeatModeState
import com.example.ui.theme.BoothAccentPurple
import com.example.ui.theme.BoothAccentPurpleBright
import com.example.ui.theme.BoothAccentPurpleSoft
import com.example.ui.theme.BoothBackground
import com.example.ui.theme.BoothCream
import com.example.ui.theme.BoothDimens
import com.example.ui.theme.BoothGlowPurple
import com.example.ui.theme.BoothNeonPurple
import com.example.ui.theme.BoothSurface
import com.example.ui.theme.BoothSurfaceElevated
import com.example.ui.theme.BoothSurfaceStroke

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
        color = Color(0xF512101A),
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 12.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, BoothAccentPurple.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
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
                BoothTrackArtwork(
                    thumbnailData = track.thumbnailData,
                    seedKey = track.id,
                    contentDescription = track.title,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                )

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
                        .background(Brush.linearGradient(listOf(BoothNeonPurple, BoothAccentPurpleBright)))
                        .testTag("mini_player_play_pause")
                ) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                        tint = BoothCream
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
                color = BoothAccentPurpleBright,
                trackColor = Color.White.copy(alpha = 0.08f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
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
    val progress = (playerState.positionMs.toFloat() / playerState.durationMs.coerceAtLeast(1L).toFloat())
        .coerceIn(0f, 1f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0B0A10),
        contentColor = BoothCream,
        dragHandle = null
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(BoothGlowPurple.copy(alpha = 0.45f), Color(0xFF0B0A10), Color(0xFF0B0A10))
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = BoothDimens.ScreenHorizontalPadding, vertical = 18.dp)
        ) {
            val isWide = maxWidth >= 620.dp

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top Player Bar matching Reference #6
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BoothFrostedCircleButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Collapse player",
                        onClick = onDismiss
                    )
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        ),
                        color = BoothAccentPurpleSoft
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BoothFrostedCircleButton(
                            icon = Icons.Rounded.RateReview,
                            contentDescription = "Rate track",
                            onClick = {
                                onDismiss()
                                onOpenFeedback()
                            },
                            tint = BoothAccentPurpleSoft
                        )
                        BoothFrostedCircleButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Close player",
                            onClick = { playerManager.dismissPlayer() }
                        )
                    }
                }

                val controlsColumn: @Composable (Modifier) -> Unit = { mod ->
                    Column(
                        modifier = mod,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Large Rounded-Square Artwork with purple glow & crown doodle
                        Box(
                            modifier = Modifier
                                .widthIn(max = if (isWide) 280.dp else 256.dp)
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(24.dp))
                                .background(BoothBackground)
                                .border(1.5.dp, BoothAccentPurple.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                        ) {
                            BoothTrackArtwork(
                                thumbnailData = track.thumbnailData,
                                seedKey = track.id,
                                contentDescription = track.title,
                                modifier = Modifier.fillMaxSize()
                            )
                            BoothCrownDoodle(
                                color = BoothAccentPurpleSoft.copy(alpha = 0.85f),
                                strokeWidth = 2.4.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(14.dp)
                                    .size(width = 30.dp, height = 22.dp)
                            )
                        }

                        // Centered Track Title & Artist
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = BoothCream,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${track.authorName} • ${track.genre}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = BoothAccentPurpleSoft,
                                modifier = Modifier.clickable {
                                    onDismiss()
                                    onOpenArtist(track.authorId)
                                }
                            )
                        }

                        AnimatedVisibility(visible = playerState.errorMessage != null) {
                            Text(
                                text = playerState.errorMessage ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        // Waveform + Seek Slider
                        Column(modifier = Modifier.fillMaxWidth()) {
                            BoothWaveformStrip(
                                seed = track.id,
                                progress = progress,
                                barCount = 42,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(26.dp)
                                    .padding(horizontal = 6.dp)
                            )
                            Slider(
                                value = playerState.positionMs.toFloat(),
                                onValueChange = { playerManager.seekTo(it.toLong()) },
                                valueRange = 0f..playerState.durationMs.coerceAtLeast(1000L).toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = BoothCream,
                                    activeTrackColor = BoothAccentPurpleBright,
                                    inactiveTrackColor = BoothSurfaceElevated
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

                        // Bold Controls with Neon-Purple Center Play/Pause
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { playerManager.toggleShuffle() }) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = "Shuffle",
                                    tint = if (playerState.isShuffle) BoothAccentPurpleBright else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { playerManager.skipPrevious() }) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipPrevious,
                                    contentDescription = "Previous",
                                    tint = BoothCream,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(BoothNeonPurple, BoothAccentPurpleBright)))
                                    .border(1.5.dp, BoothAccentPurpleSoft.copy(alpha = 0.6f), CircleShape)
                                    .clickable { playerManager.togglePlayPause() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                                    tint = BoothCream,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            IconButton(onClick = { playerManager.skipNext() }) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = "Next",
                                    tint = BoothCream,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            IconButton(onClick = { playerManager.cycleRepeatMode() }) {
                                Icon(
                                    imageVector = if (playerState.repeatMode == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                    contentDescription = "Repeat mode",
                                    tint = if (playerState.repeatMode != RepeatModeState.OFF) BoothAccentPurpleBright else MaterialTheme.colorScheme.onSurfaceVariant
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
                                    activeTrackColor = BoothAccentPurpleSoft,
                                    inactiveTrackColor = BoothSurfaceElevated
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                val queuePanel: @Composable (Modifier) -> Unit = { mod ->
                    if (playerState.queue.size > 1) {
                        Surface(
                            color = BoothSurface,
                            shape = RoundedCornerShape(20.dp),
                            modifier = mod.border(1.dp, BoothSurfaceStroke, RoundedCornerShape(20.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                        contentDescription = null,
                                        tint = BoothAccentPurpleBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Up Next (${playerState.queue.size})",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = BoothCream
                                    )
                                }
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = if (isWide) 380.dp else 148.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(playerState.queue, key = { it.id }) { qTrack ->
                                        val active = qTrack.id == track.id
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (active) BoothNeonPurple.copy(alpha = 0.24f) else Color.Transparent)
                                                .clickable { playerManager.playTrack(qTrack, playerState.queue) }
                                                .padding(horizontal = 8.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            BoothTrackArtwork(
                                                thumbnailData = qTrack.thumbnailData,
                                                seedKey = qTrack.id,
                                                contentDescription = qTrack.title,
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = qTrack.title,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = if (active) BoothCream else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = qTrack.authorName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                            Text(
                                                text = BoothConstants.formatDuration(qTrack.durationMs),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (active) BoothAccentPurpleSoft else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        controlsColumn(Modifier.weight(1.2f))
                        queuePanel(Modifier.weight(0.85f))
                    }
                } else {
                    controlsColumn(Modifier.fillMaxWidth())
                    queuePanel(Modifier.fillMaxWidth())
                }
            }
        }
    }
}
