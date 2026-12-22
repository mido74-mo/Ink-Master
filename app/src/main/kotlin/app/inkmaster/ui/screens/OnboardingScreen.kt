package app.inkmaster.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.inkmaster.domain.language.LanguageId
import app.inkmaster.domain.stroke.Point
import app.inkmaster.progress.Stats
import app.inkmaster.practice.Calibration
import app.inkmaster.ui.components.CalibrationCross
import app.inkmaster.ui.components.CardDivider
import app.inkmaster.ui.components.ChoiceRow
import app.inkmaster.ui.components.GlyphBox
import app.inkmaster.ui.components.InkCard
import app.inkmaster.ui.components.NoticeCard
import app.inkmaster.ui.components.PrimaryButton
import app.inkmaster.ui.components.SecondaryButton
import app.inkmaster.ui.components.SettingsCard
import app.inkmaster.ui.components.TextActionButton
import app.inkmaster.ui.components.calibrationSummary
import app.inkmaster.ui.components.languageNameEnglish
import app.inkmaster.ui.components.languageScriptLabel
import app.inkmaster.ui.icons.InkIcons
import app.inkmaster.ui.theme.LocalInkColors
import app.inkmaster.ui.theme.Spacing
import app.inkmaster.ui.theme.body
import app.inkmaster.ui.theme.bodyStrong
import app.inkmaster.ui.theme.caption
import app.inkmaster.ui.theme.h1
import app.inkmaster.ui.theme.label

/**
 * Three short, skippable steps: language, daily goal, calibration. Finishing
 * marks onboarding complete; skipping keeps sensible defaults.
 */
