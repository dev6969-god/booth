package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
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
import com.example.ui.components.BoothAmbientBackground
import com.example.ui.components.BoothThumbnailImage
import com.example.ui.theme.BoothAccentPurple
import com.example.ui.theme.BoothBackground
import com.example.ui.theme.BoothCream
import com.example.ui.theme.BoothDimens
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UploadScreen(
    currentArtist: ArtistProfile,
    viewModel: BoothViewModel,
    onPublished: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uploadState by viewModel.uploadState.collectAsStateWithLifecycle()

    var selectedType by remember { mutableStateOf(MediaPost.MEDIA_TYPE_AUDIO) }
    var selectedTrackType by remember { mutableStateOf(MediaPost.TRACK_TYPE_UNRELEASED) }
    var selectedVisibility by remember { mutableStateOf(MediaPost.VISIBILITY_PUBLIC) }
    var selectedFeedbackPrefs by remember { mutableStateOf(setOf("Hook & Chorus", "Mix & Production")) }
    var submitToTheDrop by remember { mutableStateOf(true) }
    var rightsConfirmed by remember { mutableStateOf(false) }

    var validatedMedia by remember { mutableStateOf<ValidatedMediaSelection?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isValidating by remember { mutableStateOf(false) }

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedGenre by remember {
        mutableStateOf(currentArtist.preferredGenres.firstOrNull() ?: BoothConstants.UndergroundRadarGenres.first())
    }
    var hashtagsRaw by remember { mutableStateOf("") }
    var taggedArtistsRaw by remember { mutableStateOf("") }
    var customThumbUri by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(uploadState.completed) {
        if (uploadState.completed) {
            viewModel.resetUploadState()
            validatedMedia = null
            title = ""
            description = ""
            hashtagsRaw = ""
            taggedArtistsRaw = ""
            customThumbUri = null
            rightsConfirmed = false
            onPublished()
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
                    if (title.isBlank()) title = selection.fileName.substringBeforeLast('.').take(60)
                }.onFailure { err ->
                    validatedMedia = null
                    validationError = err.localizedMessage ?: "Invalid media file"
                }
            }
        }
    }

    val thumbnailPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) customThumbUri = uri }

    BoothAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(
                    start = BoothDimens.ScreenHorizontalPadding,
                    end = BoothDimens.ScreenHorizontalPadding,
                    top = BoothDimens.ScreenVerticalPadding,
                    bottom = 152.dp
                ),
                verticalArrangement = Arrangement.spacedBy(BoothDimens.SectionSpacing)
            ) {
                item {
                    Column {
                        Text(
                            text = "Upload to BOOTH",
                            style = MaterialTheme.typography.headlineLarge,
                            color = BoothCream
                        )
                        Text(
                            text = "Share unreleased audio (MP3/WAV) or video (MP4) up to 3:00.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Media Type Switcher
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)
                    ) {
                        FilterChip(
                            selected = selectedType == MediaPost.MEDIA_TYPE_AUDIO,
                            onClick = {
                                if (selectedType != MediaPost.MEDIA_TYPE_AUDIO) {
                                    selectedType = MediaPost.MEDIA_TYPE_AUDIO
                                    validatedMedia = null
                                    validationError = null
                                }
                            },
                            leadingIcon = { Icon(Icons.Rounded.Audiotrack, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text("Audio (MP3/WAV)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BoothAccentPurple,
                                selectedLabelColor = BoothCream
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = selectedType == MediaPost.MEDIA_TYPE_VIDEO,
                            onClick = {
                                if (selectedType != MediaPost.MEDIA_TYPE_VIDEO) {
                                    selectedType = MediaPost.MEDIA_TYPE_VIDEO
                                    selectedTrackType = MediaPost.TRACK_TYPE_VIDEO
                                    validatedMedia = null
                                    validationError = null
                                }
                            },
                            leadingIcon = { Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text("Video (MP4)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BoothAccentPurple,
                                selectedLabelColor = BoothCream
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // File Selector
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (validatedMedia != null) BoothAccentPurple else Color.White.copy(alpha = 0.14f),
                                RoundedCornerShape(18.dp)
                            )
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(enabled = !uploadState.isUploading && !isValidating) {
                                val mimes = if (selectedType == MediaPost.MEDIA_TYPE_AUDIO) {
                                    arrayOf("audio/mpeg", "audio/wav", "audio/x-wav", "audio/*")
                                } else {
                                    arrayOf("video/mp4")
                                }
                                mediaPickerLauncher.launch(mimes)
                            }
                            .testTag("upload_pick_file_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (validatedMedia != null) Icons.Rounded.CheckCircle else Icons.Rounded.CloudUpload,
                                contentDescription = null,
                                tint = if (validatedMedia != null) BoothAccentPurple else BoothCream,
                                modifier = Modifier.size(32.dp)
                            )
                            if (isValidating) {
                                Text("Validating format & 3-minute cap...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            } else if (validatedMedia != null) {
                                val m = validatedMedia!!
                                Text(m.fileName, style = MaterialTheme.typography.titleMedium, color = BoothCream)
                                Text(
                                    text = "${BoothConstants.formatDuration(m.durationMs)} / 3:00 • %.1f MB • ${m.mimeType}".format(m.fileSizeBytes / (1024.0 * 1024.0)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BoothAccentPurple
                                )
                                if (m.autoVideoThumbnailData != null && customThumbUri == null) {
                                    BoothThumbnailImage(
                                        thumbnailData = m.autoVideoThumbnailData,
                                        contentDescription = "Auto thumbnail",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(110.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }
                            } else {
                                Text(
                                    text = if (selectedType == MediaPost.MEDIA_TYPE_AUDIO) "Tap to select MP3 or WAV" else "Tap to select MP4 video",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BoothCream
                                )
                                Text(
                                    text = "Max 50 MB • Max 3:00 • Saved to app storage for playback",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Artwork Picker
                item {
                    OutlinedButton(
                        onClick = {
                            thumbnailPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(BoothDimens.ButtonHeight)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = BoothAccentPurple, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (customThumbUri != null) "Custom Artwork Selected" else "Choose Cover Artwork (Optional)",
                            color = BoothCream
                        )
                    }
                }

                // Track Info
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { if (it.length <= 100) title = it },
                            label = { Text("Track / Video Title *") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BoothAccentPurple,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("upload_screen_title")
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { if (it.length <= 500) description = it },
                            label = { Text("Production Notes / Story") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BoothAccentPurple,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = hashtagsRaw,
                            onValueChange = { hashtagsRaw = it },
                            label = { Text("Hashtags (e.g. desi_drill, demo, 808)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = taggedArtistsRaw,
                            onValueChange = { taggedArtistsRaw = it },
                            label = { Text("Tag Collaborators (e.g. @producer_x)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Track Type
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Track Type", style = MaterialTheme.typography.titleMedium, color = BoothCream)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BoothConstants.TrackTypes.forEach { (key, label) ->
                                FilterChip(
                                    selected = selectedTrackType == key,
                                    onClick = { selectedTrackType = key },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BoothAccentPurple,
                                        selectedLabelColor = BoothCream
                                    )
                                )
                            }
                        }
                    }
                }

                // Genre
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Genre", style = MaterialTheme.typography.titleMedium, color = BoothCream)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BoothConstants.Genres.forEach { g ->
                                FilterChip(
                                    selected = selectedGenre == g,
                                    onClick = { selectedGenre = g },
                                    label = { Text(g) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BoothCream,
                                        selectedLabelColor = BoothBackground
                                    )
                                )
                            }
                        }
                    }
                }

                // Visibility Control
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = BoothAccentPurple, modifier = Modifier.size(16.dp))
                            Text("Visibility", style = MaterialTheme.typography.titleMedium, color = BoothCream)
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BoothConstants.VisibilityOptions.forEach { (key, label) ->
                                FilterChip(
                                    selected = selectedVisibility == key,
                                    onClick = { selectedVisibility = key },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BoothAccentPurple,
                                        selectedLabelColor = BoothCream
                                    )
                                )
                            }
                        }
                    }
                }

                // Feedback Preferences
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("What feedback do you want?", style = MaterialTheme.typography.titleMedium, color = BoothCream)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BoothConstants.FeedbackPreferences.forEach { pref ->
                                val selected = pref in selectedFeedbackPrefs
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedFeedbackPrefs = if (selected) selectedFeedbackPrefs - pref else selectedFeedbackPrefs + pref
                                    },
                                    label = { Text(pref) }
                                )
                            }
                        }
                    }
                }

                // Submit to The Drop
                if (selectedVisibility != MediaPost.VISIBILITY_PRIVATE) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, BoothAccentPurple.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Submit to ${BoothConstants.CURRENT_DROP_EDITION_TITLE}", style = MaterialTheme.typography.titleMedium, color = BoothCream)
                                    Text(
                                        "Enter this track for community voting & edition results",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = submitToTheDrop,
                                    onCheckedChange = { submitToTheDrop = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = BoothBackground,
                                        checkedTrackColor = BoothCream
                                    )
                                )
                            }
                        }
                    }
                }

                // Rights Confirmation Checkbox
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { rightsConfirmed = !rightsConfirmed }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = rightsConfirmed,
                            onCheckedChange = { rightsConfirmed = it },
                            colors = CheckboxDefaults.colors(checkedColor = BoothAccentPurple)
                        )
                        Text(
                            text = "I confirm I own or have permission to upload and share this original work on BOOTH.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BoothCream
                        )
                    }
                }

                if (validationError != null || uploadState.error != null) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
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
                }

                if (uploadState.isUploading) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Publishing drop... ${(uploadState.progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = BoothAccentPurple
                            )
                            LinearProgressIndicator(
                                progress = { uploadState.progress },
                                color = BoothAccentPurple,
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                            )
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            val media = validatedMedia ?: run {
                                validationError = "Select an MP3, WAV, or MP4 file first."
                                return@Button
                            }
                            if (title.isBlank()) {
                                validationError = "Enter a title for your drop."
                                return@Button
                            }
                            if (!rightsConfirmed) {
                                validationError = "Please confirm rights ownership before publishing."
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
                                trackType = selectedTrackType,
                                visibility = selectedVisibility,
                                feedbackPreferences = selectedFeedbackPrefs.toList(),
                                rightsConfirmed = rightsConfirmed,
                                submitToTheDrop = submitToTheDrop,
                                hashtagsRaw = hashtagsRaw,
                                taggedArtistsRaw = taggedArtistsRaw,
                                customThumbnailUri = customThumbUri
                            )
                        },
                        enabled = validatedMedia != null && title.isNotBlank() && rightsConfirmed && !uploadState.isUploading,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BoothCream,
                            contentColor = BoothBackground,
                            disabledContainerColor = BoothCream.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(BoothDimens.PrimaryCtaHeight)
                            .testTag("upload_publish_button")
                    ) {
                        Text(
                            text = if (uploadState.isUploading) "Publishing..." else "Publish to BOOTH",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
