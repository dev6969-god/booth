package com.example.data.remote

import com.example.data.model.ArtistProfile
import com.example.data.model.BoothConstants
import com.example.data.model.CommunityPost
import com.example.data.model.CommunityReply
import com.example.data.model.DropVote
import com.example.data.model.MediaPost
import com.example.data.model.StructuredFeedback
import com.example.data.model.UserPlaylist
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

/**
 * Modular repository extension for BOOTH v2 features:
 * saved tracks, playlists, structured listener feedback, The Drop voting,
 * Community genre rooms, play counts, YouTube profile links, and content/copyright reports.
 */
class BoothCommunityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google.")

    private fun unwrap(error: Throwable, op: OperationType, path: String, expectedUid: String): Throwable {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        val ex = fsError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(ex, op, path)
        }
        return fsError ?: error
    }

    // --- Saved Tracks ---
    fun observeSavedPostIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/savedPosts"
        emitAll(
            db.collection("users").document(uid).collection("savedPosts")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { throw unwrap(it, OperationType.LIST, path, uid) }
        )
    }

    suspend fun toggleSavePost(post: MediaPost, currentlySaved: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid}/savedPosts/${post.id}"
        return try {
            val uid = requireUserId()
            val savedRef = db.collection("users").document(uid).collection("savedPosts").document(post.id)
            val postRef = db.collection("posts").document(post.id)
            docPath = savedRef.path
            val batch = db.batch()
            if (currentlySaved) {
                batch.delete(savedRef)
                if (post.savesCount > 0L && post.visibility in listOf("PUBLIC", "COMMUNITY")) {
                    batch.update(
                        postRef,
                        mapOf("savesCount" to FieldValue.increment(-1L), "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
            } else {
                batch.set(
                    savedRef,
                    mapOf("userId" to uid, "postId" to post.id, "createdAt" to FieldValue.serverTimestamp())
                )
                if (post.visibility in listOf("PUBLIC", "COMMUNITY")) {
                    batch.update(
                        postRef,
                        mapOf("savesCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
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

    suspend fun recordPlay(post: MediaPost): Result<Unit> {
        if (post.visibility !in listOf("PUBLIC", "COMMUNITY")) return Result.success(Unit)
        return try {
            requireUserId()
            db.collection("posts").document(post.id)
                .update(
                    mapOf(
                        "playsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    // --- Playlists ---
    fun observePlaylists(userId: String): Flow<List<UserPlaylist>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/playlists"
        emitAll(
            db.collection("users").document(uid).collection("playlists")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserPlaylist::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { throw unwrap(it, OperationType.LIST, path, uid) }
        )
    }

    suspend fun createPlaylist(name: String, description: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid}/playlists"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            require(cleanName.length in 1..60) { "Playlist name must be 1–60 characters" }
            val ref = db.collection("users").document(uid).collection("playlists").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "ownerId" to uid,
                    "name" to cleanName,
                    "description" to description.trim().take(200),
                    "postIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleTrackInPlaylist(playlist: UserPlaylist, postId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid}/playlists/${playlist.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("playlists").document(playlist.id)
            docPath = ref.path
            val updated = if (postId in playlist.postIds) {
                playlist.postIds - postId
            } else {
                (playlist.postIds + postId).distinct().take(100)
            }
            ref.update(
                mapOf(
                    "postIds" to updated,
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

    suspend fun deletePlaylist(playlistId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("playlists").document(playlistId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Structured Feedback ---
    fun observePostFeedback(postId: String): Flow<List<StructuredFeedback>> = flow {
        val uid = requireUserId()
        val path = "posts/$postId/feedback"
        emitAll(
            db.collection("posts").document(postId).collection("feedback")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StructuredFeedback::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { throw unwrap(it, OperationType.LIST, path, uid) }
        )
    }

    suspend fun submitFeedback(
        post: MediaPost,
        reviewer: ArtistProfile,
        overallAppeal: Int,
        hookQuality: Int,
        production: Int,
        lyrics: Int,
        replayInterest: Int,
        listeningPreference: String,
        comment: String
    ): Result<Unit> {
        var docPath = "posts/${post.id}/feedback/${reviewer.userId}"
        return try {
            val uid = requireUserId()
            check(reviewer.userId == uid)
            val feedbackRef = db.collection("posts").document(post.id).collection("feedback").document(uid)
            docPath = feedbackRef.path
            val existing = feedbackRef.get().await()
            val postRef = db.collection("posts").document(post.id)

            val batch = db.batch()
            if (existing.exists()) {
                batch.update(
                    feedbackRef,
                    mapOf(
                        "reviewerUsername" to reviewer.username,
                        "reviewerName" to reviewer.artistName,
                        "overallAppeal" to overallAppeal.coerceIn(1, 5),
                        "hookQuality" to hookQuality.coerceIn(1, 5),
                        "production" to production.coerceIn(1, 5),
                        "lyrics" to lyrics.coerceIn(1, 5),
                        "replayInterest" to replayInterest.coerceIn(1, 5),
                        "listeningPreference" to listeningPreference.take(40),
                        "comment" to comment.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    feedbackRef,
                    mapOf(
                        "postId" to post.id,
                        "reviewerId" to uid,
                        "reviewerUsername" to reviewer.username,
                        "reviewerName" to reviewer.artistName,
                        "overallAppeal" to overallAppeal.coerceIn(1, 5),
                        "hookQuality" to hookQuality.coerceIn(1, 5),
                        "production" to production.coerceIn(1, 5),
                        "lyrics" to lyrics.coerceIn(1, 5),
                        "replayInterest" to replayInterest.coerceIn(1, 5),
                        "listeningPreference" to listeningPreference.take(40),
                        "comment" to comment.trim().take(500),
                        "visibility" to "PUBLIC",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (post.visibility in listOf("PUBLIC", "COMMUNITY")) {
                    batch.update(
                        postRef,
                        mapOf("feedbackCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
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

    // --- The Drop Voting ---
    fun observePostDropVotes(postId: String): Flow<List<DropVote>> = flow {
        val uid = requireUserId()
        val path = "posts/$postId/dropVotes"
        emitAll(
            db.collection("posts").document(postId).collection("dropVotes")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DropVote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { throw unwrap(it, OperationType.LIST, path, uid) }
        )
    }

    suspend fun castDropVote(postId: String, category: String, editionId: String = BoothConstants.CURRENT_DROP_EDITION_ID): Result<Unit> {
        var docPath = "posts/$postId/dropVotes/${auth.currentUser?.uid}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("posts").document(postId).collection("dropVotes").document(uid)
            docPath = ref.path
            val existing = ref.get().await()
            if (existing.exists() && existing.getString("category") == category) {
                ref.delete().await()
            } else if (existing.exists()) {
                ref.update(
                    mapOf(
                        "category" to category.take(50),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "postId" to postId,
                        "voterId" to uid,
                        "editionId" to editionId,
                        "category" to category.take(50),
                        "visibility" to "PUBLIC",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Community Rooms ---
    fun observeCommunityPosts(): Flow<List<CommunityPost>> = flow {
        val uid = requireUserId()
        val path = "communityPosts"
        emitAll(
            db.collection("communityPosts")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { throw unwrap(it, OperationType.LIST, path, uid) }
        )
    }

    fun observeLikedCommunityPostIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/likedCommunityPosts"
        emitAll(
            db.collection("users").document(uid).collection("likedCommunityPosts")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { throw unwrap(it, OperationType.LIST, path, uid) }
        )
    }

    suspend fun createCommunityPost(
        author: ArtistProfile,
        room: String,
        text: String,
        attachedPost: MediaPost? = null
    ): Result<Unit> {
        var docPath = "communityPosts"
        return try {
            val uid = requireUserId()
            check(author.userId == uid)
            val cleanText = text.trim()
            require(cleanText.length in 1..800) { "Post must be 1–800 characters" }
            val ref = db.collection("communityPosts").document()
            docPath = ref.path
            val payload = mapOf(
                "authorId" to uid,
                "authorUsername" to author.username,
                "authorName" to author.artistName,
                "authorAvatarData" to author.avatarData?.takeIf { it.isNotBlank() },
                "room" to room.take(50),
                "text" to cleanText,
                "attachedPostId" to attachedPost?.id,
                "attachedPostTitle" to attachedPost?.title?.take(100),
                "attachedPostGenre" to attachedPost?.genre?.take(40),
                "attachedPostMediaType" to attachedPost?.mediaType,
                "visibility" to "PUBLIC",
                "likesCount" to 0L,
                "repliesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleLikeCommunityPost(post: CommunityPost, currentlyLiked: Boolean): Result<Unit> {
        var docPath = "communityPosts/${post.id}"
        return try {
            val uid = requireUserId()
            val postRef = db.collection("communityPosts").document(post.id)
            val likeRef = postRef.collection("likes").document(uid)
            val indexRef = db.collection("users").document(uid).collection("likedCommunityPosts").document(post.id)
            docPath = likeRef.path
            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                batch.delete(indexRef)
                if (post.likesCount > 0L) {
                    batch.update(
                        postRef,
                        mapOf("likesCount" to FieldValue.increment(-1L), "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
            } else {
                val payload = mapOf("userId" to uid, "postId" to post.id, "createdAt" to FieldValue.serverTimestamp())
                batch.set(likeRef, payload)
                batch.set(indexRef, payload)
                batch.update(
                    postRef,
                    mapOf("likesCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                )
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

    suspend fun deleteCommunityPost(post: CommunityPost): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(post.authorId == uid)
            db.collection("communityPosts").document(post.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeCommunityReplies(communityPostId: String): Flow<List<CommunityReply>> = flow {
        val uid = requireUserId()
        val path = "communityPosts/$communityPostId/replies"
        emitAll(
            db.collection("communityPosts").document(communityPostId).collection("replies")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityReply::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { throw unwrap(it, OperationType.LIST, path, uid) }
        )
    }

    suspend fun addCommunityReply(communityPostId: String, author: ArtistProfile, text: String): Result<Unit> {
        var docPath = "communityPosts/$communityPostId/replies"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim()
            require(cleanText.length in 1..400) { "Reply must be 1–400 characters" }
            val postRef = db.collection("communityPosts").document(communityPostId)
            val replyRef = postRef.collection("replies").document()
            docPath = replyRef.path
            val payload = mapOf(
                "communityPostId" to communityPostId,
                "authorId" to uid,
                "authorUsername" to author.username,
                "authorName" to author.artistName,
                "authorAvatarData" to author.avatarData?.takeIf { it.isNotBlank() },
                "text" to cleanText,
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            val batch = db.batch()
            batch.set(replyRef, payload)
            batch.update(
                postRef,
                mapOf("repliesCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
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

    // --- Reports / Copyright Complaints ---
    suspend fun submitReport(
        targetType: String,
        targetId: String,
        reason: String,
        details: String
    ): Result<Unit> {
        var docPath = "reports"
        return try {
            val uid = requireUserId()
            val ref = db.collection("reports").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId.take(128),
                    "reason" to reason,
                    "details" to details.trim().take(800),
                    "status" to "SUBMITTED",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
