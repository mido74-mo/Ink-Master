package app.inkmaster.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.inkmaster.data.AppSettings
import app.inkmaster.speech.SpeechReader
import app.inkmaster.ui.icons.InkIcons
import app.inkmaster.ui.theme.LocalInkColors

/**
 * Speaker/stop button shared by word, sentence, character, and search rows.
 * While an utterance is active its icon switches to Stop and it uses the
 * language accent; otherwise it sits quietly in the secondary ink color.
 */
@Composable
fun SpeechButton(
    text: String,
    speech: SpeechReader,
    settings: AppSettings,
    contentLabel: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalInkColors.current
    val spoken = text.trim()
    val speaking = spoken.isNotEmpty() && speech.speakingText == spoken
    val accent = colors.languageAccent(settings.language)
    InkIconButton(
        icon = if (speaking) InkIcons.Stop else InkIcons.Speaker,
        contentDescription = if (speaking) "Stop reading $contentLabel" else "Read $contentLabel aloud",
        onClick = { speech.toggle(spoken, settings.language) },
        modifier = modifier,
        enabled = spoken.isNotEmpty(),
        tint = if (speaking) accent else colors.inkSecondary
    )
}
