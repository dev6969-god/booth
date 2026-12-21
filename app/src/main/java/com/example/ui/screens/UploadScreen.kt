package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ArtistProfile
import com.example.data.model.BoothConstants
import com.example.data.model.MediaPost
import com.example.media.MediaValidationHelper
import com.example.media.ValidatedMediaSelection
import com.example.ui.BoothViewModel
import com.example.ui.components.BoothAmbientBackground
import com.example.ui.components.BoothCrownDoodle
import com.example.ui.components.BoothPurpleGradientButton
import com.example.ui.components.BoothSearchTopBar
import com.example.ui.components.BoothThumbnailImage
import com.example.ui.theme.BoothAccentPurple
import com.example.ui.theme.BoothAccentPurpleBright
import com.example.ui.theme.BoothAccentPurpleSoft
import com.example.ui.theme.BoothBackground
import com.example.ui.theme.BoothCream
import com.example.ui.theme.BoothDimens
import com.example.ui.theme.BoothNeonPurple
import com.example.ui.theme.BoothSurface
import com.example.ui.theme.BoothSurfaceElevated
import com.example.ui.theme.BoothSurfaceStroke
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UploadScreen(
    currentArtist: ArtistProfile,
    viewModel: BoothViewModel,
    onPublished: () -> Unit,
    onOpenNearby: () -> Unit,
    onOpenProfile: () -> Unit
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

    val currentStep = when {
        validatedMedia != null && title.isNotBlank() && rightsConfirmed -> 3
        validatedMedia != null -> 2
        else -> 1
    }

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

    val launchMediaPicker = {
        val mimes = if (selectedType == MediaPost.MEDIA_TYPE_AUDIO) {
            arrayOf("audio/mpeg", "audio/wav", "audio/x-wav", "audio/*")
        } else {
            arrayOf("video/mp4")
        }
        mediaPickerLauncher.launch(mimes)
    }

    BoothAmbientBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 600.dp
            val contentMaxWidth = if (isWide) 940.dp else 640.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BoothSearchTopBar(
                    currentArtist = currentArtist,
                    onQueryChange = null,
                    onOpenNearby = onOpenNearby,
                    onOpenProfile = onOpenProfile,
                    modifier = Modifier.widthIn(max = contentMaxWidth)
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = contentMaxWidth),
                    contentPadding = PaddingValues(
                        start = BoothDimens.ScreenHorizontalPadding,
                        end = BoothDimens.ScreenHorizontalPadding,
                        top = 4.dp,
                        bottom = if (isWide) 40.dp else 160.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Header & 3-step indicator matching Reference Boards 1 & 2
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Share Your Sound",
                                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                                    color = BoothCream
                                )
                                Text(
                                    text = "Test your track with a community that gets it.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            UploadStepperRow(currentStep = currentStep)
                        }
                    }

                    // Audio / Video Switcher
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                                label = { Text("Audio (MP3 / WAV)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BoothNeonPurple,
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
                                    selectedContainerColor = BoothNeonPurple,
                                    selectedLabelColor = BoothCream
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Dashed Dropzone Card matching Reference Boards 1 & 2
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(BoothSurface.copy(alpha = 0.85f))
                                .clickable(enabled = !uploadState.isUploading && !isValidating) { launchMediaPicker() }
                                .testTag("upload_pick_file_card")
                        ) {
                            val strokeColor = if (validatedMedia != null) BoothAccentPurpleBright else BoothAccentPurple.copy(alpha = 0.45f)
                            Canvas(modifier = Modifier.matchParentSize()) {
                                drawRoundRect(
                                    color = strokeColor,
                                    cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
                                    style = Stroke(
                                        width = 1.6.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                                    )
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(BoothAccentPurple.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (validatedMedia != null) Icons.Rounded.CheckCircle else Icons.Rounded.CloudUpload,
                                        contentDescription = null,
                                        tint = if (validatedMedia != null) BoothAccentPurpleBright else BoothCream,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }

                                if (isValidating) {
                                    Text("Validating format & 3-minute cap...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    LinearProgressIndicator(
                                        color = BoothAccentPurpleBright,
                                        modifier = Modifier.fillMaxWidth(0.7f)
                                    )
                                } else if (validatedMedia != null) {
                                    val m = validatedMedia!!
                                    Text(m.fileName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = BoothCream)
                                    Text(
                                        text = "${BoothConstants.formatDuration(m.durationMs)} / 3:00 • %.1f MB • ${m.mimeType}".format(m.fileSizeBytes / (1024.0 * 1024.0)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BoothAccentPurpleSoft
                                    )
                                    BoothPurpleGradientButton(
                                        text = "Replace File",
                                        onClick = launchMediaPicker,
                                        height = 48.dp
                                    )
                                } else {
                                    Text(
                                        text = if (selectedType == MediaPost.MEDIA_TYPE_AUDIO) "Select your audio file here" else "Select your MP4 video here",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = BoothCream
                                    )
                                    BoothPurpleGradientButton(
                                        text = "Choose File",
                                        onClick = launchMediaPicker,
                                        height = 48.dp
                                    )
                                    Text(
                                        text = if (selectedType == MediaPost.MEDIA_TYPE_AUDIO) "Supports MP3, WAV • Max 50MB • 3:00" else "Supports MP4 • Max 50MB • 3:00",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Track Details: Side-by-side artwork preview + fields on wide screens!
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(
                                text = "Track Details",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = BoothCream
                            )

                            val artworkPreviewBlock: @Composable (Modifier) -> Unit = { mod ->
                                Column(
                                    modifier = mod,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(BoothSurfaceElevated)
                                            .border(1.dp, BoothAccentPurple.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                                            .clickable {
                                                thumbnailPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            customThumbUri != null -> {
                                                AsyncImage(
                                                    model = customThumbUri,
                                                    contentDescription = "Selected artwork",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            validatedMedia?.autoVideoThumbnailData != null -> {
                                                BoothThumbnailImage(
                                                    thumbnailData = validatedMedia?.autoVideoThumbnailData,
                                                    contentDescription = "Auto video thumbnail",
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            else -> {
                                                Image(
                                                    painter = painterResource(id = R.drawable.img_cover_underground_a_1797775683733),
                                                    contentDescription = "Default cover preview",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(Color.Black.copy(alpha = 0.35f))
                                                )
                                                BoothCrownDoodle(
                                                    color = BoothAccentPurpleBright,
                                                    modifier = Modifier
                                                        .align(Alignment.TopCenter)
                                                        .padding(top = 14.dp)
                                                        .size(width = 34.dp, height = 24.dp)
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(10.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(Color(0xCC120D22))
                                                .border(1.dp, BoothAccentPurple.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(Icons.Rounded.Image, contentDescription = null, tint = BoothCream, modifier = Modifier.size(14.dp))
                                                Text(
                                                    text = if (customThumbUri != null) "Change Art" else "Cover Art",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = BoothCream
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            val formFieldsBlock: @Composable (Modifier) -> Unit = { mod ->
                                Column(
                                    modifier = mod,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedTextField(
                                        value = title,
                                        onValueChange = { if (it.length <= 100) title = it },
                                        label = { Text("Track Title *") },
                                        placeholder = { Text("e.g. Midnight Thoughts") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = BoothSurfaceElevated,
                                            unfocusedContainerColor = BoothSurface,
                                            focusedBorderColor = BoothAccentPurpleBright,
                                            unfocusedBorderColor = BoothSurfaceStroke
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
                                            focusedContainerColor = BoothSurfaceElevated,
                                            unfocusedContainerColor = BoothSurface,
                                            focusedBorderColor = BoothAccentPurpleBright,
                                            unfocusedBorderColor = BoothSurfaceStroke
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = hashtagsRaw,
                                            onValueChange = { hashtagsRaw = it },
                                            label = { Text("Hashtags") },
                                            placeholder = { Text("desi_drill, 808") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = BoothSurfaceElevated,
                                                unfocusedContainerColor = BoothSurface,
                                                focusedBorderColor = BoothAccentPurpleBright,
                                                unfocusedBorderColor = BoothSurfaceStroke
                                            ),
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = taggedArtistsRaw,
                                            onValueChange = { taggedArtistsRaw = it },
                                            label = { Text("Collaborators") },
                                            placeholder = { Text("@producer") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = BoothSurfaceElevated,
                                                unfocusedContainerColor = BoothSurface,
                                                focusedBorderColor = BoothAccentPurpleBright,
                                                unfocusedBorderColor = BoothSurfaceStroke
                                            ),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            if (isWide) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    artworkPreviewBlock(Modifier.width(196.dp))
                                    formFieldsBlock(Modifier.weight(1f))
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        artworkPreviewBlock(Modifier.width(164.dp))
                                    }
                                    formFieldsBlock(Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }

                    // Track Type & Genre
                    item {
                        Surface(
                            color = BoothSurface,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, BoothSurfaceStroke, RoundedCornerShape(20.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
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
                                                    selectedContainerColor = BoothNeonPurple,
                                                    selectedLabelColor = BoothCream
                                                )
                                            )
                                        }
                                    }
                                }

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

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = BoothAccentPurpleSoft, modifier = Modifier.size(16.dp))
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
                                                    selectedContainerColor = BoothNeonPurple,
                                                    selectedLabelColor = BoothCream
                                                )
                                            )
                                        }
                                    }
                                }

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
                                                label = { Text(pref) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = BoothAccentPurple.copy(alpha = 0.28f),
                                                    selectedLabelColor = BoothCream
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Submit to The Drop Toggle
                    if (selectedVisibility != MediaPost.VISIBILITY_PRIVATE) {
                        item {
                            Surface(
                                color = BoothSurface,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, BoothAccentPurple.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Submit to ${BoothConstants.CURRENT_DROP_EDITION_TITLE}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = BoothCream
                                        )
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
                                            checkedThumbColor = BoothCream,
                                            checkedTrackColor = BoothNeonPurple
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
                                colors = CheckboxDefaults.colors(checkedColor = BoothNeonPurple)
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
                                    color = BoothAccentPurpleSoft
                                )
                                LinearProgressIndicator(
                                    progress = { uploadState.progress },
                                    color = BoothAccentPurpleBright,
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                                )
                            }
                        }
                    }

                    item {
                        BoothPurpleGradientButton(
                            text = if (uploadState.isUploading) "Publishing..." else "Upload Track",
                            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                            enabled = validatedMedia != null && title.isNotBlank() && rightsConfirmed && !uploadState.isUploading,
                            height = 52.dp,
                            onClick = {
                                val media = validatedMedia ?: run {
                                    validationError = "Select an MP3, WAV, or MP4 file first."
                                    return@BoothPurpleGradientButton
                                }
                                if (title.isBlank()) {
                                    validationError = "Enter a title for your drop."
                                    return@BoothPurpleGradientButton
                                }
                                if (!rightsConfirmed) {
                                    validationError = "Please confirm rights ownership before publishing."
                                    return@BoothPurpleGradientButton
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upload_publish_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UploadStepperRow(currentStep: Int) {
    val steps = listOf(1 to "Upload File", 2 to "Add Details", 3 to "Publish")
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        steps.forEachIndexed { idx, (num, label) ->
            val active = num <= currentStep
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (active) BoothNeonPurple else BoothSurfaceElevated)
                        .border(
                            1.dp,
                            if (active) BoothAccentPurpleBright else BoothSurfaceStroke,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$num",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (active) BoothCream else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (active) BoothCream else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (idx < steps.lastIndex) {
                HorizontalDivider(
                    color = if (num < currentStep) BoothAccentPurpleBright else BoothSurfaceStroke,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
