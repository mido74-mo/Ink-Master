package app.inkmaster.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.inkmaster.data.AppSettings
import app.inkmaster.domain.language.Character
import app.inkmaster.domain.language.ContentBundle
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
import app.inkmaster.ui.components.InkIconButton
import app.inkmaster.ui.components.InkTopBar
import app.inkmaster.ui.components.PrimaryButton
import app.inkmaster.ui.components.SecondaryButton
import app.inkmaster.ui.components.formatPercent
import app.inkmaster.ui.components.levelShortName
import app.inkmaster.ui.icons.InkIcons
import app.inkmaster.ui.theme.LocalInkColors
import app.inkmaster.ui.theme.body
import app.inkmaster.ui.theme.caption
import app.inkmaster.ui.theme.h2
import app.inkmaster.ui.theme.label

/** Character practice through a queue of character IDs, one character at a time. */
@Composable
fun CharacterPracticeScreen(
    queue: List<String>,
    startIndex: Int,
    bundle: ContentBundle,
    settings: AppSettings,
    progressById: Map<String, CharacterProgress>,
    speech: SpeechReader,
    onRecord: (Character, CharacterScore, Boolean) -> PracticeOutcome,
    onBack: () -> Unit,
    onToggleGrid: () -> Unit,
    listenMode: Boolean = false
) {
    val colors = LocalInkColors.current
    val characters = remember(queue, bundle) { queue.mapNotNull { bundle.character(it) } }
    if (characters.isEmpty()) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    var index by remember(queue, startIndex) {
        mutableIntStateOf(startIndex.coerceIn(0, characters.lastIndex))
    }
    val current = characters[index]
    val controller = rememberPracticeController(current, settings)
    var outcome by remember(current.id) { mutableStateOf<PracticeOutcome?>(null) }
    var sheetVisible by remember(current.id) { mutableStateOf(false) }
    var playGeneration by remember(current.id) { mutableIntStateOf(0) }

    val nextLabel = if (index < characters.lastIndex) "Next character" else "Finish"
    fun advance() {
        if (index < characters.lastIndex) index += 1 else onBack()
    }

    fun restart() {
        outcome = null
        controller.restart()
        if (listenMode) playGeneration += 1
    }

    // Listen-and-write plays the character aloud as soon as it becomes current
    // and again after a retry; the top-bar speaker can replay it at any time.
    LaunchedEffect(current.id, playGeneration, listenMode, settings.language) {
        if (listenMode) {
            speech.speak(SpeechContent.character(current), settings.language)
        }
    }

    val levelShort = remember(bundle, current.levelId) {
        bundle.levels.firstOrNull { it.id == current.levelId }?.let { levelShortName(it) } ?: ""
    }
    val contextText = buildAnnotatedString {
        if (levelShort.isNotEmpty()) {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.ink)) { append(levelShort) }
            append(" · ")
        }
        append("Character ${index + 1} of ${characters.size}")
    }
    val priorBest = progressById[current.id]?.bestScore ?: 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper)
    ) {
        InkTopBar(
            onBack = onBack,
            title = {
                if (listenMode && outcome == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            InkIcons.Speaker,
                            contentDescription = null,
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Listen & write", style = MaterialTheme.typography.h2, color = colors.ink)
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(current.glyph, style = MaterialTheme.typography.h2, color = colors.ink)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "${current.reading} · ${current.meaning}",
                            style = MaterialTheme.typography.body,
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            actions = {
                if (listenMode) {
                    val spoken = SpeechContent.character(current)
                    val speaking = speech.speakingText == spoken
                    InkIconButton(
                        icon = if (speaking) InkIcons.Stop else InkIcons.Speaker,
                        contentDescription = if (speaking) "Stop reading" else "Hear the character again",
                        onClick = { speech.toggle(spoken, settings.language) }
                    )
                }
            }
        )
        AccentRule(
            progress = (index + 1).toFloat() / characters.size,
            color = colors.languageAccent(settings.language)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = contextText,
                    style = MaterialTheme.typography.label,
                    color = colors.inkSecondary,
                    modifier = Modifier.weight(1f)
                )
                if (priorBest > 0f) {
                    Text(
                        text = "best ${formatPercent(priorBest)}",
                        style = MaterialTheme.typography.caption,
                        color = colors.inkMuted
                    )
                }
            }

            PracticeWorkspace(
                character = current,
                settings = settings,
                controller = controller,
                onComplete = { score, assisted ->
                    val result = onRecord(current, score, assisted)
                    outcome = result
                    sheetVisible = true
                },
                modifier = Modifier.padding(horizontal = 16.dp),
                priorBest = priorBest,
                maxSide = 420.dp,
                showProgressCard = true,
                listenMode = listenMode
            )

            if (outcome != null && !sheetVisible) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SecondaryButton(
                        text = "Try again",
                        onClick = { restart() },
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
            Spacer(Modifier.height(20.dp))
        }

        PracticeToolbar(
            settings = settings,
            controller = controller,
            onToggleGrid = onToggleGrid,
            listenMode = listenMode
        )
    }

    val result = outcome
    if (result != null && sheetVisible) {
        val completed = controller.state.completed
        val perStroke = completed?.perStroke.orEmpty().let { list ->
            if (result.assisted) list.map { it.coerceAtMost(AssistScoring.MASTERY_CLAMP) } else list
        }
        ScoreSheet(
            glyph = current.glyph,
            heading = "Character ${index + 1} of ${characters.size}",
            score = result.score,
            perStroke = perStroke,
            weakestDimension = completed?.weakestDimension,
            assisted = result.assisted,
            note = result.note,
            primaryLabel = nextLabel,
            onPrimary = {
                sheetVisible = false
                outcome = null
                advance()
            },
            onDismiss = { sheetVisible = false },
            secondaryLabel = "Try again",
            onSecondary = {
                sheetVisible = false
                restart()
            }
        )
    }
}
