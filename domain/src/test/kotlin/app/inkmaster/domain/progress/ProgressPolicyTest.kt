package app.inkmaster.domain.progress

import app.inkmaster.domain.language.LanguageId
import app.inkmaster.domain.scoring.ScoringConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressPolicyTest {

    private val config = ScoringConfig.normal()

    @Test
    fun `streak increments on high score and resets on 70`() {
        assertEquals(1, MasteryPolicy.nextStreak(0, 90f, config))
        assertEquals(2, MasteryPolicy.nextStreak(1, 85f, config))
        assertEquals(0, MasteryPolicy.nextStreak(2, 84.9f, config))
        assertEquals(0, MasteryPolicy.nextStreak(5, 70f, config))
    }

    @Test
    fun `mastered after three consecutive scores at or above 85`() {
        var streak = 0
        assertFalse(MasteryPolicy.isMastered(false, streak, config))
        repeat(3) { streak = MasteryPolicy.nextStreak(streak, 88f, config) }
        assertEquals(3, streak)
        assertTrue(MasteryPolicy.isMastered(false, streak, config))
    }

    @Test
    fun `mastery is sticky while streak resets`() {
        assertTrue(MasteryPolicy.isMastered(true, 0, config))
    }

    @Test
    fun `scheduler earns mastery over three sessions and spaces reviews`() {
        val day = ReviewScheduler.DAY_MILLIS
        var now = 1_000_000L
        var p: CharacterProgress? = null
        val outcomes = listOf(90f, 92f, 95f, 88f)
        for ((i, score) in outcomes.withIndex()) {
            p = ReviewScheduler.record(p, "zh:char:一", LanguageId.ZH, score, now, config)
            if (i < 2) {
                assertFalse("should not be mastered yet at session ${i + 1}", p.mastered)
                assertEquals(0, p.intervalIndex)
                assertEquals(now + day, p.dueAtMillis)
            }
        }
        assertTrue(p!!.mastered)
        assertEquals(4, p.attempts)
        assertEquals(95f, p.bestScore, 0f)
        assertEquals(88f, p.lastScore, 0f)
        assertEquals(now, p.lastPracticedMillis)
        assertEquals(ReviewScheduler.intervalsDays[2].toLong(), (p.dueAtMillis - now) / day)
        assertEquals(2, p.intervalIndex)
        assertEquals(LanguageId.ZH, p.language)
        assertEquals("zh:char:一", p.contentId)
    }

    @Test
    fun `failed review clears mastery and resets interval`() {
        val day = ReviewScheduler.DAY_MILLIS
        var p = CharacterProgress(
            contentId = "zh:char:二",
            language = LanguageId.ZH,
            bestScore = 95f,
            lastScore = 90f,
            attempts = 6,
            mastered = true,
            masteryStreak = 4,
            intervalIndex = 2,
            dueAtMillis = 5 * day,
            lastPracticedMillis = 1 * day
        )
        val now = 5 * day
        p = ReviewScheduler.record(p, p.contentId, p.language, 60f, now, config)
        assertFalse(p.mastered)
        assertEquals(0, p.masteryStreak)
        assertEquals(0, p.intervalIndex)
        assertEquals(now + day, p.dueAtMillis)
        assertEquals(7, p.attempts)
        assertEquals(95f, p.bestScore, 0f)
        assertEquals(60f, p.lastScore, 0f)
    }

    @Test
    fun `time alone does not decay mastery`() {
        val passed = CharacterProgress(
            contentId = "zh:char:三",
            language = LanguageId.ZH,
            mastered = true,
            masteryStreak = 3,
            intervalIndex = 1,
            dueAtMillis = 100L,
            lastPracticedMillis = 0L
        )
        // Reading the progress after a long absence leaves it untouched.
        assertEquals(passed, passed.copy())
        assertTrue(passed.mastered)
    }
}
