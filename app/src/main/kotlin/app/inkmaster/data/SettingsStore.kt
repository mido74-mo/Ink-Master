package app.inkmaster.data

import android.content.Context
import app.inkmaster.domain.language.LanguageId
import app.inkmaster.domain.scoring.Tolerance

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class GhostStage { FULL, FAINT, HIDDEN }

data class AppSettings(
    val language: LanguageId = LanguageId.ZH,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val tolerance: Tolerance = Tolerance.NORMAL,
    val hintSpeed: Float = 1.0f,
    val showGrid: Boolean = true,
    val ghostStage: GhostStage = GhostStage.FULL,
    val readingAids: Boolean = true,
    val textScale: Float = 1.0f,
    val reduceMotion: Boolean = false,
    val haptics: Boolean = true,
    val leftHand: Boolean = false,
    val assistMode: Boolean = false,
    val dailyGoal: Int = 12,
    val onboardingDone: Boolean = false,
    val remindersEnabled: Boolean = false,
    val reminderHour: Int = 19,
    val reminderMinute: Int = 0,
    val calibrationOffsetX: Float = 0f,
    val calibrationOffsetY: Float = 0f,
    val calibrationScale: Float = 1f
)

/** Small, local-only preferences backed by SharedPreferences. */
class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val defaults = AppSettings()
        val language = prefs.getString(KEY_LANGUAGE, null)
            ?.let { code -> LanguageId.entries.firstOrNull { it.code == code } }
            ?: defaults.language
        val theme = prefs.getString(KEY_THEME, null)
            ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
            ?: defaults.theme
        val tolerance = prefs.getString(KEY_TOLERANCE, null)
            ?.let { name -> Tolerance.entries.firstOrNull { it.name == name } }
            ?: defaults.tolerance
        val ghost = prefs.getString(KEY_GHOST, null)
            ?.let { name -> GhostStage.entries.firstOrNull { it.name == name } }
            ?: defaults.ghostStage
        return AppSettings(
            language = language,
            theme = theme,
            tolerance = tolerance,
            hintSpeed = prefs.getFloat(KEY_HINT_SPEED, defaults.hintSpeed).coerceIn(0.5f, 1.5f),
            showGrid = prefs.getBoolean(KEY_SHOW_GRID, defaults.showGrid),
            ghostStage = ghost,
            readingAids = prefs.getBoolean(KEY_READING_AIDS, defaults.readingAids),
            textScale = prefs.getFloat(KEY_TEXT_SCALE, defaults.textScale).coerceIn(1.0f, 2.0f),
            reduceMotion = prefs.getBoolean(KEY_REDUCE_MOTION, defaults.reduceMotion),
            haptics = prefs.getBoolean(KEY_HAPTICS, defaults.haptics),
            leftHand = prefs.getBoolean(KEY_LEFT_HAND, defaults.leftHand),
            assistMode = prefs.getBoolean(KEY_ASSIST_MODE, defaults.assistMode),
            dailyGoal = prefs.getInt(KEY_DAILY_GOAL, defaults.dailyGoal).coerceIn(1, 100),
            onboardingDone = prefs.getBoolean(KEY_ONBOARDING_DONE, defaults.onboardingDone),
            remindersEnabled = prefs.getBoolean(KEY_REMINDERS_ENABLED, defaults.remindersEnabled),
            reminderHour = prefs.getInt(KEY_REMINDER_HOUR, defaults.reminderHour).coerceIn(0, 23),
            reminderMinute = prefs.getInt(KEY_REMINDER_MINUTE, defaults.reminderMinute).coerceIn(0, 59),
            calibrationOffsetX = prefs.getFloat(KEY_CAL_OFFSET_X, defaults.calibrationOffsetX).coerceIn(-0.15f, 0.15f),
            calibrationOffsetY = prefs.getFloat(KEY_CAL_OFFSET_Y, defaults.calibrationOffsetY).coerceIn(-0.15f, 0.15f),
            calibrationScale = prefs.getFloat(KEY_CAL_SCALE, defaults.calibrationScale).coerceIn(0.75f, 1.3f)
        )
    }

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_LANGUAGE, settings.language.code)
            .putString(KEY_THEME, settings.theme.name)
            .putString(KEY_TOLERANCE, settings.tolerance.name)
            .putFloat(KEY_HINT_SPEED, settings.hintSpeed)
            .putBoolean(KEY_SHOW_GRID, settings.showGrid)
            .putString(KEY_GHOST, settings.ghostStage.name)
            .putBoolean(KEY_READING_AIDS, settings.readingAids)
            .putFloat(KEY_TEXT_SCALE, settings.textScale)
            .putBoolean(KEY_REDUCE_MOTION, settings.reduceMotion)
            .putBoolean(KEY_HAPTICS, settings.haptics)
            .putBoolean(KEY_LEFT_HAND, settings.leftHand)
            .putBoolean(KEY_ASSIST_MODE, settings.assistMode)
            .putInt(KEY_DAILY_GOAL, settings.dailyGoal)
            .putBoolean(KEY_ONBOARDING_DONE, settings.onboardingDone)
            .putBoolean(KEY_REMINDERS_ENABLED, settings.remindersEnabled)
            .putInt(KEY_REMINDER_HOUR, settings.reminderHour.coerceIn(0, 23))
            .putInt(KEY_REMINDER_MINUTE, settings.reminderMinute.coerceIn(0, 59))
            .putFloat(KEY_CAL_OFFSET_X, settings.calibrationOffsetX)
            .putFloat(KEY_CAL_OFFSET_Y, settings.calibrationOffsetY)
            .putFloat(KEY_CAL_SCALE, settings.calibrationScale)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "ink_settings"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_THEME = "theme"
        private const val KEY_TOLERANCE = "tolerance"
        private const val KEY_HINT_SPEED = "hint_speed"
        private const val KEY_SHOW_GRID = "show_grid"
        private const val KEY_GHOST = "ghost_stage"
        private const val KEY_READING_AIDS = "reading_aids"
        private const val KEY_TEXT_SCALE = "text_scale"
        private const val KEY_REDUCE_MOTION = "reduce_motion"
        private const val KEY_HAPTICS = "haptics"
        private const val KEY_LEFT_HAND = "left_hand"
        private const val KEY_ASSIST_MODE = "assist_mode"
        private const val KEY_DAILY_GOAL = "daily_goal"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_REMINDERS_ENABLED = "reminders_enabled"
        private const val KEY_REMINDER_HOUR = "reminder_hour"
        private const val KEY_REMINDER_MINUTE = "reminder_minute"
        private const val KEY_CAL_OFFSET_X = "calibration_offset_x"
        private const val KEY_CAL_OFFSET_Y = "calibration_offset_y"
        private const val KEY_CAL_SCALE = "calibration_scale"
    }
}
