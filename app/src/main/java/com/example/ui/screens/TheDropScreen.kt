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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ArtistProfile
import com.example.data.model.BoothConstants
import com.example.data.model.DropVote
import com.example.data.model.MediaPost
import com.example.data.model.StructuredFeedback
import com.example.domain.DropRankingEngine
import com.example.ui.BoothViewModel
import com.example.ui.UiState
import com.example.ui.components.BoothAmbientBackground
import com.example.ui.components.BoothEmptyState
import com.example.ui.components.BoothThumbnailImage
import com.example.ui.components.GenreBadge
import com.example.ui.theme.BoothAccentPurple
import com.example.ui.theme.BoothBackground
import com.example.ui.theme.BoothCream
import com.example.ui.theme.BoothDimens
import com.example.ui.theme.BoothGlowPurple

@Composable
fun TheDropScreen(
    currentArtist: ArtistProfile,
    viewModel: BoothViewModel,
    onPlayPersistentAudio: (MediaPost, List<MediaPost>) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenFeedback: (MediaPost) -> Unit,
    onOpenUpload: () -> Unit
) {
    val postsState by viewModel.publicPostsState.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedPostIdsState.collectAsStateWithLifecycle()

    val categories = remember { listOf("All") + BoothConstants.DropCategories }
    var selectedCategory by remember { mutableStateOf("All") }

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
                horizontalArrangement = Arrangement.spacedBy(BoothDimens.ElementSpacing)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BoothAccentPurple.copy(alpha = 0.2f))
                        .border(1.dp, BoothAccentPurple.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = BoothCream)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = BoothConstants.CURRENT_DROP_EDITION_TITLE,
                        style = MaterialTheme.typography.headlineMedium,
                        color = BoothCream
                    )
                    Text(
                        text = "Curated underground showcase • Community-ranked",
                        style = MaterialTheme.typography.labelSmall,
                        color = BoothAccentPurple
                    )
                }
            }

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = BoothDimens.ScreenHorizontalPadding, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BoothAccentPurple,
                            selectedLabelColor = BoothCream
                        )
                    )
                }
            }

            when (val state = postsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BoothAccentPurple)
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
                    val editionPosts = remember(submitted, state.data) {
                        submitted.ifEmpty { state.data.take(10) }
                    }
                    val isFallbackCatalog = submitted.isEmpty() && state.data.isNotEmpty()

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
                        // Edition Banner
                        item {
                            Surface(
                                color = Color.Transparent,
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(listOf(BoothGlowPurple.copy(alpha = 0.6f), Color(0xFF15121B))),
                                        RoundedCornerShape(22.dp)
                                    )
                                    .border(1.dp, BoothAccentPurple.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "CURATED EDITION • REAL ENGAGEMENT RANKING",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BoothAccentPurple
                                    )
                                    Text(
                                        text = "Listen, give structured feedback, and vote in one category per track.",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = BoothCream
                                    )
                                    Text(
                                        text = "Standings combine structured ratings, saves, comments, and votes — preventing raw vote spam. " +
                                            if (isFallbackCatalog) "Showing recent community uploads while VOL. 001 submissions fill up." else "${submitted.size} official VOL. 001 submissions live.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DropTrackEntryCard(
    rank: Int,
    post: MediaPost,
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

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(BoothDimens.CardCornerRadius),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(BoothDimens.CardCornerRadius))
    ) {
        Column(
            modifier = Modifier.padding(BoothDimens.CardPadding),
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
                    color = if (rank == 1) BoothAccentPurple else BoothCream
                )
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BoothBackground)
                        .clickable(onClick = onPlay)
                ) {
                    if (!post.thumbnailData.isNullOrBlank()) {
                        BoothThumbnailImage(post.thumbnailData, post.title, modifier = Modifier.fillMaxSize())
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.3f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = BoothCream)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = post.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = BoothCream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@${post.authorUsername} • ${BoothConstants.trackTypeLabel(post.trackType)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable(onClick = onOpenArtist)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Score %.1f • ${standing.rawVotes} votes • ${standing.feedbackCount} reviews".format(standing.weightedScore),
                        style = MaterialTheme.typography.labelSmall,
                        color = BoothAccentPurple
                    )
                }
                IconButton(onClick = onSave) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = "Save track",
                        tint = BoothCream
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
                    color = BoothAccentPurple.copy(alpha = 0.2f),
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
                        Icon(Icons.Rounded.RateReview, contentDescription = null, tint = BoothCream, modifier = Modifier.size(16.dp))
                        Text("Feedback", style = MaterialTheme.typography.labelMedium, color = BoothCream)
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
                                selectedContainerColor = BoothCream,
                                selectedLabelColor = BoothBackground
                            ),
                            modifier = Modifier.testTag("drop_vote_${post.id}")
                        )
                    }
                }
            }
        }
    }
}
