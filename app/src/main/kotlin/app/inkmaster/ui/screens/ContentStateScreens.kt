package app.inkmaster.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.inkmaster.ui.components.InkCard
import app.inkmaster.ui.components.PrimaryButton
import app.inkmaster.ui.theme.LocalInkColors
import app.inkmaster.ui.theme.body
import app.inkmaster.ui.theme.caption
import app.inkmaster.ui.theme.title

/** Shown while the bundled language content is read and decoded off the main thread. */
@Composable
fun ContentLoadingScreen(modifier: Modifier = Modifier) {
    val colors = LocalInkColors.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.paper)
            .padding(horizontal = 24.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            color = colors.ink,
            strokeWidth = 3.dp
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Loading content…",
            style = MaterialTheme.typography.title,
            color = colors.ink,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "This only takes a moment.",
            style = MaterialTheme.typography.caption,
            color = colors.inkMuted,
            textAlign = TextAlign.Center
        )
    }
}

/** Shown when bundled content cannot be loaded; offers an explicit retry. */
@Composable
fun ContentErrorScreen(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalInkColors.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.paper)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        InkCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(20.dp)
        ) {
            Text(
                text = "Content could not be loaded",
                style = MaterialTheme.typography.title,
                color = colors.ink
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Ink Master could not read the bundled content for this language. Try again. Your saved progress on this device has not been changed.",
                style = MaterialTheme.typography.body,
                color = colors.inkSecondary
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                text = "Try again",
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
