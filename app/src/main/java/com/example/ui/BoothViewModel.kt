package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ArtistProfile
import com.example.data.model.BoothConstants
import com.example.data.model.CommunityPost
import com.example.data.model.CommunityReply
import com.example.data.model.DropVote
import com.example.data.model.MediaPost
import com.example.data.model.PostComment
import com.example.data.model.StructuredFeedback
import com.example.data.model.UserPlaylist
import com.example.data.remote.BoothCommunityRepository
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
import kotlinx.coroutines.flow.combine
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
    private val communityRepository: BoothCommunityRepository,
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

    private fun <T> Flow<T>.safeOrDefault(defaultValue: T): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(defaultValue)
        }

    val currentArtistState: StateFlow<UiState<ArtistProfile?>> =
        repository.observeArtistProfile(currentUserId)
            .toUiStateFlow("BoothVM_Artist", "Failed to load your artist profile")

    // Merges PUBLIC and COMMUNITY posts cleanly without requiring composite indexes
    val publicPostsState: StateFlow<UiState<List<MediaPost>>> =
        combine(
            repository.observePublicPosts().safeOrDefault(emptyList()),
            repository.observeCommunityExclusivePosts().safeOrDefault(emptyList())
        ) { publicList, communityList ->
            (publicList + communityList)
                .distinctBy { it.id }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }.toUiStateFlow("BoothVM_Feed", "Failed to load feed")

    val discoverableArtistsState: StateFlow<UiState<List<ArtistProfile>>> =
        repository.observeDiscoverableArtists()
            .toUiStateFlow("BoothVM_Artists", "Failed to load artists")

    val nearbyArtistsState: StateFlow<UiState<List<ArtistProfile>>> =
        repository.observeNearbyArtists()
            .toUiStateFlow("BoothVM_Nearby", "Failed to load nearby artists")

    val communityPostsState: StateFlow<UiState<List<CommunityPost>>> =
        communityRepository.observeCommunityPosts()
            .toUiStateFlow("BoothVM_Community", "Failed to load community discussions")

    val likedPostIdsState: StateFlow<Set<String>> =
        repository.observeLikedPostIds(currentUserId)
            .safeOrDefault(emptySet())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val savedPostIdsState: StateFlow<Set<String>> =
        communityRepository.observeSavedPostIds(currentUserId)
            .safeOrDefault(emptySet())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val likedCommunityPostIdsState: StateFlow<Set<String>> =
        communityRepository.observeLikedCommunityPostIds(currentUserId)
            .safeOrDefault(emptySet())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val playlistsState: StateFlow<List<UserPlaylist>> =
        communityRepository.observePlaylists(currentUserId)
            .safeOrDefault(emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val followingIdsState: StateFlow<Set<String>> =
        repository.observeFollowingIds(currentUserId)
            .safeOrDefault(emptySet())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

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
        repository.observeMyPosts(currentUserId).safeOrDefault(emptyList())

    fun observeArtistProfile(artistId: String): Flow<ArtistProfile?> =
        repository.observeArtistProfile(artistId).safeOrDefault(null)

    fun observeArtistPublicPosts(artistId: String): Flow<List<MediaPost>> =
        repository.observeArtistPublicPosts(artistId).safeOrDefault(emptyList())

    fun observeComments(postId: String): Flow<List<PostComment>> =
        repository.observePostComments(postId).safeOrDefault(emptyList())

    fun observePostFeedback(postId: String): Flow<List<StructuredFeedback>> =
        communityRepository.observePostFeedback(postId).safeOrDefault(emptyList())

    fun observePostDropVotes(postId: String): Flow<List<DropVote>> =
        communityRepository.observePostDropVotes(postId).safeOrDefault(emptyList())

    fun observeCommunityReplies(communityPostId: String): Flow<List<CommunityReply>> =
        communityRepository.observeCommunityReplies(communityPostId).safeOrDefault(emptyList())

    fun saveArtistProfile(
        username: String,
        artistName: String,
        bio: String,
        city: String,
        category: String,
        accountType: String = ArtistProfile.ACCOUNT_TYPE_ARTIST,
        preferredGenres: List<String>,
        avatarData: String?,
        coverArtData: String? = null,
        youtubeLinks: List<String> = emptyList(),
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
                accountType = accountType,
                preferredGenres = preferredGenres,
                avatarData = avatarData,
                coverArtData = coverArtData,
                youtubeLinks = youtubeLinks,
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
            repository.toggleMapVisibility(visible)
                .onSuccess {
                    _actionMessage.value = if (visible) {
                        "You are now visible on the Nearby Artists map"
                    } else {
                        "You opted out of Nearby map visibility"
                    }
                }
                .onFailure { err ->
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
        trackType: String = MediaPost.TRACK_TYPE_UNRELEASED,
        visibility: String = MediaPost.VISIBILITY_PUBLIC,
        feedbackPreferences: List<String> = emptyList(),
        rightsConfirmed: Boolean = true,
        submitToTheDrop: Boolean = false,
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
                onProgress = { p -> _uploadState.value = _uploadState.value.copy(progress = p) }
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
                trackType = trackType,
                mimeType = selection.mimeType,
                mediaUrl = mediaUrl,
                fileName = selection.fileName,
                fileSizeBytes = selection.fileSizeBytes,
                durationMs = selection.durationMs,
                videoAspectRatio = selection.videoAspectRatio,
                thumbnailData = thumbnailData,
                genre = genre,
                hashtags = hashtags,
                taggedArtists = taggedArtists,
                visibility = visibility,
                feedbackPreferences = feedbackPreferences,
                rightsConfirmed = rightsConfirmed,
                editionId = if (submitToTheDrop && visibility != MediaPost.VISIBILITY_PRIVATE) {
                    BoothConstants.CURRENT_DROP_EDITION_ID
                } else null
            )

            createRes.onSuccess {
                _uploadState.value = UploadProgressState(isUploading = false, progress = 1f, completed = true)
                _actionMessage.value = if (visibility == MediaPost.VISIBILITY_PRIVATE) {
                    "Private testing track saved to your Booth!"
                } else {
                    "Drop published to BOOTH!"
                }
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

    fun toggleSave(post: MediaPost, currentlySaved: Boolean) {
        viewModelScope.launch {
            communityRepository.toggleSavePost(post, currentlySaved)
                .onSuccess {
                    _actionMessage.value = if (currentlySaved) "Removed from Saved Tracks" else "Saved to your Booth"
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Could not update saved state"
                }
        }
    }

    fun recordPlay(post: MediaPost) {
        viewModelScope.launch {
            communityRepository.recordPlay(post)
        }
    }

    fun createPlaylist(name: String, description: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            communityRepository.createPlaylist(name, description)
                .onSuccess {
                    _actionMessage.value = "Playlist created"
                    onDone(true)
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Could not create playlist"
                    onDone(false)
                }
        }
    }

    fun toggleTrackInPlaylist(playlist: UserPlaylist, postId: String) {
        viewModelScope.launch {
            val adding = postId !in playlist.postIds
            communityRepository.toggleTrackInPlaylist(playlist, postId)
                .onSuccess {
                    _actionMessage.value = if (adding) "Added to ${playlist.name}" else "Removed from ${playlist.name}"
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Could not update playlist"
                }
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            communityRepository.deletePlaylist(playlistId)
                .onSuccess { _actionMessage.value = "Playlist deleted" }
        }
    }

    fun submitFeedback(
        post: MediaPost,
        reviewer: ArtistProfile,
        overallAppeal: Int,
        hookQuality: Int,
        production: Int,
        lyrics: Int,
        replayInterest: Int,
        listeningPreference: String,
        comment: String,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            communityRepository.submitFeedback(
                post = post,
                reviewer = reviewer,
                overallAppeal = overallAppeal,
                hookQuality = hookQuality,
                production = production,
                lyrics = lyrics,
                replayInterest = replayInterest,
                listeningPreference = listeningPreference,
                comment = comment
            ).onSuccess {
                _actionMessage.value = "Structured feedback submitted!"
                onDone(true)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not submit feedback"
                onDone(false)
            }
        }
    }

    fun castDropVote(postId: String, category: String) {
        viewModelScope.launch {
            communityRepository.castDropVote(postId, category)
                .onSuccess { _actionMessage.value = "Vote updated for $category" }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Could not save vote" }
        }
    }

    fun createCommunityPost(
        author: ArtistProfile,
        room: String,
        text: String,
        attachedPost: MediaPost? = null,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            communityRepository.createCommunityPost(author, room, text, attachedPost)
                .onSuccess {
                    _actionMessage.value = "Posted to $room"
                    onDone(true)
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Could not publish discussion"
                    onDone(false)
                }
        }
    }

    fun toggleLikeCommunityPost(post: CommunityPost, currentlyLiked: Boolean) {
        viewModelScope.launch {
            communityRepository.toggleLikeCommunityPost(post, currentlyLiked)
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Could not update like" }
        }
    }

    fun addCommunityReply(communityPostId: String, author: ArtistProfile, text: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            communityRepository.addCommunityReply(communityPostId, author, text)
                .onSuccess { onDone(true) }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to post reply"
                    onDone(false)
                }
        }
    }

    fun deleteCommunityPost(post: CommunityPost) {
        viewModelScope.launch {
            communityRepository.deleteCommunityPost(post)
                .onSuccess { _actionMessage.value = "Discussion removed" }
        }
    }

    fun submitReport(
        targetType: String,
        targetId: String,
        reason: String,
        details: String,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            communityRepository.submitReport(targetType, targetId, reason, details)
                .onSuccess {
                    _actionMessage.value = "Report submitted for review. Thank you."
                    onDone(true)
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to submit report"
                    onDone(false)
                }
        }
    }

    fun addComment(postId: String, author: ArtistProfile, text: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            repository.addComment(postId, author, text)
                .onSuccess { onDone(true) }
                .onFailure { err ->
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
     * Ranks uploads using likes, saves, feedback, upload recency, and user relevance.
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

                val engagement = (post.likesCount * 3.0) +
                    (post.savesCount * 3.5) +
                    (post.feedbackCount * 4.0) +
                    (post.commentsCount * 1.5) + 1.5
                val recencyMultiplier = 1.0 / (ageHours + 2.0).pow(0.85)
                val freshnessBonus = when {
                    ageHours <= 3.0 -> 4.0
                    ageHours <= 24.0 -> 2.2
                    ageHours <= 72.0 -> 1.0
                    else -> 0.0
                }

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
     * Hidden Gems surfaces high quality/engagement-to-exposure emerging tracks.
     */
    fun findHiddenGems(posts: List<MediaPost>): List<MediaPost> =
        posts.filter { it.likesCount <= 25L }
            .sortedByDescending { post ->
                val qualityRatio = (post.savesCount * 3.0 + post.feedbackCount * 4.0 + post.commentsCount * 2.0) /
                    (post.likesCount + 1.0)
                qualityRatio + (if (post.trackType in listOf(MediaPost.TRACK_TYPE_UNRELEASED, MediaPost.TRACK_TYPE_DEMO, MediaPost.TRACK_TYPE_EXPERIMENTAL)) 1.5 else 0.0)
            }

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
