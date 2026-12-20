package com.example.domain

import com.example.data.model.ArtistProfile
import com.example.data.model.CommunityPost
import com.example.data.model.DropVote
import com.example.data.model.MediaPost
import com.example.data.model.StructuredFeedback
import kotlin.math.roundToInt

/**
 * Rule-based Booth Potential Score breakdown.
 * Never claims guaranteed virality — strictly separates community subjective feedback
 * from observable listener actions and surfaces contributor count & sample-size confidence.
 */
data class BoothPotentialScore(
    val audienceAppeal: Int,       // 0..100 (subjective ratings + like ratio)
    val replayInterest: Int,       // 0..100 (subjective replay rating + save rate)
    val hookRetention: Int,        // 0..100 (subjective hook rating)
    val productionFeedback: Int,   // 0..100 (subjective production rating)
    val lyricalImpact: Int,        // 0..100 (subjective lyrics rating)
    val shareIntent: Int,          // 0..100 (saves + comments + "Save to Playlist" intent)
    val overallPotentialScore: Int,// 0..100 weighted composite
    val reviewerCount: Int,
    val totalPlays: Long,
    val totalLikes: Long,
    val totalSaves: Long,
    val sampleSizeLabel: String,
    val insights: List<String>,
    val isLowSample: Boolean
)

data class TastemakerBadge(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean
)

data class TastemakerProfile(
    val score: Int,
    val tier: String,
    val badges: List<TastemakerBadge>
)

data class DropStanding(
    val post: MediaPost,
    val weightedScore: Double,
    val rawVotes: Int,
    val feedbackCount: Int,
    val avgRating: Double
)

object BoothPotentialScoreEngine {

    fun calculate(
        posts: List<MediaPost>,
        feedbackList: List<StructuredFeedback>
    ): BoothPotentialScore {
        val totalPlays = posts.sumOf { it.playsCount }
        val totalLikes = posts.sumOf { it.likesCount }
        val totalSaves = posts.sumOf { it.savesCount }
        val totalComments = posts.sumOf { it.commentsCount }
        val reviewerCount = feedbackList.size

        if (posts.isEmpty() && reviewerCount == 0) {
            return BoothPotentialScore(
                audienceAppeal = 0,
                replayInterest = 0,
                hookRetention = 0,
                productionFeedback = 0,
                lyricalImpact = 0,
                shareIntent = 0,
                overallPotentialScore = 0,
                reviewerCount = 0,
                totalPlays = 0,
                totalLikes = 0,
                totalSaves = 0,
                sampleSizeLabel = "No drops or reviews yet",
                insights = listOf("Publish an unreleased demo or track to start gathering real community feedback."),
                isLowSample = true
            )
        }

        val hasRatings = reviewerCount > 0
        val avgAppeal = if (hasRatings) feedbackList.map { it.overallAppeal }.average() else 0.0
        val avgHook = if (hasRatings) feedbackList.map { it.hookQuality }.average() else 0.0
        val avgProd = if (hasRatings) feedbackList.map { it.production }.average() else 0.0
        val avgLyrics = if (hasRatings) feedbackList.map { it.lyrics }.average() else 0.0
        val avgReplay = if (hasRatings) feedbackList.map { it.replayInterest }.average() else 0.0

        val saveIntentCount = feedbackList.count {
            it.listeningPreference == "Save to Playlist" || it.listeningPreference == "Heavy Rotation"
        }

        val behaviorBase = (totalLikes * 6 + totalSaves * 10 + totalComments * 5 + totalPlays * 2).toDouble()
        val behaviorScore = ((behaviorBase / (posts.size.coerceAtLeast(1) * 35.0)) * 100.0)
            .coerceIn(0.0, 100.0)

        val audienceAppeal = if (hasRatings) {
            (((avgAppeal / 5.0) * 100.0) * 0.72 + behaviorScore * 0.28).roundToInt().coerceIn(0, 100)
        } else {
            (behaviorScore * 0.85).roundToInt().coerceIn(0, 100)
        }

        val replayInterest = if (hasRatings) {
            val saveRatio = if (totalPlays > 0) (totalSaves.toDouble() / totalPlays.toDouble()).coerceAtMost(1.0) * 100.0 else behaviorScore * 0.6
            (((avgReplay / 5.0) * 100.0) * 0.75 + saveRatio * 0.25).roundToInt().coerceIn(0, 100)
        } else {
            (behaviorScore * 0.7).roundToInt().coerceIn(0, 100)
        }

        val hookRetention = if (hasRatings) ((avgHook / 5.0) * 100.0).roundToInt().coerceIn(0, 100) else 0
        val productionFeedback = if (hasRatings) ((avgProd / 5.0) * 100.0).roundToInt().coerceIn(0, 100) else 0
        val lyricalImpact = if (hasRatings) ((avgLyrics / 5.0) * 100.0).roundToInt().coerceIn(0, 100) else 0

        val shareIntent = if (hasRatings) {
            val intentPct = (saveIntentCount.toDouble() / reviewerCount.toDouble()) * 100.0
            (intentPct * 0.65 + behaviorScore * 0.35).roundToInt().coerceIn(0, 100)
        } else {
            val saveBoost = ((totalSaves * 14 + totalComments * 8).toDouble() / (posts.size.coerceAtLeast(1) * 40.0) * 100.0)
            saveBoost.roundToInt().coerceIn(0, 100)
        }

        val overall = if (hasRatings) {
            (
                audienceAppeal * 0.24 +
                    replayInterest * 0.20 +
                    hookRetention * 0.16 +
                    productionFeedback * 0.15 +
                    lyricalImpact * 0.13 +
                    shareIntent * 0.12
                ).roundToInt().coerceIn(0, 100)
        } else {
            behaviorScore.roundToInt().coerceIn(0, 100)
        }

        val isLowSample = reviewerCount < 3
        val sampleLabel = when {
            reviewerCount == 0 -> "Behavior-only signal (0 structured reviews)"
            reviewerCount < 3 -> "Early sample • $reviewerCount structured ${if (reviewerCount == 1) "review" else "reviews"}"
            reviewerCount < 10 -> "Growing sample • $reviewerCount structured reviews"
            else -> "Strong community sample • $reviewerCount reviews"
        }

        val insights = buildList {
            if (!hasRatings) {
                add("No structured listener reviews yet — share a track in Community rooms to gather hook, mix, and lyric ratings.")
            } else {
                val metrics = listOf(
                    "Hook quality" to hookRetention,
                    "Production & mix" to productionFeedback,
                    "Lyrical impact" to lyricalImpact,
                    "Replay interest" to replayInterest
                ).sortedByDescending { it.second }
                add("Strongest subjective signal: ${metrics.first().first} (${metrics.first().second}/100).")
                if (metrics.last().second < 70) {
                    add("Best opportunity to sharpen before full release: ${metrics.last().first} (${metrics.last().second}/100).")
                }
                if (saveIntentCount > 0) {
                    add("$saveIntentCount of $reviewerCount reviewers said they would save or replay this work.")
                }
            }
            if (isLowSample) {
                add("Treat this score as an early directional check — gather more listener reviews for steadier signal.")
            }
        }

        return BoothPotentialScore(
            audienceAppeal = audienceAppeal,
            replayInterest = replayInterest,
            hookRetention = hookRetention,
            productionFeedback = productionFeedback,
            lyricalImpact = lyricalImpact,
            shareIntent = shareIntent,
            overallPotentialScore = overall,
            reviewerCount = reviewerCount,
            totalPlays = totalPlays,
            totalLikes = totalLikes,
            totalSaves = totalSaves,
            sampleSizeLabel = sampleLabel,
            insights = insights,
            isLowSample = isLowSample
        )
    }
}

