package app.inkmaster.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.inkmaster.data.AppSettings
import app.inkmaster.data.AttemptRecord
import app.inkmaster.domain.language.Character
import app.inkmaster.domain.language.ContentBundle
import app.inkmaster.domain.language.LanguageId
import app.inkmaster.domain.language.Level
import app.inkmaster.domain.progress.CharacterProgress
import app.inkmaster.progress.Stats
import app.inkmaster.ui.components.GlyphBox
import app.inkmaster.ui.components.InkCard
import app.inkmaster.ui.components.InkIconButton
import app.inkmaster.ui.components.LanguageChip
import app.inkmaster.ui.components.LevelTagBox
import app.inkmaster.ui.components.PrimaryButton
import app.inkmaster.ui.components.ProgressBar
import app.inkmaster.ui.components.ProgressRing
import app.inkmaster.ui.components.SectionHeader
import app.inkmaster.ui.components.formatDayHeading
import app.inkmaster.ui.components.formatPercent
import app.inkmaster.ui.components.levelShortName
import app.inkmaster.ui.components.languageNameEnglish
import app.inkmaster.ui.components.relativeTime
import app.inkmaster.ui.icons.InkIcons
import app.inkmaster.ui.theme.LocalInkColors
import app.inkmaster.ui.theme.Radius
import app.inkmaster.ui.theme.body
import app.inkmaster.ui.theme.bodyStrong
import app.inkmaster.ui.theme.caption
import app.inkmaster.ui.theme.h2
import app.inkmaster.ui.theme.label
import app.inkmaster.ui.theme.title
import java.time.ZoneId
import kotlin.math.roundToInt

private data class ContinueTarget(
    val level: Level,
    val character: Character,
    val queue: List<String>,
    val index: Int,
    val lastPracticedMillis: Long
)

/**
 * Home: brand bar, a quiet meta line, one clear continue action, the daily goal,
 * and the level list. Every number comes from stored progress or attempts.
 */
