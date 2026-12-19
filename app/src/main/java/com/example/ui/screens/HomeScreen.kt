package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ArtistProfile
import com.example.data.model.MediaPost
import com.example.ui.BoothViewModel
import com.example.ui.UiState
import com.example.ui.components.ArtistAvatar
import com.example.ui.components.BoothAmbientBackground
import com.example.ui.components.BoothEmptyState
import com.example.ui.components.BoothFrostedCircleButton
import com.example.ui.components.BoothLogoMark
import com.example.ui.components.BoothPostCard
import com.example.ui.components.BoothSparkleBadge
import com.example.ui.theme.BoothAccentPurple
import com.example.ui.theme.BoothCream
import com.example.ui.theme.BoothDimens

private enum class FeedFilter(val label: String) {
    RELEVANT("Relevant"),
    FOLLOWING("Following"),
    AUDIO("Audio"),
    VIDEO("Video")
}

@Composable
fun HomeScreen(
    currentArtist: ArtistProfile,
    viewModel: BoothViewModel,
    onOpenUpload: () -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenNearby: () -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenComments: (MediaPost) -> Unit
) {
    val postsState by viewModel.publicPostsState.collectAsStateWithLifecycle()
    val artistsState by viewModel.discoverableArtistsState.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedPostIdsState.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIdsState.collectAsStateWithLifecycle()
    val activePostId by viewModel.activePlayingPostId.collectAsStateWithLifecycle()
    var selectedFilter by remember { mutableStateOf(FeedFilter.RELEVANT) }

    val discoverableArtists = (artistsState as? UiState.Success)?.data ?: emptyList()

    BoothAmbientBackground {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with consistent padding and button spacing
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .clickable { onOpenArtist(currentArtist.userId) }
                ) {
                    BoothLogoMark(size = 38.dp)
                    Spacer(modifier = Modifier.width(BoothDimens.ElementSpacing))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = currentArtist.artistName,
                                style = MaterialTheme.typography.titleLarge,
                                color = BoothCream,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(BoothDimens.IconTextGap))
                            BoothSparkleBadge(size = 12.dp)
                        }
                        Text(
                            text = "@${currentArtist.username} • ${currentArtist.city}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)) {
                    BoothFrostedCircleButton(
                        icon = Icons.Rounded.Search,
                        contentDescription = "Search Discover",
                        onClick = onOpenDiscover
                    )
                    BoothFrostedCircleButton(
                        icon = Icons.Rounded.LocationOn,
                        contentDescription = "Nearby Artists",
                        onClick = onOpenNearby
                    )
                }
            }

            when (val state = postsState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = BoothAccentPurple)
                    }
                }
                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(BoothDimens.ScreenHorizontalPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        BoothEmptyState(
                            icon = Icons.Rounded.GraphicEq,
                            title = "Feed unavailable",
                            subtitle = state.message
                        )
                    }
                }
                is UiState.Success -> {
                    val relevantPosts = remember(state.data, currentArtist, followingIds, likedIds) {
                        viewModel.rankRelevantPosts(
                            posts = state.data,
                            currentArtist = currentArtist,
                            followingIds = followingIds,
                            likedPostIds = likedIds
                        )
                    }

                    val relevantArtists = remember(discoverableArtists, state.data, currentArtist, followingIds) {
                        viewModel.rankRelevantArtists(
                            artists = discoverableArtists,
                            posts = state.data,
                            currentArtist = currentArtist,
                            followingIds = followingIds
                        )
                    }

                    val filteredPosts = remember(relevantPosts, selectedFilter, followingIds, currentArtist.userId) {
                        when (selectedFilter) {
                            FeedFilter.RELEVANT -> relevantPosts
                            FeedFilter.FOLLOWING -> relevantPosts.filter {
                                it.authorId in followingIds || it.authorId == currentArtist.userId
                            }
                            FeedFilter.AUDIO -> relevantPosts.filter { it.mediaType == MediaPost.MEDIA_TYPE_AUDIO }
                            FeedFilter.VIDEO -> relevantPosts.filter { it.mediaType == MediaPost.MEDIA_TYPE_VIDEO }
                        }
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
                        // Relevant Artists Strip ("Add Drop" + Creators Ranked by Likes, Recency & Relevance)
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(BoothDimens.ElementSpacing)) {
                                Text(
                                    text = "Relevant Artists",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    item {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(66.dp)
                                                .clickable(onClick = onOpenUpload)
                                                .testTag("home_upload_button")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(58.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.06f))
                                                    .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Add,
                                                    contentDescription = "Drop track or video",
                                                    tint = BoothCream,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Add Drop",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    items(relevantArtists, key = { it.userId }) { artist ->
                                        val isFollowed = artist.userId in followingIds
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(68.dp)
                                                .clickable { onOpenArtist(artist.userId) }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(60.dp)
                                                    .clip(CircleShape)
                                                    .border(
                                                        width = 2.dp,
                                                        brush = Brush.linearGradient(
                                                            if (isFollowed) listOf(BoothCream, BoothAccentPurple)
                                                            else listOf(BoothAccentPurple, BoothCream)
                                                        ),
                                                        shape = CircleShape
                                                    )
                                                    .padding(3.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                ArtistAvatar(
                                                    avatarData = artist.avatarData,
                                                    displayName = artist.artistName,
                                                    size = 52.dp,
                                                    borderColor = Color.Transparent
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = artist.username,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BoothCream,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Underlined minimal feed filter tabs with uniform button spacing
                        item {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)
                            ) {
                                items(FeedFilter.entries) { filter ->
                                    val selected = selectedFilter == filter
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(MaterialTheme.shapes.small)
                                            .clickable { selectedFilter = filter }
                                            .padding(horizontal = 8.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = filter.label,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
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

                        if (filteredPosts.isEmpty()) {
                            item {
                                BoothEmptyState(
                                    icon = Icons.Rounded.GraphicEq,
                                    title = if (selectedFilter == FeedFilter.FOLLOWING) {
                                        "No followed artists yet"
                                    } else {
                                        stringResource(R.string.empty_feed_title)
                                    },
                                    subtitle = if (selectedFilter == FeedFilter.FOLLOWING) {
                                        "Follow artists from the Relevant feed or Discover to hear their latest drops here."
                                    } else {
                                        stringResource(R.string.empty_feed_subtitle)
                                    },
                                    actionLabel = if (selectedFilter == FeedFilter.FOLLOWING) "Browse Relevant" else "Drop First Track",
                                    onAction = if (selectedFilter == FeedFilter.FOLLOWING) {
                                        { selectedFilter = FeedFilter.RELEVANT }
                                    } else {
                                        onOpenUpload
                                    }
                                )
                            }
                        } else {
                            items(filteredPosts, key = { it.id }) { post ->
                                val isLiked = post.id in likedIds
                                val isFollowingAuthor = post.authorId in followingIds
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
