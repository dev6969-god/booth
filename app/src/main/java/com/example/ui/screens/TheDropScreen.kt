package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ArtistProfile
import com.example.data.model.BoothConstants
import com.example.data.model.DropVote
import com.example.data.model.MediaPost
import com.example.data.model.StructuredFeedback
import com.example.domain.DropRankingEngine
import com.example.ui.BoothViewModel
import com.example.ui.UiState
import com.example.ui.components.BoothAmbientBackground
import com.example.ui.components.BoothCrownDoodle
import com.example.ui.components.BoothEmptyState
import com.example.ui.components.BoothPurpleGradientButton
import com.example.ui.components.BoothSearchTopBar
import com.example.ui.components.BoothTrackArtwork
import com.example.ui.components.BoothWaveformStrip
import com.example.ui.components.GenreBadge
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
fun TheDropScreen(
    currentArtist: ArtistProfile,
    viewModel: BoothViewModel,
    onPlayPersistentAudio: (MediaPost, List<MediaPost>) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenFeedback: (MediaPost) -> Unit,
    onOpenUpload: () -> Unit,
    onOpenNearby: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val postsState by viewModel.publicPostsState.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedPostIdsState.collectAsStateWithLifecycle()

    val categories = remember { listOf("All") + BoothConstants.DropCategories }
    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }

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
                    placeholder = "Search drops, artists, or genres...",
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
                        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                            BoothEmptyState(Icons.Rounded.EmojiEvents, "Could not load The Drop", state.message)
                        }
                    }
                    is UiState.Success -> {
                        val submitted = remember(state.data) {
                            state.data.filter { it.editionId == BoothConstants.CURRENT_DROP_EDITION_ID }
                        }
                        val baseEditionPosts = remember(submitted, state.data) {
                            submitted.ifEmpty { state.data.take(10) }
                        }
                        val editionPosts = remember(baseEditionPosts, searchQuery) {
                            val q = searchQuery.trim().lowercase()
                            if (q.isEmpty()) baseEditionPosts
                            else baseEditionPosts.filter {
                                it.title.lowercase().contains(q) ||
                                    it.authorName.lowercase().contains(q) ||
                                    it.genre.lowercase().contains(q)
                            }
                        }
                        val isFallbackCatalog = submitted.isEmpty() && state.data.isNotEmpty()
                        val featured = editionPosts.firstOrNull()
                        val maxEngagement = remember(editionPosts) {
                            editionPosts.maxOfOrNull { (it.playsCount + it.likesCount + it.feedbackCount).coerceAtLeast(1L) } ?: 1L
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = contentMaxWidth),
                            contentPadding = PaddingValues(
                                start = BoothDimens.ScreenHorizontalPadding,
                                end = BoothDimens.ScreenHorizontalPadding,
                                top = 6.dp,
                                bottom = if (isWide) 40.dp else 160.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            // Dramatic THE DROP VOL. 001 Hero Banner
                            item {
                                TheDropHeroBanner(
                                    isWide = isWide,
                                    submittedCount = submitted.size,
                                    isFallbackCatalog = isFallbackCatalog,
                                    tracksShownCount = editionPosts.size
                                )
                            }

                            // Spotlight Track + "Rate this track" Card matching Reference Board 2
                            if (featured != null) {
                                item {
                                    DropSpotlightSection(
                                        featured = featured,
                                        isWide = isWide,
                                        onPlay = { onPlayPersistentAudio(featured, editionPosts) },
                                        onRate = { onOpenFeedback(featured) },
                                        onOpenArtist = { onOpenArtist(featured.authorId) }
                                    )
                                }
                            }

                            // Category Pill Tabs
                            item {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(categories) { cat ->
                                        val selected = selectedCategory == cat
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
                                                .clickable { selectedCategory = cat }
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (cat == "All") "All Tracks (${editionPosts.size})" else cat,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (selected) BoothCream else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (editionPosts.isEmpty()) {
                                item {
                                    BoothEmptyState(
                                        icon = Icons.Rounded.EmojiEvents,
                                        title = "No drops submitted to VOL. 001 yet",
                                        subtitle = "Upload an unreleased track and toggle \"Submit to THE DROP — VOL. 001\".",
                                        actionLabel = "Submit a Track",
                                        onAction = onOpenUpload
                                    )
                                }
                            } else {
                                itemsIndexed(editionPosts, key = { _, p -> "drop_${p.id}" }) { index, post ->
                                    val isSaved = post.id in savedIds
                                    DropTrackEntryCard(
                                        rank = index + 1,
                                        post = post,
                                        maxEngagement = maxEngagement,
                                        currentUserId = currentArtist.userId,
                                        selectedCategoryFilter = selectedCategory,
                                        isSaved = isSaved,
                                        viewModel = viewModel,
                                        onPlay = { onPlayPersistentAudio(post, editionPosts) },
                                        onSave = { viewModel.toggleSave(post, isSaved) },
                                        onFeedback = { onOpenFeedback(post) },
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
}

@Composable
private fun TheDropHeroBanner(
    isWide: Boolean,
    submittedCount: Int,
    isFallbackCatalog: Boolean,
    tracksShownCount: Int
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isWide) 186.dp else 172.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(BoothBackground)
            .border(1.dp, BoothAccentPurple.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_drop_1797775680613),
            contentDescription = "The Drop curated edition banner",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xEC0B0A10),
                        0.55f to Color(0xAA160F2A),
                        1.0f to Color(0x400B0A10)
                    )
                )
        )
        BoothCrownDoodle(
            color = BoothAccentPurpleBright,
            strokeWidth = 2.6.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(18.dp)
                .size(width = 36.dp, height = 26.dp)
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "THE DROP",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = if (isWide) 36.sp else 28.sp,
                        letterSpacing = 0.8.sp
                    ),
                    color = BoothCream
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BoothNeonPurple.copy(alpha = 0.25f),
                    modifier = Modifier.border(1.2.dp, BoothAccentPurpleBright, RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = "VOL. 001",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic
                        ),
                        color = BoothAccentPurpleSoft,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = "$tracksShownCount tracks. 1 community verdict. Real engagement ranking.",
                style = MaterialTheme.typography.bodyMedium,
                color = BoothCream.copy(alpha = 0.88f)
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0x99191428),
                modifier = Modifier.border(1.dp, BoothSurfaceStroke, RoundedCornerShape(999.dp))
            ) {
                Text(
                    text = if (isFallbackCatalog) "LIVE • Showing recent uploads while VOL. 001 fills" else "LIVE • $submittedCount official VOL. 001 submissions",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = BoothAccentPurpleSoft,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun DropSpotlightSection(
    featured: MediaPost,
    isWide: Boolean,
    onPlay: () -> Unit,
    onRate: () -> Unit,
    onOpenArtist: () -> Unit
) {
    if (isWide) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SpotlightPlayerCard(
                featured = featured,
                onPlay = onPlay,
                onOpenArtist = onOpenArtist,
                modifier = Modifier.weight(1.7f)
            )
            RateTrackQuickCard(
                onRate = onRate,
                modifier = Modifier.weight(1f)
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SpotlightPlayerCard(featured = featured, onPlay = onPlay, onOpenArtist = onOpenArtist)
            RateTrackQuickCard(onRate = onRate)
        }
    }
}

@Composable
private fun SpotlightPlayerCard(
    featured: MediaPost,
    onPlay: () -> Unit,
    onOpenArtist: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, BoothAccentPurple.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BoothTrackArtwork(
                thumbnailData = featured.thumbnailData,
                seedKey = featured.id,
                contentDescription = featured.title,
                modifier = Modifier
                    .size(86.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onPlay)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = featured.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = BoothCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = featured.authorName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable(onClick = onOpenArtist),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BoothWaveformStrip(
                        seed = featured.id,
                        progress = 0.45f,
                        barCount = 26,
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                    )
                    Text(
                        text = BoothConstants.formatDuration(featured.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(BoothNeonPurple, BoothAccentPurpleBright)))
                            .clickable(onClick = onPlay),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play spotlight", tint = BoothCream, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun RateTrackQuickCard(
    onRate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, BoothSurfaceStroke, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Rate this track",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = BoothCream
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..5).forEach { i ->
                    Icon(
                        imageVector = if (i <= 4) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = null,
                        tint = if (i <= 4) BoothAccentPurpleBright else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            BoothPurpleGradientButton(
                text = "Add Feedback",
                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                onClick = onRate,
                height = 48.dp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DropTrackEntryCard(
    rank: Int,
    post: MediaPost,
    maxEngagement: Long,
    currentUserId: String,
    selectedCategoryFilter: String,
    isSaved: Boolean,
    viewModel: BoothViewModel,
    onPlay: () -> Unit,
    onSave: () -> Unit,
    onFeedback: () -> Unit,
    onOpenArtist: () -> Unit
) {
    val votes by viewModel.observePostDropVotes(post.id)
        .collectAsStateWithLifecycle(initialValue = emptyList<DropVote>())
    val feedback by viewModel.observePostFeedback(post.id)
        .collectAsStateWithLifecycle(initialValue = emptyList<StructuredFeedback>())

    val standing = remember(post, votes, feedback, selectedCategoryFilter) {
        DropRankingEngine.rank(
            posts = listOf(post),
            votesByPost = mapOf(post.id to votes),
            feedbackByPost = mapOf(post.id to feedback),
            categoryFilter = selectedCategoryFilter
        ).first()
    }
    val myVoteCategory = remember(votes, currentUserId) {
        votes.firstOrNull { it.voterId == currentUserId }?.category
    }
    val engagementFraction = ((post.playsCount + post.likesCount + post.feedbackCount).toFloat() / maxEngagement.toFloat())
        .coerceIn(0.05f, 1f)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (rank == 1) BoothAccentPurple.copy(alpha = 0.45f) else BoothSurfaceStroke, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (rank == 1) BoothAccentPurpleBright else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(28.dp)
                )
                BoothTrackArtwork(
                    thumbnailData = post.thumbnailData,
                    seedKey = post.id,
                    contentDescription = post.title,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onPlay)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = post.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = BoothCream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${post.authorName} • ${post.genre} • ${BoothConstants.formatDuration(post.durationMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable(onClick = onOpenArtist),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { engagementFraction },
                            color = BoothAccentPurpleBright,
                            trackColor = BoothSurfaceElevated,
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(CircleShape)
                        )
                        Text(
                            text = "${post.playsCount} plays • %.1f".format(standing.weightedScore),
                            style = MaterialTheme.typography.labelSmall,
                            color = BoothAccentPurpleSoft
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(BoothNeonPurple, BoothAccentPurpleBright)))
                        .clickable(onClick = onPlay),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play track", tint = BoothCream, modifier = Modifier.size(22.dp))
                }
                IconButton(onClick = onSave) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = "Save track",
                        tint = if (isSaved) BoothAccentPurpleBright else BoothCream
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GenreBadge(post.genre, highlighted = true)
                Surface(
                    shape = CircleShape,
                    color = BoothSurfaceElevated,
                    modifier = Modifier
                        .height(48.dp)
                        .border(1.dp, BoothAccentPurple.copy(alpha = 0.45f), CircleShape)
                        .clip(CircleShape)
                        .clickable(onClick = onFeedback)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.RateReview, contentDescription = null, tint = BoothAccentPurpleSoft, modifier = Modifier.size(16.dp))
                        Text("Feedback (${standing.feedbackCount})", style = MaterialTheme.typography.labelMedium, color = BoothCream)
                    }
                }
            }

            // Category Vote Chips (1 vote per user per track)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.HowToVote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                    Text(
                        text = if (myVoteCategory != null) "Your vote: $myVoteCategory" else "Vote this track in a category:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BoothConstants.DropCategories.forEach { cat ->
                        val voted = myVoteCategory == cat
                        val count = votes.count { it.category == cat }
                        FilterChip(
                            selected = voted,
                            onClick = { viewModel.castDropVote(post.id, cat) },
                            label = { Text(if (count > 0) "$cat ($count)" else cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BoothNeonPurple,
                                selectedLabelColor = BoothCream
                            ),
                            modifier = Modifier.testTag("drop_vote_${post.id}")
                        )
                    }
                }
            }
        }
    }
}
