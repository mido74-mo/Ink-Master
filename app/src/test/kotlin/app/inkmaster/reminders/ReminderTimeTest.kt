package app.inkmaster.reminders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class ReminderTimeTest {

    private val utc = ZoneId.of("UTC")

    private fun millis(iso: String): Long = Instant.parse(iso).toEpochMilli()

    @Test
    fun `time later today triggers today`() {
        val now = millis("2026-06-15T08:00:00Z")
        val next = ReminderTime.nextTriggerMillis(now, 19, 30, utc)
        assertEquals(millis("2026-06-15T19:30:00Z"), next)
    }

    @Test
    fun `time already passed today triggers tomorrow`() {
        val now = millis("2026-06-15T20:00:00Z")
        val next = ReminderTime.nextTriggerMillis(now, 19, 0, utc)
        assertEquals(millis("2026-06-16T19:00:00Z"), next)
    }

    @Test
    fun `exact trigger time is strictly after now and moves to tomorrow`() {
        val now = millis("2026-06-15T19:00:00Z")
        val next = ReminderTime.nextTriggerMillis(now, 19, 0, utc)
        assertEquals(millis("2026-06-16T19:00:00Z"), next)
        assertTrue(next > now)
    }

    @Test
    fun `month and year boundaries roll over correctly`() {
        val monthEnd = ReminderTime.nextTriggerMillis(millis("2026-06-30T21:00:00Z"), 8, 0, utc)
        assertEquals(millis("2026-07-01T08:00:00Z"), monthEnd)

        val yearEnd = ReminderTime.nextTriggerMillis(millis("2026-12-31T20:00:00Z"), 7, 15, utc)
        assertEquals(millis("2027-01-01T07:15:00Z"), yearEnd)
    }

    @Test
    fun `out of range hour and minute are clamped`() {
        val now = millis("2026-06-15T00:00:00Z")
        assertEquals(millis("2026-06-15T23:59:00Z"), ReminderTime.nextTriggerMillis(now, 25, 99, utc))
        assertEquals(millis("2026-06-16T00:00:00Z"), ReminderTime.nextTriggerMillis(now, -3, -9, utc))
    }

    @Test
    fun `daylight saving gap still produces a future trigger`() {
        val berlin = ZoneId.of("Europe/Berlin")
        // 2026-03-29 02:30 does not exist in Berlin; clocks jump 02:00 -> 03:00.
        val now = millis("2026-03-29T00:30:00Z") // 01:30 CET
        val next = ReminderTime.nextTriggerMillis(now, 2, 30, berlin)
        assertTrue(next > now)
        assertTrue(next - now <= 25 * 3_600_000L)
        val local = Instant.ofEpochMilli(next).atZone(berlin)
        assertEquals(3, local.hour)
        assertEquals(30, local.minute)
    }
}
