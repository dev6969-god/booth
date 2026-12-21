package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ArtistProfile
import com.example.data.model.BoothConstants
import com.example.data.model.MediaPost
import com.example.ui.BoothViewModel
import com.example.ui.UiState
import com.example.ui.components.ArtistAvatar
import com.example.ui.components.BoothAmbientBackground
import com.example.ui.components.BoothCrownDoodle
import com.example.ui.components.BoothEmptyState
import com.example.ui.components.BoothPostCard
import com.example.ui.components.BoothPurpleGradientButton
import com.example.ui.components.BoothSearchTopBar
import com.example.ui.components.BoothSparkleBadge
import com.example.ui.components.BoothTrackArtwork
import com.example.ui.components.YouTubeApiNoticeCard
import com.example.ui.theme.BoothAccentPurple
import com.example.ui.theme.BoothAccentPurpleBright
import com.example.ui.theme.BoothAccentPurpleSoft
import com.example.ui.theme.BoothBackground
import com.example.ui.theme.BoothCream
import com.example.ui.theme.BoothDimens
import com.example.ui.theme.BoothNeonPurple
import com.example.ui.theme.BoothSurfaceElevated
import com.example.ui.theme.BoothSurfaceStroke

@Composable
fun DiscoverScreen(
    currentArtist: ArtistProfile,
    viewModel: BoothViewModel,
    activeAudioTrackId: String?,
    onPlayPersistentAudio: (MediaPost, List<MediaPost>) -> Unit,
    onOpenNearby: () -> Unit,
    onOpenDrop: () -> Unit,
    onOpenUpload: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenComments: (MediaPost) -> Unit,
    onOpenFeedback: (MediaPost) -> Unit,
    onOpenPlaylist: (MediaPost) -> Unit,
    onOpenReport: (MediaPost) -> Unit
) {
    val postsState by viewModel.publicPostsState.collectAsStateWithLifecycle()
    val artistsState by viewModel.discoverableArtistsState.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedPostIdsState.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedPostIdsState.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIdsState.collectAsStateWithLifecycle()
    val activePostId by viewModel.activePlayingPostId.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedRadar by remember { mutableStateOf("For You") }

    val radarTabs = remember {
        listOf("For You", "Recently Dropped") + BoothConstants.UndergroundRadarGenres
    }

    BoothAmbientBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 600.dp
            val contentMaxWidth = if (isWide) 1040.dp else 680.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BoothSearchTopBar(
                    currentArtist = currentArtist,
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search artists, tracks, or genres...",
                    onOpenNearby = onOpenNearby,
                    onOpenProfile = onOpenProfile,
                    modifier = Modifier.widthIn(max = contentMaxWidth)
                )

                when (val state = postsState) {
                    is UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = BoothAccentPurpleBright)
                        }
                    }
                    is UiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BoothEmptyState(
                                icon = Icons.Rounded.Explore,
                                title = "Could not load Discover",
                                subtitle = state.message
                            )
                        }
                    }
                    is UiState.Success -> {
                        val query = searchQuery.trim().lowercase()
                        val allPosts = state.data
                        val selectedGenre = if (selectedRadar != "For You" && selectedRadar != "Recently Dropped") selectedRadar else null

                        val filteredPosts = remember(allPosts, query, selectedRadar, followingIds, likedIds, currentArtist) {
                            val base = allPosts.filter { post ->
                                val matchesGenre = selectedGenre == null || post.genre.equals(selectedGenre, ignoreCase = true)
                                val matchesQuery = query.isEmpty() ||
                                    post.title.lowercase().contains(query) ||
                                    post.authorUsername.lowercase().contains(query) ||
                                    post.authorName.lowercase().contains(query) ||
                                    post.genre.lowercase().contains(query) ||
                                    post.hashtags.any { it.lowercase().contains(query) }
                                matchesGenre && matchesQuery
                            }
                            if (selectedRadar == "For You") {
                                viewModel.rankRelevantPosts(base, currentArtist, followingIds, likedIds)
                            } else {
                                base.sortedByDescending { it.createdAt?.seconds ?: 0L }
                            }
                        }

                        val forYouTracks = remember(allPosts, followingIds, likedIds, currentArtist) {
                            viewModel.rankRelevantPosts(allPosts, currentArtist, followingIds, likedIds).take(8)
                        }

                        val hiddenGems = remember(allPosts, query) {
                            val source = if (query.isEmpty()) allPosts else allPosts.filter {
                                it.title.lowercase().contains(query) || it.authorName.lowercase().contains(query)
                            }
                            viewModel.findHiddenGems(source).take(6)
                        }

                        val allArtists = (artistsState as? UiState.Success)?.data ?: emptyList()
                        val risingArtists = remember(allArtists, allPosts, currentArtist, followingIds, query) {
                            val ranked = viewModel.rankRelevantArtists(allArtists, allPosts, currentArtist, followingIds)
                            if (query.isEmpty()) ranked
                            else ranked.filter {
                                it.artistName.lowercase().contains(query) ||
                                    it.username.lowercase().contains(query) ||
                                    it.city.lowercase().contains(query)
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = contentMaxWidth),
                            contentPadding = PaddingValues(top = 6.dp, bottom = if (isWide) 40.dp else 160.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            // Editorial Hero Banner ("PRE-SPOTLIGHT CULTURE.")
                            if (query.isEmpty()) {
                                item {
                                    PreSpotlightHeroBanner(
                                        isWide = isWide,
                                        onExploreDrop = onOpenDrop,
                                        modifier = Modifier.padding(horizontal = BoothDimens.ScreenHorizontalPadding)
                                    )
                                }
                            }

                            // "For You" Square-Art Track Strip matching Reference Boards 1 & 2
                            if (forYouTracks.isNotEmpty() && query.isEmpty()) {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        DiscoverSectionHeader(
                                            title = "For You",
                                            actionText = "See all",
                                            onAction = onOpenDrop
                                        )
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = BoothDimens.ScreenHorizontalPadding),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            items(forYouTracks, key = { "foryou_${it.id}" }) { post ->
                                                ForYouSquareTrackCard(
                                                    post = post,
                                                    isWide = isWide,
                                                    onPlay = {
                                                        if (post.mediaType == MediaPost.MEDIA_TYPE_AUDIO) {
                                                            onPlayPersistentAudio(post, forYouTracks)
                                                        } else {
                                                            onOpenArtist(post.authorId)
                                                        }
                                                    },
                                                    onOpenArtist = { onOpenArtist(post.authorId) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Rising Artists Circular Portrait Strip matching Reference Board 1
                            if (risingArtists.isNotEmpty()) {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        DiscoverSectionHeader(
                                            title = "Rising Artists",
                                            actionText = "Nearby",
                                            onAction = onOpenNearby
                                        )
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = BoothDimens.ScreenHorizontalPadding),
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            items(risingArtists, key = { it.userId }) { artist ->
                                                RisingArtistCircleItem(
                                                    artist = artist,
                                                    onClick = { onOpenArtist(artist.userId) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Hidden Gems Strip
                            if (hiddenGems.isNotEmpty() && selectedRadar == "For You" && query.isEmpty()) {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        DiscoverSectionHeader(
                                            title = "Hidden Gems",
                                            subtitle = "High signal • Low exposure"
                                        )
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = BoothDimens.ScreenHorizontalPadding),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            items(hiddenGems, key = { "gem_${it.id}" }) { post ->
                                                HiddenGemCard(
                                                    post = post,
                                                    onPlay = {
                                                        if (post.mediaType == MediaPost.MEDIA_TYPE_AUDIO) {
                                                            onPlayPersistentAudio(post, hiddenGems)
                                                        } else {
                                                            onOpenArtist(post.authorId)
                                                        }
                                                    },
                                                    onOpenArtist = { onOpenArtist(post.authorId) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Underground Radar Genre Filter Tabs
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    DiscoverSectionHeader(
                                        title = if (query.isNotEmpty()) "Search Results" else "Underground Radar"
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = BoothDimens.ScreenHorizontalPadding),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(radarTabs) { tab ->
                                            val selected = selectedRadar == tab
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (selected) BoothNeonPurple else BoothSurfaceElevated,
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .border(
                                                        width = 1.dp,
                                                        color = if (selected) BoothAccentPurpleBright else BoothSurfaceStroke,
                                                        shape = RoundedCornerShape(999.dp)
                                                    )
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .clickable { selectedRadar = tab }
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(horizontal = 16.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = tab,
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
                                }
                            }

                            // Feed Cards
                            if (filteredPosts.isEmpty()) {
                                item {
                                    Box(modifier = Modifier.padding(horizontal = BoothDimens.ScreenHorizontalPadding)) {
                                        BoothEmptyState(
                                            icon = Icons.Rounded.Explore,
                                            title = stringResource(R.string.empty_discover_title),
                                            subtitle = "Be the first to drop an unreleased track in this lane.",
                                            actionLabel = "Upload Drop",
                                            onAction = onOpenUpload
                                        )
                                    }
                                }
                            } else {
                                items(filteredPosts, key = { "discover_${it.id}" }) { post ->
                                    val isLiked = post.id in likedIds
                                    val isSaved = post.id in savedIds
                                    val isFollowingAuthor = post.authorId in followingIds
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = BoothDimens.ScreenHorizontalPadding),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BoothPostCard(
                                            post = post,
                                            currentUserId = currentArtist.userId,
                                            isLiked = isLiked,
                                            isSaved = isSaved,
                                            isFollowingAuthor = isFollowingAuthor,
                                            onFollowClick = { viewModel.toggleFollow(post.authorId, isFollowingAuthor) },
                                            isActiveTrack = activePostId == post.id || activeAudioTrackId == post.id,
                                            onRequestPlay = { viewModel.setActivePlayingPost(it) },
                                            onPlayPersistentAudio = { track -> onPlayPersistentAudio(track, filteredPosts) },
                                            onArtistClick = onOpenArtist,
                                            onLikeClick = { viewModel.toggleLike(post, isLiked) },
                                            onSaveClick = { viewModel.toggleSave(post, isSaved) },
                                            onFeedbackClick = { onOpenFeedback(post) },
                                            onAddToPlaylistClick = { onOpenPlaylist(post) },
                                            onReportClick = { onOpenReport(post) },
                                            onCommentClick = { onOpenComments(post) },
                                            onDeleteClick = { viewModel.deletePost(post) },
                                            modifier = Modifier.widthIn(max = 720.dp)
                                        )
                                    }
                                }
                            }

                            item {
                                Box(modifier = Modifier.padding(horizontal = BoothDimens.ScreenHorizontalPadding)) {
                                    YouTubeApiNoticeCard()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreSpotlightHeroBanner(
    isWide: Boolean,
    onExploreDrop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (isWide) 224.dp else 204.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(BoothBackground)
            .border(1.dp, BoothAccentPurple.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_culture_1797775682838),
            contentDescription = "Pre-spotlight underground culture hero",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xF50B0A10),
                        0.48f to Color(0xCC120D22),
                        1.0f to Color(0x330B0A10)
                    )
                )
        )
        BoothCrownDoodle(
            color = BoothAccentPurpleBright,
            strokeWidth = 2.6.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .size(width = 38.dp, height = 28.dp)
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(if (isWide) 0.62f else 0.78f)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "PRE-SPOTLIGHT",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    fontSize = if (isWide) 32.sp else 26.sp,
                    lineHeight = if (isWide) 34.sp else 28.sp,
                    letterSpacing = 0.4.sp
                ),
                color = BoothCream
            )
            Text(
                text = "CULTURE.",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    fontSize = if (isWide) 34.sp else 28.sp,
                    lineHeight = if (isWide) 36.sp else 30.sp,
                    letterSpacing = 0.5.sp
                ),
                color = BoothAccentPurpleSoft
            )
            Text(
                text = "Discover the next wave before the world does.",
                style = MaterialTheme.typography.bodyMedium,
                color = BoothCream.copy(alpha = 0.85f),
                maxLines = 2
            )
            Spacer(modifier = Modifier.height(2.dp))
            BoothPurpleGradientButton(
                text = "Explore The Drop",
                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                onClick = onExploreDrop,
                height = 48.dp,
                modifier = Modifier.testTag("hero_explore_drop_button")
            )
        }
    }
}

@Composable
private fun DiscoverSectionHeader(
    title: String,
    subtitle: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = BoothDimens.ScreenHorizontalPadding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = BoothCream
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = BoothAccentPurpleSoft
                )
            }
        }
        if (actionText != null && onAction != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelLarge,
                    color = BoothAccentPurpleSoft
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = actionText,
                    tint = BoothAccentPurpleSoft,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ForYouSquareTrackCard(
    post: MediaPost,
    isWide: Boolean,
    onPlay: () -> Unit,
    onOpenArtist: () -> Unit
) {
    val cardWidth = if (isWide) 156.dp else 136.dp
    Column(
        modifier = Modifier
            .width(cardWidth)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPlay),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(BoothSurfaceElevated)
                .border(1.dp, BoothSurfaceStroke, RoundedCornerShape(16.dp))
        ) {
            BoothTrackArtwork(
                thumbnailData = post.thumbnailData,
                seedKey = post.id,
                contentDescription = post.title,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.4f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.55f)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0xCC120D22))
                    .border(1.dp, BoothAccentPurpleBright.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (post.mediaType == MediaPost.MEDIA_TYPE_VIDEO) Icons.Rounded.Videocam else Icons.Rounded.PlayArrow,
                    contentDescription = "Play ${post.title}",
                    tint = BoothCream,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = post.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = BoothCream,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = post.authorName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(onClick = onOpenArtist)
            )
        }
    }
}

