package app.inkmaster.domain.progress

import app.inkmaster.domain.language.LanguageId
import app.inkmaster.domain.scoring.ScoringConfig

object ReviewScheduler {
    val intervalsDays: IntArray = intArrayOf(1, 3, 7, 14, 30, 60, 120)
    const val DAY_MILLIS: Long = 24L * 60L * 60L * 1000L

    fun record(
        previous: CharacterProgress?,
        contentId: String,
        language: LanguageId,
        score: Float,
        nowMillis: Long,
        config: ScoringConfig = ScoringConfig.normal()
    ): CharacterProgress {
        val prev = previous ?: CharacterProgress(contentId = contentId, language = language)
        val passed = score >= config.masteryThreshold
        val streak = MasteryPolicy.nextStreak(prev.masteryStreak, score, config)
        val mastered = if (passed) MasteryPolicy.isMastered(prev.mastered, streak, config) else false
        val intervalIndex = when {
            !passed -> 0
            mastered -> (prev.intervalIndex + 1).coerceAtMost(intervalsDays.lastIndex)
            else -> 0
        }
        val dueDays = if (mastered) intervalsDays[intervalIndex] else 1
        return prev.copy(
            bestScore = maxOf(prev.bestScore, score),
            lastScore = score,
            attempts = prev.attempts + 1,
            mastered = mastered,
            masteryStreak = streak,
            intervalIndex = intervalIndex,
            dueAtMillis = nowMillis + dueDays * DAY_MILLIS,
            lastPracticedMillis = nowMillis
        )
    }
}
