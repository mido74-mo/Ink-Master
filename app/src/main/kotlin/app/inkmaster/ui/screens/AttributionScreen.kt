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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.inkmaster.ui.components.InkCard
import app.inkmaster.ui.components.InkTopBar
import app.inkmaster.ui.components.NoticeCard
import app.inkmaster.ui.theme.LocalInkColors
import app.inkmaster.ui.theme.body
import app.inkmaster.ui.theme.title

/** Licenses and attribution for content and stroke data, plus the offline note. */
@Composable
fun AttributionScreen(
    attributionText: String,
    onBack: () -> Unit
) {
    val colors = LocalInkColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper)
    ) {
        InkTopBar(
            onBack = onBack,
            title = { Text("Attribution", style = MaterialTheme.typography.title, color = colors.ink) }
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            InkCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
                Text(
                    text = attributionText.trim(),
                    style = MaterialTheme.typography.body,
                    color = colors.inkSecondary
                )
            }
            Spacer(Modifier.height(12.dp))
            NoticeCard(
                text = "Ink Master works fully offline. No content, progress, or usage data leaves this device."
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}
