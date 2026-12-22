package app.inkmaster.practice

import app.inkmaster.domain.language.LanguageId
import app.inkmaster.domain.progress.CharacterProgress
import app.inkmaster.domain.progress.ReviewScheduler
import app.inkmaster.domain.scoring.CharacterScore
import app.inkmaster.domain.scoring.ScoringConfig

/**
 * Persistence rules shared by every practice screen. Assisted traces count as
 * practice but never grant (or strip) mastery.
 */
object AssistScoring {
    /** Assisted scores are clamped below the 85% mastery threshold. */
    const val MASTERY_CLAMP: Float = 84f

    fun effectiveScore(score: CharacterScore, assisted: Boolean): Float =
        if (assisted) score.total.coerceAtMost(MASTERY_CLAMP) else score.total

    fun effectiveScore(score: Float, assisted: Boolean): Float =
        if (assisted) score.coerceAtMost(MASTERY_CLAMP) else score

    fun persist(
        previous: CharacterProgress?,
        contentId: String,
        language: LanguageId,
        score: Float,
        assisted: Boolean,
        nowMillis: Long,
        config: ScoringConfig = ScoringConfig.normal()
    ): CharacterProgress {
        if (!assisted) {
            return ReviewScheduler.record(previous, contentId, language, score, nowMillis, config)
        }
        val clamped = effectiveScore(score, assisted = true)
        val prev = previous ?: CharacterProgress(contentId = contentId, language = language)
        val due = if (prev.attempts == 0) nowMillis + ReviewScheduler.DAY_MILLIS else prev.dueAtMillis
        return prev.copy(
            lastScore = clamped,
            attempts = prev.attempts + 1,
            dueAtMillis = due,
            lastPracticedMillis = nowMillis
        )
    }

    fun note(
        previous: CharacterProgress?,
        updated: CharacterProgress,
        score: Float,
        assisted: Boolean
    ): String {
        if (assisted) return "Assisted trace. It counts as practice, not mastery."
        val days = ((updated.dueAtMillis - updated.lastPracticedMillis) / ReviewScheduler.DAY_MILLIS)
            .toInt()
            .coerceAtLeast(1)
        val dayLabel = if (days == 1) "1 day" else "$days days"
        if (updated.mastered && previous?.mastered != true) {
            return "Mastered. It will return in $dayLabel."
        }
        if (updated.mastered) {
            return "Strong pass. Next review in $dayLabel."
        }
        if (score >= ScoringConfig.normal().masteryThreshold) {
            return "Strong pass. ${updated.masteryStreak} of 3 toward mastery."
        }
        return "Scores of 85% or more build mastery."
    }
}

data class PracticeOutcome(
    val score: Float,
    val progress: CharacterProgress,
    val note: String,
    val assisted: Boolean
)
