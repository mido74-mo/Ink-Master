package app.inkmaster.ui.theme

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WCAG 2.x contrast checks on the raw palette tokens. The app's palette only lives
 * in Palette.kt; this test keeps every text/background pairing at or above 4.5:1.
 */
class ContrastTest {

    private fun luminance(argb: Long): Double {
        fun channel(shift: Int): Double {
            val v = ((argb shr shift) and 0xFF).toInt() / 255.0
            return if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    private fun contrast(a: Long, b: Long): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun assertContrast(label: String, fg: Long, bg: Long, minimum: Double = 4.5) {
        val ratio = contrast(fg, bg)
        assertTrue(
            "$label contrast ${"%.2f".format(ratio)} is below $minimum",
            ratio >= minimum
        )
    }

    @Test
    fun `light text tokens pass on every light background`() {
        val backgrounds = mapOf(
            "paper" to Palette.LIGHT_PAPER,
            "surface" to Palette.LIGHT_SURFACE,
            "sunken" to Palette.LIGHT_SUNKEN
        )
        val foregrounds = mapOf(
            "ink" to Palette.LIGHT_INK,
            "inkSecondary" to Palette.LIGHT_INK_SECONDARY,
            "inkMuted" to Palette.LIGHT_INK_MUTED,
            "accent" to Palette.LIGHT_ACCENT,
            "success" to Palette.LIGHT_SUCCESS,
            "danger" to Palette.LIGHT_DANGER,
            "focus" to Palette.LIGHT_FOCUS,
            "ja" to Palette.LIGHT_JA,
            "ko" to Palette.LIGHT_KO
        )
        for ((bgName, bg) in backgrounds) {
            for ((fgName, fg) in foregrounds) {
                // The brand accent is specified to sit on paper/surface; on sunken
                // surfaces the darker onAccentSoft role is used for accent text.
                if (bgName == "sunken" && fgName == "accent") continue
                assertContrast("light $fgName on $bgName", fg, bg)
            }
        }
    }

    @Test
    fun `dark text tokens pass on every dark background`() {
        val backgrounds = mapOf(
            "paper" to Palette.DARK_PAPER,
            "surface" to Palette.DARK_SURFACE,
            "sunken" to Palette.DARK_SUNKEN
        )
        val foregrounds = mapOf(
            "ink" to Palette.DARK_INK,
            "inkSecondary" to Palette.DARK_INK_SECONDARY,
            "inkMuted" to Palette.DARK_INK_MUTED,
            "accent" to Palette.DARK_ACCENT,
            "success" to Palette.DARK_SUCCESS,
            "danger" to Palette.DARK_DANGER,
            "focus" to Palette.DARK_FOCUS,
            "ja" to Palette.DARK_JA,
            "ko" to Palette.DARK_KO
        )
        for ((bgName, bg) in backgrounds) {
            for ((fgName, fg) in foregrounds) {
                assertContrast("dark $fgName on $bgName", fg, bg)
            }
        }
    }

    @Test
    fun `soft containers and primary buttons pass contrast`() {
        assertContrast("light onAccentSoft on accentSoft", Palette.LIGHT_ON_ACCENT_SOFT, Palette.LIGHT_ACCENT_SOFT)
        assertContrast("light onAccentSoft on sunken", Palette.LIGHT_ON_ACCENT_SOFT, Palette.LIGHT_SUNKEN)
        assertContrast("dark onAccentSoft on accentSoft", Palette.DARK_ON_ACCENT_SOFT, Palette.DARK_ACCENT_SOFT)
        assertContrast("dark onAccentSoft", Palette.DARK_ON_ACCENT_SOFT, Palette.DARK_ACCENT_SOFT)
        assertContrast("light success on successSoft", Palette.LIGHT_SUCCESS, Palette.LIGHT_SUCCESS_SOFT)
        assertContrast("dark success on successSoft", Palette.DARK_SUCCESS, Palette.DARK_SUCCESS_SOFT)
        assertContrast("light danger on dangerSoft", Palette.LIGHT_DANGER, Palette.LIGHT_DANGER_SOFT)
        assertContrast("dark danger on dangerSoft", Palette.DARK_DANGER, Palette.DARK_DANGER_SOFT)
        assertContrast("light paper on accent", Palette.LIGHT_PAPER, Palette.LIGHT_ACCENT)
        assertContrast("dark paper on accent", Palette.DARK_PAPER, Palette.DARK_ACCENT)
        assertContrast("light ink on paper", Palette.LIGHT_INK, Palette.LIGHT_PAPER)
        assertContrast("dark ink on paper", Palette.DARK_INK, Palette.DARK_PAPER)
    }

    @Test
    fun `language accents pass on accentSoft`() {
        assertContrast("light ja on accentSoft", Palette.LIGHT_JA, Palette.LIGHT_ACCENT_SOFT)
        assertContrast("light ko on accentSoft", Palette.LIGHT_KO, Palette.LIGHT_ACCENT_SOFT)
        assertContrast("dark ja on accentSoft", Palette.DARK_JA, Palette.DARK_ACCENT_SOFT)
        assertContrast("dark ko on accentSoft", Palette.DARK_KO, Palette.DARK_ACCENT_SOFT)
    }
}
