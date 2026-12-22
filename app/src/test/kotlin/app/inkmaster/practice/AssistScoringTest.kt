package app.inkmaster.practice

import app.inkmaster.domain.language.LanguageId
import app.inkmaster.domain.progress.CharacterProgress
import app.inkmaster.domain.progress.ReviewScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistScoringTest {
    private val now = 1_800_000_000_000L

    @Test
    fun assistedScoresAreClampedBelowMastery() {
        assertEquals(84f, AssistScoring.effectiveScore(97f, assisted = true), 0f)
        assertEquals(70f, AssistScoring.effectiveScore(70f, assisted = true), 0f)
        assertEquals(97f, AssistScoring.effectiveScore(97f, assisted = false), 0f)
    }

    @Test
    fun assistedTraceNeverGrantsMasteryEvenAfterManyAttempts() {
        var progress: CharacterProgress? = null
        repeat(6) {
            progress = AssistScoring.persist(
                previous = progress,
                contentId = "zh-c-yong",
                language = LanguageId.ZH,
                score = 99f,
                assisted = true,
                nowMillis = now + it * 1000L
            )
        }
        val final = progress!!
        assertFalse(final.mastered)
        assertEquals(0, final.masteryStreak)
        assertEquals(0f, final.bestScore, 0f)
        assertEquals(6, final.attempts)
        assertEquals(84f, final.lastScore, 0f)
        assertEquals(now + 5_000L, final.lastPracticedMillis)
        assertEquals(now + ReviewScheduler.DAY_MILLIS, final.dueAtMillis)
    }

    @Test
    fun assistedTraceKeepsExistingMasteryAndDueDate() {
        var progress: CharacterProgress? = null
        repeat(3) {
            progress = AssistScoring.persist(
                previous = progress,
                contentId = "zh-c-yong",
                language = LanguageId.ZH,
                score = 90f,
                assisted = false,
                nowMillis = now + it * 1000L
            )
        }
        val mastered = progress!!
        assertTrue(mastered.mastered)
        assertEquals(3, mastered.masteryStreak)
        val dueBefore = mastered.dueAtMillis
        val bestBefore = mastered.bestScore
        val updated = AssistScoring.persist(
            previous = mastered,
            contentId = "zh-c-yong",
            language = LanguageId.ZH,
            score = 60f,
            assisted = true,
            nowMillis = now + 50_000L
        )
        assertTrue(updated.mastered)
        assertEquals(mastered.masteryStreak, updated.masteryStreak)
        assertEquals(dueBefore, updated.dueAtMillis)
        assertEquals(bestBefore, updated.bestScore)
        assertEquals(mastered.attempts + 1, updated.attempts)
        assertEquals(60f, updated.lastScore, 0f)
        assertEquals(now + 50_000L, updated.lastPracticedMillis)
    }

    @Test
    fun assistedFirstAttemptSetsOneDayDueDate() {
        val first = AssistScoring.persist(
            previous = null,
            contentId = "zh-c-yong",
            language = LanguageId.ZH,
            score = 90f,
            assisted = true,
            nowMillis = now
        )
        assertEquals(1, first.attempts)
        assertEquals(now + ReviewScheduler.DAY_MILLIS, first.dueAtMillis)
        assertEquals(84f, first.lastScore, 0f)
    }

    @Test
    fun unassistedTraceUsesNormalScheduler() {
        val progress = AssistScoring.persist(
            previous = null,
            contentId = "zh-c-yong",
            language = LanguageId.ZH,
            score = 90f,
            assisted = false,
            nowMillis = now
        )
        val expected = ReviewScheduler.record(null, "zh-c-yong", LanguageId.ZH, 90f, now)
        assertEquals(expected, progress)
    }

    @Test
    fun notesDescribeMasteryAndAssistWithoutExclamationMarks() {
        var p: CharacterProgress? = null
        repeat(3) {
            p = AssistScoring.persist(p, "zh-c-yong", LanguageId.ZH, 92f, false, now + it * 1000L)
        }
        val masteredNote = AssistScoring.note(
            previous = CharacterProgress("zh-c-yong", LanguageId.ZH, 92f, 92f, 2, masteryStreak = 2),
            updated = p!!,
            score = 92f,
            assisted = false
        )
        assertTrue(masteredNote.contains("Mastered"))
        assertTrue(masteredNote.contains("days"))
        assertFalse(masteredNote.contains("!"))

        val strongNote = AssistScoring.note(
            previous = null,
            updated = CharacterProgress("x", LanguageId.ZH, 88f, 88f, 1, masteryStreak = 1),
            score = 88f,
            assisted = false
        )
        assertTrue(strongNote.contains("1 of 3"))

        val assistedNote = AssistScoring.note(null, p, 99f, true)
        assertEquals("Assisted trace. It counts as practice, not mastery.", assistedNote)
        assertFalse(assistedNote.contains("!"))
    }
}
