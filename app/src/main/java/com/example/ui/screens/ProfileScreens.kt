package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.signOut
import com.example.data.model.ArtistProfile
import com.example.data.model.BoothConstants
import com.example.data.model.MediaPost
import com.example.data.model.StructuredFeedback
import com.example.domain.BoothPotentialScoreEngine
import com.example.domain.TastemakerEngine
import com.example.ui.BoothViewModel
import com.example.ui.UiState
import com.example.ui.components.ArtistAvatar
import com.example.ui.components.BoothAmbientBackground
import com.example.ui.components.BoothEmptyState
import com.example.ui.components.BoothFrostedCircleButton
import com.example.ui.components.BoothPostCard
import com.example.ui.components.BoothPotentialScoreDashboard
import com.example.ui.components.BoothSparkleBadge
import com.example.ui.components.BoothThumbnailImage
import com.example.ui.components.GenreBadge
import com.example.ui.components.TastemakerBadgesCard
import com.example.ui.components.YouTubeReleaseLinkCard
import com.example.ui.theme.BoothAccentPurple
import com.example.ui.theme.BoothBackground
import com.example.ui.theme.BoothCream
import com.example.ui.theme.BoothDimens
import com.example.ui.theme.BoothGlowPurple
import kotlinx.coroutines.flow.firstOrNull

private enum class ProfileTab(val label: String, val icon: ImageVector) {
    DROPS("Drops", Icons.Rounded.GridView),
    SAVED("Saved", Icons.Rounded.Bookmark),
    PLAYLISTS("Playlists", Icons.AutoMirrored.Rounded.QueueMusic),
    INSIGHTS("Insights", Icons.Rounded.Insights)
}

