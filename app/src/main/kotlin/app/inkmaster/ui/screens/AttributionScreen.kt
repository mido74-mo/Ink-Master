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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.inkmaster.data.ContentLoadException
import app.inkmaster.ui.components.InkCard
import app.inkmaster.ui.components.InkTopBar
import app.inkmaster.ui.components.NoticeCard
import app.inkmaster.ui.components.PrimaryButton
import app.inkmaster.ui.theme.LocalInkColors
import app.inkmaster.ui.theme.body
import app.inkmaster.ui.theme.title

private sealed interface AttributionUiState {
    data object Loading : AttributionUiState
    data object Error : AttributionUiState
    data class Ready(val text: String) : AttributionUiState
}

/** Licenses and attribution for content and stroke data, plus the offline note. */
@Composable
fun AttributionScreen(
    loadAttribution: suspend () -> String,
    onBack: () -> Unit
) {
    val colors = LocalInkColors.current
    var attempt by remember { mutableIntStateOf(0) }
    var state by remember(attempt) { mutableStateOf<AttributionUiState>(AttributionUiState.Loading) }

    LaunchedEffect(attempt) {
        state = AttributionUiState.Loading
        state = try {
            AttributionUiState.Ready(loadAttribution().trim())
        } catch (e: ContentLoadException) {
            AttributionUiState.Error
        }
    }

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
            when (val current = state) {
                AttributionUiState.Loading -> InkCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(16.dp)
                ) {
                    Text(
                        text = "Loading attribution…",
                        style = MaterialTheme.typography.body,
                        color = colors.inkMuted
                    )
                }

                AttributionUiState.Error -> InkCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(16.dp)
                ) {
                    Text(
                        text = "Attribution could not be loaded",
                        style = MaterialTheme.typography.title,
                        color = colors.ink
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Ink Master could not read its license file. Try again.",
                        style = MaterialTheme.typography.body,
                        color = colors.inkSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(
                        text = "Try again",
                        onClick = { attempt++ },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                is AttributionUiState.Ready -> InkCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(16.dp)
                ) {
                    Text(
                        text = current.text,
                        style = MaterialTheme.typography.body,
                        color = colors.inkSecondary
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            NoticeCard(
                text = "Ink Master works fully offline. No content, progress, or usage data leaves this device."
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}
