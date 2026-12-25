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
import androidx.compose.runtime.LaunchedEffect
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
import app.inkmaster.domain.language.Sentence
import app.inkmaster.domain.progress.CharacterProgress
import app.inkmaster.domain.scoring.CharacterScore
import app.inkmaster.practice.PracticeOutcome
import app.inkmaster.practice.PracticeToolbar
import app.inkmaster.practice.PracticeWorkspace
import app.inkmaster.practice.rememberPracticeController
import app.inkmaster.speech.SpeechContent
import app.inkmaster.speech.SpeechReader
import app.inkmaster.ui.components.AccentRule
import app.inkmaster.ui.components.ConfirmDialog
import app.inkmaster.ui.components.EmptyState
import app.inkmaster.ui.components.GlyphBox
import app.inkmaster.ui.components.InkCard
import app.inkmaster.ui.components.InkIconButton
import app.inkmaster.ui.components.InkTopBar
import app.inkmaster.ui.components.PrimaryButton
import app.inkmaster.ui.components.SecondaryButton
import app.inkmaster.ui.components.formatPercent
import app.inkmaster.ui.components.levelShortName
import app.inkmaster.ui.icons.InkIcons
import app.inkmaster.ui.theme.LocalInkColors
import app.inkmaster.ui.theme.LocalReduceMotion
import app.inkmaster.ui.theme.Radius
import app.inkmaster.ui.theme.body
import app.inkmaster.ui.theme.bodyStrong
import app.inkmaster.ui.theme.caption
import app.inkmaster.ui.theme.label
import app.inkmaster.ui.theme.reading
import app.inkmaster.ui.theme.title

private data class SentenceChip(val char: String, val practiceIndex: Int?)

/**
 * Walk the sentence text and pair each glyph with the next practice character
 * that matches it. Punctuation and other non-practice characters become static chips.
 */
private fun buildSentenceChips(sentence: Sentence, practiceChars: List<Character>): List<SentenceChip> {
    val result = ArrayList<SentenceChip>()
    var cursor = 0
    sentence.text.forEach { c ->
        val match = (cursor until practiceChars.size)
            .firstOrNull { practiceChars[it].glyph.firstOrNull() == c }
        if (match != null) {
            cursor = match + 1
            result += SentenceChip(c.toString(), match)
        } else {
            result += SentenceChip(c.toString(), null)
        }
    }
    if (result.none { it.practiceIndex != null }) {
        result.clear()
        practiceChars.forEachIndexed { i, ch -> result += SentenceChip(ch.glyph, i) }
    }
    return result
}

/**
 * Sentence practice: trace the sentence one character at a time, with chips
 * showing what is done, what is current, and what is still ahead.
 */
