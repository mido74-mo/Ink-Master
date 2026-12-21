package app.inkmaster.domain.progress

import app.inkmaster.domain.scoring.ScoringConfig

object MasteryPolicy {
    /** Returns the new consecutive-success streak. A score below the mastery threshold resets it. */
    fun nextStreak(streak: Int, score: Float, config: ScoringConfig = ScoringConfig.normal()): Int =
        if (score >= config.masteryThreshold) streak + 1 else 0

    /** Mastery is earned by consecutive high scores and is only lost through a failed review. */
    fun isMastered(wasMastered: Boolean, streak: Int, config: ScoringConfig = ScoringConfig.normal()): Boolean =
        wasMastered || streak >= config.masteryStreak
}
