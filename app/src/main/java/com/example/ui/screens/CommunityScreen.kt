package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ArtistProfile
import com.example.data.model.BoothConstants
import com.example.data.model.CommunityPost
import com.example.data.model.MediaPost
import com.example.ui.BoothViewModel
import com.example.ui.UiState
import com.example.ui.components.ArtistAvatar
import com.example.ui.components.BoothAmbientBackground
import com.example.ui.components.BoothEmptyState
import com.example.ui.components.BoothFrostedCircleButton
import com.example.ui.components.formatRelativeTimestamp
import com.example.ui.theme.BoothAccentPurple
import com.example.ui.theme.BoothBackground
import com.example.ui.theme.BoothCream
import com.example.ui.theme.BoothDimens

@Composable
fun CommunityScreen(
    currentArtist: ArtistProfile,
    viewModel: BoothViewModel,
    onOpenArtist: (String) -> Unit
) {
    val communityState by viewModel.communityPostsState.collectAsStateWithLifecycle()
    val likedCommunityIds by viewModel.likedCommunityPostIdsState.collectAsStateWithLifecycle()
    val publicPostsState by viewModel.publicPostsState.collectAsStateWithLifecycle()
    val availableTracks = (publicPostsState as? UiState.Success)?.data ?: emptyList()

    val rooms = remember { listOf("All Rooms", "Trending") + BoothConstants.CommunityRooms }
    var selectedRoom by remember { mutableStateOf("All Rooms") }
    var showCreateSheet by remember { mutableStateOf(false) }
    var activeReplyPost by remember { mutableStateOf<CommunityPost?>(null) }

    if (showCreateSheet) {
        CreateCommunityPostSheet(
            currentArtist = currentArtist,
            defaultRoom = if (selectedRoom in BoothConstants.CommunityRooms) selectedRoom else BoothConstants.CommunityRooms.first(),
            availableTracks = availableTracks,
            viewModel = viewModel,
            onDismiss = { showCreateSheet = false }
        )
    }

    activeReplyPost?.let { target ->
        CommunityRepliesSheet(
            post = target,
            currentArtist = currentArtist,
            viewModel = viewModel,
            onOpenArtist = { id ->
                activeReplyPost = null
                onOpenArtist(id)
            },
            onDismiss = { activeReplyPost = null }
        )
    }

    BoothAmbientBackground {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(
                        horizontal = BoothDimens.ScreenHorizontalPadding,
                        vertical = BoothDimens.ScreenVerticalPadding
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Community",
                        style = MaterialTheme.typography.headlineLarge,
                        color = BoothCream
                    )
                    Text(
                        text = "Genre rooms, feedback threads & culture talk",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BoothFrostedCircleButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "New discussion",
                    onClick = { showCreateSheet = true },
                    modifier = Modifier.testTag("create_community_post_button")
                )
            }

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = BoothDimens.ScreenHorizontalPadding, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(rooms) { room ->
                    FilterChip(
                        selected = selectedRoom == room,
                        onClick = { selectedRoom = room },
                        leadingIcon = if (room == "Trending") {
                            { Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        label = { Text(room) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BoothAccentPurple,
                            selectedLabelColor = BoothCream
                        )
                    )
                }
            }

            when (val state = communityState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BoothAccentPurple)
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                        BoothEmptyState(Icons.Rounded.Forum, "Could not load Community", state.message)
                    }
                }
                is UiState.Success -> {
                    val filtered = remember(state.data, selectedRoom) {
                        when (selectedRoom) {
                            "All Rooms" -> state.data
                            "Trending" -> state.data.sortedByDescending { (it.likesCount * 2L) + (it.repliesCount * 3L) }
                            else -> state.data.filter { it.room.equals(selectedRoom, ignoreCase = true) }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp),
                        contentPadding = PaddingValues(
                            start = BoothDimens.ScreenHorizontalPadding,
                            end = BoothDimens.ScreenHorizontalPadding,
                            top = 10.dp,
                            bottom = 152.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(BoothDimens.SectionSpacing)
                    ) {
                        if (filtered.isEmpty()) {
                            item {
                                BoothEmptyState(
                                    icon = Icons.Rounded.Forum,
                                    title = "No discussions in $selectedRoom yet",
                                    subtitle = "Start a conversation, share a beat, or ask for honest mix feedback.",
                                    actionLabel = "Start Discussion",
                                    onAction = { showCreateSheet = true }
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { post ->
                                val isLiked = post.id in likedCommunityIds
                                CommunityPostCard(
                                    post = post,
                                    isOwn = post.authorId == currentArtist.userId,
                                    isLiked = isLiked,
                                    onLike = { viewModel.toggleLikeCommunityPost(post, isLiked) },
                                    onReply = { activeReplyPost = post },
                                    onDelete = { viewModel.deleteCommunityPost(post) },
                                    onOpenArtist = { onOpenArtist(post.authorId) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommunityPostCard(
    post: CommunityPost,
    isOwn: Boolean,
    isLiked: Boolean,
    onLike: () -> Unit,
    onReply: () -> Unit,
    onDelete: () -> Unit,
    onOpenArtist: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(BoothDimens.CardCornerRadius),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(BoothDimens.CardCornerRadius))
    ) {
        Column(
            modifier = Modifier.padding(BoothDimens.CardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ArtistAvatar(
                    avatarData = post.authorAvatarData,
                    displayName = post.authorName,
                    size = 38.dp,
                    modifier = Modifier.clickable(onClick = onOpenArtist)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = post.authorName,
                        style = MaterialTheme.typography.titleMedium,
                        color = BoothCream,
                        modifier = Modifier.clickable(onClick = onOpenArtist)
                    )
                    Text(
                        text = "@${post.authorUsername} • ${post.room} • ${formatRelativeTimestamp(post.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isOwn) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete post",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = post.text,
                style = MaterialTheme.typography.bodyMedium,
                color = BoothCream
            )

            if (!post.attachedPostTitle.isNullOrBlank()) {
                Surface(
                    color = BoothAccentPurple.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BoothAccentPurple.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Audiotrack, contentDescription = null, tint = BoothAccentPurple, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = post.attachedPostTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = BoothCream,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = post.attachedPostGenre ?: "BOOTH Track",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing), verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onLike) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Like discussion",
                            tint = if (isLiked) BoothAccentPurple else BoothCream.copy(alpha = 0.8f)
                        )
                    }
                    Text(post.likesCount.toString(), style = MaterialTheme.typography.labelMedium, color = BoothCream)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onReply) {
                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Replies", tint = BoothCream.copy(alpha = 0.8f))
                    }
                    Text(post.repliesCount.toString(), style = MaterialTheme.typography.labelMedium, color = BoothCream)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CreateCommunityPostSheet(
    currentArtist: ArtistProfile,
    defaultRoom: String,
    availableTracks: List<MediaPost>,
    viewModel: BoothViewModel,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var room by remember { mutableStateOf(defaultRoom) }
    var text by remember { mutableStateOf("") }
    var attachedTrack by remember { mutableStateOf<MediaPost?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = BoothCream
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = BoothDimens.ScreenHorizontalPadding)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Start a Room Discussion", style = MaterialTheme.typography.headlineMedium, color = BoothCream)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BoothConstants.CommunityRooms.forEach { r ->
                    FilterChip(
                        selected = room == r,
                        onClick = { room = r },
                        label = { Text(r) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BoothAccentPurple,
                            selectedLabelColor = BoothCream
                        )
                    )
                }
            }

            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 800) text = it },
                placeholder = { Text("Share an underground recommendation, production tip, or ask for feedback...") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BoothAccentPurple,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (availableTracks.isNotEmpty()) {
                Text("Attach a BOOTH track (optional)", style = MaterialTheme.typography.labelLarge, color = BoothCream)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(availableTracks.take(10), key = { it.id }) { track ->
                        FilterChip(
                            selected = attachedTrack?.id == track.id,
                            onClick = { attachedTrack = if (attachedTrack?.id == track.id) null else track },
                            label = { Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    if (text.isBlank() || isSaving) return@Button
                    isSaving = true
                    viewModel.createCommunityPost(currentArtist, room, text, attachedTrack) { ok ->
                        isSaving = false
                        if (ok) onDismiss()
                    }
                },
                enabled = text.isNotBlank() && !isSaving,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = BoothCream, contentColor = BoothBackground),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BoothDimens.PrimaryCtaHeight)
            ) {
                Text(if (isSaving) "Posting..." else "Post to $room", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommunityRepliesSheet(
    post: CommunityPost,
    currentArtist: ArtistProfile,
    viewModel: BoothViewModel,
    onOpenArtist: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val replies by viewModel.observeCommunityReplies(post.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var replyText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = BoothCream
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = BoothDimens.ScreenHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Replies • ${post.room}", style = MaterialTheme.typography.titleLarge, color = BoothCream)
            Text(post.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            if (replies.isEmpty()) {
                Text(
                    text = "No replies yet. Add your take.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(replies, key = { it.id }) { rep ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            ArtistAvatar(rep.authorAvatarData, rep.authorName, size = 30.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "@${rep.authorUsername}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BoothAccentPurple,
                                    modifier = Modifier.clickable { onOpenArtist(rep.authorId) }
                                )
                                Text(rep.text, style = MaterialTheme.typography.bodyMedium, color = BoothCream)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { if (it.length <= 400) replyText = it },
                    placeholder = { Text("Write a reply...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (replyText.isNotBlank() && !isSending) {
                            isSending = true
                            viewModel.addCommunityReply(post.id, currentArtist, replyText) { ok ->
                                isSending = false
                                if (ok) replyText = ""
                            }
                        }
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(BoothCream)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send reply", tint = BoothBackground)
                }
            }
        }
    }
}
