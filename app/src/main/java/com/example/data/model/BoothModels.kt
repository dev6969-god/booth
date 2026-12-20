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
    val accountType: String = ACCOUNT_TYPE_ARTIST,
    val preferredGenres: List<String> = emptyList(),
    val avatarData: String? = null,
    val coverArtData: String? = null,
    val youtubeLinks: List<String> = emptyList(),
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
) {
    companion object {
        const val ACCOUNT_TYPE_LISTENER = "LISTENER"
        const val ACCOUNT_TYPE_ARTIST = "ARTIST"
        const val ACCOUNT_TYPE_PRODUCER = "PRODUCER"
        const val ACCOUNT_TYPE_BOTH = "BOTH"
    }
}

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
    val trackType: String = TRACK_TYPE_UNRELEASED,
    val mimeType: String = "audio/mpeg",
    val mediaUrl: String = "",
    val fileName: String = "",
    val fileSizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val videoAspectRatio: Double? = null,
    val thumbnailData: String? = null,
    val genre: String = "Indian Underground Hip-Hop",
    val hashtags: List<String> = emptyList(),
    val taggedArtists: List<String> = emptyList(),
    val visibility: String = VISIBILITY_PUBLIC,
    val allowedListenerIds: List<String> = emptyList(),
    val feedbackPreferences: List<String> = emptyList(),
    val rightsConfirmed: Boolean = true,
    val editionId: String? = null,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val savesCount: Long = 0L,
    val feedbackCount: Long = 0L,
    val playsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val MEDIA_TYPE_AUDIO = "AUDIO"
        const val MEDIA_TYPE_VIDEO = "VIDEO"
        const val MAX_DURATION_MS = 180_000L
        const val MAX_FILE_SIZE_BYTES = 52_428_800L

        const val VISIBILITY_PUBLIC = "PUBLIC"
        const val VISIBILITY_COMMUNITY = "COMMUNITY"
        const val VISIBILITY_PRIVATE = "PRIVATE"

        const val TRACK_TYPE_UNRELEASED = "UNRELEASED"
        const val TRACK_TYPE_DEMO = "DEMO"
        const val TRACK_TYPE_ALT_VERSION = "ALT_VERSION"
        const val TRACK_TYPE_HOOK = "HOOK"
        const val TRACK_TYPE_INSTRUMENTAL = "INSTRUMENTAL"
        const val TRACK_TYPE_BEAT = "BEAT"
        const val TRACK_TYPE_EXPERIMENTAL = "EXPERIMENTAL"
        const val TRACK_TYPE_VIDEO = "VIDEO"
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
    val parentCommentId: String? = null,
    val text: String = "",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPlaylist(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val description: String = "",
    val postIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StructuredFeedback(
    @DocumentId val id: String = "",
    val postId: String = "",
    val reviewerId: String = "",
    val reviewerUsername: String = "",
    val reviewerName: String = "",
    val overallAppeal: Int = 3,
    val hookQuality: Int = 3,
    val production: Int = 3,
    val lyrics: Int = 3,
    val replayInterest: Int = 3,
    val listeningPreference: String = "Save to Playlist",
    val comment: String = "",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DropVote(
    @DocumentId val id: String = "",
    val postId: String = "",
    val voterId: String = "",
    val editionId: String = BoothConstants.CURRENT_DROP_EDITION_ID,
    val category: String = BoothConstants.DropCategories.first(),
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorName: String = "",
    val authorAvatarData: String? = null,
    val room: String = BoothConstants.CommunityRooms.first(),
    val text: String = "",
    val attachedPostId: String? = null,
    val attachedPostTitle: String? = null,
    val attachedPostGenre: String? = null,
    val attachedPostMediaType: String? = null,
    val visibility: String = "PUBLIC",
    val likesCount: Long = 0L,
    val repliesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityReply(
    @DocumentId val id: String = "",
    val communityPostId: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorName: String = "",
    val authorAvatarData: String? = null,
    val text: String = "",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContentReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "POST",
    val targetId: String = "",
    val reason: String = "COPYRIGHT",
    val details: String = "",
    val status: String = "SUBMITTED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CityPreset(
    val name: String,
    val region: String,
    val lat: Double,
    val lng: Double
)

object BoothConstants {
    const val CURRENT_DROP_EDITION_ID = "vol_001"
    const val CURRENT_DROP_EDITION_TITLE = "THE DROP — VOL. 001"

    val UndergroundRadarGenres = listOf(
        "Indian Underground Hip-Hop",
        "Desi Drill",
        "Trap",
        "Boom Bap",
        "Alternative Hip-Hop",
        "Experimental"
    )

    val Genres = listOf(
        "Indian Underground Hip-Hop",
        "Desi Drill",
        "Trap",
        "Boom Bap",
        "Alternative Hip-Hop",
        "Experimental",
        "Hip-Hop",
        "Electronic",
        "R&B / Soul",
        "Lo-Fi",
        "Indie"
    )

    val AccountTypes = listOf(
        ArtistProfile.ACCOUNT_TYPE_LISTENER to "Listener",
        ArtistProfile.ACCOUNT_TYPE_ARTIST to "Artist",
        ArtistProfile.ACCOUNT_TYPE_PRODUCER to "Producer",
        ArtistProfile.ACCOUNT_TYPE_BOTH to "Artist & Producer"
    )

    val TrackTypes = listOf(
        MediaPost.TRACK_TYPE_UNRELEASED to "Unreleased",
        MediaPost.TRACK_TYPE_DEMO to "Demo",
        MediaPost.TRACK_TYPE_ALT_VERSION to "Alt Version",
        MediaPost.TRACK_TYPE_HOOK to "Hook / Snippet",
        MediaPost.TRACK_TYPE_INSTRUMENTAL to "Instrumental",
        MediaPost.TRACK_TYPE_BEAT to "Beat",
        MediaPost.TRACK_TYPE_EXPERIMENTAL to "Experimental",
        MediaPost.TRACK_TYPE_VIDEO to "Video"
    )

    val VisibilityOptions = listOf(
        MediaPost.VISIBILITY_PUBLIC to "Public",
        MediaPost.VISIBILITY_COMMUNITY to "Community Exclusive",
        MediaPost.VISIBILITY_PRIVATE to "Private Testing"
    )

    val FeedbackPreferences = listOf(
        "Hook & Chorus",
        "Mix & Production",
        "Lyrics & Flow",
        "Arrangement",
        "Replay Value",
        "General Vibe"
    )

    val ListeningPreferences = listOf(
        "Save to Playlist",
        "Heavy Rotation",
        "Needs Polish",
        "Good First Listen",
        "Pass For Now"
    )

    val DropCategories = listOf(
        "Community Favourite",
        "Best Production",
        "Best Lyrical Performance",
        "Most Experimental",
        "Hidden Gem"
    )

    val CommunityRooms = listOf(
        "Indian Hip-Hop",
        "Desi Drill",
        "Boom Bap",
        "Trap",
        "Producers' Corner",
        "Lyricists' Room",
        "Experimental Music",
        "Global Underground"
    )

    val ReportReasons = listOf(
        "COPYRIGHT" to "Copyright / Unauthorized Upload",
        "IMPERSONATION" to "Artist Impersonation",
        "SPAM" to "Spam or Manipulation",
        "HARASSMENT" to "Harassment / Abuse",
        "OTHER" to "Other Concern"
    )

    val ArtistCategories = listOf(
        "Underground Rapper",
        "Producer",
        "Beatmaker",
        "Vocalist",
        "Lyricist",
        "Reviewer / Tastemaker",
        "Listener",
        "DJ",
        "Band / Collective"
    )

    val Cities = listOf(
        CityPreset("Mumbai", "IN", 19.08, 72.88),
        CityPreset("New Delhi", "IN", 28.61, 77.21),
        CityPreset("Bengaluru", "IN", 12.97, 77.59),
        CityPreset("Pune", "IN", 18.52, 73.86),
        CityPreset("Los Angeles", "US", 34.05, -118.24),
        CityPreset("New York", "US", 40.71, -74.01),
        CityPreset("London", "UK", 51.51, -0.13),
        CityPreset("Toronto", "CA", 43.65, -79.38),
        CityPreset("Berlin", "DE", 52.52, 13.40),
        CityPreset("Atlanta", "US", 33.75, -84.39),
        CityPreset("Tokyo", "JP", 35.68, 139.77),
        CityPreset("Chicago", "US", 41.88, -87.63),
        CityPreset("Melbourne", "AU", -37.81, 144.96),
        CityPreset("Seoul", "KR", 37.57, 126.98),
        CityPreset("Paris", "FR", 48.86, 2.35)
    )

    fun approximateCoordinates(lat: Double, lng: Double): Pair<Double, Double> {
        val roundedLat = round(lat * 100.0) / 100.0
        val roundedLng = round(lng * 100.0) / 100.0
        val jitterLat = Random.nextDouble(-0.015, 0.015)
        val jitterLng = Random.nextDouble(-0.015, 0.015)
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

    fun accountTypeLabel(type: String): String =
        AccountTypes.firstOrNull { it.first == type }?.second ?: "Artist"

    fun trackTypeLabel(type: String): String =
        TrackTypes.firstOrNull { it.first == type }?.second ?: "Unreleased"

    fun visibilityLabel(vis: String): String =
        VisibilityOptions.firstOrNull { it.first == vis }?.second ?: "Public"
}
