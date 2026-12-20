package com.example.data.remote

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.data.model.ArtistProfile
import com.example.data.model.MediaPost
import com.example.data.model.PostComment
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.io.File

class BoothRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing BOOTH.")
    }

    private fun unwrapFirestoreFlowError(
        error: Throwable,
        op: OperationType,
        path: String,
        expectedUid: String
    ): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        return firestoreError ?: error
    }

    suspend fun ensureUserAccount(email: String?): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "email" to email?.take(160),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeArtistProfile(userId: String): Flow<ArtistProfile?> = flow {
        val uid = requireUserId()
        require(userId.isNotBlank()) { "Artist userId cannot be blank" }
        val path = "artists/$userId"
        emitAll(
            db.collection("artists").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            ArtistProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    throw unwrapFirestoreFlowError(error, OperationType.GET, path, uid)
                }
        )
    }

    fun observeDiscoverableArtists(): Flow<List<ArtistProfile>> = flow {
        val uid = requireUserId()
        val path = "artists"
        emitAll(
            db.collection("artists")
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ArtistProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    throw unwrapFirestoreFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeNearbyArtists(): Flow<List<ArtistProfile>> = flow {
        val uid = requireUserId()
        val path = "artists"
        emitAll(
            db.collection("artists")
                .whereEqualTo("mapVisible", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ArtistProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    throw unwrapFirestoreFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observePublicPosts(): Flow<List<MediaPost>> = flow {
        val uid = requireUserId()
        val path = "posts"
        emitAll(
            db.collection("posts")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        MediaPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    throw unwrapFirestoreFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeCommunityExclusivePosts(): Flow<List<MediaPost>> = flow {
        val uid = requireUserId()
        val path = "posts"
        emitAll(
            db.collection("posts")
                .whereEqualTo("visibility", MediaPost.VISIBILITY_COMMUNITY)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        MediaPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    throw unwrapFirestoreFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeMyPosts(userId: String): Flow<List<MediaPost>> = flow {
        val uid = requireUserId()
        val path = "posts"
        emitAll(
            db.collection("posts")
                .whereEqualTo("authorId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        MediaPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    throw unwrapFirestoreFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeArtistPublicPosts(artistId: String): Flow<List<MediaPost>> = flow {
        val uid = requireUserId()
        val path = "posts"
        emitAll(
            db.collection("posts")
                .whereEqualTo("authorId", artistId)
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        MediaPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    throw unwrapFirestoreFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeLikedPostIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user likedPosts listener." }
        val path = "users/$uid/likedPosts"
        emitAll(
            db.collection("users").document(uid).collection("likedPosts")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { error ->
                    throw unwrapFirestoreFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeFollowingIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user following listener." }
        val path = "users/$uid/following"
        emitAll(
            db.collection("users").document(uid).collection("following")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { error ->
                    throw unwrapFirestoreFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observePostComments(postId: String): Flow<List<PostComment>> = flow {
        val uid = requireUserId()
        require(postId.isNotBlank()) { "postId cannot be blank" }
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PostComment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    throw unwrapFirestoreFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    suspend fun saveArtistProfile(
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
        approximateLat: Double,
        approximateLng: Double,
        mapVisible: Boolean,
        discoverable: Boolean = true
    ): Result<Unit> {
        var docPath = "artists/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanUsername = username.trim().lowercase()
            val cleanArtistName = artistName.trim()
            val cleanBio = bio.trim()
            val cleanCity = city.trim()
            val cleanCategory = category.trim()
            val cleanAccountType = accountType.takeIf {
                it in listOf(
                    ArtistProfile.ACCOUNT_TYPE_LISTENER,
                    ArtistProfile.ACCOUNT_TYPE_ARTIST,
                    ArtistProfile.ACCOUNT_TYPE_PRODUCER,
                    ArtistProfile.ACCOUNT_TYPE_BOTH
                )
            } ?: ArtistProfile.ACCOUNT_TYPE_ARTIST
            val cleanGenres = preferredGenres.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(6)
            val cleanYoutubeLinks = youtubeLinks.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(5)

            require(cleanUsername.length in 3..30 && cleanUsername.matches(Regex("^[a-zA-Z0-9_.]+$"))) {
                "Username must be 3–30 characters (letters, numbers, _ or .)"
            }
            require(cleanArtistName.length in 1..50) { "Artist name must be 1–50 characters" }
            require(cleanBio.length <= 300) { "Bio must be 300 characters or fewer" }
            require(cleanCity.length in 1..80) { "City must be 1–80 characters" }
            require(cleanCategory.length in 1..40) { "Category must be 1–40 characters" }
            if (avatarData != null) {
                require(avatarData.length <= 180_000) { "Avatar image is too large" }
            }
            if (coverArtData != null) {
                require(coverArtData.length <= 200_000) { "Cover artwork is too large" }
            }

            val ref = db.collection("artists").document(uid)
            docPath = ref.path
            val existing = ref.get().await()

            if (!existing.exists()) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "username" to cleanUsername,
                    "artistName" to cleanArtistName,
                    "bio" to cleanBio,
                    "city" to cleanCity,
                    "category" to cleanCategory,
                    "accountType" to cleanAccountType,
                    "preferredGenres" to cleanGenres,
                    "avatarData" to avatarData?.takeIf { it.isNotBlank() },
                    "coverArtData" to coverArtData?.takeIf { it.isNotBlank() },
                    "youtubeLinks" to cleanYoutubeLinks,
                    "approximateLat" to approximateLat.coerceIn(-89.9, 89.9),
                    "approximateLng" to approximateLng.coerceIn(-179.9, 179.9),
                    "mapVisible" to mapVisible,
                    "discoverable" to discoverable,
                    "uploadsCount" to 0L,
                    "totalLikesReceived" to 0L,
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(createPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "username" to cleanUsername,
                    "artistName" to cleanArtistName,
                    "bio" to cleanBio,
                    "city" to cleanCity,
                    "category" to cleanCategory,
                    "accountType" to cleanAccountType,
                    "preferredGenres" to cleanGenres,
                    "youtubeLinks" to cleanYoutubeLinks,
                    "approximateLat" to approximateLat.coerceIn(-89.9, 89.9),
                    "approximateLng" to approximateLng.coerceIn(-179.9, 179.9),
                    "mapVisible" to mapVisible,
                    "discoverable" to discoverable,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!avatarData.isNullOrBlank()) {
                    updatePayload["avatarData"] = avatarData
                }
                if (!coverArtData.isNullOrBlank()) {
                    updatePayload["coverArtData"] = coverArtData
                }
                ref.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleMapVisibility(visible: Boolean): Result<Unit> {
        var docPath = "artists/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("artists").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "mapVisible" to visible,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun allocateNewPostId(): String = db.collection("posts").document().id

    suspend fun createPost(
        postId: String,
        author: ArtistProfile,
        title: String,
        description: String,
        mediaType: String,
        trackType: String = MediaPost.TRACK_TYPE_UNRELEASED,
        mimeType: String,
        mediaUrl: String,
        fileName: String,
        fileSizeBytes: Long,
        durationMs: Long,
        videoAspectRatio: Double?,
        thumbnailData: String?,
        genre: String,
        hashtags: List<String>,
        taggedArtists: List<String>,
        visibility: String = MediaPost.VISIBILITY_PUBLIC,
        feedbackPreferences: List<String> = emptyList(),
        rightsConfirmed: Boolean = true,
        editionId: String? = null
    ): Result<Unit> {
        var docPath = "posts/$postId"
        return try {
            val uid = requireUserId()
            check(author.userId == uid) { "Author profile mismatch" }
            val cleanTitle = title.trim()
            val cleanDescription = description.trim()
            val cleanGenre = genre.trim()
            val cleanTags = hashtags.map { it.trim().removePrefix("#") }.filter { it.isNotBlank() }.distinct().take(10)
            val cleanTagged = taggedArtists.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(10)
            val cleanVisibility = visibility.takeIf {
                it in listOf(
                    MediaPost.VISIBILITY_PUBLIC,
                    MediaPost.VISIBILITY_COMMUNITY,
                    MediaPost.VISIBILITY_PRIVATE
                )
            } ?: MediaPost.VISIBILITY_PUBLIC
            val cleanTrackType = trackType.takeIf {
                it in listOf(
                    MediaPost.TRACK_TYPE_UNRELEASED,
                    MediaPost.TRACK_TYPE_DEMO,
                    MediaPost.TRACK_TYPE_ALT_VERSION,
                    MediaPost.TRACK_TYPE_HOOK,
                    MediaPost.TRACK_TYPE_INSTRUMENTAL,
                    MediaPost.TRACK_TYPE_BEAT,
                    MediaPost.TRACK_TYPE_EXPERIMENTAL,
                    MediaPost.TRACK_TYPE_VIDEO
                )
            } ?: MediaPost.TRACK_TYPE_UNRELEASED
            val cleanFeedbackPrefs = feedbackPreferences.filter { it.isNotBlank() }.distinct().take(10)

            require(postId.isNotBlank()) { "postId cannot be blank" }
            require(cleanTitle.length in 1..100) { "Title must be 1–100 characters" }
            require(cleanDescription.length <= 500) { "Description must be 500 characters or fewer" }
            require(mediaType in listOf(MediaPost.MEDIA_TYPE_AUDIO, MediaPost.MEDIA_TYPE_VIDEO)) {
                "Unsupported media type"
            }
            require(mimeType in listOf("audio/mpeg", "audio/wav", "audio/x-wav", "video/mp4")) {
                "Unsupported media format"
            }
            require(fileSizeBytes in 1L..MediaPost.MAX_FILE_SIZE_BYTES) {
                "File size exceeds 50 MB limit"
            }
            require(durationMs in 1L..MediaPost.MAX_DURATION_MS) {
                "Media duration exceeds the 3-minute limit"
            }
            require(rightsConfirmed) { "Please confirm you own or have rights to upload this content." }
            if (videoAspectRatio != null) {
                require(videoAspectRatio in 0.3..3.0) { "Invalid video aspect ratio" }
            }
            if (thumbnailData != null) {
                require(thumbnailData.length <= 200_000) { "Thumbnail image is too large" }
            }

            val postRef = db.collection("posts").document(postId)
            docPath = postRef.path
            val artistRef = db.collection("artists").document(uid)

            val payload = mapOf(
                "authorId" to uid,
                "authorUsername" to author.username,
                "authorName" to author.artistName,
                "authorAvatarData" to author.avatarData?.takeIf { it.isNotBlank() },
                "authorCity" to author.city,
                "title" to cleanTitle,
                "description" to cleanDescription,
                "mediaType" to mediaType,
                "trackType" to cleanTrackType,
                "mimeType" to mimeType,
                "mediaUrl" to mediaUrl.take(1000),
                "fileName" to fileName.take(160),
                "fileSizeBytes" to fileSizeBytes,
                "durationMs" to durationMs,
                "videoAspectRatio" to videoAspectRatio,
                "thumbnailData" to thumbnailData?.takeIf { it.isNotBlank() },
                "genre" to cleanGenre,
                "hashtags" to cleanTags,
                "taggedArtists" to cleanTagged,
                "visibility" to cleanVisibility,
                "feedbackPreferences" to cleanFeedbackPrefs,
                "rightsConfirmed" to rightsConfirmed,
                "editionId" to editionId?.takeIf { it.isNotBlank() },
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "savesCount" to 0L,
                "feedbackCount" to 0L,
                "playsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(postRef, payload)
            batch.update(
                artistRef,
                mapOf(
                    "uploadsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePost(post: MediaPost): Result<Unit> {
        var docPath = "posts/${post.id}"
        return try {
            val uid = requireUserId()
            require(post.id.isNotBlank()) { "Post ID cannot be blank" }
            check(post.authorId == uid) { "Only the original uploader can delete this post" }

            val postRef = db.collection("posts").document(post.id)
            docPath = postRef.path
            val artistRef = db.collection("artists").document(uid)
            val artistSnap = artistRef.get().await()
            val currentUploads = artistSnap.getLong("uploadsCount") ?: 0L

            val batch = db.batch()
            batch.delete(postRef)
            if (currentUploads > 0L) {
                batch.update(
                    artistRef,
                    mapOf(
                        "uploadsCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

            // Remove local cached file if stored under app filesDir
            if (post.mediaUrl.startsWith("file://")) {
                runCatching {
                    Uri.parse(post.mediaUrl).path?.let { File(it).delete() }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(post: MediaPost, currentlyLiked: Boolean): Result<Unit> {
        var docPath = "posts/${post.id}"
        return try {
            val uid = requireUserId()
            require(post.id.isNotBlank()) { "Post ID cannot be blank" }

            val postRef = db.collection("posts").document(post.id)
            docPath = postRef.path
            val likeRef = postRef.collection("likes").document(uid)
            val userLikedRef = db.collection("users").document(uid).collection("likedPosts").document(post.id)
            val authorArtistRef = if (post.authorId.isNotBlank()) db.collection("artists").document(post.authorId) else null
            val authorSnap = authorArtistRef?.get()?.await()
            val authorDiscoverable = authorSnap?.exists() == true && (authorSnap.getBoolean("discoverable") == true)
            val currentAuthorLikes = authorSnap?.getLong("totalLikesReceived") ?: 0L

            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                batch.delete(userLikedRef)
                if (post.likesCount > 0L) {
                    batch.update(
                        postRef,
                        mapOf(
                            "likesCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (authorArtistRef != null && authorDiscoverable && currentAuthorLikes > 0L) {
                    batch.update(
                        authorArtistRef,
                        mapOf(
                            "totalLikesReceived" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            } else {
                val likePayload = mapOf(
                    "userId" to uid,
                    "postId" to post.id,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                batch.set(likeRef, likePayload)
                batch.set(userLikedRef, likePayload)
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (authorArtistRef != null && authorDiscoverable) {
                    batch.update(
                        authorArtistRef,
                        mapOf(
                            "totalLikesReceived" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(targetArtistId: String, currentlyFollowing: Boolean): Result<Unit> {
        var docPath = "artists/$targetArtistId/followers"
        return try {
            val uid = requireUserId()
            require(targetArtistId.isNotBlank() && targetArtistId != uid) { "Invalid artist to follow" }

            val userFollowingRef = db.collection("users").document(uid).collection("following").document(targetArtistId)
            val targetArtistRef = db.collection("artists").document(targetArtistId)
            val targetFollowerRef = targetArtistRef.collection("followers").document(uid)
            val myArtistRef = db.collection("artists").document(uid)
            docPath = targetFollowerRef.path

            val targetSnap = targetArtistRef.get().await()
            check(targetSnap.exists() && targetSnap.getBoolean("discoverable") == true) {
                "Artist profile is unavailable"
            }
            val currentFollowers = targetSnap.getLong("followersCount") ?: 0L
            val mySnap = myArtistRef.get().await()
            val myFollowing = mySnap.getLong("followingCount") ?: 0L

            val batch = db.batch()
            if (currentlyFollowing) {
                batch.delete(userFollowingRef)
                batch.delete(targetFollowerRef)
                if (currentFollowers > 0L) {
                    batch.update(
                        targetArtistRef,
                        mapOf(
                            "followersCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (mySnap.exists() && myFollowing > 0L) {
                    batch.update(
                        myArtistRef,
                        mapOf(
                            "followingCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            } else {
                val followPayload = mapOf(
                    "followerId" to uid,
                    "targetArtistId" to targetArtistId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                batch.set(userFollowingRef, followPayload)
                batch.set(targetFollowerRef, followPayload)
                batch.update(
                    targetArtistRef,
                    mapOf(
                        "followersCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (mySnap.exists()) {
                    batch.update(
                        myArtistRef,
                        mapOf(
                            "followingCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        postId: String,
        author: ArtistProfile,
        text: String
    ): Result<Unit> {
        var docPath = "posts/$postId/comments"
        return try {
            val uid = requireUserId()
            check(author.userId == uid) { "Author profile mismatch" }
            val cleanText = text.trim()
            require(postId.isNotBlank()) { "Post ID cannot be blank" }
            require(cleanText.length in 1..300) { "Comment must be 1–300 characters" }

            val postRef = db.collection("posts").document(postId)
            val commentRef = postRef.collection("comments").document()
            docPath = commentRef.path

            val payload = mapOf(
                "postId" to postId,
                "authorId" to uid,
                "authorUsername" to author.username,
                "authorName" to author.artistName,
                "authorAvatarData" to author.avatarData?.takeIf { it.isNotBlank() },
                "text" to cleanText,
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(commentRef, payload)
            batch.update(
                postRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(postId: String, commentId: String): Result<Unit> {
        var docPath = "posts/$postId/comments/$commentId"
        return try {
            requireUserId()
            require(postId.isNotBlank() && commentId.isNotBlank()) { "Invalid comment reference" }
            val postRef = db.collection("posts").document(postId)
            val commentRef = postRef.collection("comments").document(commentId)
            docPath = commentRef.path
            val postSnap = postRef.get().await()
            val commentsCount = postSnap.getLong("commentsCount") ?: 0L

            val batch = db.batch()
            batch.delete(commentRef)
            if (postSnap.exists() && commentsCount > 0L) {
                batch.update(
                    postRef,
                    mapOf(
                        "commentsCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
