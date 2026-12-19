package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ArtistProfile
import com.example.data.model.BoothConstants
import com.example.data.model.MediaPost
import com.example.data.model.PostComment
import com.example.data.remote.BoothRepository
import com.example.media.MediaValidationHelper
import com.example.media.ValidatedMediaSelection
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.pow

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class UploadProgressState(
    val isUploading: Boolean = false,
    val progress: Float = 0f,
    val error: String? = null,
    val completed: Boolean = false
)

class BoothViewModel(
    private val repository: BoothRepository,
    val currentUserId: String
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.ensureUserAccount(Firebase.auth.currentUser?.email)
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(tag: String, fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(tag, fallbackError, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val currentArtistState: StateFlow<UiState<ArtistProfile?>> =
        repository.observeArtistProfile(currentUserId)
            .toUiStateFlow("BoothVM_Artist", "Failed to load your artist profile")

    val publicPostsState: StateFlow<UiState<List<MediaPost>>> =
        repository.observePublicPosts()
            .toUiStateFlow("BoothVM_Feed", "Failed to load feed")

    val discoverableArtistsState: StateFlow<UiState<List<ArtistProfile>>> =
        repository.observeDiscoverableArtists()
            .toUiStateFlow("BoothVM_Artists", "Failed to load artists")

    val nearbyArtistsState: StateFlow<UiState<List<ArtistProfile>>> =
        repository.observeNearbyArtists()
            .toUiStateFlow("BoothVM_Nearby", "Failed to load nearby artists")

    val likedPostIdsState: StateFlow<Set<String>> =
        repository.observeLikedPostIds(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptySet())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptySet()
            )

    val followingIdsState: StateFlow<Set<String>> =
        repository.observeFollowingIds(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptySet())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptySet()
            )

    private val _activePlayingPostId = MutableStateFlow<String?>(null)
    val activePlayingPostId: StateFlow<String?> = _activePlayingPostId.asStateFlow()

    private val _uploadState = MutableStateFlow(UploadProgressState())
    val uploadState: StateFlow<UploadProgressState> = _uploadState.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun setActivePlayingPost(postId: String?) {
        _activePlayingPostId.value = postId
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun resetUploadState() {
        _uploadState.value = UploadProgressState()
    }

    fun observeMyPosts(): Flow<List<MediaPost>> =
        repository.observeMyPosts(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }

    fun observeArtistProfile(artistId: String): Flow<ArtistProfile?> =
        repository.observeArtistProfile(artistId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(null)
            }

    fun observeArtistPublicPosts(artistId: String): Flow<List<MediaPost>> =
        repository.observeArtistPublicPosts(artistId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }

    fun observeComments(postId: String): Flow<List<PostComment>> =
        repository.observePostComments(postId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }

    fun saveArtistProfile(
        username: String,
        artistName: String,
        bio: String,
        city: String,
        category: String,
        preferredGenres: List<String>,
        avatarData: String?,
        rawLat: Double,
        rawLng: Double,
        mapVisible: Boolean,
        onComplete: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val (approxLat, approxLng) = BoothConstants.approximateCoordinates(rawLat, rawLng)
            val result = repository.saveArtistProfile(
                username = username,
                artistName = artistName,
                bio = bio,
                city = city,
                category = category,
                preferredGenres = preferredGenres,
                avatarData = avatarData,
                approximateLat = approxLat,
                approximateLng = approxLng,
                mapVisible = mapVisible,
                discoverable = true
            )
            onComplete(result)
        }
    }

    fun toggleMapVisibility(visible: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleMapVisibility(visible)
            res.onSuccess {
                _actionMessage.value = if (visible) {
                    "You are now visible on the Nearby Artists map"
                } else {
                    "You opted out of Nearby map visibility"
                }
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to update map visibility"
            }
        }
    }

    fun uploadPost(
        context: Context,
        author: ArtistProfile,
        selection: ValidatedMediaSelection,
        title: String,
        description: String,
        genre: String,
        hashtagsRaw: String,
        taggedArtistsRaw: String,
        customThumbnailUri: Uri?
    ) {
        if (_uploadState.value.isUploading) return
        viewModelScope.launch {
            _uploadState.value = UploadProgressState(isUploading = true, progress = 0.05f)
            val postId = repository.allocateNewPostId()

            val copyResult = MediaValidationHelper.copyMediaToPersistentStorage(
                context = context,
                sourceUri = selection.sourceUri,
                postId = postId,
                mimeType = selection.mimeType,
                totalBytes = selection.fileSizeBytes,
                onProgress = { p ->
                    _uploadState.value = _uploadState.value.copy(progress = p)
                }
            )

            val mediaUrl = copyResult.getOrElse { err ->
                _uploadState.value = UploadProgressState(
                    isUploading = false,
                    progress = 0f,
                    error = err.localizedMessage ?: "Failed to prepare media file"
                )
                return@launch
            }

            val thumbnailData = if (customThumbnailUri != null) {
                MediaValidationHelper.compressImageUriToDataUri(context, customThumbnailUri, maxDimension = 480)
                    .getOrNull() ?: selection.autoVideoThumbnailData
            } else {
                selection.autoVideoThumbnailData
            }

            val hashtags = hashtagsRaw
                .split(",", " ")
                .map { it.trim().removePrefix("#") }
                .filter { it.isNotBlank() }
                .distinct()
                .take(10)

            val taggedArtists = taggedArtistsRaw
                .split(",", " ")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .map { if (it.startsWith("@")) it else "@$it" }
                .distinct()
                .take(10)

            val createRes = repository.createPost(
                postId = postId,
                author = author,
                title = title,
                description = description,
                mediaType = selection.mediaType,
                mimeType = selection.mimeType,
                mediaUrl = mediaUrl,
                fileName = selection.fileName,
                fileSizeBytes = selection.fileSizeBytes,
                durationMs = selection.durationMs,
                videoAspectRatio = selection.videoAspectRatio,
                thumbnailData = thumbnailData,
                genre = genre,
                hashtags = hashtags,
                taggedArtists = taggedArtists
            )

            createRes.onSuccess {
                _uploadState.value = UploadProgressState(
                    isUploading = false,
                    progress = 1f,
                    completed = true
                )
                _actionMessage.value = "Drop published to BOOTH!"
            }.onFailure { err ->
                _uploadState.value = UploadProgressState(
                    isUploading = false,
                    progress = 0f,
                    error = err.localizedMessage ?: "Failed to publish drop"
                )
            }
        }
    }

    fun toggleLike(post: MediaPost, currentlyLiked: Boolean) {
        viewModelScope.launch {
            repository.toggleLike(post, currentlyLiked).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not update like"
            }
        }
    }

    fun addComment(postId: String, author: ArtistProfile, text: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val res = repository.addComment(postId, author, text)
            res.onSuccess {
                onDone(true)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to post comment"
                onDone(false)
            }
        }
    }

    fun deleteComment(postId: String, commentId: String) {
        viewModelScope.launch {
            repository.deleteComment(postId, commentId).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to delete comment"
            }
        }
    }

    fun toggleFollow(targetArtistId: String, currentlyFollowing: Boolean) {
        if (targetArtistId.isBlank() || targetArtistId == currentUserId) return
        viewModelScope.launch {
            repository.toggleFollow(targetArtistId, currentlyFollowing)
                .onSuccess {
                    _actionMessage.value = if (currentlyFollowing) "Unfollowed artist" else "Following artist"
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Could not update follow status"
                }
        }
    }

    fun deletePost(post: MediaPost) {
        viewModelScope.launch {
            if (_activePlayingPostId.value == post.id) {
                _activePlayingPostId.value = null
            }
            repository.deletePost(post).onSuccess {
                _actionMessage.value = "Upload deleted"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to delete upload"
            }
        }
    }

    /**
     * Ranks uploads for the Home feed using likes, upload recency (time-decay + freshness boost),
     * and user relevance (followed artists, creators whose work you liked, matching genres & city).
     */
    fun rankRelevantPosts(
        posts: List<MediaPost>,
        currentArtist: ArtistProfile,
        followingIds: Set<String>,
        likedPostIds: Set<String>
    ): List<MediaPost> {
        val nowSec = System.currentTimeMillis() / 1000.0
        val likedAuthors = posts.filter { it.id in likedPostIds }.map { it.authorId }.toSet()
        val preferredGenres = currentArtist.preferredGenres.map { it.lowercase() }.toSet()
        val currentCity = currentArtist.city.trim().lowercase()

        return posts.sortedWith(
            compareByDescending<MediaPost> { post ->
                val createdSec = (post.createdAt?.seconds ?: (nowSec.toLong() - 60L)).toDouble()
                val ageHours = ((nowSec - createdSec) / 3600.0).coerceAtLeast(0.05)

                // Likes & conversation drive engagement; recent uploads decay gently over 18h+
                val engagement = (post.likesCount * 3.0) + (post.commentsCount * 1.5) + 1.5
                val recencyMultiplier = 1.0 / (ageHours + 2.0).pow(0.85)
                val freshnessBonus = when {
                    ageHours <= 3.0 -> 4.0
                    ageHours <= 24.0 -> 2.2
                    ageHours <= 72.0 -> 1.0
                    else -> 0.0
                }

                // Multi-user & profile relevance signals
                var affinityBonus = 0.0
                if (post.authorId in followingIds) affinityBonus += 4.5
                if (post.authorId in likedAuthors) affinityBonus += 2.0
                if (post.genre.lowercase() in preferredGenres) affinityBonus += 2.5
                if (currentCity.isNotEmpty() && post.authorCity.trim().lowercase() == currentCity) {
                    affinityBonus += 1.5
                }
                if (post.taggedArtists.any { it.removePrefix("@").equals(currentArtist.username, ignoreCase = true) }) {
                    affinityBonus += 3.5
                }

                (engagement * recencyMultiplier * 10.0) + freshnessBonus + affinityBonus
            }.thenByDescending { it.createdAt?.seconds ?: 0L }
        )
    }

    /**
     * Ranks relevant artists for the Home horizontal strip based on received likes,
     * most recent drop timing, follow relationship, shared genres, and city.
     */
    fun rankRelevantArtists(
        artists: List<ArtistProfile>,
        posts: List<MediaPost>,
        currentArtist: ArtistProfile,
        followingIds: Set<String>
    ): List<ArtistProfile> {
        val nowSec = System.currentTimeMillis() / 1000.0
        val postsByAuthor = posts.groupBy { it.authorId }
        val preferredGenres = currentArtist.preferredGenres.map { it.lowercase() }.toSet()
        val currentCity = currentArtist.city.trim().lowercase()

        return artists
            .filter { it.userId != currentArtist.userId }
            .sortedByDescending { artist ->
                val authorPosts = postsByAuthor[artist.userId].orEmpty()
                val totalLikes = maxOf(
                    artist.totalLikesReceived,
                    authorPosts.sumOf { it.likesCount }
                )
                val latestPostSec = authorPosts.maxOfOrNull { it.createdAt?.seconds ?: 0L } ?: 0L
                val recencyScore = if (latestPostSec > 0L) {
                    val ageHours = ((nowSec - latestPostSec.toDouble()) / 3600.0).coerceAtLeast(0.1)
                    12.0 / (ageHours + 2.0).pow(0.75)
                } else 0.0

                val sharedGenres = artist.preferredGenres.count { it.lowercase() in preferredGenres }
                val followBonus = if (artist.userId in followingIds) 5.0 else 0.0
                val cityBonus = if (currentCity.isNotEmpty() && artist.city.trim().lowercase() == currentCity) 2.5 else 0.0

                (totalLikes * 2.2) + (artist.followersCount * 1.5) + recencyScore + (sharedGenres * 2.5) + followBonus + cityBonus
            }
    }
}