@Composable
fun OnboardingScreen(
    initialLanguage: LanguageId,
    initialDailyGoal: Int,
    onFinish: (language: LanguageId, dailyGoal: Int, calibration: Calibration?) -> Unit
) {
    val colors = LocalInkColors.current
    var step by remember { mutableIntStateOf(0) }
    var language by remember { mutableStateOf(initialLanguage) }
    var dailyGoal by remember { mutableIntStateOf(initialDailyGoal.coerceIn(1, 100)) }
    var strokes by remember { mutableStateOf<List<List<Point>>>(emptyList()) }
    val traceCalibration = remember(strokes) { Calibration.fromTrace(strokes) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepDots(step = step)
            Spacer(Modifier.weight(1f))
            TextActionButton(
                text = if (step == 2) "Skip calibration" else "Skip",
                onClick = { onFinish(language, dailyGoal, null) }
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            when (step) {
                0 -> LanguageStep(selected = language, onSelect = { language = it })
                1 -> GoalStep(selected = dailyGoal, onSelect = { dailyGoal = it })
                else -> CalibrationStep(
                    strokes = strokes,
                    traceCalibration = traceCalibration,
                    onStroke = { stroke -> strokes = strokes + listOf(stroke) },
                    onUndo = { strokes = strokes.dropLast(1) }
                )
            }
            Spacer(Modifier.height(24.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PrimaryButton(
                text = when (step) {
                    0 -> "Next"
                    1 -> "Next"
                    else -> "Use this calibration"
                },
                enabled = step != 2 || traceCalibration != null,
                onClick = {
                    when (step) {
                        0 -> step = 1
                        1 -> step = 2
                        else -> onFinish(language, dailyGoal, traceCalibration)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (step == 2) {
                Spacer(Modifier.height(8.dp))
                SecondaryButton(
                    text = "Continue without calibrating",
                    onClick = { onFinish(language, dailyGoal, null) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (step > 0) {
                Spacer(Modifier.height(4.dp))
                TextActionButton(
                    text = "Back",
                    onClick = { step -= 1 },
                    color = colors.inkSecondary
                )
            }
        }
    }
}

@Composable
private fun StepDots(step: Int) {
    val colors = LocalInkColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until 3) {
            val active = i == step
            Box(
                Modifier
                    .padding(end = 6.dp)
                    .height(4.dp)
                    .width(if (active) 22.dp else 10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (i <= step) colors.accent else colors.border)
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = "Step ${step + 1} of 3",
            style = MaterialTheme.typography.caption,
            color = colors.inkMuted
        )
    }
}

@Composable
private fun LanguageStep(selected: LanguageId, onSelect: (LanguageId) -> Unit) {
    val colors = LocalInkColors.current
    Text("Choose a language", style = MaterialTheme.typography.h1, color = colors.ink)
    Spacer(Modifier.height(8.dp))
    Text(
        "You can switch at any time. Progress is kept separately for each language.",
        style = MaterialTheme.typography.body,
        color = colors.inkSecondary
    )
    Spacer(Modifier.height(20.dp))
    val samples = mapOf(LanguageId.ZH to "永", LanguageId.JA to "あ", LanguageId.KO to "한")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LanguageId.entries.forEach { language ->
            val isSelected = language == selected
            val shape = RoundedCornerShape(20.dp)
            InkCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(language) }),
                padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlyphBox(glyph = samples.getValue(language), size = 54.dp, fontSize = 30f)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "${language.displayName} · ${languageNameEnglish(language)}",
                            style = MaterialTheme.typography.bodyStrong,
                            color = if (isSelected) colors.onAccentSoft else colors.ink
                        )
                        Text(
                            text = languageScriptLabel(language),
                            style = MaterialTheme.typography.caption,
                            color = colors.inkMuted
                        )
                    }
                    RadioButton(
                        selected = isSelected,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(
                            selectedColor = colors.onAccentSoft,
                            unselectedColor = colors.borderStrong
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalStep(selected: Int, onSelect: (Int) -> Unit) {
    val colors = LocalInkColors.current
    Text("Set a daily goal", style = MaterialTheme.typography.h1, color = colors.ink)
    Spacer(Modifier.height(8.dp))
    Text(
        "A small, steady habit works best. A character takes about a minute and a half.",
        style = MaterialTheme.typography.body,
        color = colors.inkSecondary
    )
    Spacer(Modifier.height(20.dp))
    val goals = listOf(4, 8, 12, 20)
    SettingsCard {
        goals.forEachIndexed { index, goal ->
            ChoiceRow(
                title = "$goal characters a day",
                subtitle = "About ${Stats.minutesFor(goal)} min",
                selected = goal == selected,
                onClick = { onSelect(goal) }
            )
            if (index != goals.lastIndex) CardDivider()
        }
    }
}

@Composable
private fun CalibrationStep(
    strokes: List<List<Point>>,
    traceCalibration: Calibration?,
    onStroke: (List<Point>) -> Unit,
    onUndo: () -> Unit
) {
    val colors = LocalInkColors.current
    Text("Calibrate your touch", style = MaterialTheme.typography.h1, color = colors.ink)
    Spacer(Modifier.height(8.dp))
    Text(
        "Trace the cross with your finger or stylus so strokes land where you write. You can recalibrate later in Settings.",
        style = MaterialTheme.typography.body,
        color = colors.inkSecondary
    )
    Spacer(Modifier.height(16.dp))
    NoticeCard(
        text = "Trace the horizontal line from left to right, then the vertical line from top to bottom. Start at each dot.",
        background = colors.sunken,
        contentColor = colors.inkSecondary
    )
    Spacer(Modifier.height(16.dp))
    CalibrationCross(
        strokes = strokes,
        onStroke = onStroke,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            when {
                traceCalibration != null -> {
                    Icon(
                        InkIcons.Check,
                        contentDescription = null,
                        tint = colors.success,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Calibration ready · ${calibrationSummary(traceCalibration)}",
                        style = MaterialTheme.typography.label,
                        color = colors.ink
                    )
                }
                strokes.isNotEmpty() -> Text(
                    text = "Trace both lines across the full guides.",
                    style = MaterialTheme.typography.label,
                    color = colors.inkSecondary
                )
                else -> Text(
                    text = "No trace yet",
                    style = MaterialTheme.typography.label,
                    color = colors.inkMuted
                )
            }
        }
        if (strokes.isNotEmpty()) {
            TextActionButton(
                text = "Undo line",
                onClick = onUndo,
                color = colors.inkSecondary
            )
        }
    }
}
