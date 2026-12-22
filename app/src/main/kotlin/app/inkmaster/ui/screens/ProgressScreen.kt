package app.inkmaster.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.inkmaster.data.AppSettings
import app.inkmaster.data.AttemptRecord
import app.inkmaster.domain.language.ContentBundle
import app.inkmaster.domain.language.LanguageId
import app.inkmaster.domain.progress.CharacterProgress
import app.inkmaster.progress.DayAccuracy
import app.inkmaster.progress.HeatCell
import app.inkmaster.progress.Stats
import app.inkmaster.ui.components.EmptyState
import app.inkmaster.ui.components.GlyphBox
import app.inkmaster.ui.components.InkCard
import app.inkmaster.ui.components.InkIconButton
import app.inkmaster.ui.components.InkTopBar
import app.inkmaster.ui.components.LanguageChip
import app.inkmaster.ui.components.ProgressBar
import app.inkmaster.ui.components.ProgressRing
import app.inkmaster.ui.components.SectionHeader
import app.inkmaster.ui.components.TextActionButton
import app.inkmaster.ui.components.formatPercent
import app.inkmaster.ui.components.levelShortName
import app.inkmaster.ui.icons.InkIcons
import app.inkmaster.ui.theme.LocalInkColors
import app.inkmaster.ui.theme.Radius
import app.inkmaster.ui.theme.body
import app.inkmaster.ui.theme.bodyStrong
import app.inkmaster.ui.theme.caption
import app.inkmaster.ui.theme.label
import app.inkmaster.ui.theme.title
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Quiet evidence of practice: goal, streak, accuracy trend, heatmap, mastery
 * by level, and the characters that need the most attention. Every number is
 * derived from stored progress and attempts.
 */
