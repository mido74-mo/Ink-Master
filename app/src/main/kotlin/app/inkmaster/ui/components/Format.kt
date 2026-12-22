package app.inkmaster.ui.components

import app.inkmaster.domain.language.LanguageId
import app.inkmaster.domain.language.Level
import app.inkmaster.practice.Calibration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** Formatting helpers shared by screens. Everything is plain English UI copy. */

fun formatPercent(score: Float): String = "${score.roundToInt()}%"

fun formatScore(score: Float): String = score.roundToInt().toString()

/** Compact, calm relative time such as "2 h ago" or "3 days ago". */
fun relativeTime(thenMillis: Long, nowMillis: Long): String {
    if (thenMillis <= 0L) return "not yet"
    val diff = (nowMillis - thenMillis).coerceAtLeast(0L)
    val minutes = diff / 60_000L
    val hours = diff / 3_600_000L
    val days = diff / 86_400_000L
    return when {
        minutes < 1L -> "just now"
        minutes < 60L -> "$minutes min ago"
        hours < 24L -> "$hours h ago"
        days < 2L -> "Yesterday"
        days < 14L -> "$days days ago"
        days < 60L -> "${days / 7} weeks ago"
        else -> "${days / 30} months ago"
    }
}

fun formatDayHeading(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.ENGLISH)
        .format(Instant.ofEpochMilli(millis).atZone(zone))

fun formatShortDate(epochDayOrMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
        .format(Instant.ofEpochMilli(epochDayOrMillis).atZone(zone))

fun languageNameEnglish(language: LanguageId): String = when (language) {
    LanguageId.ZH -> "Chinese"
    LanguageId.JA -> "Japanese"
    LanguageId.KO -> "Korean"
}

fun languageScriptLabel(language: LanguageId): String = when (language) {
    LanguageId.ZH -> "Mandarin · Hanzi · Pinyin"
    LanguageId.JA -> "Japanese · Kana & Kanji · Romaji"
    LanguageId.KO -> "Korean · Hangul · Romanization"
}

fun languageReadingLabel(language: LanguageId): String = when (language) {
    LanguageId.ZH -> "Pinyin"
    LanguageId.JA -> "Romaji"
    LanguageId.KO -> "Romanization"
}

/** Small two-line tag for a level card, e.g. ("HSK", "1") or ("Kana", ""). */
fun levelTag(level: Level): Pair<String, String> {
    val name = level.name
    val hsk = Regex("""HSK\s*(\d+)""", RegexOption.IGNORE_CASE).find(name)
    if (hsk != null) return "HSK" to hsk.groupValues[1]
    val jlpt = Regex("""JLPT\s*(N\d)""", RegexOption.IGNORE_CASE).find(name)
    if (jlpt != null) return "JLPT" to jlpt.groupValues[1].uppercase(Locale.ENGLISH)
    val topik = Regex("""TOPIK\s*(\d+)""", RegexOption.IGNORE_CASE).find(name)
    if (topik != null) return "TOPIK" to topik.groupValues[1]
    if (name.contains("Kana", ignoreCase = true) || name.contains("Hiragana", ignoreCase = true)) {
        return "Kana" to ""
    }
    if (name.contains("Hangul", ignoreCase = true)) return "Hangul" to ""
    val first = name.trim().split(Regex("\\s+")).firstOrNull() ?: name
    return first.uppercase(Locale.ENGLISH).take(6) to ""
}

/** Short display name such as "HSK 1" rather than the stored "HSK 1 starter". */
fun levelShortName(level: Level): String {
    val (top, bottom) = levelTag(level)
    return if (bottom.isNotEmpty()) "$top $bottom" else level.name
}

fun levelDisplayName(level: Level): String = level.name

fun characterCountLabel(count: Int, language: LanguageId): String {
    if (language == LanguageId.JA) return if (count == 1) "1 character" else "$count characters"
    return if (count == 1) "1 character" else "$count characters"
}

fun statusLabel(mastered: Boolean, attempts: Int): String = when {
    mastered -> "Mastered"
    attempts > 0 -> "Learning"
    else -> "New"
}

/** "Mastered. It will return in 12 days." style note without false promises. */
fun daysLabel(days: Int): String = if (days == 1) "1 day" else "$days days"

/** Plain-language summary of a calibration result for onboarding and Settings. */
fun calibrationSummary(calibration: Calibration): String {
    if (calibration.isDefault) return "Centered, scale 1.00"
    val dx = (calibration.offsetX * 100f).roundToInt()
    val dy = (calibration.offsetY * 100f).roundToInt()
    fun signed(v: Int): String = when {
        v > 0 -> "+$v%"
        v < 0 -> "\u2212${-v}%"
        else -> "0%"
    }
    val scale = String.format(Locale.US, "%.2f", calibration.scale)
    return "Offset ${signed(dx)} across, ${signed(dy)} down · scale $scale"
}
