package com.example.ui.components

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.MediaPost
import com.example.data.model.UserPlaylist
import com.example.ui.BoothViewModel
import com.example.ui.theme.BoothAccentPurple
import com.example.ui.theme.BoothBackground
import com.example.ui.theme.BoothCream
import com.example.ui.theme.BoothDimens

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StructuredFeedbackSheet(
    post: MediaPost,
    currentArtist: ArtistProfile,
    viewModel: BoothViewModel,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val existingReviews by viewModel.observePostFeedback(post.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val myExisting = remember(existingReviews, currentArtist.userId) {
        existingReviews.firstOrNull { it.reviewerId == currentArtist.userId }
    }

    var overallAppeal by remember(myExisting) { mutableIntStateOf(myExisting?.overallAppeal ?: 4) }
    var hookQuality by remember(myExisting) { mutableIntStateOf(myExisting?.hookQuality ?: 4) }
    var production by remember(myExisting) { mutableIntStateOf(myExisting?.production ?: 4) }
    var lyrics by remember(myExisting) { mutableIntStateOf(myExisting?.lyrics ?: 4) }
    var replayInterest by remember(myExisting) { mutableIntStateOf(myExisting?.replayInterest ?: 4) }
    var preference by remember(myExisting) {
        mutableStateOf(myExisting?.listeningPreference ?: BoothConstants.ListeningPreferences.first())
    }
    var writtenComment by remember(myExisting) { mutableStateOf(myExisting?.comment ?: "") }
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = BoothDimens.ScreenHorizontalPadding)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = "Structured Track Feedback",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BoothCream
                )
                Text(
                    text = "\"${post.title}\" by @${post.authorUsername}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (post.feedbackPreferences.isNotEmpty()) {
                Text(
                    text = "Artist asked for feedback on: ${post.feedbackPreferences.joinToString(" • ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = BoothAccentPurple
                )
            }

            RatingSelectorRow("Overall Appeal", overallAppeal) { overallAppeal = it }
            RatingSelectorRow("Hook Quality", hookQuality) { hookQuality = it }
            RatingSelectorRow("Production & Mix", production) { production = it }
            RatingSelectorRow("Lyrics & Delivery", lyrics) { lyrics = it }
            RatingSelectorRow("Replay Interest", replayInterest) { replayInterest = it }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Listening Preference",
                    style = MaterialTheme.typography.titleMedium,
                    color = BoothCream
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BoothConstants.ListeningPreferences.forEach { option ->
                        FilterChip(
                            selected = preference == option,
                            onClick = { preference = option },
                            label = { Text(option) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BoothAccentPurple,
                                selectedLabelColor = BoothCream
                            )
                        )
                    }
                }
            }

            OutlinedTextField(
                value = writtenComment,
                onValueChange = { if (it.length <= 500) writtenComment = it },
                label = { Text("Constructive feedback (optional)") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BoothAccentPurple,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    if (isSaving) return@Button
                    isSaving = true
                    viewModel.submitFeedback(
                        post = post,
                        reviewer = currentArtist,
                        overallAppeal = overallAppeal,
                        hookQuality = hookQuality,
                        production = production,
                        lyrics = lyrics,
                        replayInterest = replayInterest,
                        listeningPreference = preference,
                        comment = writtenComment
                    ) { ok ->
                        isSaving = false
                        if (ok) onDismiss()
                    }
                },
                enabled = !isSaving,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BoothCream,
                    contentColor = BoothBackground
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BoothDimens.PrimaryCtaHeight)
                    .testTag("submit_feedback_button")
            ) {
                Text(
                    text = if (isSaving) "Saving..." else if (myExisting != null) "Update Feedback" else "Submit Feedback",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            if (existingReviews.isNotEmpty()) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Text(
                    text = "Community Reviews (${existingReviews.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = BoothCream
                )
                existingReviews.take(4).forEach { rev ->
                    Surface(
                        color = Color.White.copy(alpha = 0.05f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "@${rev.reviewerUsername}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BoothAccentPurple
                                )
                                Text(
                                    text = "${rev.overallAppeal}/5 • ${rev.listeningPreference}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BoothCream
                                )
                            }
                            if (rev.comment.isNotBlank()) {
                                Text(
                                    text = rev.comment,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun RatingSelectorRow(
    label: String,
    value: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = BoothCream,
            modifier = Modifier.weight(1f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..5).forEach { rating ->
                val active = rating <= value
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (rating == value) BoothAccentPurple else Color.Transparent)
                        .clickable { onSelect(rating) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "$label $rating out of 5",
                        tint = if (active) BoothCream else Color.White.copy(alpha = 0.22f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportContentSheet(
    targetType: String,
    targetId: String,
    targetTitle: String,
    viewModel: BoothViewModel,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedReason by remember { mutableStateOf(BoothConstants.ReportReasons.first().first) }
    var details by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Text(
                    text = "Report / Copyright Complaint",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BoothCream
                )
            }
            Text(
                text = "Reporting: \"$targetTitle\"",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BoothConstants.ReportReasons.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedReason == key,
                        onClick = { selectedReason = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.error
                        )
                    )
                }
            }

            OutlinedTextField(
                value = details,
                onValueChange = { if (it.length <= 800) details = it },
                label = { Text("Details or ownership proof link (optional)") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BoothAccentPurple,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    if (isSubmitting) return@Button
                    isSubmitting = true
                    viewModel.submitReport(targetType, targetId, selectedReason, details) { ok ->
                        isSubmitting = false
                        if (ok) onDismiss()
                    }
                },
                enabled = !isSubmitting,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BoothDimens.PrimaryCtaHeight)
            ) {
                Text(if (isSubmitting) "Submitting..." else "Submit Report", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    post: MediaPost,
    playlists: List<UserPlaylist>,
    viewModel: BoothViewModel,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newName by remember { mutableStateOf("") }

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, tint = BoothAccentPurple)
                Text("Add to Playlist", style = MaterialTheme.typography.headlineMedium, color = BoothCream)
            }
            Text(
                text = post.title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { if (it.length <= 60) newName = it },
                    placeholder = { Text("New playlist name...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            viewModel.createPlaylist(newName, "") {
                                newName = ""
                            }
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = BoothCream, contentColor = BoothBackground),
                    modifier = Modifier.height(BoothDimens.ButtonHeight)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create playlist", modifier = Modifier.size(18.dp))
                }
            }

            if (playlists.isEmpty()) {
                Text(
                    text = "Create your first playlist above to organize underground finds.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(playlists, key = { it.id }) { pl ->
                        val contains = post.id in pl.postIds
                        Surface(
                            color = if (contains) BoothAccentPurple.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    if (contains) BoothAccentPurple else Color.White.copy(alpha = 0.08f),
                                    RoundedCornerShape(14.dp)
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { viewModel.toggleTrackInPlaylist(pl, post.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.name, style = MaterialTheme.typography.titleMedium, color = BoothCream)
                                    Text(
                                        "${pl.postIds.size} tracks",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (contains) {
                                    Icon(Icons.Rounded.Check, contentDescription = "In playlist", tint = BoothAccentPurple)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