@Composable
private fun RisingArtistCircleItem(
    artist: ArtistProfile,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(78.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag("popular_artist_${artist.userId}")
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            ArtistAvatar(
                avatarData = artist.avatarData,
                displayName = artist.artistName,
                size = 64.dp,
                borderColor = BoothAccentPurpleBright.copy(alpha = 0.8f)
            )
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(BoothBackground)
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                BoothSparkleBadge(size = 11.dp, color = BoothAccentPurpleBright)
            }
        }
        Text(
            text = artist.artistName,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = BoothCream,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = artist.city.ifBlank { "Independent" },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HiddenGemCard(
    post: MediaPost,
    onPlay: () -> Unit,
    onOpenArtist: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(156.dp)
            .height(194.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(BoothBackground)
            .border(1.dp, BoothSurfaceStroke, RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenArtist)
    ) {
        BoothTrackArtwork(
            thumbnailData = post.thumbnailData,
            seedKey = "gem_${post.id}",
            contentDescription = post.title,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.45f to Color.Black.copy(alpha = 0.30f),
                        1.0f to Color.Black.copy(alpha = 0.92f)
                    )
                )
        )
        IconButton(
            onClick = onPlay,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .clip(CircleShape)
                .background(Color(0xB3120D22))
        ) {
            Icon(
                imageVector = if (post.mediaType == MediaPost.MEDIA_TYPE_VIDEO) Icons.Rounded.Videocam else Icons.Rounded.PlayArrow,
                contentDescription = "Play gem",
                tint = BoothCream,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = BoothConstants.trackTypeLabel(post.trackType).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = BoothAccentPurpleSoft,
                maxLines = 1
            )
            Text(
                text = post.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = BoothCream,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "@${post.authorUsername}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = BoothAccentPurpleBright, modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${post.likesCount} • ${post.feedbackCount} reviews",
                    style = MaterialTheme.typography.labelSmall,
                    color = BoothCream
                )
            }
        }
    }
}
