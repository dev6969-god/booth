package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ArtistProfile
import com.example.data.model.MediaPost
import com.example.data.model.PostComment
import com.example.ui.BoothViewModel
import com.example.ui.theme.BoothAccentPurple
import com.example.ui.theme.BoothBackground
import com.example.ui.theme.BoothCream
import com.example.ui.theme.BoothDimens
import com.example.ui.theme.BoothGlowPurple

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BoothPostCard(
    post: MediaPost,
    currentUserId: String,
    isLiked: Boolean,
    isSaved: Boolean = false,
    isFollowingAuthor: Boolean = false,
    onFollowClick: (() -> Unit)? = null,
    isActiveTrack: Boolean,
    onRequestPlay: (String?) -> Unit,
    onPlayPersistentAudio: ((MediaPost) -> Unit)? = null,
    onArtistClick: (String) -> Unit,
    onLikeClick: () -> Unit,
    onSaveClick: (() -> Unit)? = null,
    onFeedbackClick: (() -> Unit)? = null,
    onAddToPlaylistClick: (() -> Unit)? = null,
    onReportClick: (() -> Unit)? = null,
    onCommentClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    val shareAction = {
        val shareText = "Check out \"${post.title}\" by ${post.authorName} (@${post.authorUsername}) on BOOTH — ${post.genre} • ${post.authorCity}"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share via BOOTH"))
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete Upload?", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Text(
                    "\"${post.title}\" will be permanently removed from BOOTH.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteClick()
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(BoothDimens.CardCornerRadius),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(BoothDimens.CardCornerRadius))
            .testTag("post_card_${post.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            BoothGlowPurple.copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    )
                )
                .padding(BoothDimens.CardPadding),
            verticalArrangement = Arrangement.spacedBy(BoothDimens.ElementSpacing)
        ) {
            // Card Header: Artist pill left + Follow pill + Options circle right with uniform button spacing
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.06f),
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, Color.White.copy(alpha = 0.1f), CircleShape)
                        .clip(CircleShape)
                        .clickable { onArtistClick(post.authorId) }
                ) {
                    Row(
                        modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtistAvatar(
                            avatarData = post.authorAvatarData,
                            displayName = post.authorName,
                            size = 34.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = post.authorName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BoothCream,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(BoothDimens.IconTextGap))
                                BoothSparkleBadge(size = 11.dp)
                            }
                            Text(
                                text = "@${post.authorUsername} • ${formatRelativeTimestamp(post.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (post.authorId != currentUserId && onFollowClick != null) {
                    Surface(
                        shape = CircleShape,
                        color = if (isFollowingAuthor) Color.White.copy(alpha = 0.08f) else BoothAccentPurple,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(BoothDimens.ButtonHeight)
                            .border(
                                width = 1.dp,
                                color = if (isFollowingAuthor) Color.White.copy(alpha = 0.18f) else BoothAccentPurple,
                                shape = CircleShape
                            )
                            .clip(CircleShape)
                            .clickable(onClick = onFollowClick)
                            .testTag("follow_post_author_${post.id}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isFollowingAuthor) "Following" else "Follow",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = BoothCream,
                                maxLines = 1
                            )
                        }
                    }
                }

                Box {
                    BoothFrostedCircleButton(
                        icon = Icons.Rounded.MoreHoriz,
                        contentDescription = "Post options",
                        onClick = { showMenu = true },
                        modifier = Modifier.testTag("post_more_${post.id}")
                    )
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        DropdownMenuItem(
                            text = { Text("Visit @${post.authorUsername}", color = BoothCream) },
                            onClick = {
                                showMenu = false
                                onArtistClick(post.authorId)
                            }
                        )
                        if (post.authorId != currentUserId && onFollowClick != null) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isFollowingAuthor) "Unfollow @${post.authorUsername}" else "Follow @${post.authorUsername}",
                                        color = BoothCream
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onFollowClick()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Share Drop", color = BoothCream) },
                            onClick = {
                                showMenu = false
                                shareAction()
                            }
                        )
                        if (onAddToPlaylistClick != null) {
                            DropdownMenuItem(
                                text = { Text("Add to Playlist", color = BoothCream) },
                                onClick = {
                                    showMenu = false
                                    onAddToPlaylistClick()
                                }
                            )
                        }
                        if (onFeedbackClick != null) {
                            DropdownMenuItem(
                                text = { Text("Rate & Give Feedback", color = BoothAccentPurple) },
                                onClick = {
                                    showMenu = false
                                    onFeedbackClick()
                                }
                            )
                        }
                        if (onReportClick != null && post.authorId != currentUserId) {
                            DropdownMenuItem(
                                text = { Text("Report / Copyright", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showMenu = false
                                    onReportClick()
                                }
                            )
                        }
                        if (post.authorId == currentUserId) {
                            DropdownMenuItem(
                                text = { Text("Delete Upload", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showMenu = false
                                    showDeleteConfirm = true
                                }
                            )
                        }
                    }
                }
            }

            // Adaptive Media Player (Video inline auto-ratio, Audio plays persistently via mini-player when hooked)
            if (post.mediaType == MediaPost.MEDIA_TYPE_VIDEO) {
                BoothVideoPlayer(
                    postId = post.id,
                    mediaUrl = post.mediaUrl,
                    durationMs = post.durationMs,
                    thumbnailData = post.thumbnailData,
                    initialAspectRatio = post.videoAspectRatio,
                    isActiveTrack = isActiveTrack,
                    onRequestPlay = onRequestPlay
                )
            } else if (onPlayPersistentAudio != null) {
                Surface(
                    color = Color(0xFF1A1820),
                    shape = RoundedCornerShape(BoothDimens.InnerCornerRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (isActiveTrack) BoothAccentPurple else Color.White.copy(alpha = 0.08f),
                            RoundedCornerShape(BoothDimens.InnerCornerRadius)
                        )
                        .clip(RoundedCornerShape(BoothDimens.InnerCornerRadius))
                        .clickable { onPlayPersistentAudio(post) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(BoothBackground)
                        ) {
                            if (!post.thumbnailData.isNullOrBlank()) {
                                BoothThumbnailImage(
                                    thumbnailData = post.thumbnailData,
                                    contentDescription = post.title,
                                    modifier = Modifier.matchParentSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(Brush.linearGradient(listOf(BoothGlowPurple, BoothBackground)))
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isActiveTrack) "PLAYING IN BOOTH PLAYER" else com.example.data.model.BoothConstants.trackTypeLabel(post.trackType).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActiveTrack) BoothAccentPurple else BoothCream.copy(alpha = 0.72f)
                            )
                            Text(
                                text = "${com.example.data.model.BoothConstants.formatDuration(post.durationMs)} • ${post.playsCount} plays • ${com.example.data.model.BoothConstants.visibilityLabel(post.visibility)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(BoothCream),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play in persistent player",
                                tint = BoothBackground,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            } else {
                BoothAudioPlayer(
                    postId = post.id,
                    mediaUrl = post.mediaUrl,
                    durationMs = post.durationMs,
                    thumbnailData = post.thumbnailData,
                    isActiveTrack = isActiveTrack,
                    onRequestPlay = onRequestPlay
                )
            }

            // Title, genre badge & description
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = post.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = BoothCream,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    GenreBadge(genre = post.genre, highlighted = true)
                }

                if (post.description.isNotBlank()) {
                    Text(
                        text = post.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (post.hashtags.isNotEmpty() || post.taggedArtists.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    post.taggedArtists.forEach { tagged ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = tagged,
                                style = MaterialTheme.typography.labelSmall,
                                color = BoothCream,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    post.hashtags.forEach { tag ->
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            color = BoothAccentPurple,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }

            // Uniform Footer Actions: Equal 12.dp spacing between Like, Comment, and Share
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onLikeClick,
                            modifier = Modifier.testTag("like_button_${post.id}")
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (isLiked) "Unlike" else "Like",
                                tint = if (isLiked) BoothAccentPurple else BoothCream.copy(alpha = 0.85f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = post.likesCount.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isLiked) BoothAccentPurple else BoothCream
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onCommentClick,
                            modifier = Modifier.testTag("comment_button_${post.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = "Comments",
                                tint = BoothCream.copy(alpha = 0.85f),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Text(
                            text = post.commentsCount.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = BoothCream
                        )
                    }

                    if (onFeedbackClick != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onFeedbackClick,
                                modifier = Modifier.testTag("feedback_button_${post.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.RateReview,
                                    contentDescription = "Structured feedback",
                                    tint = BoothAccentPurple,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            if (post.feedbackCount > 0L) {
                                Text(
                                    text = post.feedbackCount.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BoothAccentPurple
                                )
                            }
                        }
                    }

                    if (onSaveClick != null) {
                        IconButton(
                            onClick = onSaveClick,
                            modifier = Modifier.testTag("save_button_${post.id}")
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (isSaved) "Remove saved" else "Save track",
                                tint = if (isSaved) BoothCream else BoothCream.copy(alpha = 0.85f),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = shareAction,
                        modifier = Modifier.testTag("share_button_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share drop",
                            tint = BoothCream.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(BoothDimens.IconTextGap)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = post.authorCity,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    post: MediaPost,
    currentArtist: ArtistProfile,
    viewModel: BoothViewModel,
    onArtistClick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val comments by viewModel.observeComments(post.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var commentText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = BoothDimens.ScreenHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(BoothDimens.ElementSpacing)
        ) {
            Text(
                text = "Comments on ${post.title}",
                style = MaterialTheme.typography.titleLarge,
                color = BoothCream,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (comments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No comments yet. Drop the first reaction.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(BoothDimens.ElementSpacing)
                ) {
                    items(comments, key = { it.id }) { comment ->
                        CommentRow(
                            comment = comment,
                            canDelete = comment.authorId == currentArtist.userId || post.authorId == currentArtist.userId,
                            onArtistClick = { onArtistClick(comment.authorId) },
                            onDelete = { viewModel.deleteComment(post.id, comment.id) }
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = BoothDimens.SectionSpacing),
                horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { if (it.length <= 300) commentText = it },
                    placeholder = { Text("Add a comment...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BoothAccentPurple,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input")
                )
                IconButton(
                    onClick = {
                        val trimmed = commentText.trim()
                        if (trimmed.isNotEmpty() && !isSending) {
                            isSending = true
                            viewModel.addComment(post.id, currentArtist, trimmed) { ok ->
                                isSending = false
                                if (ok) commentText = ""
                            }
                        }
                    },
                    enabled = commentText.trim().isNotEmpty() && !isSending,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (commentText.trim().isNotEmpty()) BoothCream
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .testTag("send_comment_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send comment",
                        tint = BoothBackground
                    )
                }
            }
        }
    }
}

@Composable
private fun CommentRow(
    comment: PostComment,
    canDelete: Boolean,
    onArtistClick: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(BoothDimens.ElementSpacing),
        verticalAlignment = Alignment.Top
    ) {
        ArtistAvatar(
            avatarData = comment.authorAvatarData,
            displayName = comment.authorName,
            size = 34.dp,
            modifier = Modifier.clickable(onClick = onArtistClick)
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BoothDimens.IconTextGap)
            ) {
                Text(
                    text = "@${comment.authorUsername}",
                    style = MaterialTheme.typography.titleMedium,
                    color = BoothAccentPurple,
                    modifier = Modifier.clickable(onClick = onArtistClick)
                )
                Text(
                    text = formatRelativeTimestamp(comment.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = comment.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (canDelete) {
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete comment",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