@Composable
fun ProfileScreen(
    currentArtist: ArtistProfile,
    viewModel: BoothViewModel,
    onEditProfile: () -> Unit,
    onOpenUpload: () -> Unit,
    onPlayPersistentAudio: (MediaPost, List<MediaPost>) -> Unit,
    onWatchYouTube: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenComments: (MediaPost) -> Unit,
    onOpenFeedback: (MediaPost) -> Unit,
    onOpenPlaylist: (MediaPost) -> Unit,
    onOpenReport: (MediaPost) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val myPosts by viewModel.observeMyPosts().collectAsStateWithLifecycle(initialValue = emptyList())
    val publicPostsState by viewModel.publicPostsState.collectAsStateWithLifecycle()
    val communityState by viewModel.communityPostsState.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedPostIdsState.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedPostIdsState.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIdsState.collectAsStateWithLifecycle()
    val playlists by viewModel.playlistsState.collectAsStateWithLifecycle()
    val activePostId by viewModel.activePlayingPostId.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(ProfileTab.DROPS) }
    var newPlaylistName by remember { mutableStateOf("") }

    // Aggregate real structured feedback for own drops
    val aggregatedFeedback = remember { mutableStateListOf<StructuredFeedback>() }
    LaunchedEffect(myPosts) {
        aggregatedFeedback.clear()
        myPosts.take(10).forEach { post ->
            val list = viewModel.observePostFeedback(post.id).firstOrNull().orEmpty()
            aggregatedFeedback.addAll(list)
        }
    }

    val potentialScore = remember(myPosts, aggregatedFeedback.size, aggregatedFeedback.toList()) {
        BoothPotentialScoreEngine.calculate(myPosts, aggregatedFeedback.toList())
    }

    val myCommunityPostsCount = ((communityState as? UiState.Success)?.data ?: emptyList())
        .count { it.authorId == currentArtist.userId }
    val tastemaker = remember(currentArtist, likedIds.size, savedIds.size, myCommunityPostsCount, followingIds.size, aggregatedFeedback.size) {
        TastemakerEngine.evaluate(
            artist = currentArtist,
            likedPostsCount = likedIds.size,
            savedPostsCount = savedIds.size,
            communityPostsCount = myCommunityPostsCount,
            followingCount = followingIds.size,
            reviewsWrittenCount = aggregatedFeedback.count { it.reviewerId == currentArtist.userId }
        )
    }

    val allVisiblePosts = (publicPostsState as? UiState.Success)?.data ?: emptyList()
    val savedPosts = remember(allVisiblePosts, myPosts, savedIds) {
        (allVisiblePosts + myPosts).distinctBy { it.id }.filter { it.id in savedIds }
    }
    val totalLikes = remember(myPosts) { myPosts.sumOf { it.likesCount } }

    BoothAmbientBackground {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 880.dp)
                    .padding(
                        horizontal = BoothDimens.ScreenHorizontalPadding,
                        vertical = BoothDimens.ScreenVerticalPadding
                    ),
                horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Your Booth",
                    style = MaterialTheme.typography.headlineLarge,
                    color = BoothCream,
                    modifier = Modifier.weight(1f)
                )
                BoothFrostedCircleButton(
                    icon = Icons.Rounded.Share,
                    contentDescription = "Share profile",
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Discover ${currentArtist.artistName} (@${currentArtist.username}) on BOOTH — ${BoothConstants.accountTypeLabel(currentArtist.accountType)} • ${currentArtist.city}"
                            )
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Profile"))
                    }
                )
                BoothFrostedCircleButton(
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = "Sign out",
                    onClick = { signOut(credentialManager, scope) },
                    modifier = Modifier.testTag("sign_out_button")
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 880.dp),
                contentPadding = PaddingValues(
                    start = BoothDimens.ScreenHorizontalPadding,
                    end = BoothDimens.ScreenHorizontalPadding,
                    top = 4.dp,
                    bottom = 152.dp
                ),
                verticalArrangement = Arrangement.spacedBy(BoothDimens.SectionSpacing)
            ) {
                item {
                    ArtistEditorialHeader(
                        artist = currentArtist,
                        uploadsCount = myPosts.size.toLong(),
                        likesCount = totalLikes,
                        isOwnProfile = true,
                        isFollowing = false,
                        onToggleFollow = {},
                        onEditProfile = onEditProfile,
                        onToggleMapVisibility = { viewModel.toggleMapVisibility(it) }
                    )
                }

                item {
                    TastemakerBadgesCard(tastemaker = tastemaker)
                }

                if (currentArtist.youtubeLinks.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Official YouTube Releases",
                                style = MaterialTheme.typography.titleMedium,
                                color = BoothCream
                            )
                            currentArtist.youtubeLinks.forEach { link ->
                                YouTubeReleaseLinkCard(
                                    rawUrl = link,
                                    onWatchEmbed = onWatchYouTube
                                )
                            }
                        }
                    }
                }

                item {
                    ProfileTabStrip(
                        selectedTab = selectedTab,
                        showOwnerTabs = true,
                        onSelectTab = { selectedTab = it }
                    )
                }

                when (selectedTab) {
                    ProfileTab.DROPS -> {
                        if (myPosts.isEmpty()) {
                            item {
                                BoothEmptyState(
                                    icon = Icons.Rounded.GraphicEq,
                                    title = "No drops here yet",
                                    subtitle = "Upload an original MP3, WAV, or MP4 up to 3 minutes.",
                                    actionLabel = "Drop Track or Video",
                                    onAction = onOpenUpload
                                )
                            }
                        } else {
                            items(myPosts, key = { it.id }) { post ->
                                val isLiked = post.id in likedIds
                                val isSaved = post.id in savedIds
                                BoothPostCard(
                                    post = post,
                                    currentUserId = currentArtist.userId,
                                    isLiked = isLiked,
                                    isSaved = isSaved,
                                    isActiveTrack = activePostId == post.id,
                                    onRequestPlay = { viewModel.setActivePlayingPost(it) },
                                    onPlayPersistentAudio = { onPlayPersistentAudio(it, myPosts) },
                                    onArtistClick = onOpenArtist,
                                    onLikeClick = { viewModel.toggleLike(post, isLiked) },
                                    onSaveClick = { viewModel.toggleSave(post, isSaved) },
                                    onFeedbackClick = { onOpenFeedback(post) },
                                    onAddToPlaylistClick = { onOpenPlaylist(post) },
                                    onReportClick = { onOpenReport(post) },
                                    onCommentClick = { onOpenComments(post) },
                                    onDeleteClick = { viewModel.deletePost(post) }
                                )
                            }
                        }
                    }

                    ProfileTab.SAVED -> {
                        if (savedPosts.isEmpty()) {
                            item {
                                BoothEmptyState(
                                    icon = Icons.Rounded.Bookmark,
                                    title = "No saved tracks yet",
                                    subtitle = "Bookmark underground gems from Discover or The Drop."
                                )
                            }
                        } else {
                            items(savedPosts, key = { "saved_${it.id}" }) { post ->
                                val isLiked = post.id in likedIds
                                BoothPostCard(
                                    post = post,
                                    currentUserId = currentArtist.userId,
                                    isLiked = isLiked,
                                    isSaved = true,
                                    isActiveTrack = activePostId == post.id,
                                    onRequestPlay = { viewModel.setActivePlayingPost(it) },
                                    onPlayPersistentAudio = { onPlayPersistentAudio(it, savedPosts) },
                                    onArtistClick = onOpenArtist,
                                    onLikeClick = { viewModel.toggleLike(post, isLiked) },
                                    onSaveClick = { viewModel.toggleSave(post, true) },
                                    onFeedbackClick = { onOpenFeedback(post) },
                                    onAddToPlaylistClick = { onOpenPlaylist(post) },
                                    onCommentClick = { onOpenComments(post) },
                                    onDeleteClick = { viewModel.deletePost(post) }
                                )
                            }
                        }
                    }

                    ProfileTab.PLAYLISTS -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newPlaylistName,
                                    onValueChange = { if (it.length <= 60) newPlaylistName = it },
                                    placeholder = { Text("Create new playlist...") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        if (newPlaylistName.isNotBlank()) {
                                            viewModel.createPlaylist(newPlaylistName, "") {
                                                newPlaylistName = ""
                                            }
                                        }
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = BoothCream, contentColor = BoothBackground),
                                    modifier = Modifier.height(BoothDimens.ButtonHeight)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Create playlist")
                                }
                            }
                        }
                        if (playlists.isEmpty()) {
                            item {
                                BoothEmptyState(
                                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                    title = "No playlists yet",
                                    subtitle = "Create playlists to organize tracks you discover on BOOTH."
                                )
                            }
                        } else {
                            items(playlists, key = { it.id }) { pl ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pl.name, style = MaterialTheme.typography.titleMedium, color = BoothCream)
                                            Text(
                                                "${pl.postIds.size} tracks saved",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BoothAccentPurple
                                            )
                                        }
                                        IconButton(onClick = { viewModel.deletePlaylist(pl.id) }) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete playlist",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ProfileTab.INSIGHTS -> {
                        item {
                            BoothPotentialScoreDashboard(score = potentialScore)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArtistDetailScreen(
    artistId: String,
    currentUserId: String,
    viewModel: BoothViewModel,
    onPlayPersistentAudio: (MediaPost, List<MediaPost>) -> Unit,
    onWatchYouTube: (String) -> Unit,
    onBack: () -> Unit,
    onOpenComments: (MediaPost) -> Unit,
    onOpenFeedback: (MediaPost) -> Unit,
    onOpenPlaylist: (MediaPost) -> Unit,
    onOpenReport: (MediaPost) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    val artist by viewModel.observeArtistProfile(artistId).collectAsStateWithLifecycle(initialValue = null)
    val posts by viewModel.observeArtistPublicPosts(artistId).collectAsStateWithLifecycle(initialValue = emptyList())
    val likedIds by viewModel.likedPostIdsState.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedPostIdsState.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIdsState.collectAsStateWithLifecycle()
    val activePostId by viewModel.activePlayingPostId.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(ProfileTab.DROPS) }
    val aggregatedFeedback = remember { mutableStateListOf<StructuredFeedback>() }
    LaunchedEffect(posts) {
        aggregatedFeedback.clear()
        posts.take(10).forEach { post ->
            aggregatedFeedback.addAll(viewModel.observePostFeedback(post.id).firstOrNull().orEmpty())
        }
    }

    val totalLikes = remember(posts) { posts.sumOf { it.likesCount } }
    val isFollowing = artistId in followingIds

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
                horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BoothFrostedCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    modifier = Modifier.testTag("artist_detail_back")
                )
                Text(
                    text = artist?.artistName ?: "Artist Booth",
                    style = MaterialTheme.typography.headlineLarge,
                    color = BoothCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                artist?.let { target ->
                    BoothFrostedCircleButton(
                        icon = Icons.Rounded.Share,
                        contentDescription = "Share artist profile",
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "Check out ${target.artistName} (@${target.username}) on BOOTH!")
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Artist"))
                        }
                    )
                }
            }

            if (artist == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = BoothAccentPurple)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(
                        start = BoothDimens.ScreenHorizontalPadding,
                        end = BoothDimens.ScreenHorizontalPadding,
                        top = 4.dp,
                        bottom = 152.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(BoothDimens.SectionSpacing)
                ) {
                    item {
                        ArtistEditorialHeader(
                            artist = artist!!,
                            uploadsCount = posts.size.toLong(),
                            likesCount = totalLikes,
                            isOwnProfile = false,
                            isFollowing = isFollowing,
                            onToggleFollow = { viewModel.toggleFollow(artist!!.userId, isFollowing) },
                            onEditProfile = {},
                            onToggleMapVisibility = {}
                        )
                    }

                    if (artist!!.youtubeLinks.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Official YouTube Releases", style = MaterialTheme.typography.titleMedium, color = BoothCream)
                                artist!!.youtubeLinks.forEach { link ->
                                    YouTubeReleaseLinkCard(rawUrl = link, onWatchEmbed = onWatchYouTube)
                                }
                            }
                        }
                    }

                    item {
                        ProfileTabStrip(
                            selectedTab = selectedTab,
                            showOwnerTabs = false,
                            onSelectTab = { selectedTab = it }
                        )
                    }

                    if (selectedTab == ProfileTab.INSIGHTS) {
                        item {
                            BoothPotentialScoreDashboard(
                                score = BoothPotentialScoreEngine.calculate(posts, aggregatedFeedback.toList())
                            )
                        }
                    } else if (posts.isEmpty()) {
                        item {
                            BoothEmptyState(
                                icon = Icons.Rounded.GraphicEq,
                                title = "No public drops yet",
                                subtitle = "${artist!!.artistName} hasn't published any tracks or videos yet."
                            )
                        }
                    } else {
                        items(posts, key = { it.id }) { post ->
                            val isLiked = post.id in likedIds
                            val isSaved = post.id in savedIds
                            BoothPostCard(
                                post = post,
                                currentUserId = currentUserId,
                                isLiked = isLiked,
                                isSaved = isSaved,
                                isFollowingAuthor = isFollowing,
                                onFollowClick = { viewModel.toggleFollow(artist!!.userId, isFollowing) },
                                isActiveTrack = activePostId == post.id,
                                onRequestPlay = { viewModel.setActivePlayingPost(it) },
                                onPlayPersistentAudio = { onPlayPersistentAudio(it, posts) },
                                onArtistClick = {},
                                onLikeClick = { viewModel.toggleLike(post, isLiked) },
                                onSaveClick = { viewModel.toggleSave(post, isSaved) },
                                onFeedbackClick = { onOpenFeedback(post) },
                                onAddToPlaylistClick = { onOpenPlaylist(post) },
                                onReportClick = { onOpenReport(post) },
                                onCommentClick = { onOpenComments(post) },
                                onDeleteClick = { viewModel.deletePost(post) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArtistEditorialHeader(
    artist: ArtistProfile,
    uploadsCount: Long,
    likesCount: Long,
    isOwnProfile: Boolean,
    isFollowing: Boolean,
    onToggleFollow: () -> Unit,
    onEditProfile: () -> Unit,
    onToggleMapVisibility: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(BoothDimens.SectionSpacing)) {
        if (!artist.coverArtData.isNullOrBlank()) {
            BoothThumbnailImage(
                thumbnailData = artist.coverArtData,
                contentDescription = "Profile cover art",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BoothDimens.SectionSpacing),
            modifier = Modifier.fillMaxWidth()
        ) {
            ArtistAvatar(
                avatarData = artist.avatarData,
                displayName = artist.artistName,
                size = 86.dp,
                shape = CircleShape,
                borderColor = BoothAccentPurple
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = artist.artistName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = BoothCream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(BoothDimens.IconTextGap))
                    BoothSparkleBadge(size = 14.dp)
                }
                Text(
                    text = "@${artist.username} • ${BoothConstants.accountTypeLabel(artist.accountType)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BoothAccentPurple,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (isOwnProfile) {
                    Row(horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.08f),
                            modifier = Modifier
                                .height(BoothDimens.ButtonHeight)
                                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                .clip(CircleShape)
                                .clickable(onClick = onEditProfile)
                                .testTag("edit_profile_button")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Edit Profile", style = MaterialTheme.typography.labelLarge, color = BoothCream)
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = if (artist.mapVisible) BoothAccentPurple else Color.White.copy(alpha = 0.08f),
                            modifier = Modifier
                                .height(BoothDimens.ButtonHeight)
                                .clip(CircleShape)
                                .clickable { onToggleMapVisibility(!artist.mapVisible) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(BoothDimens.IconTextGap)
                            ) {
                                Icon(
                                    imageVector = if (artist.mapVisible) Icons.Rounded.LocationOn else Icons.Rounded.LocationOff,
                                    contentDescription = null,
                                    tint = BoothCream,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (artist.mapVisible) "Map On" else "Map Off",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BoothCream
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = if (isFollowing) Color.White.copy(alpha = 0.08f) else BoothAccentPurple,
                        modifier = Modifier
                            .height(BoothDimens.ButtonHeight)
                            .border(
                                width = 1.dp,
                                color = if (isFollowing) Color.White.copy(alpha = 0.18f) else BoothAccentPurple,
                                shape = CircleShape
                            )
                            .clip(CircleShape)
                            .clickable(onClick = onToggleFollow)
                            .testTag("artist_detail_follow_button")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isFollowing) "Following" else "Follow",
                                style = MaterialTheme.typography.labelLarge,
                                color = BoothCream
                            )
                        }
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(BoothDimens.CardCornerRadius),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(BoothDimens.CardCornerRadius))
        ) {
            Column(
                modifier = Modifier.padding(BoothDimens.CardPadding),
                verticalArrangement = Arrangement.spacedBy(BoothDimens.SectionSpacing)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatColumn(label = "Drops", value = uploadsCount.toString())
                    StatColumn(label = "Followers", value = artist.followersCount.toString())
                    StatColumn(label = "Likes", value = likesCount.toString())
                    StatColumn(label = "City", value = artist.city.take(10))
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                if (artist.bio.isNotBlank()) {
                    Text(artist.bio, style = MaterialTheme.typography.bodyMedium, color = BoothCream)
                }

                if (artist.preferredGenres.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        artist.preferredGenres.forEach { genre ->
                            GenreBadge(genre = genre, highlighted = true)
                        }
                    }
                }

                if (isOwnProfile) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Nearby Map Visibility", style = MaterialTheme.typography.titleMedium, color = BoothCream)
                            Text(
                                text = if (artist.mapVisible) "Showing approximate city zone" else "Opted out of Nearby map",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = artist.mapVisible,
                            onCheckedChange = onToggleMapVisibility,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = BoothBackground,
                                checkedTrackColor = BoothCream
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = BoothCream,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ProfileTabStrip(
    selectedTab: ProfileTab,
    showOwnerTabs: Boolean,
    onSelectTab: (ProfileTab) -> Unit
) {
    val tabs = if (showOwnerTabs) ProfileTab.entries else listOf(ProfileTab.DROPS, ProfileTab.INSIGHTS)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing, Alignment.CenterHorizontally)
    ) {
        tabs.forEach { tab ->
            val selected = selectedTab == tab
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .clickable { onSelectTab(tab) }
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = if (selected) BoothCream else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) BoothCream else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .height(2.dp)
                        .background(if (selected) BoothAccentPurple else Color.Transparent, CircleShape)
                )
            }
        }
    }
}
