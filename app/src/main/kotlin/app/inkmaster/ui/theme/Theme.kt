package app.inkmaster.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import app.inkmaster.data.AppSettings
import app.inkmaster.data.ThemeMode
import app.inkmaster.domain.language.LanguageId

@Immutable
data class InkColors(
    val isDark: Boolean,
    val paper: Color,
    val surface: Color,
    val sunken: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val border: Color,
    val borderStrong: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccentSoft: Color,
    val success: Color,
    val successSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val focus: Color,
    val ja: Color,
    val ko: Color,
    val gridLine: Color,
    val gridCenter: Color,
    val ghostFull: Color,
    val ghostFaint: Color,
    val ghostAccepted: Color,
    val userInk: Color,
    val strokeCorrect: Color,
    val strokeWrong: Color,
    val hint: Color,
    val scrim: Color,
    val onPrimary: Color
) {
    fun languageAccent(language: LanguageId): Color = when (language) {
        LanguageId.ZH -> accent
        LanguageId.JA -> ja
        LanguageId.KO -> ko
    }
}

private fun lightColors(): InkColors {
    val ink = Color(Palette.LIGHT_INK)
    return InkColors(
        isDark = false,
        paper = Color(Palette.LIGHT_PAPER),
        surface = Color(Palette.LIGHT_SURFACE),
        sunken = Color(Palette.LIGHT_SUNKEN),
        ink = ink,
        inkSecondary = Color(Palette.LIGHT_INK_SECONDARY),
        inkMuted = Color(Palette.LIGHT_INK_MUTED),
        border = Color(Palette.LIGHT_BORDER),
        borderStrong = Color(Palette.LIGHT_BORDER_STRONG),
        accent = Color(Palette.LIGHT_ACCENT),
        accentSoft = Color(Palette.LIGHT_ACCENT_SOFT),
        onAccentSoft = Color(Palette.LIGHT_ON_ACCENT_SOFT),
        success = Color(Palette.LIGHT_SUCCESS),
        successSoft = Color(Palette.LIGHT_SUCCESS_SOFT),
        danger = Color(Palette.LIGHT_DANGER),
        dangerSoft = Color(Palette.LIGHT_DANGER_SOFT),
        focus = Color(Palette.LIGHT_FOCUS),
        ja = Color(Palette.LIGHT_JA),
        ko = Color(Palette.LIGHT_KO),
        gridLine = Color(Palette.LIGHT_GRID_LINE).copy(alpha = 0.55f),
        gridCenter = Color(Palette.LIGHT_GRID_CENTER).copy(alpha = 0.45f),
        ghostFull = ink.copy(alpha = 0.12f),
        ghostFaint = ink.copy(alpha = 0.07f),
        ghostAccepted = ink.copy(alpha = 0.20f),
        userInk = ink,
        strokeCorrect = Color(Palette.LIGHT_SUCCESS),
        strokeWrong = Color(Palette.LIGHT_DANGER),
        hint = Color(Palette.LIGHT_ACCENT).copy(alpha = 0.70f),
        scrim = ink.copy(alpha = 0.32f),
        onPrimary = Color(Palette.LIGHT_PAPER)
    )
}

private fun darkColors(): InkColors {
    val ink = Color(Palette.DARK_INK)
    return InkColors(
        isDark = true,
        paper = Color(Palette.DARK_PAPER),
        surface = Color(Palette.DARK_SURFACE),
        sunken = Color(Palette.DARK_SUNKEN),
        ink = ink,
        inkSecondary = Color(Palette.DARK_INK_SECONDARY),
        inkMuted = Color(Palette.DARK_INK_MUTED),
        border = Color(Palette.DARK_BORDER),
        borderStrong = Color(Palette.DARK_BORDER_STRONG),
        accent = Color(Palette.DARK_ACCENT),
        accentSoft = Color(Palette.DARK_ACCENT_SOFT),
        onAccentSoft = Color(Palette.DARK_ON_ACCENT_SOFT),
        success = Color(Palette.DARK_SUCCESS),
        successSoft = Color(Palette.DARK_SUCCESS_SOFT),
        danger = Color(Palette.DARK_DANGER),
        dangerSoft = Color(Palette.DARK_DANGER_SOFT),
        focus = Color(Palette.DARK_FOCUS),
        ja = Color(Palette.DARK_JA),
        ko = Color(Palette.DARK_KO),
        gridLine = Color(Palette.DARK_GRID_LINE).copy(alpha = 0.35f),
        gridCenter = Color(Palette.DARK_GRID_LINE).copy(alpha = 0.28f),
        ghostFull = ink.copy(alpha = 0.12f),
        ghostFaint = ink.copy(alpha = 0.07f),
        ghostAccepted = ink.copy(alpha = 0.20f),
        userInk = ink,
        strokeCorrect = Color(Palette.DARK_SUCCESS),
        strokeWrong = Color(Palette.DARK_DANGER),
        hint = Color(Palette.DARK_ACCENT).copy(alpha = 0.70f),
        scrim = Color(Palette.DARK_PAPER).copy(alpha = 0.6f),
        onPrimary = Color(Palette.DARK_PAPER)
    )
}

