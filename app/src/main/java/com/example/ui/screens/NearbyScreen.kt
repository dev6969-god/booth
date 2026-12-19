package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Geocoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ArtistProfile
import com.example.data.model.BoothConstants
import com.example.ui.BoothViewModel
import com.example.ui.UiState
import com.example.ui.components.ArtistAvatar
import com.example.ui.components.BoothAmbientBackground
import com.example.ui.components.BoothEmptyState
import com.example.ui.components.BoothSparkleBadge
import com.example.ui.components.BoothTopHeader
import com.example.ui.components.GenreBadge
import com.example.ui.theme.BoothAccentPurple
import com.example.ui.theme.BoothBackground
import com.example.ui.theme.BoothCream
import com.example.ui.theme.BoothDimens
import com.example.ui.theme.BoothGlowPurple
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NearbyScreen(
    currentArtist: ArtistProfile,
    viewModel: BoothViewModel,
    onOpenArtist: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val nearbyState by viewModel.nearbyArtistsState.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIdsState.collectAsStateWithLifecycle()

    var selectedCityName by remember(currentArtist.city) { mutableStateOf(currentArtist.city) }
    var centerLat by remember(currentArtist.approximateLat) { mutableDoubleStateOf(currentArtist.approximateLat) }
    var centerLng by remember(currentArtist.approximateLng) { mutableDoubleStateOf(currentArtist.approximateLng) }

    var selectedGenre by remember { mutableStateOf<String?>(null) }
    var selectedMarkerArtist by remember { mutableStateOf<ArtistProfile?>(null) }
    var showCitySelector by remember { mutableStateOf(false) }
    var locationNotice by remember { mutableStateOf<String?>(null) }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var zoomLevel by remember { mutableFloatStateOf(1f) }

    @SuppressLint("MissingPermission")
    fun centerOnDeviceCoarseLocation() {
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                centerLat = location.latitude
                centerLng = location.longitude
                panOffset = Offset.Zero
                scope.launch {
                    val cityLabel = withContext(Dispatchers.IO) {
                        runCatching {
                            @Suppress("DEPRECATION")
                            val list = Geocoder(context, Locale.getDefault())
                                .getFromLocation(location.latitude, location.longitude, 1)
                            list?.firstOrNull()?.locality ?: list?.firstOrNull()?.subAdminArea
                        }.getOrNull()
                    }
                    selectedCityName = cityLabel ?: "Your Area"
                    locationNotice = null
                }
            } else {
                locationNotice = "GPS fix unavailable — showing $selectedCityName."
            }
        }.addOnFailureListener {
            locationNotice = "Location unavailable — select a city manually."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasLocationPermission = granted
        if (granted) {
            centerOnDeviceCoarseLocation()
        } else {
            locationNotice = "Location permission denied. Pick a city manually to explore artists."
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "radar")
    val radarPhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_phase"
    )

    if (showCitySelector) {
        CitySelectorBottomSheet(
            currentCity = selectedCityName,
            onSelectCity = { name, lat, lng ->
                selectedCityName = name
                centerLat = lat
                centerLng = lng
                panOffset = Offset.Zero
                showCitySelector = false
            },
            onDismiss = { showCitySelector = false }
        )
    }

    BoothAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 86.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BoothTopHeader(
                title = "Nearby",
                subtitle = "Approximate artist zones • Never exact addresses",
                trailing = {
                    Surface(
                        shape = CircleShape,
                        color = if (currentArtist.mapVisible) BoothAccentPurple else Color.White.copy(alpha = 0.08f),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .clickable { viewModel.toggleMapVisibility(!currentArtist.mapVisible) }
                            .testTag("nearby_visibility_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (currentArtist.mapVisible) Icons.Rounded.LocationOn else Icons.Rounded.LocationOff,
                                contentDescription = "Toggle map visibility",
                                tint = BoothCream,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (currentArtist.mapVisible) "Visible" else "Hidden",
                                style = MaterialTheme.typography.labelMedium,
                                color = BoothCream
                            )
                        }
                    }
                },
                modifier = Modifier.widthIn(max = 720.dp)
            )

            // City selector + Coarse Location controls with consistent 12.dp spacing
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = BoothDimens.ScreenHorizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                        .clip(CircleShape)
                        .clickable { showCitySelector = true }
                        .testTag("select_city_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationCity,
                            contentDescription = null,
                            tint = BoothAccentPurple,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = selectedCityName,
                            style = MaterialTheme.typography.titleMedium,
                            color = BoothCream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Change",
                            style = MaterialTheme.typography.labelSmall,
                            color = BoothAccentPurple
                        )
                    }
                }

                Surface(
                    color = BoothCream,
                    shape = CircleShape,
                    modifier = Modifier
                        .height(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            if (hasLocationPermission) {
                                centerOnDeviceCoarseLocation()
                            } else {
                                permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                        }
                        .testTag("request_location_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = "Use approximate device location",
                            tint = BoothBackground,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasLocationPermission) "Near Me" else "Locate",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = BoothBackground
                        )
                    }
                }
            }

            if (locationNotice != null || !hasLocationPermission) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                ) {
                    Text(
                        text = locationNotice ?: stringResource(R.string.location_permission_rationale),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            // Genre filter bar with uniform button spacing
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = BoothDimens.ScreenHorizontalPadding, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)
            ) {
                item {
                    FilterChip(
                        selected = selectedGenre == null,
                        onClick = { selectedGenre = null },
                        label = { Text("All Genres", style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BoothCream,
                            selectedLabelColor = BoothBackground
                        )
                    )
                }
                items(BoothConstants.Genres) { genre ->
                    FilterChip(
                        selected = selectedGenre == genre,
                        onClick = { selectedGenre = if (selectedGenre == genre) null else genre },
                        label = { Text(genre, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BoothAccentPurple,
                            selectedLabelColor = BoothCream
                        )
                    )
                }
            }

            val allNearby = (nearbyState as? UiState.Success)?.data ?: emptyList()
            val filteredArtists = remember(allNearby, selectedGenre) {
                allNearby.filter { artist ->
                    artist.mapVisible && (selectedGenre == null || artist.preferredGenres.any { it.equals(selectedGenre, ignoreCase = true) })
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xFF0E0D12))
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(26.dp))
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            panOffset = Offset(
                                x = (panOffset.x + dragAmount.x).coerceIn(-600f, 600f),
                                y = (panOffset.y + dragAmount.y).coerceIn(-600f, 600f)
                            )
                        }
                    }
            ) {
                val density = LocalDensity.current
                val widthPx = with(density) { maxWidth.toPx() }
                val heightPx = with(density) { maxHeight.toPx() }
                val centerPx = Offset(widthPx / 2f + panOffset.x, heightPx / 2f + panOffset.y)
                val gridColor = Color.White.copy(alpha = 0.06f)

                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(
                                BoothGlowPurple.copy(alpha = 0.42f),
                                Color(0xFF0B0A0E)
                            ),
                            center = centerPx,
                            radius = size.maxDimension * 0.72f
                        )
                    )

                    val step = 64f * zoomLevel.coerceAtLeast(0.6f)
                    val startX = (centerPx.x % step) - step
                    var x = startX
                    while (x < size.width) {
                        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                        x += step
                    }
                    val startY = (centerPx.y % step) - step
                    var y = startY
                    while (y < size.height) {
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        y += step
                    }

                    val baseRadius = (minOf(size.width, size.height) * 0.16f) * zoomLevel
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                    listOf(1f, 2f, 3.2f).forEach { mult ->
                        drawCircle(
                            color = BoothAccentPurple.copy(alpha = 0.34f),
                            radius = baseRadius * mult,
                            center = centerPx,
                            style = Stroke(width = 1.5f, pathEffect = dashEffect)
                        )
                    }

                    drawCircle(
                        color = BoothCream.copy(alpha = (1f - radarPhase) * 0.35f),
                        radius = (baseRadius * 3.2f) * radarPhase,
                        center = centerPx,
                        style = Stroke(width = 2.5f)
                    )

                    drawCircle(
                        color = BoothCream,
                        radius = 7f,
                        center = centerPx
                    )
                }

                Text(
                    text = selectedCityName.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = BoothCream,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (centerPx.x - 40f).roundToInt(),
                                (centerPx.y + 14f).roundToInt()
                            )
                        }
                )

                val pixelsPerDegree = 1400f * zoomLevel
                val cosLat = cos(Math.toRadians(centerLat)).coerceAtLeast(0.25)

                filteredArtists.forEach { artist ->
                    val dLng = (artist.approximateLng - centerLng) * cosLat
                    val dLat = artist.approximateLat - centerLat
                    val rawX = centerPx.x + (dLng * pixelsPerDegree).toFloat()
                    val rawY = centerPx.y - (dLat * pixelsPerDegree).toFloat()

                    val markerSizePx = with(density) { 52.dp.toPx() }
                    val clampedX = rawX.coerceIn(markerSizePx * 0.5f, widthPx - markerSizePx * 0.5f)
                    val clampedY = rawY.coerceIn(markerSizePx * 0.5f, heightPx - markerSizePx * 0.5f)
                    val isSelected = selectedMarkerArtist?.userId == artist.userId

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (clampedX - markerSizePx / 2f).roundToInt(),
                                    (clampedY - markerSizePx / 2f).roundToInt()
                                )
                            }
                            .clickable { selectedMarkerArtist = artist }
                            .testTag("map_marker_${artist.userId}")
                    ) {
                        ArtistAvatar(
                            avatarData = artist.avatarData,
                            displayName = artist.artistName,
                            size = if (isSelected) 54.dp else 46.dp,
                            borderColor = if (isSelected) BoothCream else BoothAccentPurple
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Surface(
                            color = if (isSelected) BoothCream else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            shape = CircleShape
                        ) {
                            Text(
                                text = "@${artist.username}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isSelected) BoothBackground else BoothCream,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                    ) {
                        Column {
                            IconButton(onClick = { zoomLevel = (zoomLevel * 1.3f).coerceAtMost(3.5f) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Zoom in", tint = BoothCream)
                            }
                            IconButton(onClick = { zoomLevel = (zoomLevel / 1.3f).coerceAtLeast(0.45f) }) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Zoom out", tint = BoothCream)
                            }
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                ) {
                    Text(
                        text = "${filteredArtists.size} artists on radar",
                        style = MaterialTheme.typography.labelSmall,
                        color = BoothCream,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                if (filteredArtists.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    ) {
                        BoothEmptyState(
                            icon = Icons.Rounded.LocationOn,
                            title = stringResource(R.string.empty_nearby_title),
                            subtitle = "Try another genre filter or switch cities to discover indie artists."
                        )
                    }
                }

                selectedMarkerArtist?.let { marker ->
                    val approxKm = remember(marker, centerLat, centerLng) {
                        BoothConstants.haversineKm(centerLat, centerLng, marker.approximateLat, marker.approximateLng)
                            .roundToInt()
                            .coerceAtLeast(1)
                    }
                    val isFollowingMarker = marker.userId in followingIds

                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                        shape = RoundedCornerShape(BoothDimens.CardCornerRadius),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(BoothDimens.ElementSpacing)
                            .border(
                                1.dp,
                                BoothAccentPurple.copy(alpha = 0.65f),
                                RoundedCornerShape(BoothDimens.CardCornerRadius)
                            )
                            .testTag("nearby_artist_preview")
                    ) {
                        Column(
                            modifier = Modifier.padding(BoothDimens.CardPadding),
                            verticalArrangement = Arrangement.spacedBy(BoothDimens.ElementSpacing)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(BoothDimens.ElementSpacing),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ArtistAvatar(
                                    avatarData = marker.avatarData,
                                    displayName = marker.artistName,
                                    size = 50.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = marker.artistName,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = BoothCream,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.width(BoothDimens.IconTextGap))
                                        BoothSparkleBadge(size = 12.dp)
                                    }
                                    Text(
                                        text = "@${marker.username} • ${marker.category}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = BoothAccentPurple
                                    )
                                    Text(
                                        text = "${marker.city} (~$approxKm km from center)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { selectedMarkerArtist = null }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Close preview",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (marker.preferredGenres.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing),
                                    verticalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)
                                ) {
                                    marker.preferredGenres.take(4).forEach { g ->
                                        GenreBadge(genre = g, highlighted = true)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing)
                            ) {
                                if (marker.userId != currentArtist.userId) {
                                    OutlinedButton(
                                        onClick = { viewModel.toggleFollow(marker.userId, isFollowingMarker) },
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .height(BoothDimens.ButtonHeight)
                                            .testTag("nearby_follow_button")
                                    ) {
                                        Text(
                                            text = if (isFollowingMarker) "Following" else "Follow",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = BoothCream
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        selectedMarkerArtist = null
                                        onOpenArtist(marker.userId)
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BoothCream,
                                        contentColor = BoothBackground
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(BoothDimens.ButtonHeight)
                                        .testTag("visit_artist_profile_button")
                                ) {
                                    Text(
                                        "Visit Artist Profile",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CitySelectorBottomSheet(
    currentCity: String,
    onSelectCity: (String, Double, Double) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customCity by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Select City Hub",
                style = MaterialTheme.typography.headlineMedium,
                color = BoothCream
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customCity,
                    onValueChange = { customCity = it },
                    label = { Text("Enter any city name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        val query = customCity.trim()
                        if (query.isNotEmpty() && !searching) {
                            searching = true
                            scope.launch {
                                val resolved = withContext(Dispatchers.IO) {
                                    runCatching {
                                        @Suppress("DEPRECATION")
                                        Geocoder(context, Locale.getDefault()).getFromLocationName(query, 1)?.firstOrNull()
                                    }.getOrNull()
                                }
                                searching = false
                                val lat = resolved?.latitude ?: BoothConstants.Cities.first().lat
                                val lng = resolved?.longitude ?: BoothConstants.Cities.first().lng
                                onSelectCity(resolved?.locality ?: query, lat, lng)
                            }
                        }
                    },
                    enabled = customCity.trim().isNotEmpty() && !searching,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(52.dp)
                ) {
                    Text(if (searching) "..." else "Go")
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BoothConstants.Cities.forEach { preset ->
                    FilterChip(
                        selected = currentCity.equals(preset.name, ignoreCase = true),
                        onClick = { onSelectCity(preset.name, preset.lat, preset.lng) },
                        label = { Text("${preset.name}, ${preset.region}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BoothAccentPurple,
                            selectedLabelColor = BoothCream
                        )
                    )
                }
            }
        }
    }
}
