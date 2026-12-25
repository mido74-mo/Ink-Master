package app.inkmaster.reminders

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** Pure local-time reminder arithmetic; no Android imports. */
object ReminderTime {

    /**
     * The next local occurrence of [hour]:[minute] strictly after [nowMillis].
     * If today's time already passed (or is exactly now), returns tomorrow's.
     * Handles day/month/year boundaries and DST gaps/overlaps via java.time.
     */
    fun nextTriggerMillis(
        nowMillis: Long,
        hour: Int,
        minute: Int,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val time = LocalTime.of(safeHour, safeMinute)
        val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
        var candidate = now.toLocalDate().atTime(time).atZone(zone)
        if (!candidate.isAfter(now)) {
            candidate = now.toLocalDate().plusDays(1).atTime(time).atZone(zone)
        }
        return candidate.toInstant().toEpochMilli()
    }
}
