package app.inkmaster.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.inkmaster.data.AppSettings
import app.inkmaster.domain.language.ContentBundle
import app.inkmaster.domain.search.ContentSearchIndex
import app.inkmaster.domain.search.SearchHit
import app.inkmaster.domain.search.SearchKind
import app.inkmaster.speech.SpeechContent
import app.inkmaster.speech.SpeechReader
import app.inkmaster.ui.components.EmptyState
import app.inkmaster.ui.components.GlyphBox
import app.inkmaster.ui.components.InkCard
import app.inkmaster.ui.components.InkIconButton
import app.inkmaster.ui.components.InkTopBar
import app.inkmaster.ui.components.SpeechButton
import app.inkmaster.ui.components.levelShortName
import app.inkmaster.ui.icons.InkIcons
import app.inkmaster.ui.theme.LocalInkColors
import app.inkmaster.ui.theme.body
import app.inkmaster.ui.theme.bodyStrong
import app.inkmaster.ui.theme.caption
import app.inkmaster.ui.theme.reading

/**
 * Offline search across the active language's characters, words, sentences,
 * and stories. The index is built lazily once per content bundle and reused;
 * typing filters in memory without any network call.
 */
@Composable
fun SearchScreen(
    bundle: ContentBundle,
    settings: AppSettings,
    speech: SpeechReader,
    searchIndex: Lazy<ContentSearchIndex>,
    onOpenHit: (SearchHit) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalInkColors.current
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var query by remember { mutableStateOf("") }
    val results = remember(query, searchIndex) {
        if (query.isBlank()) emptyList() else searchIndex.value.search(query)
    }
    val levelLabels = remember(bundle) {
        bundle.levels.associate { it.id to levelShortName(it) }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper)
    ) {
        InkTopBar(
            onBack = onBack,
            title = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.sunken)
                        .border(1.dp, colors.border, RoundedCornerShape(50))
                        .padding(start = 14.dp, end = if (query.isNotEmpty()) 2.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        InkIcons.Search,
                        contentDescription = null,
                        tint = colors.inkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.body.copy(color = colors.ink),
                        cursorBrush = SolidColor(colors.ink),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        decorationBox = { innerTextField ->
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = "Search characters, words, sentences",
                                        style = MaterialTheme.typography.body,
                                        color = colors.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                    if (query.isNotEmpty()) {
                        InkIconButton(
                            icon = InkIcons.Close,
                            contentDescription = "Clear search",
                            onClick = { query = "" },
                            tint = colors.inkSecondary
                        )
                    }
                }
            }
        )

        when {
            query.isBlank() -> {
                EmptyState(
                    icon = InkIcons.Search,
                    title = "Search your course",
                    message = "Find characters, words, sentences, and stories by glyph, reading, or meaning. Everything is searched on this device."
                )
            }

            results.isEmpty() -> {
                EmptyState(
                    icon = InkIcons.Search,
                    title = "No matches",
                    message = "Try a character, its reading, a meaning, or a few words from a sentence."
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "count") {
                        val countText = if (results.size >= ContentSearchIndex.DEFAULT_LIMIT) {
                            "Top ${ContentSearchIndex.DEFAULT_LIMIT} matches"
                        } else {
                            "${results.size} ${if (results.size == 1) "result" else "results"}"
                        }
                        Text(
                            text = countText,
                            style = MaterialTheme.typography.caption,
                            color = colors.inkMuted,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                    items(
                        items = results,
                        key = { hit -> "${hit.kind.name}-${hit.id}" }
                    ) { hit ->
                        SearchResultCard(
                            hit = hit,
                            bundle = bundle,
                            settings = settings,
                            speech = speech,
                            levelLabel = levelLabels[hit.levelId],
                            onClick = { onOpenHit(hit) }
                        )
                    }
                    item(key = "bottom-space") { Spacer(Modifier.height(20.dp)) }
                }
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    hit: SearchHit,
    bundle: ContentBundle,
    settings: AppSettings,
    speech: SpeechReader,
    levelLabel: String?,
    onClick: () -> Unit
) {
    val colors = LocalInkColors.current
    val isCharacter = hit.kind == SearchKind.CHARACTER
    val spoken = remember(bundle, hit) { speechText(bundle, hit) }
    val speechLabel = when (hit.kind) {
        SearchKind.CHARACTER -> "character"
        SearchKind.WORD -> "word"
        SearchKind.SENTENCE -> "sentence"
        SearchKind.STORY -> "story"
    }
    val kindLabel = when (hit.kind) {
        SearchKind.CHARACTER -> "Character"
        SearchKind.WORD -> "Word"
        SearchKind.SENTENCE -> "Sentence"
        SearchKind.STORY -> "Story"
    }
    val meta = listOfNotNull(kindLabel, levelLabel?.takeIf { it.isNotBlank() }).joinToString(" · ")

    InkCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        padding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isCharacter) {
                GlyphBox(glyph = hit.primary, size = 54.dp, fontSize = 31f)
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (isCharacter) hit.detail else hit.primary,
                    style = MaterialTheme.typography.bodyStrong,
                    color = colors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (settings.readingAids && hit.reading.isNotBlank()) {
                    Text(
                        text = hit.reading,
                        style = MaterialTheme.typography.reading,
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!isCharacter && hit.detail.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = hit.detail,
                        style = MaterialTheme.typography.caption,
                        color = colors.inkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.caption,
                        color = colors.inkMuted,
                        maxLines = 1
                    )
                    if (hit.kind == SearchKind.STORY && !hit.reviewed) {
                        Text(
                            text = "Unreviewed",
                            style = MaterialTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onAccentSoft,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(colors.accentSoft)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            SpeechButton(
                text = spoken,
                speech = speech,
                settings = settings,
                contentLabel = speechLabel
            )
            Icon(
                InkIcons.Chevron,
                contentDescription = null,
                tint = colors.inkMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun speechText(bundle: ContentBundle, hit: SearchHit): String = when (hit.kind) {
    SearchKind.CHARACTER -> bundle.character(hit.id)?.let { SpeechContent.character(it) }
    SearchKind.WORD -> bundle.words.firstOrNull { it.id == hit.id }?.let { SpeechContent.word(it) }
    SearchKind.SENTENCE -> bundle.sentences.firstOrNull { it.id == hit.id }?.let { SpeechContent.sentence(it) }
    SearchKind.STORY -> bundle.stories.firstOrNull { it.id == hit.id }?.let { SpeechContent.story(it) }
}.orEmpty()
