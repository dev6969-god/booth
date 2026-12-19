package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

@Keep
@IgnoreExtraProperties
data class ArtistProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val artistName: String = "",
    val bio: String = "",
    val city: String = "",
    val category: String = "",
    val preferredGenres: List<String> = emptyList(),
    val avatarData: String? = null,
    val approximateLat: Double = 34.05,
    val approximateLng: Double = -118.24,
    val mapVisible: Boolean = true,
    val discoverable: Boolean = true,
    val uploadsCount: Long = 0L,
    val totalLikesReceived: Long = 0L,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MediaPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorName: String = "",
    val authorAvatarData: String? = null,
    val authorCity: String = "",
    val title: String = "",
    val description: String = "",
    val mediaType: String = MEDIA_TYPE_AUDIO,
    val mimeType: String = "audio/mpeg",
    val mediaUrl: String = "",
    val fileName: String = "",
    val fileSizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val videoAspectRatio: Double? = null,
    val thumbnailData: String? = null,
    val genre: String = "Indie",
    val hashtags: List<String> = emptyList(),
    val taggedArtists: List<String> = emptyList(),
    val visibility: String = "PUBLIC",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val MEDIA_TYPE_AUDIO = "AUDIO"
        const val MEDIA_TYPE_VIDEO = "VIDEO"
        const val MAX_DURATION_MS = 180_000L
        const val MAX_FILE_SIZE_BYTES = 52_428_800L
    }
}

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorName: String = "",
    val authorAvatarData: String? = null,
    val text: String = "",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CityPreset(
    val name: String,
    val region: String,
    val lat: Double,
    val lng: Double
)

object BoothConstants {
    val Genres = listOf(
        "Electronic",
        "Indie",
        "Hip-Hop",
        "R&B / Soul",
        "Alternative",
        "Lo-Fi",
        "Jazz / Fusion",
        "Pop",
        "Acoustic",
        "Experimental"
    )

    val ArtistCategories = listOf(
        "Producer",
        "Vocalist",
        "Multi-Instrumentalist",
        "Beatmaker",
        "Songwriter",
        "DJ",
        "Visual Artist",
        "Band / Collective"
    )

    val Cities = listOf(
        CityPreset("Los Angeles", "US", 34.05, -118.24),
        CityPreset("New York", "US", 40.71, -74.01),
        CityPreset("London", "UK", 51.51, -0.13),
        CityPreset("Berlin", "DE", 52.52, 13.40),
        CityPreset("Tokyo", "JP", 35.68, 139.77),
        CityPreset("Toronto", "CA", 43.65, -79.38),
        CityPreset("Atlanta", "US", 33.75, -84.39),
        CityPreset("Nashville", "US", 36.16, -86.78),
        CityPreset("Austin", "US", 30.27, -97.74),
        CityPreset("Seoul", "KR", 37.57, 126.98),
        CityPreset("Paris", "FR", 48.86, 2.35),
        CityPreset("Mumbai", "IN", 19.08, 72.88),
        CityPreset("Melbourne", "AU", -37.81, 144.96),
        CityPreset("Chicago", "US", 41.88, -87.63),
        CityPreset("Seattle", "US", 47.61, -122.33)
    )

    /**
     * Rounds coordinates to ~1.1km precision and adds a small deterministic/random city-level jitter
     * so precise home addresses or exact GPS coordinates are NEVER stored or exposed publicly.
     */
    fun approximateCoordinates(lat: Double, lng: Double): Pair<Double, Double> {
        val roundedLat = round(lat * 100.0) / 100.0
        val roundedLng = round(lng * 100.0) / 100.0
        val jitterLat = (Random.nextDouble(-0.015, 0.015))
        val jitterLng = (Random.nextDouble(-0.015, 0.015))
        val safeLat = (roundedLat + jitterLat).coerceIn(-89.9, 89.9)
        val safeLng = (roundedLng + jitterLng).coerceIn(-179.9, 179.9)
        return round(safeLat * 1000.0) / 1000.0 to round(safeLng * 1000.0) / 1000.0
    }

    fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }

    fun formatDuration(ms: Long): String {
        val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return "%d:%02d".format(minutes, seconds)
    }
}
