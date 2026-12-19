package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.ui.BoothViewModel
import com.example.ui.components.ArtistAvatar
import com.example.ui.components.BoothAmbientBackground
import com.example.ui.components.BoothEmptyState
import com.example.ui.components.BoothFrostedCircleButton
import com.example.ui.components.BoothPostCard
import com.example.ui.components.BoothSparkleBadge
import com.example.ui.components.BoothThumbnailImage
import com.example.ui.components.GenreBadge
import com.example.ui.theme.BoothAccentPurple
import com.example.ui.theme.BoothBackground
import com.example.ui.theme.BoothCream
import com.example.ui.theme.BoothDimens
import com.example.ui.theme.BoothGlowPurple

private enum class ProfileMediaTab(val label: String, val icon: ImageVector) {
    GRID("Grid", Icons.Rounded.GridView),
    AUDIO("Audio", Icons.Rounded.Audiotrack),
    VIDEO("Video", Icons.Rounded.Videocam),
    FEED("Feed", Icons.Rounded.ViewAgenda)
}

@Composable
fun ProfileScreen(
    currentArtist: ArtistProfile,
    viewModel: BoothViewModel,
    onEditProfile: () -> Unit,
    onOpenUpload: () -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenComments: (MediaPost) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val myPosts by viewModel.observeMyPosts().collectAsStateWithLifecycle(initialValue = emptyList())
    val likedIds by viewModel.likedPostIdsState.collectAsStateWithLifecycle()
    val activePostId by viewModel.activePlayingPostId.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableStateOf(ProfileMediaTab.GRID) }

    val totalLikes = remember(myPosts) { myPosts.sumOf { it.likesCount } }

    BoothAmbientBackground {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Minimal top utility row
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
                Text(
                    text = "Your Booth",
                    style = MaterialTheme.typography.headlineLarge,
                    color = BoothCream,
                    modifier = Modifier.weight(1f)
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
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(
                    start = BoothDimens.ScreenHorizontalPadding,
                    end = BoothDimens.ScreenHorizontalPadding,
                    top = 4.dp,
                    bottom = BoothDimens.BottomBarClearance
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

                // 4-icon underlined tab bar (inspired by right reference screen)
                item {
                    ProfileTabStrip(
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it }
                    )
                }

                val tabPosts = when (selectedTab) {
                    ProfileMediaTab.AUDIO -> myPosts.filter { it.mediaType == MediaPost.MEDIA_TYPE_AUDIO }
                    ProfileMediaTab.VIDEO -> myPosts.filter { it.mediaType == MediaPost.MEDIA_TYPE_VIDEO }
                    else -> myPosts
                }

                if (tabPosts.isEmpty()) {
                    item {
                        BoothEmptyState(
                            icon = Icons.Rounded.GraphicEq,
                            title = "No drops here yet",
                            subtitle = "Upload an original MP3, WAV, or MP4 up to 3 minutes.",
                            actionLabel = "Drop Track or Video",
                            onAction = onOpenUpload
                        )
                    }
                } else if (selectedTab == ProfileMediaTab.GRID) {
                    val rows = tabPosts.chunked(2)
                    items(rows) { rowPosts ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowPosts.forEach { post ->
                                ProfileMediaTile(
                                    post = post,
                                    onClick = { selectedTab = ProfileMediaTab.FEED },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowPosts.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(tabPosts, key = { it.id }) { post ->
                        val isLiked = post.id in likedIds
                        BoothPostCard(
                            post = post,
                            currentUserId = currentArtist.userId,
                            isLiked = isLiked,
                            isActiveTrack = activePostId == post.id,
                            onRequestPlay = { viewModel.setActivePlayingPost(it) },
                            onArtistClick = onOpenArtist,
                            onLikeClick = { viewModel.toggleLike(post, isLiked) },
                            onCommentClick = { onOpenComments(post) },
                            onDeleteClick = { viewModel.deletePost(post) }
                        )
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
    onBack: () -> Unit,
    onOpenComments: (MediaPost) -> Unit
) {
    BackHandler(onBack = onBack)

    val artist by viewModel.observeArtistProfile(artistId).collectAsStateWithLifecycle(initialValue = null)
    val posts by viewModel.observeArtistPublicPosts(artistId).collectAsStateWithLifecycle(initialValue = emptyList())
    val likedIds by viewModel.likedPostIdsState.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIdsState.collectAsStateWithLifecycle()
    val activePostId by viewModel.activePlayingPostId.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableStateOf(ProfileMediaTab.FEED) }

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
                        bottom = 36.dp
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

                    item {
                        ProfileTabStrip(
                            selectedTab = selectedTab,
                            onSelectTab = { selectedTab = it }
                        )
                    }

                    val tabPosts = when (selectedTab) {
                        ProfileMediaTab.AUDIO -> posts.filter { it.mediaType == MediaPost.MEDIA_TYPE_AUDIO }
                        ProfileMediaTab.VIDEO -> posts.filter { it.mediaType == MediaPost.MEDIA_TYPE_VIDEO }
                        else -> posts
                    }

                    if (tabPosts.isEmpty()) {
                        item {
                            BoothEmptyState(
                                icon = Icons.Rounded.GraphicEq,
                                title = "No public drops yet",
                                subtitle = "${artist!!.artistName} hasn't published any tracks or videos yet."
                            )
                        }
                    } else if (selectedTab == ProfileMediaTab.GRID) {
                        val rows = tabPosts.chunked(2)
                        items(rows) { rowPosts ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowPosts.forEach { post ->
                                    ProfileMediaTile(
                                        post = post,
                                        onClick = { selectedTab = ProfileMediaTab.FEED },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowPosts.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(tabPosts, key = { it.id }) { post ->
                            val isLiked = post.id in likedIds
                            BoothPostCard(
                                post = post,
                                currentUserId = currentUserId,
                                isLiked = isLiked,
                                isFollowingAuthor = isFollowing,
                                onFollowClick = { viewModel.toggleFollow(artist!!.userId, isFollowing) },
                                isActiveTrack = activePostId == post.id,
                                onRequestPlay = { viewModel.setActivePlayingPost(it) },
                                onArtistClick = {},
                                onLikeClick = { viewModel.toggleLike(post, isLiked) },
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
        // Top row: Rounded-square Avatar + Name + Sparkle + Uniform Pill Actions
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BoothDimens.SectionSpacing),
            modifier = Modifier.fillMaxWidth()
        ) {
            ArtistAvatar(
                avatarData = artist.avatarData,
                displayName = artist.artistName,
                size = 82.dp,
                shape = RoundedCornerShape(22.dp)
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
                    text = "@${artist.username} • ${artist.category}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (isOwnProfile) {
                    Spacer(modifier = Modifier.height(4.dp))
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
                                Text(
                                    text = "Edit Profile",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BoothCream
                                )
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
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = CircleShape,
                        color = if (isFollowing) Color.White.copy(alpha = 0.08f) else BoothCream,
                        modifier = Modifier
                            .height(BoothDimens.ButtonHeight)
                            .border(
                                width = 1.dp,
                                color = if (isFollowing) Color.White.copy(alpha = 0.18f) else BoothCream,
                                shape = CircleShape
                            )
                            .clip(CircleShape)
                            .clickable(onClick = onToggleFollow)
                            .testTag("artist_detail_follow_button")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isFollowing) "Following" else "Follow Artist",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isFollowing) BoothCream else BoothBackground
                            )
                        }
                    }
                }
            }
        }

        // Rounded Stats + Bio Card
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
                    Text(
                        text = artist.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = BoothCream
                    )
                }

                if (artist.preferredGenres.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing),
                        verticalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)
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
                            Text(
                                text = "Nearby Map Visibility",
                                style = MaterialTheme.typography.titleMedium,
                                color = BoothCream
                            )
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
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProfileTabStrip(
    selectedTab: ProfileMediaTab,
    onSelectTab: (ProfileMediaTab) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing, Alignment.CenterHorizontally)
    ) {
        ProfileMediaTab.entries.forEach { tab ->
            val selected = selectedTab == tab
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .clickable { onSelectTab(tab) }
                    .padding(horizontal = 8.dp, vertical = 8.dp)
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
                        .background(
                            if (selected) BoothAccentPurple else Color.Transparent,
                            CircleShape
                        )
                )
            }
        }
    }
}

@Composable
private fun ProfileMediaTile(
    post: MediaPost,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .aspectRatio(0.86f)
            .clip(RoundedCornerShape(20.dp))
            .background(BoothBackground)
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        if (!post.thumbnailData.isNullOrBlank()) {
            BoothThumbnailImage(
                thumbnailData = post.thumbnailData,
                contentDescription = post.title,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_audio_artwork_1797525071702),
                contentDescription = post.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.5f to BoothGlowPurple.copy(alpha = 0.25f),
                        1.0f to Color.Black.copy(alpha = 0.88f)
                    )
                )
        )

        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.55f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
        ) {
            Icon(
                imageVector = if (post.mediaType == MediaPost.MEDIA_TYPE_VIDEO) Icons.Rounded.Videocam else Icons.Rounded.Audiotrack,
                contentDescription = null,
                tint = BoothAccentPurple,
                modifier = Modifier
                    .padding(6.dp)
                    .size(14.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = post.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = BoothCream,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = BoothCream,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "${BoothConstants.formatDuration(post.durationMs)} • ${post.likesCount} likes",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