@Immutable
data class InkTextStyles(
    val displayCharacter: TextStyle,
    val h1: TextStyle,
    val h2: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
    val reading: TextStyle,
    val characterLarge: TextStyle
)

private fun inkTextStyles(): InkTextStyles {
    val family = FontFamily.SansSerif
    return InkTextStyles(
        displayCharacter = TextStyle(fontFamily = family, fontWeight = FontWeight.Medium, fontSize = 96.sp, lineHeight = 104.sp),
        h1 = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp),
        h2 = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
        title = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
        body = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
        bodyStrong = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
        label = TextStyle(fontFamily = family, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
        caption = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
        reading = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
        characterLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 64.sp, lineHeight = 72.sp)
    )
}

val LocalInkColors = staticCompositionLocalOf { lightColors() }
val LocalInkType = staticCompositionLocalOf { inkTextStyles() }
val LocalReduceMotion = staticCompositionLocalOf { false }

/** Short aliases so screens can write `MaterialTheme.typography.label` etc. */
val Typography.h1: TextStyle get() = headlineLarge
val Typography.h2: TextStyle get() = headlineMedium
val Typography.title: TextStyle get() = titleLarge
val Typography.body: TextStyle get() = bodyLarge
val Typography.bodyStrong: TextStyle get() = titleMedium
val Typography.label: TextStyle get() = labelLarge
val Typography.caption: TextStyle get() = bodySmall
val Typography.reading: TextStyle
    @Composable @androidx.compose.runtime.ReadOnlyComposable get() = LocalInkType.current.reading

object Spacing {
    val xs = 2.dp
    val sm = 4.dp
    val smd = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
    val huge = 40.dp
    val giant = 48.dp
}

object Radius {
    val xs = 6.dp
    val sm = 10.dp
    val md = 14.dp
    val lg = 20.dp
    val xl = 28.dp
}

object Motion {
    const val press = 120
    const val state = 180
    const val page = 240
    const val sheet = 280
    const val strokeHint = 500
    const val replay = 400
    const val verdictWrongFlash = 350
    const val verdictCorrectHold = 400
}

@Composable
fun InkTheme(
    settings: AppSettings,
    systemDark: Boolean = isSystemInDarkTheme(),
    systemAnimatorDisabled: Boolean = false,
    content: @Composable () -> Unit
) {
    val dark = when (settings.theme) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colors = if (dark) darkColors() else lightColors()
    val type = inkTextStyles()
    val reduceMotion = settings.reduceMotion || systemAnimatorDisabled

    val materialColors = if (dark) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onPrimary,
            primaryContainer = colors.accentSoft,
            onPrimaryContainer = colors.onAccentSoft,
            secondary = colors.inkSecondary,
            onSecondary = colors.surface,
            background = colors.paper,
            onBackground = colors.ink,
            surface = colors.surface,
            onSurface = colors.ink,
            surfaceVariant = colors.sunken,
            onSurfaceVariant = colors.inkSecondary,
            outline = colors.borderStrong,
            outlineVariant = colors.border,
            error = colors.danger,
            onError = colors.paper,
            scrim = colors.scrim
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onPrimary,
            primaryContainer = colors.accentSoft,
            onPrimaryContainer = colors.onAccentSoft,
            secondary = colors.inkSecondary,
            onSecondary = colors.surface,
            background = colors.paper,
            onBackground = colors.ink,
            surface = colors.surface,
            onSurface = colors.ink,
            surfaceVariant = colors.sunken,
            onSurfaceVariant = colors.inkSecondary,
            outline = colors.borderStrong,
            outlineVariant = colors.border,
            error = colors.danger,
            onError = colors.paper,
            scrim = colors.scrim
        )
    }
    val typography = Typography(
        headlineLarge = type.h1,
        headlineMedium = type.h2,
        titleLarge = type.title,
        titleMedium = type.bodyStrong,
        bodyLarge = type.body,
        bodyMedium = type.body,
        bodySmall = type.caption,
        labelLarge = type.label,
        labelMedium = type.label,
        labelSmall = type.caption
    )
    val shapes = Shapes(
        extraSmall = RoundedCornerShape(Radius.xs),
        small = RoundedCornerShape(Radius.sm),
        medium = RoundedCornerShape(Radius.md),
        large = RoundedCornerShape(Radius.lg),
        extraLarge = RoundedCornerShape(Radius.xl)
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            window.statusBarColor = colors.paper.toArgb()
            window.navigationBarColor = colors.paper.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    val baseDensity = LocalDensity.current
    val scaledDensity = Density(
        density = baseDensity.density,
        fontScale = (baseDensity.fontScale * settings.textScale).coerceIn(0.85f, 2f)
    )

    CompositionLocalProvider(
        LocalInkColors provides colors,
        LocalInkType provides type,
        LocalReduceMotion provides reduceMotion,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
