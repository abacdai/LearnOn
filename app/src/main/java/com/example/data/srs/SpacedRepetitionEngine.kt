package com.example.data.srs

import com.example.data.model.Bucket
import com.example.data.model.StudyCardEntity
import java.util.concurrent.TimeUnit

enum class ReviewGrade {
    FORGOT_OR_TRAP,
    RECALLED_SLOW,
    DERIVED_CLEAN
}

data class BridgeSession(
    val bridge1Cards: List<StudyCardEntity>,
    val bridge2QuizCards: List<StudyCardEntity>,
    val topicLabel: String
)

object SpacedRepetitionEngine {
    private val DAY_MS = TimeUnit.DAYS.toMillis(1)

    fun nextSchedule(
        card: StudyCardEntity,
        grade: ReviewGrade,
        nowMs: Long = System.currentTimeMillis()
    ): StudyCardEntity {
        val (newBucket, newStage, days) = when (grade) {
            ReviewGrade.FORGOT_OR_TRAP -> Triple(Bucket.RED, 0, 1L)
            ReviewGrade.RECALLED_SLOW -> when (card.parsedBucket) {
                Bucket.RED -> if (card.intervalStage == 0) {
                    Triple(Bucket.RED, 1, 3L)
                } else {
                    Triple(Bucket.YELLOW, 0, 5L)
                }
                Bucket.YELLOW -> if (card.intervalStage == 0) {
                    Triple(Bucket.YELLOW, 1, 7L)
                } else {
                    Triple(Bucket.YELLOW, 1, 7L)
                }
                Bucket.GREEN -> Triple(Bucket.YELLOW, 0, 5L)
            }
            ReviewGrade.DERIVED_CLEAN -> when (card.parsedBucket) {
                Bucket.RED -> Triple(Bucket.YELLOW, 0, 5L)
                Bucket.YELLOW -> Triple(Bucket.GREEN, 0, 14L)
                Bucket.GREEN -> Triple(Bucket.GREEN, 1, 21L)
            }
        }

        return card.copy(
            bucket = newBucket.name,
            intervalStage = newStage,
            nextReviewAt = nowMs + days * DAY_MS,
            reviewCount = card.reviewCount + 1,
            lastReviewedAt = nowMs
        )
    }

    fun initialBucketFromHistory(correctCount: Int, wrongCount: Int): Pair<Bucket, Long> {
        val now = System.currentTimeMillis()
        return when {
            wrongCount > 0 || correctCount == 0 -> Bucket.RED to (now)
            correctCount in 1..2 -> Bucket.YELLOW to (now + 5L * DAY_MS)
            else -> Bucket.GREEN to (now + 14L * DAY_MS)
        }
    }

    fun buildBridgeSession(allCards: List<StudyCardEntity>, topicFilter: String? = null): BridgeSession? {
        if (allCards.isEmpty()) return null
        val filtered = if (!topicFilter.isNullOrBlank()) {
            allCards.filter { it.topic == topicFilter }.ifEmpty { allCards }
        } else {
            allCards
        }

        val sorted = filtered.sortedWith(
            compareBy<StudyCardEntity> {
                when (it.parsedBucket) {
                    Bucket.RED -> 0
                    Bucket.YELLOW -> 1
                    Bucket.GREEN -> 2
                }
            }.thenBy { it.nextReviewAt }
        )

        val primaryTopic = topicFilter ?: sorted.first().topic
        val sameTopic = sorted.filter { it.topic == primaryTopic }
        val cluster = (if (sameTopic.size >= 3) sameTopic else sorted).take(5)

        val verifiedPool = cluster.filter { it.isGroundedVerified && it.questionPayload != null }
            .ifEmpty { sorted.filter { it.questionPayload != null } }
        val quizCards = mutableListOf<StudyCardEntity>()
        val seenTypes = mutableSetOf<String>()
        for (c in verifiedPool) {
            if (quizCards.size >= 3) break
            if (seenTypes.add(c.questionType)) quizCards.add(c)
        }
        for (c in verifiedPool) {
            if (quizCards.size >= 3) break
            if (quizCards.none { it.cardId == c.cardId }) quizCards.add(c)
        }

        return BridgeSession(
            bridge1Cards = cluster,
            bridge2QuizCards = quizCards,
            topicLabel = primaryTopic
        )
    }
}
