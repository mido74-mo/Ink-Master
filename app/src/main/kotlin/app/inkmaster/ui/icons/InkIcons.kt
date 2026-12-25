package app.inkmaster.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The single 24x24 icon family from docs/05-design-system.md §6 and design/mockups.html.
 * Every icon is a stroke or fill path using currentColor, tinted by Icon(tint = ...).
 */
object InkIcons {
    private fun circle(cx: Float, cy: Float, r: Float): String =
        "M${cx - r} $cy a $r $r 0 1 0 ${2 * r} 0 a $r $r 0 1 0 ${-2 * r} 0"

    private fun stroke(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            paths.forEach { d ->
                addPath(
                    pathData = addPathNodes(d),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.75f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round
                )
            }
        }.build()

    private fun filled(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            paths.forEach { d ->
                addPath(pathData = addPathNodes(d), fill = SolidColor(Color.Black))
            }
        }.build()

    val Back: ImageVector by lazy { stroke("Back", "M15 5l-7 7 7 7") }
    val More: ImageVector by lazy {
        filled("More", circle(12f, 5f, 1.5f), circle(12f, 12f, 1.5f), circle(12f, 19f, 1.5f))
    }
    val Settings: ImageVector by lazy {
        stroke(
            "Settings",
            circle(12f, 12f, 3.1f),
            "M19.4 15a1.7 1.7 0 0 0 .34 1.87l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.7 1.7 0 0 0-1.87-.34 1.7 1.7 0 0 0-1 1.55V21a2 2 0 1 1-4 0v-.09a1.7 1.7 0 0 0-1.11-1.55 1.7 1.7 0 0 0-1.87.34l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06A1.7 1.7 0 0 0 4.6 15a1.7 1.7 0 0 0-1.55-1H3a2 2 0 1 1 0-4h.09A1.7 1.7 0 0 0 4.6 8.9a1.7 1.7 0 0 0-.34-1.87l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06A1.7 1.7 0 0 0 8.96 4.6H9a1.7 1.7 0 0 0 1-1.55V3a2 2 0 1 1 4 0v.09a1.7 1.7 0 0 0 1 1.55 1.7 1.7 0 0 0 1.87-.34l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.7 1.7 0 0 0-.34 1.87V9a1.7 1.7 0 0 0 1.55 1H21a2 2 0 1 1 0 4h-.09a1.7 1.7 0 0 0-1.51 1z"
        )
    }
    val Undo: ImageVector by lazy {
        stroke("Undo", "M9 14L4 9l5-5", "M4 9h10.5a5.5 5.5 0 0 1 0 11H11")
    }
    val Eraser: ImageVector by lazy {
        stroke(
            "Eraser",
            "M20 20H8.6L3.3 14.7a2 2 0 0 1 0-2.9l6.5-6.5a2 2 0 0 1 2.9 0l6.6 6.6a2 2 0 0 1 0 2.9L12 20",
            "M7 11l6.5 6.5"
        )
    }
    val Bulb: ImageVector by lazy {
        stroke(
            "Hint",
            "M9 18h6",
            "M10 21h4",
            "M12 3a6 6 0 0 0-3.5 10.9c.5.35.85.9.95 1.5l.1.6h4.9l.1-.6c.1-.6.45-1.15.95-1.5A6 6 0 0 0 12 3z"
        )
    }
    val Grid: ImageVector by lazy {
        stroke("Grid", "M5.5 4h13a1.5 1.5 0 0 1 1.5 1.5v13a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 18.5v-13A1.5 1.5 0 0 1 5.5 4z", "M12 4v16M4 12h16")
    }
    val TextSize: ImageVector by lazy {
        stroke("TextSize", "M3 18L8 6l5 12", "M4.8 14h6.4", "M14.5 18l4-10 4 10", "M16 15h5")
    }
    val Eye: ImageVector by lazy {
        stroke("Eye", "M2.2 12S5.8 6 12 6s9.8 6 9.8 6-3.6 6-9.8 6S2.2 12 2.2 12z", circle(12f, 12f, 3f))
    }
    val EyeOff: ImageVector by lazy {
        stroke(
            "EyeOff",
            "M10.6 6.2A10.5 10.5 0 0 1 12 6c6.2 0 9.8 6 9.8 6a17 17 0 0 1-3 3.6",
            "M6.4 7.7A17 17 0 0 0 2.2 12S5.8 18 12 18a10.4 10.4 0 0 0 4.4-.95",
            "M9.9 9.9a3 3 0 0 0 4.2 4.2",
            "M3 3l18 18"
        )
    }
    val Check: ImageVector by lazy { stroke("Check", "M5 13l4.2 4.2L19 6.5") }
    val Close: ImageVector by lazy { stroke("Close", "M6 6l12 12M18 6L6 18") }
    val Clock: ImageVector by lazy {
        stroke("Clock", circle(12f, 12f, 9f), "M12 7.5V12l3.2 2")
    }
    val Target: ImageVector by lazy {
        ImageVector.Builder(
            name = "Target",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            listOf(circle(12f, 12f, 8.5f), circle(12f, 12f, 4.5f)).forEach { d ->
                addPath(
                    pathData = addPathNodes(d),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.75f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round
                )
            }
            addPath(pathData = addPathNodes(circle(12f, 12f, 1f)), fill = SolidColor(Color.Black))
        }.build()
    }
    val Book: ImageVector by lazy {
        stroke(
            "Book",
            "M4 5.5A2.5 2.5 0 0 1 6.5 3H20v15.5H6.5A2.5 2.5 0 0 0 4 21z",
            "M4 18.5V5.5",
            "M20 18.5H6.5"
        )
    }
    val Pen: ImageVector by lazy {
        stroke("Pen", "M12.5 20H21", "M16.4 3.6a2.1 2.1 0 0 1 3 3L7.5 18.5 3 20l1.5-4.5z")
    }
    val Chart: ImageVector by lazy {
        stroke("Chart", "M4 20V11", "M10 20V5", "M16 20v-6", "M21 20H3")
    }
    val Chevron: ImageVector by lazy { stroke("Chevron", "M9 5l7 7-7 7") }
    val Arrow: ImageVector by lazy { stroke("Arrow", "M4 12h15", "M13 6l6 6-6 6") }
    val Moon: ImageVector by lazy {
        stroke("Moon", "M20.5 14.2A8.6 8.6 0 1 1 10.3 3a6.9 6.9 0 0 0 10.2 11.2z")
    }
    val Sun: ImageVector by lazy {
        stroke(
            "Sun",
            circle(12f, 12f, 4f),
            "M12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2M5.3 5.3l1.4 1.4M17.3 17.3l1.4 1.4M18.7 5.3l-1.4 1.4M6.7 17.3l-1.4 1.4"
        )
    }
    val Seal: ImageVector by lazy {
        stroke(
            "Seal",
            circle(12f, 9f, 6f),
            "M8.4 13.5L7 21l5-2.6L17 21l-1.4-7.5",
            "M9.7 9l1.7 1.7 3.1-3.2"
        )
    }
    val Download: ImageVector by lazy {
        stroke("Download", "M12 3v12", "M7.5 10.5L12 15l4.5-4.5", "M4 21h16")
    }
    val Upload: ImageVector by lazy {
        stroke("Upload", "M12 16V4", "M7.5 8.5L12 4l4.5 4.5", "M4 21h16")
    }
    val Search: ImageVector by lazy {
        stroke("Search", circle(11f, 11f, 7f), "M20.2 20.2l-4.1-4.1")
    }
    val Bell: ImageVector by lazy {
        stroke(
            "Bell",
            "M18 8.5a6 6 0 0 0-12 0c0 6.5-2.5 8-2.5 8h17s-2.5-1.5-2.5-8",
            "M10 20.2a2.2 2.2 0 0 0 4 0"
        )
    }
    val Speaker: ImageVector by lazy {
        stroke(
            "Speaker",
            "M4 9.5h3.5L12 5.5v13l-4.5-4H4z",
            "M15.5 9a4.2 4.2 0 0 1 0 6",
            "M18.2 6.4a7.8 7.8 0 0 1 0 11.2"
        )
    }
    val Stop: ImageVector by lazy {
        filled(
            "Stop",
            "M7 6h10a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1z"
        )
    }
    val Replay: ImageVector by lazy {
        stroke("Replay", "M3.5 12a8.5 8.5 0 1 0 2.6-6.1L3.5 8.4", "M3.5 3.5v4.9h4.9")
    }
    val Info: ImageVector by lazy {
        ImageVector.Builder(
            name = "Info",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            listOf(circle(12f, 12f, 9f), "M12 11v5.5").forEach { d ->
                addPath(
                    pathData = addPathNodes(d),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.75f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round
                )
            }
            addPath(pathData = addPathNodes(circle(12f, 7.8f, 1f)), fill = SolidColor(Color.Black))
        }.build()
    }
}
