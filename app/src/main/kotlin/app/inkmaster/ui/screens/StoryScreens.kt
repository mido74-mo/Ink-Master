package app.inkmaster.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.inkmaster.data.AppSettings
import app.inkmaster.domain.language.Character
import app.inkmaster.domain.language.ContentBundle
import app.inkmaster.domain.language.Story
import app.inkmaster.domain.progress.CharacterProgress
import app.inkmaster.domain.scoring.CharacterScore
import app.inkmaster.practice.AssistScoring
import app.inkmaster.practice.PracticeOutcome
import app.inkmaster.practice.PracticeToolbar
import app.inkmaster.practice.PracticeWorkspace
import app.inkmaster.practice.ScoreSheet
import app.inkmaster.practice.rememberPracticeController
import app.inkmaster.speech.SpeechContent
import app.inkmaster.speech.SpeechReader
import app.inkmaster.ui.components.AccentRule
import app.inkmaster.ui.components.ConfirmDialog
import app.inkmaster.ui.components.EmptyState
import app.inkmaster.ui.components.InkCard
import app.inkmaster.ui.components.InkIconButton
import app.inkmaster.ui.components.InkTopBar
import app.inkmaster.ui.components.NoticeCard
import app.inkmaster.ui.components.PrimaryButton
import app.inkmaster.ui.components.SecondaryButton
import app.inkmaster.ui.components.formatPercent
import app.inkmaster.ui.components.levelShortName
import app.inkmaster.ui.icons.InkIcons
import app.inkmaster.ui.theme.LocalInkColors
import app.inkmaster.ui.theme.Radius
import app.inkmaster.ui.theme.body
import app.inkmaster.ui.theme.bodyStrong
import app.inkmaster.ui.theme.caption
import app.inkmaster.ui.theme.h2
import app.inkmaster.ui.theme.label
import app.inkmaster.ui.theme.reading
import app.inkmaster.ui.theme.title

private data class ParagraphGroup(
    val paragraphNumber: Int,
    val indices: List<Int>
)

/**
 * Map story characters to paragraphs by walking the paragraph text in order.
 * Characters that do not appear in the text are attached to the last paragraph
 * that has practice characters so nothing is hidden from the learner.
 */
private fun groupByParagraph(story: Story, practiceChars: List<Character>): List<ParagraphGroup> {
    if (practiceChars.isEmpty()) return emptyList()
    if (story.paragraphs.isEmpty()) return listOf(ParagraphGroup(1, practiceChars.indices.toList()))

    val groups = MutableList(story.paragraphs.size) { ArrayList<Int>() }
    val flat = ArrayList<Pair<Int, Char>>()
    story.paragraphs.forEachIndexed { pIndex, paragraph ->
        paragraph.text.forEach { c -> flat.add(pIndex to c) }
    }
    var cursor = 0
    val orphans = ArrayList<Int>()
    practiceChars.forEachIndexed { charIndex, character ->
        val glyph = character.glyph.firstOrNull()
        var found = -1
        for (i in cursor until flat.size) {
            if (glyph != null && flat[i].second == glyph) {
                found = i
                break
            }
        }
        if (found >= 0) {
            groups[flat[found].first].add(charIndex)
            cursor = found + 1
        } else {
            orphans.add(charIndex)
        }
    }
    if (orphans.isNotEmpty()) {
        val fallback = groups.indexOfLast { it.isNotEmpty() }.let { if (it >= 0) it else 0 }
        groups[fallback].addAll(orphans)
    }
    return groups.mapIndexedNotNull { pIndex, indices ->
        if (indices.isEmpty()) null else ParagraphGroup(pIndex + 1, indices.sorted())
    }
}

