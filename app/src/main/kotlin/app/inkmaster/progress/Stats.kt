package app.inkmaster.progress

import app.inkmaster.data.AttemptRecord
import app.inkmaster.domain.progress.CharacterProgress
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

data class DayAccuracy(val date: LocalDate, val average: Float)

data class HeatCell(val date: LocalDate, val count: Int, val future: Boolean)

/**
 * Pure statistics derived from stored attempts. Nothing here invents data: every
 * number comes from a recorded attempt timestamp.
 */
object Stats {
    /** Rough planning estimate used for "about N min" copy; one attempt is ~1.5 minutes. */
    const val MINUTES_PER_ATTEMPT: Float = 1.5f

    fun localDate(millis: Long, zone: ZoneId): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    fun countsByDay(attempts: List<AttemptRecord>, zone: ZoneId): Map<LocalDate, Int> =
        attempts.groupingBy { localDate(it.timestampMillis, zone) }.eachCount()

    fun todayCount(attempts: List<AttemptRecord>, nowMillis: Long, zone: ZoneId): Int =
        countsByDay(attempts, zone)[localDate(nowMillis, zone)] ?: 0

    /** Consecutive practice days ending today, or yesterday if today has no attempts yet. */
    fun streak(attempts: List<AttemptRecord>, nowMillis: Long, zone: ZoneId): Int {
        val days = countsByDay(attempts, zone).keys
        if (days.isEmpty()) return 0
        var cursor = localDate(nowMillis, zone)
        if (cursor !in days) cursor = cursor.minusDays(1)
        var count = 0
        while (cursor in days) {
            count++
            cursor = cursor.minusDays(1)
        }
        return count
    }

    fun bestStreak(attempts: List<AttemptRecord>, zone: ZoneId): Int {
        val days = countsByDay(attempts, zone).keys.sorted()
        if (days.isEmpty()) return 0
        var best = 1
        var run = 1
        for (i in 1 until days.size) {
            run = if (days[i] == days[i - 1].plusDays(1)) run + 1 else 1
            if (run > best) best = run
        }
        return best
    }

    /** Average score per practiced day within the last [days] days (oldest first, gaps omitted). */
    fun accuracyByDay(
        attempts: List<AttemptRecord>,
        nowMillis: Long,
        zone: ZoneId,
        days: Int = 30
    ): List<DayAccuracy> {
        val today = localDate(nowMillis, zone)
        val start = today.minusDays((days - 1).toLong())
        return attempts
            .map { localDate(it.timestampMillis, zone) to it.score }
            .filter { (date, _) -> !date.isBefore(start) && !date.isAfter(today) }
            .groupBy({ it.first }, { it.second })
            .toSortedMap()
            .map { (date, scores) -> DayAccuracy(date, scores.average().toFloat()) }
    }

    /**
     * 12-week calendar ending today, laid out as 12 columns (weeks) x 7 rows
     * (Monday..Sunday). Days after today are flagged and drawn empty.
     */
    fun heatmap(
        attempts: List<AttemptRecord>,
        nowMillis: Long,
        zone: ZoneId,
        weeks: Int = 12
    ): List<List<HeatCell>> {
        val counts = countsByDay(attempts, zone)
        val today = localDate(nowMillis, zone)
        val endWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val gridStart = endWeekStart.minusWeeks((weeks - 1).toLong())
        return (0 until weeks).map { col ->
            (0 until 7).map { row ->
                val date = gridStart.plusDays(col * 7L + row)
                HeatCell(date = date, count = counts[date] ?: 0, future = date.isAfter(today))
            }
        }
    }

    fun heatLevel(count: Int): Int = when {
        count <= 0 -> 0
        count == 1 -> 1
        count <= 3 -> 2
        count <= 5 -> 3
        else -> 4
    }

    fun dueReviews(
        progress: List<CharacterProgress>,
        nowMillis: Long,
        knownIds: Set<String>? = null
    ): Int = progress.count { p ->
        p.attempts > 0 && p.dueAtMillis <= nowMillis && (knownIds == null || p.contentId in knownIds)
    }

    /** Due character IDs, oldest due first; stable tie-break on content ID. */
    fun dueReviewIds(
        progress: List<CharacterProgress>,
        nowMillis: Long,
        knownIds: Set<String>? = null
    ): List<String> = progress
        .asSequence()
        .filter { it.attempts > 0 && it.dueAtMillis <= nowMillis }
        .filter { knownIds == null || it.contentId in knownIds }
        .sortedWith(compareBy<CharacterProgress>({ it.dueAtMillis }, { it.contentId }))
        .map { it.contentId }
        .toList()

    fun minutesFor(attemptCount: Int): Int = (attemptCount * MINUTES_PER_ATTEMPT).roundToInt()

    /** Human-readable label for a scoring dimension key. */
    fun dimensionLabel(key: String?): String = when (key) {
        "shape" -> "Shape"
        "direction" -> "Direction"
        "start" -> "Start point"
        "end" -> "End point"
        "position" -> "Position"
        "turn" -> "Turns"
        else -> "Overall"
    }
}