@Composable
fun HomeScreen(
    settings: AppSettings,
    bundle: ContentBundle,
    progress: List<CharacterProgress>,
    progressById: Map<String, CharacterProgress>,
    attempts: List<AttemptRecord>,
    nowMillis: Long,
    onLanguageChange: (LanguageId) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLevel: (Level) -> Unit,
    onStartCharacter: (level: Level, queue: List<String>, startIndex: Int) -> Unit,
    onStartListen: (queue: List<String>, startIndex: Int) -> Unit
) {
    val colors = LocalInkColors.current
    val zone = remember { ZoneId.systemDefault() }
    val todayCount = remember(attempts, nowMillis) { Stats.todayCount(attempts, nowMillis, zone) }
    val minutesToday = remember(todayCount) { Stats.minutesFor(todayCount) }
    val knownIds = remember(bundle) { bundle.characters.map { it.id }.toSet() }
    val dueQueue = remember(progress, nowMillis, knownIds) {
        Stats.dueReviewIds(progress, nowMillis, knownIds)
    }
    val due = dueQueue.size

    val continueTarget = remember(bundle, progressById, progress) {
        findContinueTarget(bundle, progress, progressById)
    }
    val listenQueue = remember(dueQueue, continueTarget) {
        if (dueQueue.isNotEmpty()) dueQueue else continueTarget?.queue.orEmpty()
    }
    val listenIndex = remember(dueQueue, continueTarget, listenQueue) {
        if (dueQueue.isNotEmpty()) {
            0
        } else if (continueTarget != null && continueTarget.queue.isNotEmpty()) {
            continueTarget.index.coerceIn(0, continueTarget.queue.lastIndex)
        } else {
            0
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(colors.ink),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "永",
                    style = MaterialTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.paper
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Ink Master",
                style = MaterialTheme.typography.title,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            LanguageChip(current = settings.language, onSelect = onLanguageChange)
            InkIconButton(icon = InkIcons.Search, contentDescription = "Search", onClick = onOpenSearch)
            InkIconButton(icon = InkIcons.Chart, contentDescription = "Progress", onClick = onOpenProgress)
            InkIconButton(icon = InkIcons.Settings, contentDescription = "Settings", onClick = onOpenSettings)
        }

        Spacer(Modifier.height(4.dp))

        val heading = remember(nowMillis, zone) { formatDayHeading(nowMillis, zone) }
        val dueColor = if (due > 0) colors.languageAccent(settings.language) else colors.inkMuted
        val meta = buildAnnotatedString {
            append("$heading · $minutesToday min today · ")
            withStyle(SpanStyle(color = dueColor, fontWeight = FontWeight.SemiBold)) {
                append(when {
                    due > 0 -> "$due ${if (due == 1) "review" else "reviews"} due"
                    progress.any { it.attempts > 0 } -> "No reviews due"
                    else -> "No reviews yet"
                })
            }
        }
        Text(
            text = meta,
            style = MaterialTheme.typography.caption,
            color = colors.inkSecondary,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
        )

        Column(Modifier.padding(horizontal = 16.dp)) {
            if (continueTarget != null) {
                ContinueCard(
                    target = continueTarget,
                    settings = settings,
                    progressById = progressById,
                    nowMillis = nowMillis,
                    onClick = {
                        onStartCharacter(continueTarget.level, continueTarget.queue, continueTarget.index)
                    }
                )
                Spacer(Modifier.height(12.dp))
            }

            DailyGoalCard(todayCount = todayCount, dailyGoal = settings.dailyGoal)

            if (listenQueue.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                ListenAndWriteCard(
                    dueCount = dueQueue.size,
                    onClick = { onStartListen(listenQueue, listenIndex) }
                )
            }

            SectionHeader(title = "Levels")
            val sortedLevels = bundle.levels.sortedBy { it.order }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                sortedLevels.forEach { level ->
                    val chars = bundle.charactersFor(level.id)
                    val mastered = chars.count { progressById[it.id]?.mastered == true }
                    LevelCard(
                        level = level,
                        characterCount = chars.size,
                        masteredCount = mastered,
                        settings = settings,
                        onClick = { onOpenLevel(level) }
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

private fun findContinueTarget(
    bundle: ContentBundle,
    progress: List<CharacterProgress>,
    progressById: Map<String, CharacterProgress>
): ContinueTarget? {
    val recent = progress
        .asSequence()
        .filter { it.attempts > 0 }
        .filter { bundle.character(it.contentId) != null }
        .maxByOrNull { it.lastPracticedMillis }
    if (recent != null) {
        val character = bundle.character(recent.contentId)!!
        val level = bundle.levels.firstOrNull { it.id == character.levelId } ?: return null
        val queue = bundle.charactersFor(level.id).map { it.id }
        val index = queue.indexOf(character.id).coerceAtLeast(0)
        return ContinueTarget(
            level = level,
            character = character,
            queue = queue,
            index = index,
            lastPracticedMillis = recent.lastPracticedMillis
        )
    }
    val firstLevel = bundle.levels.sortedBy { it.order }.firstOrNull { level ->
        bundle.charactersFor(level.id).isNotEmpty()
    } ?: return null
    val queue = bundle.charactersFor(firstLevel.id).map { it.id }
    val firstChar = bundle.charactersFor(firstLevel.id).firstOrNull() ?: return null
    return ContinueTarget(
        level = firstLevel,
        character = firstChar,
        queue = queue,
        index = 0,
        lastPracticedMillis = 0L
    )
}

@Composable
private fun ContinueCard(
    target: ContinueTarget,
    settings: AppSettings,
    progressById: Map<String, CharacterProgress>,
    nowMillis: Long,
    onClick: () -> Unit
) {
    val colors = LocalInkColors.current
    val accent = colors.languageAccent(settings.language)
    val chars = target.queue.mapNotNull { progressById[it] }
    val mastered = chars.count { it.mastered }
    val fraction = if (target.queue.isEmpty()) 0f else mastered.toFloat() / target.queue.size
    val targetProgress = progressById[target.character.id]
    val hasPracticed = targetProgress != null && targetProgress.attempts > 0

    InkCard(onClick = onClick, padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlyphBox(glyph = target.character.glyph, size = 72.dp, fontSize = 42f)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Continue practice", style = MaterialTheme.typography.title, color = colors.ink)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${levelShortName(target.level)} · Character ${target.index + 1} of ${target.queue.size}",
                    style = MaterialTheme.typography.caption,
                    color = colors.inkSecondary
                )
                Spacer(Modifier.height(9.dp))
                ProgressBar(progress = fraction, color = accent, height = 5.dp)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (target.lastPracticedMillis > 0L) {
                    "Last practiced ${relativeTime(target.lastPracticedMillis, nowMillis)}"
                } else {
                    "Start with your first character"
                },
                style = MaterialTheme.typography.caption,
                color = colors.inkMuted,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.ink)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (hasPracticed) "Continue" else "Begin",
                    style = MaterialTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.paper
                )
            }
        }
    }
}