/** Read-first story view: title, optional reading aids, per-paragraph translation reveal, and a way into the writer. */
@Composable
fun StoryReaderScreen(
    story: Story,
    bundle: ContentBundle,
    settings: AppSettings,
    speech: SpeechReader,
    onBack: () -> Unit,
    onOpenWriter: () -> Unit
) {
    val colors = LocalInkColors.current
    val accent = colors.languageAccent(settings.language)
    val level = remember(bundle, story.levelId) { bundle.levels.firstOrNull { it.id == story.levelId } }
    val levelShort = level?.let { levelShortName(it) } ?: ""
    val storyNumber = remember(bundle, story) {
        val inLevel = bundle.storiesFor(story.levelId)
        inLevel.indexOfFirst { it.id == story.id } + 1
    }
    val revealed = remember(story.id) { mutableStateListOf<Int>() }
    val scrollState = rememberScrollState()
    val spokenStory = remember(story) { SpeechContent.story(story) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper)
    ) {
        InkTopBar(
            onBack = onBack,
            title = {
                Column {
                    Text("Reader", style = MaterialTheme.typography.title, color = colors.ink)
                    val subtitle = listOfNotNull(
                        levelShort.takeIf { it.isNotEmpty() },
                        if (storyNumber > 0) "Story $storyNumber" else null
                    ).joinToString(" · ")
                    if (subtitle.isNotEmpty()) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.caption,
                            color = colors.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            actions = {
                val speaking = speech.speakingText == spokenStory
                InkIconButton(
                    icon = if (speaking) InkIcons.Stop else InkIcons.Speaker,
                    contentDescription = if (speaking) "Stop reading" else "Read story aloud",
                    onClick = { speech.toggle(spokenStory, settings.language) }
                )
                InkIconButton(
                    icon = InkIcons.Pen,
                    contentDescription = "Practice story",
                    onClick = onOpenWriter
                )
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            val chipShape = RoundedCornerShape(50)
            Box(
                modifier = Modifier
                    .clip(chipShape)
                    .background(colors.accentSoft)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = listOfNotNull(
                        levelShort.takeIf { it.isNotEmpty() },
                        if (storyNumber > 0) "Story $storyNumber" else null
                    ).joinToString(" · ").ifEmpty { "Story" },
                    style = MaterialTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onAccentSoft,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(story.title, style = MaterialTheme.typography.h2, color = colors.ink)
            if (settings.readingAids && story.titleReading.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(story.titleReading, style = MaterialTheme.typography.reading, color = colors.inkSecondary)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${story.paragraphs.size} ${if (story.paragraphs.size == 1) "paragraph" else "paragraphs"} · ${story.characterIds.size} ${if (story.characterIds.size == 1) "character" else "characters"}",
                style = MaterialTheme.typography.caption,
                color = colors.inkMuted
            )

            if (story.reviewedBy == null) {
                Spacer(Modifier.height(12.dp))
                NoticeCard(text = "This story has not been reviewed by a teacher yet.")
            } else {
                Spacer(Modifier.height(8.dp))
                val credit = buildString {
                    append("Reviewed by ${story.reviewedBy}")
                    if (!story.reviewedOn.isNullOrBlank()) append(" · ${story.reviewedOn}")
                }
                Text(credit, style = MaterialTheme.typography.caption, color = colors.inkMuted)
            }

            Spacer(Modifier.height(18.dp))
            story.paragraphs.forEachIndexed { index, paragraph ->
                val isRevealed = index in revealed
                InkCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(16.dp)
                ) {
                    Text(paragraph.text, style = MaterialTheme.typography.body, color = colors.ink)
                    if (settings.readingAids && paragraph.reading.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            paragraph.reading,
                            style = MaterialTheme.typography.reading,
                            color = colors.inkSecondary
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radius.sm))
                            .background(colors.sunken)
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            if (isRevealed) {
                                Text(
                                    paragraph.translation,
                                    style = MaterialTheme.typography.body,
                                    color = colors.inkSecondary
                                )
                            } else {
                                Text(
                                    "Translation hidden.",
                                    style = MaterialTheme.typography.caption,
                                    color = colors.inkMuted
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        InkIconButton(
                            icon = if (isRevealed) InkIcons.EyeOff else InkIcons.Eye,
                            contentDescription = if (isRevealed) {
                                "Hide translation for paragraph ${index + 1}"
                            } else {
                                "Show translation for paragraph ${index + 1}"
                            },
                            onClick = {
                                if (isRevealed) revealed.remove(index) else revealed.add(index)
                            }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            Spacer(Modifier.height(6.dp))
            PrimaryButton(
                text = "Practice story",
                onClick = onOpenWriter,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

/** Write-first story view: trace every story character, grouped by paragraph. */
@Composable
fun StoryWriterScreen(
    story: Story,
    bundle: ContentBundle,
    settings: AppSettings,
    progressById: Map<String, CharacterProgress>,
    onRecord: (Character, CharacterScore, Boolean) -> PracticeOutcome,
    onBack: () -> Unit,
    onToggleGrid: () -> Unit
) {
    val colors = LocalInkColors.current
    val accent = colors.languageAccent(settings.language)
    val practiceChars = remember(story, bundle) {
        story.characterIds.mapNotNull { bundle.character(it) }
    }
    val groups = remember(story, practiceChars) { groupByParagraph(story, practiceChars) }

    if (practiceChars.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.paper)
        ) {
            InkTopBar(
                onBack = onBack,
                title = {
                    Column {
                        Text("Practice story", style = MaterialTheme.typography.title, color = colors.ink)
                        Text(
                            story.title,
                            style = MaterialTheme.typography.caption,
                            color = colors.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )
            EmptyState(
                icon = InkIcons.Pen,
                title = "Nothing to trace yet",
                message = "This story has no practice characters yet.",
                actionLabel = "Back",
                onAction = onBack
            )
        }
        return
    }

    var index by remember(story.id) { mutableIntStateOf(groups.firstOrNull()?.indices?.firstOrNull() ?: 0) }
    val done = remember(story.id) { mutableStateListOf<Int>() }
    val scores = remember(story.id) { mutableStateMapOf<Int, Float>() }
    var finished by remember(story.id) { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }

    val safeIndex = index.coerceIn(0, practiceChars.lastIndex)
    val current = practiceChars[safeIndex]
    val controller = rememberPracticeController(current, settings)
    var outcome by remember(current.id) { mutableStateOf<PracticeOutcome?>(null) }
    var sheetVisible by remember(current.id) { mutableStateOf(false) }

    val hasProgress = done.isNotEmpty() || outcome != null
    BackHandler(enabled = hasProgress && !finished) { confirmLeave = true }
    val requestBack: () -> Unit = {
        if (hasProgress && !finished) confirmLeave = true else onBack()
    }

    val lastIndex = practiceChars.lastIndex
    val nextLabel = when {
        index >= lastIndex -> "Finish story"
        else -> {
            val currentGroup = groups.indexOfFirst { it.indices.contains(safeIndex) }
            val nextGroup = groups.indexOfFirst { it.indices.contains(safeIndex + 1) }
            if (currentGroup >= 0 && nextGroup >= 0 && currentGroup != nextGroup) "Next paragraph" else "Next character"
        }
    }

    fun advance() {
        outcome = null
        sheetVisible = false
        if (index < lastIndex) index += 1 else finished = true
    }

    val scrollState = rememberScrollState()
    val paragraphScroll = rememberScrollState()
    val glyphScroll = rememberScrollState()

    val currentGroupIndex = groups.indexOfFirst { it.indices.contains(safeIndex) }.coerceAtLeast(0)
    val currentGroup = groups.getOrNull(currentGroupIndex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper)
    ) {
        InkTopBar(
            onBack = requestBack,
            title = {
                Column {
                    Text("Practice story", style = MaterialTheme.typography.title, color = colors.ink)
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                story.title,
                                style = MaterialTheme.typography.caption,
                                color = colors.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (story.reviewedBy == null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(colors.accentSoft)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(horizontal = 6.dp, vertical = 1.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        InkIcons.Info,
                                        contentDescription = null,
                                        tint = colors.onAccentSoft,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Unreviewed",
                                        style = MaterialTheme.typography.caption.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colors.onAccentSoft,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        )
        AccentRule(
            progress = if (finished) 1f else done.size.toFloat() / practiceChars.size,
            color = accent
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
        ) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(paragraphScroll)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                groups.forEachIndexed { groupIndex, group ->
                    val selected = groupIndex == currentGroupIndex && !finished
                    val complete = group.indices.all { it in done }
                    val shape = RoundedCornerShape(50)
                    val bg = when {
                        selected -> colors.accentSoft
                        complete -> colors.successSoft
                        else -> colors.surface
                    }
                    val fg = when {
                        selected -> colors.onAccentSoft
                        complete -> colors.success
                        else -> colors.inkSecondary
                    }
                    val borderColor = when {
                        selected -> accent
                        complete -> colors.success.copy(alpha = 0.45f)
                        else -> colors.border
                    }
                    Row(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(shape)
                            .background(bg)
                            .border(1.dp, borderColor, shape)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (complete && !selected) {
                            Icon(
                                InkIcons.Check,
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            text = "Paragraph ${group.paragraphNumber}",
                            style = MaterialTheme.typography.label,
                            color = fg,
                            maxLines = 1
                        )
                    }
                }
            }

            if (currentGroup != null) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(glyphScroll)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    currentGroup.indices.forEach { charIndex ->
                        val ch = practiceChars[charIndex]
                        val isDone = charIndex in done
                        val isCurrent = charIndex == safeIndex && !finished
                        val shape = RoundedCornerShape(Radius.sm)
                        val bg = when {
                            isDone -> colors.successSoft
                            isCurrent -> colors.accentSoft
                            else -> colors.surface
                        }
                        val borderColor = when {
                            isDone -> colors.success.copy(alpha = 0.45f)
                            isCurrent -> accent
                            else -> colors.border
                        }
                        val fg = when {
                            isDone -> colors.success
                            isCurrent -> colors.onAccentSoft
                            else -> colors.inkSecondary
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(shape)
                                .background(bg)
                                .border(1.dp, borderColor, shape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ch.glyph,
                                style = MaterialTheme.typography.bodyStrong,
                                color = fg,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (finished) {
                        "All ${practiceChars.size} characters"
                    } else {
                        "Character ${safeIndex + 1} of ${practiceChars.size}${if (currentGroup != null) " · Paragraph ${currentGroup.paragraphNumber}" else ""}"
                    },
                    style = MaterialTheme.typography.label,
                    color = colors.inkSecondary,
                    modifier = Modifier.weight(1f)
                )
                val priorBest = progressById[current.id]?.bestScore ?: 0f
                if (!finished && priorBest > 0f) {
                    Text(
                        text = "best ${formatPercent(priorBest)}",
                        style = MaterialTheme.typography.caption,
                        color = colors.inkMuted
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (finished) {
                StoryCompleteCard(
                    story = story,
                    practiced = practiceChars.size,
                    average = if (scores.isEmpty()) 0f else scores.values.average().toFloat(),
                    onDone = onBack
                )
            } else {
                PracticeWorkspace(
                    character = current,
                    settings = settings,
                    controller = controller,
                    onComplete = { score, assisted ->
                        val result = onRecord(current, score, assisted)
                        outcome = result
                        sheetVisible = true
                        if (index !in done) done.add(index)
                        scores[index] = result.score
                    },
                    modifier = Modifier.padding(horizontal = 16.dp),
                    priorBest = progressById[current.id]?.bestScore ?: 0f,
                    maxSide = 300.dp,
                    showProgressCard = false
                )

                if (outcome != null && !sheetVisible) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SecondaryButton(
                            text = "Try again",
                            onClick = {
                                outcome = null
                                controller.restart()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryButton(
                            text = nextLabel,
                            onClick = {
                                outcome = null
                                advance()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (settings.readingAids && !finished) {
                Spacer(Modifier.height(10.dp))
                val paragraphText = story.paragraphs.getOrNull((currentGroup?.paragraphNumber ?: 1) - 1)?.text
                if (!paragraphText.isNullOrBlank()) {
                    Text(
                        text = paragraphText,
                        style = MaterialTheme.typography.reading,
                        color = colors.inkSecondary,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
        }

        if (!finished) {
            PracticeToolbar(settings = settings, controller = controller, onToggleGrid = onToggleGrid)
        }
    }

    val result = outcome
    if (result != null && sheetVisible && !finished) {
        val completed = controller.state.completed
        val perStroke = completed?.perStroke.orEmpty().let { list ->
            if (result.assisted) list.map { it.coerceAtMost(AssistScoring.MASTERY_CLAMP) } else list
        }
        ScoreSheet(
            glyph = current.glyph,
            heading = "Character ${safeIndex + 1} of ${practiceChars.size}",
            score = result.score,
            perStroke = perStroke,
            weakestDimension = completed?.weakestDimension,
            assisted = result.assisted,
            note = result.note,
            primaryLabel = nextLabel,
            onPrimary = { advance() },
            onDismiss = { sheetVisible = false },
            secondaryLabel = "Try again",
            onSecondary = {
                sheetVisible = false
                outcome = null
                controller.restart()
            }
        )
    }

    if (confirmLeave) {
        ConfirmDialog(
            title = "Leave this story?",
            message = "Characters you have already traced are saved. The current character will not be saved.",
            confirmLabel = "Leave",
            dismissLabel = "Keep practising",
            onConfirm = {
                confirmLeave = false
                onBack()
            },
            onDismiss = { confirmLeave = false }
        )
    }
}

@Composable
private fun StoryCompleteCard(
    story: Story,
    practiced: Int,
    average: Float,
    onDone: () -> Unit
) {
    val colors = LocalInkColors.current
    InkCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        padding = PaddingValues(18.dp)
    ) {
        Text("Story complete", style = MaterialTheme.typography.title, color = colors.ink)
        Spacer(Modifier.height(6.dp))
        Text(story.title, style = MaterialTheme.typography.h2, color = colors.ink)
        Spacer(Modifier.height(10.dp))
        Text(
            text = "$practiced ${if (practiced == 1) "character" else "characters"} practised · average ${formatPercent(average)}",
            style = MaterialTheme.typography.body,
            color = colors.inkSecondary
        )
        Spacer(Modifier.height(16.dp))
        PrimaryButton(
            text = "Done",
            onClick = onDone,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
