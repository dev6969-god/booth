package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import com.example.ui.components.BoothPurpleGradientButton
import com.example.ui.components.BoothSearchTopBar
import com.example.ui.components.BoothTrackArtwork
import com.example.ui.components.BoothWaveformStrip
import com.example.ui.components.formatRelativeTimestamp
import com.example.ui.theme.BoothAccentPurple
import com.example.ui.theme.BoothAccentPurpleBright
import com.example.ui.theme.BoothAccentPurpleSoft
import com.example.ui.theme.BoothBackground
import com.example.ui.theme.BoothCream
import com.example.ui.theme.BoothDimens
import com.example.ui.theme.BoothNeonPurple
import com.example.ui.theme.BoothSurface
import com.example.ui.theme.BoothSurfaceElevated
import com.example.ui.theme.BoothSurfaceStroke

@Composable
fun CommunityScreen(
    currentArtist: ArtistProfile,
    viewModel: BoothViewModel,
    onOpenArtist: (String) -> Unit,
    onPlayPersistentAudio: (MediaPost, List<MediaPost>) -> Unit,
    onOpenNearby: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val communityState by viewModel.communityPostsState.collectAsStateWithLifecycle()
    val likedCommunityIds by viewModel.likedCommunityPostIdsState.collectAsStateWithLifecycle()
    val publicPostsState by viewModel.publicPostsState.collectAsStateWithLifecycle()
    val availableTracks = (publicPostsState as? UiState.Success)?.data ?: emptyList()

    val rooms = remember { listOf("All Rooms", "Trending") + BoothConstants.CommunityRooms }
    var selectedRoom by remember { mutableStateOf("All Rooms") }
    var showCreateSheet by remember { mutableStateOf(false) }
    var activeReplyPost by remember { mutableStateOf<CommunityPost?>(null) }
    var inlineText by remember { mutableStateOf("") }
    var isPostingInline by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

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
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 720.dp
            val contentMaxWidth = if (isWide) 1040.dp else 680.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BoothSearchTopBar(
                    currentArtist = currentArtist,
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search discussions, rooms, or artists...",
                    onOpenNearby = onOpenNearby,
                    onOpenProfile = onOpenProfile,
                    modifier = Modifier.widthIn(max = contentMaxWidth)
                )

                // Header matching Reference Boards 1 & 2
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = contentMaxWidth)
                        .padding(horizontal = BoothDimens.ScreenHorizontalPadding, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Community",
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                            color = BoothCream
                        )
                        Text(
                            text = "Discuss. Discover. Connect.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BoothPurpleGradientButton(
                        text = "Create Post",
                        leadingIcon = Icons.Rounded.Add,
                        onClick = { showCreateSheet = true },
                        height = 48.dp,
                        modifier = Modifier.testTag("create_community_post_button")
                    )
                }

                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = contentMaxWidth),
                    contentPadding = PaddingValues(horizontal = BoothDimens.ScreenHorizontalPadding, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(rooms) { room ->
                        val selected = selectedRoom == room
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) BoothNeonPurple else BoothSurfaceElevated,
                            modifier = Modifier
                                .height(48.dp)
                                .border(
                                    1.dp,
                                    if (selected) BoothAccentPurpleBright else BoothSurfaceStroke,
                                    RoundedCornerShape(999.dp)
                                )
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { selectedRoom = room }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (room == "Trending") {
                                    Icon(
                                        Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = if (selected) BoothCream else BoothAccentPurpleSoft,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = room,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) BoothCream else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                when (val state = communityState) {
                    is UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = BoothAccentPurpleBright)
                        }
                    }
                    is UiState.Error -> {
                        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                            BoothEmptyState(Icons.Rounded.Forum, "Could not load Community", state.message)
                        }
                    }
                    is UiState.Success -> {
                        val allPosts = state.data
                        val filtered = remember(allPosts, selectedRoom, searchQuery) {
                            val q = searchQuery.trim().lowercase()
                            val roomList = when (selectedRoom) {
                                "All Rooms" -> allPosts
                                "Trending" -> allPosts.sortedByDescending { (it.likesCount * 2L) + (it.repliesCount * 3L) }
                                else -> allPosts.filter { it.room.equals(selectedRoom, ignoreCase = true) }
                            }
                            if (q.isEmpty()) roomList
                            else roomList.filter {
                                it.text.lowercase().contains(q) ||
                                    it.authorName.lowercase().contains(q) ||
                                    it.room.lowercase().contains(q)
                            }
                        }

                        val activeRoom = if (selectedRoom in BoothConstants.CommunityRooms) selectedRoom else BoothConstants.CommunityRooms.first()

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = contentMaxWidth)
                                .padding(horizontal = BoothDimens.ScreenHorizontalPadding),
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(top = 8.dp, bottom = if (isWide) 40.dp else 160.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Inline "What's on your mind?" composer card matching Reference Board 1
                                item {
                                    Surface(
                                        color = BoothSurface,
                                        shape = RoundedCornerShape(18.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, BoothSurfaceStroke, RoundedCornerShape(18.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            ArtistAvatar(
                                                avatarData = currentArtist.avatarData,
                                                displayName = currentArtist.artistName,
                                                size = 38.dp
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 44.dp),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                if (inlineText.isEmpty()) {
                                                    Text(
                                                        text = "What's on your mind?",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                BasicTextField(
                                                    value = inlineText,
                                                    onValueChange = { if (it.length <= 500) inlineText = it },
                                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = BoothCream),
                                                    cursorBrush = SolidColor(BoothAccentPurpleBright),
                                                    maxLines = 3,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                            IconButton(onClick = { showCreateSheet = true }) {
                                                Icon(
                                                    Icons.Rounded.Audiotrack,
                                                    contentDescription = "Attach track",
                                                    tint = BoothAccentPurpleSoft
                                                )
                                            }
                                            BoothPurpleGradientButton(
                                                text = "Post",
                                                enabled = inlineText.isNotBlank() && !isPostingInline,
                                                height = 48.dp,
                                                onClick = {
                                                    if (inlineText.isNotBlank() && !isPostingInline) {
                                                        isPostingInline = true
                                                        viewModel.createCommunityPost(
                                                            currentArtist,
                                                            activeRoom,
                                                            inlineText,
                                                            null
                                                        ) { ok ->
                                                            isPostingInline = false
                                                            if (ok) inlineText = ""
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }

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
                                        val matchedTrack = remember(availableTracks, post.attachedPostId) {
                                            if (post.attachedPostId.isNullOrBlank()) null
                                            else availableTracks.firstOrNull { it.id == post.attachedPostId }
                                        }
                                        CommunityPostCard(
                                            post = post,
                                            matchedTrack = matchedTrack,
                                            isOwn = post.authorId == currentArtist.userId,
                                            isLiked = isLiked,
                                            onLike = { viewModel.toggleLikeCommunityPost(post, isLiked) },
                                            onReply = { activeReplyPost = post },
                                            onDelete = { viewModel.deleteCommunityPost(post) },
                                            onPlayAttached = {
                                                if (matchedTrack != null && matchedTrack.mediaType == MediaPost.MEDIA_TYPE_AUDIO) {
                                                    onPlayPersistentAudio(matchedTrack, availableTracks)
                                                }
                                            },
                                            onOpenArtist = { onOpenArtist(post.authorId) }
                                        )
                                    }
                                }
                            }

                            // Supporting "Popular Communities" Right Rail on wide screens matching Reference Board 2
                            if (isWide) {
                                PopularCommunitiesRail(
                                    allPosts = allPosts,
                                    selectedRoom = selectedRoom,
                                    onSelectRoom = { selectedRoom = it },
                                    modifier = Modifier
                                        .width(268.dp)
                                        .padding(top = 8.dp)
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
private fun PopularCommunitiesRail(
    allPosts: List<CommunityPost>,
    selectedRoom: String,
    onSelectRoom: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = BoothSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.border(1.dp, BoothSurfaceStroke, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Popular Communities",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = BoothCream
            )
            BoothConstants.CommunityRooms.take(5).forEach { room ->
                val count = allPosts.count { it.room.equals(room, ignoreCase = true) }
                val active = selectedRoom == room
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) BoothNeonPurple.copy(alpha = 0.22f) else Color.Transparent)
                        .clickable { onSelectRoom(room) }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BoothTrackArtwork(
                        thumbnailData = null,
                        seedKey = room,
                        contentDescription = room,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = room,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = BoothCream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$count ${if (count == 1) "discussion" else "discussions"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommunityPostCard(
    post: CommunityPost,
    matchedTrack: MediaPost?,
    isOwn: Boolean,
    isLiked: Boolean,
    onLike: () -> Unit,
    onReply: () -> Unit,
    onDelete: () -> Unit,
    onPlayAttached: () -> Unit,
    onOpenArtist: () -> Unit
) {
    Surface(
        color = BoothSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BoothSurfaceStroke, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ArtistAvatar(
                    avatarData = post.authorAvatarData,
                    displayName = post.authorName,
                    size = 40.dp,
                    modifier = Modifier.clickable(onClick = onOpenArtist)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = post.authorName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = BoothCream,
                        modifier = Modifier.clickable(onClick = onOpenArtist)
                    )
                    Text(
                        text = "${formatRelativeTimestamp(post.createdAt)} • ${post.room}",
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
                    color = Color.Transparent,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(BoothNeonPurple.copy(alpha = 0.22f), BoothSurfaceElevated)
                            ),
                            RoundedCornerShape(16.dp)
                        )
                        .border(1.dp, BoothAccentPurple.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = matchedTrack != null, onClick = onPlayAttached)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BoothTrackArtwork(
                            thumbnailData = matchedTrack?.thumbnailData,
                            seedKey = post.attachedPostId ?: post.attachedPostTitle,
                            contentDescription = post.attachedPostTitle,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = post.attachedPostTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = BoothCream,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = matchedTrack?.authorName ?: (post.attachedPostGenre ?: "BOOTH Track"),
                                style = MaterialTheme.typography.labelSmall,
                                color = BoothAccentPurpleSoft,
                                maxLines = 1
                            )
                            BoothWaveformStrip(
                                seed = post.attachedPostId ?: post.attachedPostTitle,
                                progress = 0.35f,
                                barCount = 24,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(16.dp)
                            )
                        }
                        if (matchedTrack != null) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(BoothNeonPurple, BoothAccentPurpleBright)))
                                    .clickable(onClick = onPlayAttached),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play attached track", tint = BoothCream)
                            }
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onLike) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Like discussion",
                            tint = if (isLiked) BoothAccentPurpleBright else BoothCream.copy(alpha = 0.8f)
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onReply) {
                        Icon(Icons.Rounded.Share, contentDescription = "Reply thread", tint = BoothCream.copy(alpha = 0.65f), modifier = Modifier.size(18.dp))
                    }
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
                            selectedContainerColor = BoothNeonPurple,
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
                    focusedBorderColor = BoothAccentPurpleBright,
                    unfocusedBorderColor = BoothSurfaceStroke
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

            BoothPurpleGradientButton(
                text = if (isSaving) "Posting..." else "Post to $room",
                enabled = text.isNotBlank() && !isSaving,
                height = 52.dp,
                onClick = {
                    if (text.isBlank() || isSaving) return@BoothPurpleGradientButton
                    isSaving = true
                    viewModel.createCommunityPost(currentArtist, room, text, attachedTrack) { ok ->
                        isSaving = false
                        if (ok) onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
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
            HorizontalDivider(color = BoothSurfaceStroke)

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
                                    color = BoothAccentPurpleSoft,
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
                        .background(BoothNeonPurple)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send reply", tint = BoothCream)
                }
            }
        }
    }
}