@Composable
private fun DailyGoalCard(todayCount: Int, dailyGoal: Int) {
    val colors = LocalInkColors.current
    val goal = dailyGoal.coerceAtLeast(1)
    val fraction = todayCount.toFloat() / goal
    val remaining = (goal - todayCount).coerceAtLeast(0)
    InkCard(padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(
                progress = fraction,
                size = 70.dp,
                stroke = 6.dp,
                label = "$todayCount/$goal",
                contentDescription = "Daily goal: $todayCount of $goal characters"
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("Daily goal", style = MaterialTheme.typography.title, color = colors.ink)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (remaining == 0) {
                        "Goal met for today."
                    } else {
                        "$remaining ${if (remaining == 1) "character" else "characters"} left · about ${Stats.minutesFor(remaining)} min"
                    },
                    style = MaterialTheme.typography.caption,
                    color = colors.inkSecondary
                )
                Spacer(Modifier.height(8.dp))
                ProgressBar(progress = fraction, height = 5.dp)
            }
        }
    }
}

@Composable
private fun ListenAndWriteCard(dueCount: Int, onClick: () -> Unit) {
    val colors = LocalInkColors.current
    InkCard(onClick = onClick, padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    InkIcons.Speaker,
                    contentDescription = null,
                    tint = colors.onAccentSoft,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Listen & write", style = MaterialTheme.typography.title, color = colors.ink)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (dueCount > 0) {
                        "$dueCount due ${if (dueCount == 1) "review" else "reviews"} · hear it, then write it"
                    } else {
                        "Hear a character, then write it from memory"
                    },
                    style = MaterialTheme.typography.caption,
                    color = colors.inkSecondary
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                InkIcons.Chevron,
                contentDescription = null,
                tint = colors.inkMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun LevelCard(
    level: Level,
    characterCount: Int,
    masteredCount: Int,
    settings: AppSettings,
    onClick: () -> Unit
) {
    val colors = LocalInkColors.current
    val accent = colors.languageAccent(settings.language)
    val fraction = if (characterCount == 0) 0f else masteredCount.toFloat() / characterCount
    InkCard(onClick = onClick, padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LevelTagBox(level)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = levelShortName(level),
                    style = MaterialTheme.typography.bodyStrong,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$characterCount ${if (characterCount == 1) "character" else "characters"}",
                    style = MaterialTheme.typography.caption,
                    color = colors.inkSecondary
                )
                Spacer(Modifier.height(8.dp))
                ProgressBar(progress = fraction, color = accent, height = 5.dp)
                Spacer(Modifier.height(5.dp))
                Text(
                    text = if (masteredCount > 0) {
                        "${(fraction * 100f).roundToInt()}% mastered"
                    } else {
                        "Not started"
                    },
                    style = MaterialTheme.typography.caption,
                    color = colors.inkMuted
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(InkIcons.Chevron, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(18.dp))
        }
    }
}
