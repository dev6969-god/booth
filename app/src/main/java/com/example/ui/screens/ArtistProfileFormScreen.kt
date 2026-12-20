package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Geocoder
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.core.content.ContextCompat
import com.example.data.model.ArtistProfile
import com.example.data.model.BoothConstants
import com.example.media.MediaValidationHelper
import com.example.ui.BoothViewModel
import com.example.ui.components.ArtistAvatar
import com.example.ui.components.BoothAmbientBackground
import com.example.ui.components.BoothFrostedCircleButton
import com.example.ui.theme.BoothAccentPurple
import com.example.ui.theme.BoothBackground
import com.example.ui.theme.BoothCream
import com.example.ui.theme.BoothDimens
import com.google.android.gms.location.LocationServices
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArtistProfileFormScreen(
    existingProfile: ArtistProfile?,
    viewModel: BoothViewModel,
    isOnboarding: Boolean,
    onSaved: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val googleUser = remember { Firebase.auth.currentUser }

    var username by remember(existingProfile) {
        mutableStateOf(
            existingProfile?.username ?: (googleUser?.email?.substringBefore("@")
                ?.replace(Regex("[^a-zA-Z0-9_.]"), "_")
                ?.lowercase()
                ?.take(20) ?: "")
        )
    }
    var artistName by remember(existingProfile) {
        mutableStateOf(existingProfile?.artistName ?: (googleUser?.displayName ?: ""))
    }
    var bio by remember(existingProfile) {
        mutableStateOf(existingProfile?.bio ?: "")
    }
    var city by remember(existingProfile) {
        mutableStateOf(existingProfile?.city ?: BoothConstants.Cities.first().name)
    }
    var selectedCategory by remember(existingProfile) {
        mutableStateOf(existingProfile?.category ?: BoothConstants.ArtistCategories.first())
    }
    var selectedAccountType by remember(existingProfile) {
        mutableStateOf(existingProfile?.accountType ?: ArtistProfile.ACCOUNT_TYPE_ARTIST)
    }
    var selectedGenres by remember(existingProfile) {
        mutableStateOf(existingProfile?.preferredGenres ?: listOf("Indian Underground Hip-Hop", "Trap"))
    }
    var avatarData by remember(existingProfile) {
        mutableStateOf(existingProfile?.avatarData ?: googleUser?.photoUrl?.toString())
    }
    var coverArtData by remember(existingProfile) {
        mutableStateOf(existingProfile?.coverArtData)
    }
    var youtubeLinksRaw by remember(existingProfile) {
        mutableStateOf(existingProfile?.youtubeLinks?.joinToString("\n") ?: "")
    }
    var approxLat by remember(existingProfile) {
        mutableDoubleStateOf(existingProfile?.approximateLat ?: BoothConstants.Cities.first().lat)
    }
    var approxLng by remember(existingProfile) {
        mutableDoubleStateOf(existingProfile?.approximateLng ?: BoothConstants.Cities.first().lng)
    }
    var mapVisible by remember(existingProfile) {
        mutableStateOf(existingProfile?.mapVisible ?: true)
    }

    var isSaving by remember { mutableStateOf(false) }
    var isDetectingLocation by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                MediaValidationHelper.compressImageUriToDataUri(context, uri, maxDimension = 300)
                    .onSuccess { encoded -> avatarData = encoded }
                    .onFailure { err -> errorText = err.localizedMessage ?: "Failed to load photo" }
            }
        }
    }

    val coverArtPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                MediaValidationHelper.compressImageUriToDataUri(context, uri, maxDimension = 560)
                    .onSuccess { encoded -> coverArtData = encoded }
                    .onFailure { err -> errorText = err.localizedMessage ?: "Failed to load cover art" }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun detectCoarseLocation() {
        isDetectingLocation = true
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                approxLat = location.latitude
                approxLng = location.longitude
                scope.launch {
                    val detectedCity = withContext(Dispatchers.IO) {
                        runCatching {
                            @Suppress("DEPRECATION")
                            val list = Geocoder(context, Locale.getDefault())
                                .getFromLocation(location.latitude, location.longitude, 1)
                            list?.firstOrNull()?.locality ?: list?.firstOrNull()?.subAdminArea
                        }.getOrNull()
                    }
                    if (!detectedCity.isNullOrBlank()) {
                        city = detectedCity
                    }
                    isDetectingLocation = false
                }
            } else {
                isDetectingLocation = false
                errorText = "Coarse GPS unavailable right now — pick your city below."
            }
        }.addOnFailureListener {
            isDetectingLocation = false
            errorText = "Could not detect location — pick your city below."
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            detectCoarseLocation()
        } else {
            errorText = "Location permission declined. Select your city manually below."
        }
    }

    BoothAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
                verticalArrangement = Arrangement.spacedBy(BoothDimens.SectionSpacing)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isOnboarding && onBack != null) {
                        BoothFrostedCircleButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack
                        )
                        Spacer(modifier = Modifier.width(BoothDimens.ButtonSpacing))
                    }
                    Column {
                        Text(
                            text = if (isOnboarding) "Set Up Your Booth" else "Edit Artist Profile",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (isOnboarding) "Claim your artist identity and city presence" else "Update your sound, bio & map privacy",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Avatar Picker
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                    ) {
                        ArtistAvatar(
                            avatarData = avatarData,
                            displayName = artistName.ifBlank { username },
                            size = 76.dp
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "Change avatar",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Profile Picture",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Tap avatar to upload a custom artist photo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = artistName,
                    onValueChange = { if (it.length <= 50) artistName = it },
                    label = { Text("Artist / Project Name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_artist_name_input")
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        val cleaned = it.lowercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '.' }
                        if (cleaned.length <= 30) username = cleaned
                    },
                    label = { Text("Username * (3–30 chars)") },
                    prefix = { Text("@", color = MaterialTheme.colorScheme.primary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_username_input")
                )

                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 300) bio = it },
                    label = { Text("Bio / Influences") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_bio_input")
                )

                // Account Type
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Account Type",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing),
                        verticalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)
                    ) {
                        BoothConstants.AccountTypes.forEach { (key, label) ->
                            FilterChip(
                                selected = selectedAccountType == key,
                                onClick = { selectedAccountType = key },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BoothAccentPurple,
                                    selectedLabelColor = BoothCream
                                )
                            )
                        }
                    }
                }

                // Cover Art & Official YouTube Links
                OutlinedButton(
                    onClick = {
                        coverArtPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(BoothDimens.ButtonHeight)
                ) {
                    Text(
                        text = if (!coverArtData.isNullOrBlank()) "Cover Art Attached (Tap to Change)" else "Upload Profile Cover Art (Optional)",
                        color = BoothCream
                    )
                }

                OutlinedTextField(
                    value = youtubeLinksRaw,
                    onValueChange = { youtubeLinksRaw = it },
                    label = { Text("Official YouTube Links (one per line, max 5)") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Artist Category
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Artist / Listener Category",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing),
                        verticalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)
                    ) {
                        BoothConstants.ArtistCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }

                // Preferred Genres
                Column(verticalArrangement = Arrangement.spacedBy(BoothDimens.ElementSpacing)) {
                    Text(
                        text = "Preferred Genres (pick up to 6)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing),
                        verticalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)
                    ) {
                        BoothConstants.Genres.forEach { genre ->
                            val isSelected = genre in selectedGenres
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedGenres = if (isSelected) {
                                        selectedGenres - genre
                                    } else if (selectedGenres.size < 6) {
                                        selectedGenres + genre
                                    } else selectedGenres
                                },
                                label = { Text(genre) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.secondary
                                )
                            )
                        }
                    }
                }

                // City + Approximate Location
                Column(verticalArrangement = Arrangement.spacedBy(BoothDimens.ElementSpacing)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "City Hub",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        OutlinedButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) detectCoarseLocation()
                                else locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            },
                            shape = CircleShape,
                            modifier = Modifier.height(BoothDimens.ButtonHeight)
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = BoothAccentPurple, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(BoothDimens.IconTextGap))
                            Text(if (isDetectingLocation) "Locating..." else "Use City GPS", color = BoothCream)
                        }
                    }

                    OutlinedTextField(
                        value = city,
                        onValueChange = { if (it.length <= 80) city = it },
                        label = { Text("City *") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_city_input")
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing),
                        verticalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)
                    ) {
                        BoothConstants.Cities.take(8).forEach { preset ->
                            FilterChip(
                                selected = city.equals(preset.name, ignoreCase = true),
                                onClick = {
                                    city = preset.name
                                    approxLat = preset.lat
                                    approxLng = preset.lng
                                },
                                label = { Text(preset.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }

                // Map Visibility Privacy Opt-out Toggle
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Show on Nearby Artists Map",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Only your approximate city area is shown — never your exact address.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = mapVisible,
                            onCheckedChange = { mapVisible = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = BoothCream,
                                checkedTrackColor = BoothAccentPurple
                            ),
                            modifier = Modifier.testTag("map_visibility_switch")
                        )
                    }
                }

                if (errorText != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorText!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        val trimmedUser = username.trim().lowercase()
                        val trimmedName = artistName.trim()
                        val trimmedCity = city.trim()
                        when {
                            trimmedName.isEmpty() -> errorText = "Please enter your artist name."
                            trimmedUser.length < 3 -> errorText = "Username must be at least 3 characters."
                            trimmedCity.isEmpty() -> errorText = "Please select or enter your city."
                            else -> {
                                errorText = null
                                isSaving = true
                                val matchedPreset = BoothConstants.Cities.firstOrNull {
                                    it.name.equals(trimmedCity, ignoreCase = true)
                                }
                                val finalLat = matchedPreset?.lat ?: approxLat
                                val finalLng = matchedPreset?.lng ?: approxLng
                                val ytLinks = youtubeLinksRaw.lines()
                                    .map { it.trim() }
                                    .filter { it.isNotBlank() }
                                    .distinct()
                                    .take(5)
                                viewModel.saveArtistProfile(
                                    username = trimmedUser,
                                    artistName = trimmedName,
                                    bio = bio,
                                    city = trimmedCity,
                                    category = selectedCategory,
                                    accountType = selectedAccountType,
                                    preferredGenres = selectedGenres,
                                    avatarData = avatarData,
                                    coverArtData = coverArtData,
                                    youtubeLinks = ytLinks,
                                    rawLat = finalLat,
                                    rawLng = finalLng,
                                    mapVisible = mapVisible
                                ) { res ->
                                    isSaving = false
                                    res.onSuccess { onSaved() }
                                        .onFailure { err ->
                                            errorText = err.localizedMessage ?: "Failed to save profile"
                                        }
                                }
                            }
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
                        .height(54.dp)
                        .testTag("save_profile_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = BoothBackground,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Text(
                            text = if (isOnboarding) "Enter BOOTH" else "Save Changes",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