@Composable
fun ProgressScreen(
    settings: AppSettings,
    bundle: ContentBundle,
    progress: List<CharacterProgress>,
    attempts: List<AttemptRecord>,
    nowMillis: Long,
    onBack: () -> Unit,
    onLanguageChange: (LanguageId) -> Unit,
    onOpenSettings: () -> Unit,
    onStartQueue: (queue: List<String>, startIndex: Int) -> Unit,
    onStartHome: () -> Unit
) {
    val colors = LocalInkColors.current
    val accent = colors.languageAccent(settings.language)
    val zone = remember { ZoneId.systemDefault() }
    val todayDate = remember(nowMillis) { Stats.localDate(nowMillis, zone) }
    val progressById = remember(progress) { progress.associateBy { it.contentId } }
    val knownIds = remember(bundle) { bundle.characters.map { it.id }.toSet() }
    val hasAnyPractice = attempts.isNotEmpty() || progress.any { it.attempts > 0 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper)
    ) {
        InkTopBar(
            onBack = onBack,
            title = { Text("Progress", style = MaterialTheme.typography.title, color = colors.ink) },
            actions = {
                LanguageChip(current = settings.language, onSelect = onLanguageChange)
                InkIconButton(
                    icon = InkIcons.Settings,
                    contentDescription = "Settings",
                    onClick = onOpenSettings
                )
            }
        )

        if (!hasAnyPractice) {
            Column(Modifier.weight(1f)) {
                EmptyState(
                    icon = InkIcons.Chart,
                    title = "No practice yet",
                    message = "Your first session will fill this in.",
                    actionLabel = "Start practising",
                    onAction = onStartHome
                )
            }
            return@Column
        }

        val todayCount = remember(attempts, nowMillis) { Stats.todayCount(attempts, nowMillis, zone) }
        val goal = settings.dailyGoal.coerceAtLeast(1)
        val streak = remember(attempts, nowMillis) { Stats.streak(attempts, nowMillis, zone) }
        val bestStreak = remember(attempts) { Stats.bestStreak(attempts, zone) }
        val totalChars = bundle.characters.size
        val mastered = remember(progress, knownIds) {
            progress.count { it.mastered && it.contentId in knownIds }
        }
        val averageAttempt = remember(attempts) {
            if (attempts.isEmpty()) 0f else attempts.map { it.score }.average().toFloat()
        }
        val daily = remember(attempts, nowMillis) { Stats.accuracyByDay(attempts, nowMillis, zone, 30) }
        val heat = remember(attempts, nowMillis) { Stats.heatmap(attempts, nowMillis, zone, 12) }
        val weak = remember(progress, bundle) {
            progress
                .asSequence()
                .filter { it.attempts > 0 }
                .mapNotNull { p -> bundle.character(p.contentId)?.let { c -> c to p } }
                .sortedWith(compareBy({ it.second.bestScore }, { it.second.lastScore }))
                .take(10)
                .toList()
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            // Daily goal + streak
            InkCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(
                        progress = todayCount.toFloat() / goal,
                        size = 72.dp,
                        stroke = 6.dp,
                        color = accent,
                        label = "$todayCount/$goal",
                        contentDescription = "Daily goal: $todayCount of $goal characters"
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Today", style = MaterialTheme.typography.title, color = colors.ink)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "$todayCount of $goal characters",
                            style = MaterialTheme.typography.body,
                            color = colors.inkSecondary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "$streak-day streak · best $bestStreak",
                            style = MaterialTheme.typography.caption,
                            color = colors.inkMuted
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                ProgressBar(
                    progress = todayCount.toFloat() / goal,
                    color = accent,
                    height = 5.dp
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    title = "Characters mastered",
                    value = "$mastered",
                    subtitle = "of $totalChars characters",
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    title = "Total attempts",
                    value = "${attempts.size}",
                    subtitle = "Average score ${formatPercent(averageAttempt)}",
                    modifier = Modifier.weight(1f)
                )
            }

            SectionHeader(
                title = "Accuracy trend",
                trailing = {
                    Text(
                        text = "Last 30 days",
                        style = MaterialTheme.typography.caption,
                        color = colors.inkMuted
                    )
                }
            )
            InkCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
                if (daily.isEmpty()) {
                    Text(
                        text = "Practice a few characters to see your trend.",
                        style = MaterialTheme.typography.body,
                        color = colors.inkSecondary
                    )
                } else {
                    val avg30 = daily.map { it.average }.average().toFloat()
                    val activeDays = daily.size
                    AccuracyChart(
                        data = daily,
                        start = todayDate.minusDays(29),
                        end = todayDate,
                        lineColor = accent,
                        contentDescription = "Accuracy trend over the last 30 days. Average ${formatPercent(avg30)} across $activeDays practiced ${if (activeDays == 1) "day" else "days"}."
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "30-day average ${formatPercent(avg30)}",
                            style = MaterialTheme.typography.caption,
                            color = colors.inkSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "100%",
                            style = MaterialTheme.typography.caption,
                            color = colors.inkMuted
                        )
                    }
                }
            }

            SectionHeader(
                title = "Practice days",
                trailing = {
                    Text(
                        text = "12 weeks",
                        style = MaterialTheme.typography.caption,
                        color = colors.inkMuted
                    )
                }
            )
            InkCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
                PracticeHeatmap(weeks = heat, accent = accent)
                Spacer(Modifier.height(10.dp))
                HeatLegend(accent = accent)
            }

            SectionHeader(title = "Mastery")
            InkCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(
                        progress = if (totalChars == 0) 0f else mastered.toFloat() / totalChars,
                        size = 84.dp,
                        stroke = 8.dp,
                        color = accent,
                        label = "$mastered/$totalChars",
                        contentDescription = "$mastered of $totalChars characters mastered"
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Characters mastered", style = MaterialTheme.typography.title, color = colors.ink)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (totalChars == 0) {
                                "No characters in this language yet."
                            } else {
                                "$mastered of $totalChars characters at 85% or higher three times in a row"
                            },
                            style = MaterialTheme.typography.caption,
                            color = colors.inkSecondary
                        )
                    }
                }
                val levels = bundle.levels.sortedBy { it.order }
                if (levels.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        levels.forEach { level ->
                            val chars = bundle.charactersFor(level.id)
                            if (chars.isNotEmpty()) {
                                val m = chars.count { progressById[it.id]?.mastered == true }
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = levelShortName(level),
                                            style = MaterialTheme.typography.label,
                                            color = colors.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "$m/${chars.size}",
                                            style = MaterialTheme.typography.caption,
                                            color = colors.inkMuted
                                        )
                                    }
                                    Spacer(Modifier.height(5.dp))
                                    ProgressBar(
                                        progress = m.toFloat() / chars.size,
                                        color = accent,
                                        height = 5.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (weak.isNotEmpty()) {
                SectionHeader(
                    title = "Weakest characters",
                    trailing = {
                        TextActionButton(
                            text = "Practice",
                            onClick = { onStartQueue(weak.map { it.first.id }, 0) }
                        )
                    }
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    weak.forEach { (character, p) ->
                        val lastWeak = attempts.lastOrNull { it.contentId == character.id }?.weakestDimension
                        InkCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onStartQueue(listOf(character.id), 0) },
                            padding = PaddingValues(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                GlyphBox(glyph = character.glyph, size = 46.dp, fontSize = 26f)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = character.meaning,
                                        style = MaterialTheme.typography.bodyStrong,
                                        color = colors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(1.dp))
                                    Text(
                                        text = "${p.attempts} ${if (p.attempts == 1) "attempt" else "attempts"} · best ${formatPercent(p.bestScore)}" +
                                            if (lastWeak != null) " · ${Stats.dimensionLabel(lastWeak)}" else "",
                                        style = MaterialTheme.typography.caption,
                                        color = colors.inkMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = formatPercent(p.bestScore),
                                    style = MaterialTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.onAccentSoft
                                )
                                Spacer(Modifier.width(2.dp))
                                Icon(
                                    InkIcons.Chevron,
                                    contentDescription = null,
                                    tint = colors.inkMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun StatTile(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalInkColors.current
    InkCard(modifier = modifier, padding = PaddingValues(14.dp)) {
        Text(title, style = MaterialTheme.typography.caption, color = colors.inkMuted)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.title, color = colors.ink)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, style = MaterialTheme.typography.caption, color = colors.inkSecondary)
    }
}

@Composable
private fun AccuracyChart(
    data: List<DayAccuracy>,
    start: LocalDate,
    end: LocalDate,
    lineColor: Color,
    contentDescription: String
) {
    val colors = LocalInkColors.current
    val totalDays = ChronoUnit.DAYS.between(start, end).toInt().coerceAtLeast(1)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .semantics { this.contentDescription = contentDescription }
    ) {
        val inset = 4.dp.toPx()
        val left = inset
        val right = size.width - inset
        val top = inset
        val bottom = size.height - inset
        val gridColor = colors.border
        listOf(0f, 0.5f, 1f).forEach { fraction ->
            val y = bottom - (bottom - top) * fraction
            drawLine(
                color = gridColor,
                start = Offset(left, y),
                end = Offset(right, y),
                strokeWidth = 1.dp.toPx()
            )
        }
        if (data.isEmpty()) return@Canvas
        val points = data.map { day ->
            val offsetDays = ChronoUnit.DAYS.between(start, day.date).toInt().coerceIn(0, totalDays)
            val x = left + (right - left) * (offsetDays.toFloat() / totalDays)
            val y = bottom - (bottom - top) * (day.average.coerceIn(0f, 100f) / 100f)
            Offset(x, y)
        }
        if (points.size == 1) {
            drawCircle(color = lineColor, radius = 4.dp.toPx(), center = points.first())
        } else {
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            points.forEach { point ->
                drawCircle(color = lineColor, radius = 2.5.dp.toPx(), center = point)
            }
        }
    }
}

private fun heatColor(level: Int, accent: Color, empty: Color, future: Boolean): Color = when {
    future -> Color.Transparent
    level <= 0 -> empty
    level == 1 -> accent.copy(alpha = 0.25f)
    level == 2 -> accent.copy(alpha = 0.45f)
    level == 3 -> accent.copy(alpha = 0.70f)
    else -> accent
}

@Composable
private fun PracticeHeatmap(weeks: List<List<HeatCell>>, accent: Color) {
    val colors = LocalInkColors.current
    val activeDays = weeks.flatten().count { !it.future && it.count > 0 }
    val description = "Practice heatmap for the last 12 weeks. $activeDays active ${if (activeDays == 1) "day" else "days"}."
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        weeks.forEach { week ->
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                week.forEach { cell ->
                    val level = Stats.heatLevel(cell.count)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(3.dp))
                            .background(heatColor(level, accent, colors.sunken, cell.future))
                    )
                }
            }
        }
    }
}

@Composable
private fun HeatLegend(accent: Color) {
    val colors = LocalInkColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("less", style = MaterialTheme.typography.caption, color = colors.inkMuted)
        Spacer(Modifier.width(6.dp))
        for (level in 0..4) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(RoundedCornerShape(Radius.xs))
                    .background(heatColor(level, accent, colors.sunken, future = false))
            )
            Spacer(Modifier.width(3.dp))
        }
        Spacer(Modifier.width(3.dp))
        Text("more", style = MaterialTheme.typography.caption, color = colors.inkMuted)
    }
}
