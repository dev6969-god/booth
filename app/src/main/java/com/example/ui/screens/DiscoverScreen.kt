package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ArtistProfile
import com.example.data.model.BoothConstants
import com.example.data.model.MediaPost
import com.example.ui.BoothViewModel
import com.example.ui.UiState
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

@Composable
fun DiscoverScreen(
    currentArtist: ArtistProfile,
    viewModel: BoothViewModel,
    onOpenArtist: (String) -> Unit,
    onOpenComments: (MediaPost) -> Unit
) {
    val postsState by viewModel.publicPostsState.collectAsStateWithLifecycle()
    val artistsState by viewModel.discoverableArtistsState.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedPostIdsState.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIdsState.collectAsStateWithLifecycle()
    val activePostId by viewModel.activePlayingPostId.collectAsStateWithLifecycle()

    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf("Popular") }

    val discoverTabs = remember { listOf("Popular", "Latest") + BoothConstants.Genres }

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Discover",
                        style = MaterialTheme.typography.headlineLarge,
                        color = BoothCream
                    )
                    Text(
                        text = "Find your favorite sound & creators",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                BoothFrostedCircleButton(
                    icon = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = "Search artists or titles",
                    onClick = {
                        showSearch = !showSearch
                        if (!showSearch) searchQuery = ""
                    }
                )
            }

            AnimatedVisibility(visible = showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search artists, usernames, or track titles...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(BoothDimens.InnerCornerRadius),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = BoothAccentPurple,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = BoothDimens.ScreenHorizontalPadding, vertical = 4.dp)
                        .testTag("discover_search_input")
                )
            }

            // Underlined minimalist text tabs with consistent button spacing
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = BoothDimens.ScreenHorizontalPadding, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)
            ) {
                items(discoverTabs) { tab ->
                    val selected = selectedTab == tab
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable { selectedTab = tab }
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = tab,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (selected) BoothCream else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .width(26.dp)
                                .height(2.dp)
                                .background(
                                    if (selected) BoothAccentPurple else Color.Transparent,
                                    CircleShape
                                )
                        )
                    }
                }
            }

            when (val state = postsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BoothAccentPurple)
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
                    val selectedGenre = if (selectedTab != "Popular" && selectedTab != "Latest") selectedTab else null

                    val filteredPosts = remember(allPosts, query, selectedTab) {
                        val base = allPosts.filter { post ->
                            val matchesGenre = selectedGenre == null || post.genre.equals(selectedGenre, ignoreCase = true)
                            val matchesQuery = query.isEmpty() ||
                                post.title.lowercase().contains(query) ||
                                post.authorUsername.lowercase().contains(query) ||
                                post.authorName.lowercase().contains(query) ||
                                post.hashtags.any { it.lowercase().contains(query) }
                            matchesGenre && matchesQuery
                        }
                        if (selectedTab == "Popular") {
                            base.sortedByDescending { (it.likesCount * 2L) + it.commentsCount }
                        } else {
                            base
                        }
                    }

                    val trendingShowcase = remember(allPosts, selectedGenre, query) {
                        allPosts.filter { post ->
                            val matchesGenre = selectedGenre == null || post.genre.equals(selectedGenre, ignoreCase = true)
                            val matchesQuery = query.isEmpty() ||
                                post.title.lowercase().contains(query) ||
                                post.authorUsername.lowercase().contains(query)
                            matchesGenre && matchesQuery
                        }.sortedByDescending { (it.likesCount * 2L) + it.commentsCount }
                            .take(6)
                    }

                    val allArtists = (artistsState as? UiState.Success)?.data ?: emptyList()
                    val likesByAuthor = remember(allPosts) {
                        allPosts.groupBy { it.authorId }
                            .mapValues { (_, list) -> list.sumOf { it.likesCount } }
                    }
                    val popularArtists = remember(allArtists, likesByAuthor, query, selectedGenre) {
                        allArtists.filter { artist ->
                            val matchesGenre = selectedGenre == null || artist.preferredGenres.any { it.equals(selectedGenre, ignoreCase = true) }
                            val matchesQuery = query.isEmpty() ||
                                artist.username.lowercase().contains(query) ||
                                artist.artistName.lowercase().contains(query) ||
                                artist.city.lowercase().contains(query)
                            matchesGenre && matchesQuery
                        }.sortedByDescending { (likesByAuthor[it.userId] ?: 0L) * 2L + it.uploadsCount }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp),
                        contentPadding = PaddingValues(top = 8.dp, bottom = BoothDimens.BottomBarClearance),
                        verticalArrangement = Arrangement.spacedBy(BoothDimens.SectionSpacing)
                    ) {
                        // Tall Portrait Showcase Cards
                        if (trendingShowcase.isNotEmpty()) {
                            item {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = BoothDimens.ScreenHorizontalPadding),
                                    horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)
                                ) {
                                    items(trendingShowcase, key = { "showcase_${it.id}" }) { post ->
                                        TrendingShowcaseCard(
                                            post = post,
                                            onClick = { onOpenArtist(post.authorId) }
                                        )
                                    }
                                }
                            }
                        }

                        // Popular Artists
                        if (popularArtists.isNotEmpty()) {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(BoothDimens.ElementSpacing)) {
                                    Text(
                                        text = "Popular Artists",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = BoothCream,
                                        modifier = Modifier.padding(horizontal = BoothDimens.ScreenHorizontalPadding)
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = BoothDimens.ScreenHorizontalPadding),
                                        horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)
                                    ) {
                                        items(popularArtists, key = { it.userId }) { artist ->
                                            PopularArtistCard(
                                                artist = artist,
                                                totalLikes = likesByAuthor[artist.userId] ?: artist.totalLikesReceived,
                                                onClick = { onOpenArtist(artist.userId) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Recommended For You / Recently Uploaded
                        item {
                            Text(
                                text = if (selectedTab == "Popular") "Recommended For You" else "Recently Uploaded",
                                style = MaterialTheme.typography.titleLarge,
                                color = BoothCream,
                                modifier = Modifier.padding(horizontal = BoothDimens.ScreenHorizontalPadding)
                            )
                        }

                        if (filteredPosts.isEmpty()) {
                            item {
                                Box(modifier = Modifier.padding(horizontal = BoothDimens.ScreenHorizontalPadding)) {
                                    BoothEmptyState(
                                        icon = Icons.Rounded.Explore,
                                        title = stringResource(R.string.empty_discover_title),
                                        subtitle = "Try clearing the search filter or choosing another tab."
                                    )
                                }
                            }
                        } else {
                            items(filteredPosts, key = { "recent_${it.id}" }) { post ->
                                val isLiked = post.id in likedIds
                                val isFollowingAuthor = post.authorId in followingIds
                                Box(modifier = Modifier.padding(horizontal = BoothDimens.ScreenHorizontalPadding)) {
                                    BoothPostCard(
                                        post = post,
                                        currentUserId = currentArtist.userId,
                                        isLiked = isLiked,
                                        isFollowingAuthor = isFollowingAuthor,
                                        onFollowClick = { viewModel.toggleFollow(post.authorId, isFollowingAuthor) },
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
        }
    }
}

@Composable
private fun TrendingShowcaseCard(
    post: MediaPost,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(136.dp)
            .height(188.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(BoothBackground)
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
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
                        0.45f to Color.Black.copy(alpha = 0.25f),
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
                contentDescription = post.mediaType,
                tint = BoothAccentPurple,
                modifier = Modifier
                    .padding(6.dp)
                    .size(14.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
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
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = BoothAccentPurple,
                    modifier = Modifier.size(11.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${post.likesCount} Likes",
                    style = MaterialTheme.typography.labelSmall,
                    color = BoothCream
                )
            }
        }
    }
}

@Composable
private fun PopularArtistCard(
    artist: ArtistProfile,
    totalLikes: Long,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .width(156.dp)
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("popular_artist_${artist.userId}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(BoothGlowPurple.copy(alpha = 0.2f), Color.Transparent)
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                ArtistAvatar(
                    avatarData = artist.avatarData,
                    displayName = artist.artistName,
                    size = 54.dp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = artist.artistName,
                        style = MaterialTheme.typography.titleMedium,
                        color = BoothCream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    BoothSparkleBadge(size = 10.dp)
                }
                Text(
                    text = "@${artist.username}",
                    style = MaterialTheme.typography.labelSmall,
                    color = BoothAccentPurple,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                GenreBadge(
                    genre = artist.preferredGenres.firstOrNull() ?: artist.category,
                    highlighted = true
                )
                Text(
                    text = "${artist.uploadsCount} drops • $totalLikes likes",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