object TastemakerEngine {
    fun evaluate(
        artist: ArtistProfile,
        likedPostsCount: Int,
        savedPostsCount: Int,
        communityPostsCount: Int,
        followingCount: Int,
        reviewsWrittenCount: Int
    ): TastemakerProfile {
        val rawScore =
            (likedPostsCount * 4) +
                (savedPostsCount * 8) +
                (communityPostsCount * 12) +
                (followingCount * 5) +
                (reviewsWrittenCount * 20) +
                (artist.uploadsCount.toInt() * 6)

        val tier = when {
            rawScore >= 250 -> "Curator"
            rawScore >= 120 -> "Scout"
            rawScore >= 50 -> "Insider"
            else -> "Listener"
        }

        val badges = listOf(
            TastemakerBadge(
                id = "early_discoverer",
                title = "Early Discoverer",
                description = "Follows artists & likes emerging drops",
                unlocked = followingCount >= 1 || likedPostsCount >= 2
            ),
            TastemakerBadge(
                id = "hidden_gem_finder",
                title = "Hidden Gem Finder",
                description = "Saves standout underground tracks",
                unlocked = savedPostsCount >= 1
            ),
            TastemakerBadge(
                id = "community_contributor",
                title = "Community Contributor",
                description = "Starts discussions inside genre rooms",
                unlocked = communityPostsCount >= 1
            ),
            TastemakerBadge(
                id = "top_reviewer",
                title = "Top Reviewer",
                description = "Submits structured listener feedback",
                unlocked = reviewsWrittenCount >= 1
            )
        )

        return TastemakerProfile(
            score = rawScore,
            tier = tier,
            badges = badges
        )
    }
}

object DropRankingEngine {
    /**
     * Ranks tracks for an edition of The Drop using both genuine engagement
     * (feedback quality, saves, comments, likes) and category votes so raw vote spam
     * cannot dominate alone.
     */
    fun rank(
        posts: List<MediaPost>,
        votesByPost: Map<String, List<DropVote>>,
        feedbackByPost: Map<String, List<StructuredFeedback>>,
        categoryFilter: String
    ): List<DropStanding> {
        return posts.map { post ->
            val allVotes = votesByPost[post.id].orEmpty()
            val categoryVotes = allVotes.count {
                categoryFilter == "All" || it.category.equals(categoryFilter, ignoreCase = true)
            }
            val feedback = feedbackByPost[post.id].orEmpty()
            val avgRating = if (feedback.isNotEmpty()) {
                feedback.map {
                    (it.overallAppeal + it.hookQuality + it.production + it.lyrics + it.replayInterest) / 5.0
                }.average()
            } else 0.0

            val weightedScore =
                (categoryVotes * 3.0) +
                    (avgRating * feedback.size.coerceAtLeast(1) * 1.6) +
                    (post.savesCount * 2.4) +
                    (post.commentsCount * 1.2) +
                    (post.likesCount * 1.0)

            DropStanding(
                post = post,
                weightedScore = weightedScore,
                rawVotes = categoryVotes,
                feedbackCount = feedback.size,
                avgRating = avgRating
            )
        }.sortedByDescending { it.weightedScore }
    }
}
