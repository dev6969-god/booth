package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ArtistProfile
import com.example.data.model.BoothConstants
import com.example.data.model.MediaPost
import com.example.media.MediaValidationHelper
import com.example.media.ValidatedMediaSelection
import com.example.ui.BoothViewModel
import com.example.ui.components.BoothFrostedCircleButton
import com.example.ui.components.BoothThumbnailImage
import com.example.ui.theme.BoothAccentPurple
import com.example.ui.theme.BoothBackground
import com.example.ui.theme.BoothCream
import com.example.ui.theme.BoothDimens
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UploadDropSheet(
    currentArtist: ArtistProfile,
    viewModel: BoothViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val uploadState by viewModel.uploadState.collectAsStateWithLifecycle()

    var selectedType by remember { mutableStateOf(MediaPost.MEDIA_TYPE_AUDIO) }
    var validatedMedia by remember { mutableStateOf<ValidatedMediaSelection?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isValidating by remember { mutableStateOf(false) }

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf(currentArtist.preferredGenres.firstOrNull() ?: BoothConstants.Genres.first()) }
    var hashtagsRaw by remember { mutableStateOf("") }
    var taggedArtistsRaw by remember { mutableStateOf("") }
    var customThumbUri by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(uploadState.completed) {
        if (uploadState.completed) {
            viewModel.resetUploadState()
            onDismiss()
        }
    }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isValidating = true
            validationError = null
            scope.launch {
                val res = MediaValidationHelper.validatePickedMedia(context, uri, selectedType)
                isValidating = false
                res.onSuccess { selection ->
                    validatedMedia = selection
                    if (title.isBlank()) {
                        title = selection.fileName.substringBeforeLast('.').take(60)
                    }
                }.onFailure { err ->
                    validatedMedia = null
                    validationError = err.localizedMessage ?: "Invalid media file"
                }
            }
        }
    }

    val thumbnailPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            customThumbUri = uri
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (!uploadState.isUploading) {
                viewModel.resetUploadState()
                onDismiss()
            }
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = BoothDimens.ScreenHorizontalPadding)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(BoothDimens.SectionSpacing)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Drop to BOOTH",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "MP3, WAV or MP4 • Max 3:00 duration",
                        style = MaterialTheme.typography.labelSmall,
                        color = BoothAccentPurple
                    )
                }
                BoothFrostedCircleButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close upload",
                    onClick = {
                        if (!uploadState.isUploading) {
                            viewModel.resetUploadState()
                            onDismiss()
                        }
                    }
                )
            }

            // Media Type Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)
            ) {
                MediaTypePill(
                    label = "Audio (MP3 / WAV)",
                    icon = Icons.Rounded.Audiotrack,
                    selected = selectedType == MediaPost.MEDIA_TYPE_AUDIO,
                    onClick = {
                        if (selectedType != MediaPost.MEDIA_TYPE_AUDIO) {
                            selectedType = MediaPost.MEDIA_TYPE_AUDIO
                            validatedMedia = null
                            validationError = null
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                MediaTypePill(
                    label = "Video (MP4)",
                    icon = Icons.Rounded.Videocam,
                    selected = selectedType == MediaPost.MEDIA_TYPE_VIDEO,
                    onClick = {
                        if (selectedType != MediaPost.MEDIA_TYPE_VIDEO) {
                            selectedType = MediaPost.MEDIA_TYPE_VIDEO
                            validatedMedia = null
                            validationError = null
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Pick File Card
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = if (validatedMedia != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                        shape = MaterialTheme.shapes.medium
                    )
                    .clickable(enabled = !uploadState.isUploading && !isValidating) {
                        val mimes = if (selectedType == MediaPost.MEDIA_TYPE_AUDIO) {
                            arrayOf("audio/mpeg", "audio/wav", "audio/x-wav", "audio/*")
                        } else {
                            arrayOf("video/mp4")
                        }
                        mediaPickerLauncher.launch(mimes)
                    }
                    .testTag("pick_media_file_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (validatedMedia != null) Icons.Rounded.CheckCircle else Icons.Rounded.CloudUpload,
                        contentDescription = null,
                        tint = if (validatedMedia != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                    if (isValidating) {
                        Text(
                            text = "Validating file format & 3-minute cap...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else if (validatedMedia != null) {
                        val m = validatedMedia!!
                        Text(
                            text = m.fileName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${BoothConstants.formatDuration(m.durationMs)} / 3:00 • %.1f MB • ${m.mimeType}".format(m.fileSizeBytes / (1024.0 * 1024.0)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (m.autoVideoThumbnailData != null && customThumbUri == null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            BoothThumbnailImage(
                                thumbnailData = m.autoVideoThumbnailData,
                                contentDescription = "Extracted video frame",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                    } else {
                        Text(
                            text = if (selectedType == MediaPost.MEDIA_TYPE_AUDIO) "Tap to select MP3 or WAV" else "Tap to select MP4 video",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Validated for format, 50 MB max, and 3:00 max length",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (validationError != null || uploadState.error != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationError ?: uploadState.error ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Optional custom thumbnail / cover art picker
            OutlinedButton(
                onClick = {
                    thumbnailPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, tint = BoothAccentPurple, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (customThumbUri != null) "Custom Cover / Thumbnail Selected"
                    else if (selectedType == MediaPost.MEDIA_TYPE_VIDEO) "Choose Custom Video Thumbnail (Optional)"
                    else "Choose Cover Art (Optional)",
                    color = BoothCream
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 100) title = it },
                label = { Text("Title *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upload_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 500) description = it },
                label = { Text("Story / Production Notes") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upload_description_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(BoothDimens.ElementSpacing)) {
                Text(
                    text = "Genre",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing),
                    verticalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)
                ) {
                    BoothConstants.Genres.forEach { genre ->
                        val isSelected = selectedGenre == genre
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedGenre = genre },
                            label = { Text(genre) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            OutlinedTextField(
                value = hashtagsRaw,
                onValueChange = { hashtagsRaw = it },
                label = { Text("Hashtags (e.g. synth, late_night, demo)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = taggedArtistsRaw,
                onValueChange = { taggedArtistsRaw = it },
                label = { Text("Tag Collaborators (e.g. @kai_beats, @mina)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (uploadState.isUploading) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Publishing drop...",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "${(uploadState.progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { uploadState.progress },
                        color = BoothAccentPurple,
                        trackColor = MaterialTheme.colorScheme.outline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                }
            }

            Button(
                onClick = {
                    val media = validatedMedia ?: run {
                        validationError = "Please select a valid media file first."
                        return@Button
                    }
                    if (title.trim().isEmpty()) {
                        validationError = "Please enter a title for your upload."
                        return@Button
                    }
                    validationError = null
                    viewModel.uploadPost(
                        context = context,
                        author = currentArtist,
                        selection = media,
                        title = title,
                        description = description,
                        genre = selectedGenre,
                        hashtagsRaw = hashtagsRaw,
                        taggedArtistsRaw = taggedArtistsRaw,
                        customThumbnailUri = customThumbUri
                    )
                },
                enabled = validatedMedia != null && title.isNotBlank() && !uploadState.isUploading && !isValidating,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BoothCream,
                    contentColor = BoothBackground,
                    disabledContainerColor = BoothCream.copy(alpha = 0.25f),
                    disabledContentColor = BoothCream.copy(alpha = 0.6f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("publish_upload_button")
            ) {
                Text(
                    text = if (uploadState.isUploading) "Publishing..." else "Publish to BOOTH",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun MediaTypePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .height(48.dp)
            .border(
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(14.dp)
            )
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