@Composable
fun SentencePracticeScreen(
    sentence: Sentence,
    bundle: ContentBundle,
    settings: AppSettings,
    progressById: Map<String, CharacterProgress>,
    speech: SpeechReader,
    onRecord: (Character, CharacterScore, Boolean) -> PracticeOutcome,
    onBack: () -> Unit,
    onToggleGrid: () -> Unit
) {
    val colors = LocalInkColors.current
    val accent = colors.languageAccent(settings.language)
    val reduceMotion = LocalReduceMotion.current
    val practiceChars = remember(sentence, bundle) {
        sentence.characterIds.mapNotNull { bundle.character(it) }
    }
    val chips = remember(sentence.text, practiceChars) { buildSentenceChips(sentence, practiceChars) }
    val spokenSentence = remember(sentence.text) { SpeechContent.sentence(sentence) }
    val levelShort = remember(bundle, sentence.levelId) {
        bundle.levels.firstOrNull { it.id == sentence.levelId }?.let { levelShortName(it) } ?: ""
    }

    if (practiceChars.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.paper)
        ) {
            InkTopBar(
                onBack = onBack,
                title = { Text("Sentence", style = MaterialTheme.typography.title, color = colors.ink) }
            )
            EmptyState(
                icon = InkIcons.Book,
                title = "Nothing to trace here",
                message = "This sentence has no practice characters yet.",
                actionLabel = "Back",
                onAction = onBack
            )
        }
        return
    }

    var index by remember(sentence.id) { mutableIntStateOf(0) }
    val done = remember(sentence.id) { mutableStateListOf<Int>() }
    val scores = remember(sentence.id) { mutableStateMapOf<Int, Float>() }
    var finished by remember(sentence.id) { mutableStateOf(false) }
    var showTranslation by remember(sentence.id) { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }

    val safeIndex = index.coerceIn(0, practiceChars.lastIndex)
    val current = practiceChars[safeIndex]
    val controller = rememberPracticeController(current, settings)
    var outcome by remember(current.id) { mutableStateOf<PracticeOutcome?>(null) }

    val hasProgress = done.isNotEmpty() || outcome != null
    BackHandler(enabled = hasProgress && !finished) { confirmLeave = true }

    val requestBack: () -> Unit = {
        if (hasProgress && !finished) confirmLeave = true else onBack()
    }

    fun advance() {
        outcome = null
        if (index < practiceChars.lastIndex) index += 1 else finished = true
    }

    val scrollState = rememberScrollState()
    val chipScroll = rememberScrollState()
    LaunchedEffect(safeIndex, chips.size) {
        val chipIndex = chips.indexOfFirst { it.practiceIndex == safeIndex }
        if (chipIndex >= 0) {
            val target = (chipIndex - 1).coerceAtLeast(0)
            // Scroll to a fixed-width estimate so punctuation chips stay visible.
            chipScroll.scrollTo(target * 48)
        }
    }
    LaunchedEffect(safeIndex) {
        // Reset vertical scroll when moving to the next character.
        scrollState.scrollTo(0)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper)
    ) {
        InkTopBar(
            onBack = requestBack,
            title = {
                Column {
                    Text("Sentence", style = MaterialTheme.typography.title, color = colors.ink)
                    if (levelShort.isNotEmpty()) {
                        Text(
                            levelShort,
                            style = MaterialTheme.typography.caption,
                            color = colors.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            actions = {
                val speaking = speech.speakingText == spokenSentence
                InkIconButton(
                    icon = if (speaking) InkIcons.Stop else InkIcons.Speaker,
                    contentDescription = if (speaking) "Stop reading" else "Read sentence aloud",
                    onClick = { speech.toggle(spokenSentence, settings.language) }
                )
                InkIconButton(
                    icon = if (showTranslation) InkIcons.EyeOff else InkIcons.Eye,
                    contentDescription = if (showTranslation) "Hide translation" else "Show translation",
                    onClick = { showTranslation = !showTranslation }
                )
            }
        )
        AccentRule(
            progress = if (finished) 1f else (safeIndex + if (outcome != null) 1 else 0).toFloat() / practiceChars.size,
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
                    .horizontalScroll(chipScroll)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                chips.forEach { chip ->
                    val practiceIndex = chip.practiceIndex
                    val isDone = practiceIndex != null && practiceIndex in done
                    val isCurrent = practiceIndex != null && practiceIndex == safeIndex && !finished
                    val shape = RoundedCornerShape(Radius.sm)
                    val background = when {
                        isDone -> colors.successSoft
                        isCurrent -> colors.accentSoft
                        practiceIndex != null -> colors.surface
                        else -> colors.paper
                    }
                    val borderColor = when {
                        isDone -> colors.success.copy(alpha = 0.45f)
                        isCurrent -> accent
                        practiceIndex != null -> colors.border
                        else -> colors.paper
                    }
                    val textColor = when {
                        isDone -> colors.success
                        isCurrent -> colors.onAccentSoft
                        practiceIndex != null -> colors.inkSecondary
                        else -> colors.inkMuted
                    }
                    Box(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(shape)
                            .background(background)
                            .border(1.dp, borderColor, shape)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = chip.char,
                            style = MaterialTheme.typography.bodyStrong,
                            color = textColor,
                            maxLines = 1
                        )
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
                        "Character ${safeIndex + 1} of ${practiceChars.size}"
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

            if (settings.readingAids && !finished) {
                Text(
                    text = sentence.reading,
                    style = MaterialTheme.typography.reading,
                    color = colors.inkSecondary,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            if (finished) {
                SentenceCompleteCard(
                    sentence = sentence,
                    settings = settings,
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
                        if (index !in done) done.add(index)
                        scores[index] = result.score
                    },
                    modifier = Modifier.padding(horizontal = 16.dp),
                    priorBest = progressById[current.id]?.bestScore ?: 0f,
                    maxSide = 300.dp,
                    showProgressCard = false
                )

                val result = outcome
                if (result != null) {
                    Spacer(Modifier.height(10.dp))
                    InkCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        padding = PaddingValues(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GlyphBox(glyph = current.glyph, size = 50.dp, fontSize = 28f)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "${current.meaning} · ${formatPercent(result.score)}",
                                    style = MaterialTheme.typography.title,
                                    color = colors.ink,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = result.note,
                                    style = MaterialTheme.typography.caption,
                                    color = if (result.assisted) colors.onAccentSoft else colors.inkSecondary
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SecondaryButton(
                                text = "Replay",
                                icon = InkIcons.Replay,
                                onClick = { controller.startReplay() },
                                modifier = Modifier.weight(1f)
                            )
                            PrimaryButton(
                                text = if (index < practiceChars.lastIndex) "Next character" else "Finish sentence",
                                onClick = { advance() },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            RevealTranslationCard(
                translation = sentence.translation,
                revealed = showTranslation,
                onToggle = { showTranslation = !showTranslation },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(20.dp))
        }

        if (!finished) {
            PracticeToolbar(settings = settings, controller = controller, onToggleGrid = onToggleGrid)
        }
    }

    if (confirmLeave) {
        ConfirmDialog(
            title = "Leave this sentence?",
            message = "Your progress on the characters you have already traced is saved. The current character will not be saved.",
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
private fun RevealTranslationCard(
    translation: String,
    revealed: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalInkColors.current
    InkCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onToggle,
        padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (revealed) InkIcons.EyeOff else InkIcons.Eye,
                contentDescription = null,
                tint = colors.inkMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = translation,
                style = MaterialTheme.typography.body,
                color = if (revealed) colors.ink else colors.inkMuted
            )
        }
        if (!revealed) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Tap to reveal the translation",
                style = MaterialTheme.typography.caption,
                color = colors.inkMuted
            )
        }
    }
}

@Composable
private fun SentenceCompleteCard(
    sentence: Sentence,
    settings: AppSettings,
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
        Text("Sentence complete", style = MaterialTheme.typography.title, color = colors.ink)
        Spacer(Modifier.height(10.dp))
        Text(sentence.text, style = MaterialTheme.typography.title, color = colors.ink)
        if (settings.readingAids) {
            Spacer(Modifier.height(4.dp))
            Text(sentence.reading, style = MaterialTheme.typography.reading, color = colors.inkSecondary)
        }
        Spacer(Modifier.height(6.dp))
        Text(sentence.translation, style = MaterialTheme.typography.body, color = colors.inkSecondary)
        Spacer(Modifier.height(14.dp))
        Text(
            text = "$practiced ${if (practiced == 1) "character" else "characters"} practised · average ${formatPercent(average)}",
            style = MaterialTheme.typography.caption,
            color = colors.inkMuted
        )
        Spacer(Modifier.height(14.dp))
        PrimaryButton(
            text = "Done",
            onClick = onDone,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
