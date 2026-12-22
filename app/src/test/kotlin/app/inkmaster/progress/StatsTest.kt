package app.inkmaster.progress

import app.inkmaster.data.AttemptRecord
import app.inkmaster.domain.language.LanguageId
import app.inkmaster.domain.progress.CharacterProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class StatsTest {

    private val zone: ZoneId = ZoneId.of("UTC")
    private val today: LocalDate = LocalDate.of(2026, 3, 18) // Wednesday

    private fun millis(date: LocalDate, hour: Int = 12): Long =
        date.atStartOfDay(zone).plusHours(hour.toLong()).toInstant().toEpochMilli()

    private fun attempt(
        date: LocalDate,
        score: Float = 80f,
        hour: Int = 12,
        id: String = "zh-hsk1-yi"
    ) = AttemptRecord(
        contentId = id,
        language = LanguageId.ZH,
        score = score,
        weakestDimension = "shape",
        timestampMillis = millis(date, hour)
    )

    private val now = millis(today)

    @Test
    fun `today count only includes today`() {
        val attempts = listOf(
            attempt(today.minusDays(1)),
            attempt(today, hour = 8),
            attempt(today, hour = 9),
            attempt(today.minusDays(3))
        )
        assertEquals(2, Stats.todayCount(attempts, now, zone))
        assertEquals(0, Stats.todayCount(emptyList(), now, zone))
    }

    @Test
    fun `streak counts consecutive days ending today`() {
        val attempts = listOf(
            attempt(today),
            attempt(today.minusDays(1)),
            attempt(today.minusDays(2)),
            attempt(today.minusDays(4))
        )
        assertEquals(3, Stats.streak(attempts, now, zone))
    }

    @Test
    fun `streak is kept alive until the end of the day after practice`() {
        val attempts = listOf(attempt(today.minusDays(1)), attempt(today.minusDays(2)))
        assertEquals(2, Stats.streak(attempts, now, zone))
        assertEquals(0, Stats.streak(listOf(attempt(today.minusDays(2))), now, zone))
        assertEquals(0, Stats.streak(emptyList(), now, zone))
    }

    @Test
    fun `best streak finds the longest historical run`() {
        val attempts = listOf(
            attempt(today.minusDays(10)),
            attempt(today.minusDays(9)),
            attempt(today.minusDays(8)),
            attempt(today.minusDays(7)),
            attempt(today.minusDays(3)),
            attempt(today.minusDays(2))
        )
        assertEquals(4, Stats.bestStreak(attempts, zone))
        assertEquals(0, Stats.bestStreak(emptyList(), zone))
    }

    @Test
    fun `accuracy by day averages scores per day and respects the window`() {
        val attempts = listOf(
            attempt(today.minusDays(40), score = 50f),
            attempt(today.minusDays(2), score = 60f),
            attempt(today.minusDays(2), score = 80f, hour = 18),
            attempt(today, score = 90f)
        )
        val points = Stats.accuracyByDay(attempts, now, zone, days = 30)
        assertEquals(2, points.size)
        assertEquals(today.minusDays(2), points[0].date)
        assertEquals(70f, points[0].average, 1e-4f)
        assertEquals(today, points[1].date)
        assertEquals(90f, points[1].average, 1e-4f)
    }

    @Test
    fun `accuracy by day returns empty for no attempts`() {
        assertTrue(Stats.accuracyByDay(emptyList(), now, zone).isEmpty())
    }

    @Test
    fun `heatmap is twelve weeks of seven days ending on the current week`() {
        val grid = Stats.heatmap(
            listOf(
                attempt(today, hour = 9),
                attempt(today, hour = 10),
                attempt(today.minusDays(1))
            ),
            now,
            zone
        )
        assertEquals(12, grid.size)
        assertTrue(grid.all { it.size == 7 })
        // Last column is the current week, starting Monday.
        val lastColumn = grid.last()
        assertEquals(LocalDate.of(2026, 3, 16), lastColumn[0].date)
        assertEquals(today, lastColumn[2].date)
        assertEquals(2, lastColumn[2].count)
        assertEquals(1, lastColumn[1].count)
        assertFalse(lastColumn[2].future)
        assertTrue(lastColumn[3].future)
        assertFalse(grid[0][0].future)
        assertEquals(today, grid.flatten().last { !it.future }.date)
    }

    @Test
    fun `heat levels step from zero to four`() {
        assertEquals(0, Stats.heatLevel(0))
        assertEquals(1, Stats.heatLevel(1))
        assertEquals(2, Stats.heatLevel(2))
        assertEquals(2, Stats.heatLevel(3))
        assertEquals(3, Stats.heatLevel(4))
        assertEquals(3, Stats.heatLevel(5))
        assertEquals(4, Stats.heatLevel(6))
        assertEquals(4, Stats.heatLevel(50))
    }

    @Test
    fun `due reviews count only started, due, and known records`() {
        val progress = listOf(
            CharacterProgress(contentId = "a", language = LanguageId.ZH, attempts = 2, dueAtMillis = now - 1),
            CharacterProgress(contentId = "b", language = LanguageId.ZH, attempts = 1, dueAtMillis = now),
            CharacterProgress(contentId = "c", language = LanguageId.ZH, attempts = 0, dueAtMillis = 0L),
            CharacterProgress(contentId = "d", language = LanguageId.ZH, attempts = 3, dueAtMillis = now + 10_000L),
            CharacterProgress(contentId = "e", language = LanguageId.ZH, attempts = 1, dueAtMillis = 0L)
        )
        assertEquals(3, Stats.dueReviews(progress, now))
        assertEquals(2, Stats.dueReviews(progress, now, knownIds = setOf("a", "b", "d")))
        assertEquals(0, Stats.dueReviews(emptyList(), now))
    }

    @Test
    fun `minutes estimate and dimension labels are stable`() {
        assertEquals(0, Stats.minutesFor(0))
        assertEquals(2, Stats.minutesFor(1))
        assertEquals(15, Stats.minutesFor(10))
        assertEquals("Shape", Stats.dimensionLabel("shape"))
        assertEquals("Direction", Stats.dimensionLabel("direction"))
        assertEquals("Start point", Stats.dimensionLabel("start"))
        assertEquals("End point", Stats.dimensionLabel("end"))
        assertEquals("Position", Stats.dimensionLabel("position"))
        assertEquals("Turns", Stats.dimensionLabel("turn"))
        assertEquals("Overall", Stats.dimensionLabel(null))
        assertEquals("Overall", Stats.dimensionLabel("unknown"))
    }
}
