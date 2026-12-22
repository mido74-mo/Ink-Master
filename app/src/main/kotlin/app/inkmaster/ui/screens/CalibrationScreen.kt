package app.inkmaster.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.inkmaster.domain.stroke.Point
import app.inkmaster.practice.Calibration
import app.inkmaster.ui.components.CalibrationCross
import app.inkmaster.ui.components.InkCard
import app.inkmaster.ui.components.InkTopBar
import app.inkmaster.ui.components.NoticeCard
import app.inkmaster.ui.components.PrimaryButton
import app.inkmaster.ui.components.SecondaryButton
import app.inkmaster.ui.components.calibrationSummary
import app.inkmaster.ui.theme.LocalInkColors
import app.inkmaster.ui.theme.body
import app.inkmaster.ui.theme.bodyStrong
import app.inkmaster.ui.theme.caption
import app.inkmaster.ui.theme.title

/**
 * Recalibration from Settings: trace the same cross as onboarding to measure the
 * device's touch offset and scale again. Saving writes the calibration fields.
 */
@Composable
fun CalibrationScreen(
    initial: Calibration,
    onSave: (Calibration) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalInkColors.current
    var strokes by remember { mutableStateOf<List<List<Point>>>(emptyList()) }
    val candidate = remember(strokes) { Calibration.fromTrace(strokes) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper)
    ) {
        InkTopBar(
            onBack = onBack,
            title = {
                Column {
                    Text("Calibration", style = MaterialTheme.typography.title, color = colors.ink)
                    Text(
                        "Touch offset and scale for this device",
                        style = MaterialTheme.typography.caption,
                        color = colors.inkMuted
                    )
                }
            }
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Trace the horizontal line first, then the vertical line, following the guides at your normal speed.",
                style = MaterialTheme.typography.body,
                color = colors.inkSecondary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = when (strokes.size) {
                    0 -> "Step 1: trace the horizontal line."
                    1 -> "Step 2: trace the vertical line."
                    else -> "Trace recorded. Use this trace to save it, or try again."
                },
                style = MaterialTheme.typography.bodyStrong,
                color = colors.ink
            )
            Spacer(Modifier.height(12.dp))
            CalibrationCross(
                strokes = strokes,
                onStroke = { stroke -> strokes = strokes + listOf(stroke) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))

            InkCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
                Text("Saved calibration", style = MaterialTheme.typography.caption, color = colors.inkMuted)
                Text(
                    calibrationSummary(initial),
                    style = MaterialTheme.typography.body,
                    color = colors.ink
                )
                if (candidate != null) {
                    Spacer(Modifier.height(8.dp))
                    Text("New calibration", style = MaterialTheme.typography.caption, color = colors.inkMuted)
                    Text(
                        calibrationSummary(candidate),
                        style = MaterialTheme.typography.body,
                        color = colors.ink
                    )
                }
            }

            if (strokes.isNotEmpty() && candidate == null) {
                Spacer(Modifier.height(10.dp))
                NoticeCard(text = "That trace was too short to measure. Trace both lines from one end to the other.")
            }

            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                text = "Use this trace",
                onClick = { candidate?.let(onSave) },
                enabled = candidate != null,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            SecondaryButton(
                text = "Try again",
                onClick = { strokes = emptyList() },
                enabled = strokes.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            SecondaryButton(
                text = "Use default",
                onClick = { onSave(Calibration.DEFAULT) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Calibration only changes how touches are read while you draw. It never changes a score by itself.",
                style = MaterialTheme.typography.caption,
                color = colors.inkMuted
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}
