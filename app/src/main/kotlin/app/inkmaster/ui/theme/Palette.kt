package app.inkmaster.ui.theme

/**
 * Raw color tokens from docs/05-design-system.md. Kept as pure Long ARGB values so
 * the contrast test can verify them on the JVM without Android or Compose.
 * Composables must read colors from InkColors / MaterialTheme, never from raw hex.
 */
object Palette {
    // Light ("Paper")
    const val LIGHT_PAPER = 0xFFFAF7F0
    const val LIGHT_SURFACE = 0xFFFFFFFF
    const val LIGHT_SUNKEN = 0xFFF2EDE3
    const val LIGHT_INK = 0xFF1C1917
    const val LIGHT_INK_SECONDARY = 0xFF57534E
    const val LIGHT_INK_MUTED = 0xFF6B655D
    const val LIGHT_BORDER = 0xFFE4DDD0
    const val LIGHT_BORDER_STRONG = 0xFFCFC6B6
    const val LIGHT_ACCENT = 0xFFB45309
    const val LIGHT_ACCENT_SOFT = 0xFFFBEBD7
    const val LIGHT_ON_ACCENT_SOFT = 0xFF9A4507
    const val LIGHT_SUCCESS = 0xFF127336
    const val LIGHT_SUCCESS_SOFT = 0xFFE7F3EA
    const val LIGHT_DANGER = 0xFFB91C1C
    const val LIGHT_DANGER_SOFT = 0xFFFBE9E9
    const val LIGHT_FOCUS = 0xFF1D4ED8
    const val LIGHT_JA = 0xFF4338CA
    const val LIGHT_KO = 0xFF0F766E
    const val LIGHT_GRID_LINE = 0xFFD8D0C1
    const val LIGHT_GRID_CENTER = 0xFFC9BFAE

    // Dark ("Night desk")
    const val DARK_PAPER = 0xFF12100E
    const val DARK_SURFACE = 0xFF1C1917
    const val DARK_SUNKEN = 0xFF26221E
    const val DARK_INK = 0xFFF5F1E8
    const val DARK_INK_SECONDARY = 0xFFC4BDB2
    const val DARK_INK_MUTED = 0xFFA8A29E
    const val DARK_BORDER = 0xFF332E28
    const val DARK_BORDER_STRONG = 0xFF4A443C
    const val DARK_ACCENT = 0xFFFBBF24
    const val DARK_ACCENT_SOFT = 0xFF3A2A12
    const val DARK_ON_ACCENT_SOFT = 0xFFFBBF24
    const val DARK_SUCCESS = 0xFF4ADE80
    const val DARK_SUCCESS_SOFT = 0xFF12291A
    const val DARK_DANGER = 0xFFF87171
    const val DARK_DANGER_SOFT = 0xFF331616
    const val DARK_FOCUS = 0xFF93C5FD
    const val DARK_JA = 0xFFA5B4FC
    const val DARK_KO = 0xFF5EEAD4
    const val DARK_GRID_LINE = 0xFF8A8175
    const val DARK_GRID_CENTER = 0xFFA09688
}
