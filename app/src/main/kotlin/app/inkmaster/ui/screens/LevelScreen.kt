package app.inkmaster.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.inkmaster.data.AppSettings
import app.inkmaster.domain.language.Character
import app.inkmaster.domain.language.ContentBundle
import app.inkmaster.domain.language.Level
import app.inkmaster.domain.language.Sentence
import app.inkmaster.domain.language.Story
import app.inkmaster.domain.progress.CharacterProgress
import app.inkmaster.speech.SpeechContent
import app.inkmaster.speech.SpeechReader
import app.inkmaster.ui.components.EmptyState
import app.inkmaster.ui.components.GlyphBox
import app.inkmaster.ui.components.InkCard
import app.inkmaster.ui.components.InkIconButton
import app.inkmaster.ui.components.InkTopBar
import app.inkmaster.ui.components.PrimaryButton
import app.inkmaster.ui.components.ProgressBar
import app.inkmaster.ui.components.ProgressRing
import app.inkmaster.ui.components.SecondaryButton
import app.inkmaster.ui.components.SpeechButton
import app.inkmaster.ui.components.StatusPill
import app.inkmaster.ui.components.formatPercent
import app.inkmaster.ui.components.levelDisplayName
import app.inkmaster.ui.components.levelShortName
import app.inkmaster.ui.icons.InkIcons
import app.inkmaster.ui.theme.LocalInkColors
import app.inkmaster.ui.theme.Radius
import app.inkmaster.ui.theme.Spacing
import app.inkmaster.ui.theme.body
import app.inkmaster.ui.theme.bodyStrong
import app.inkmaster.ui.theme.caption
import app.inkmaster.ui.theme.label
import app.inkmaster.ui.theme.reading
import app.inkmaster.ui.theme.title
import kotlin.math.roundToInt

private enum class LevelTab(val label: String) {
    CHARACTERS("Characters"),
    WORDS("Words"),
    SENTENCES("Sentences"),
    STORIES("Stories")
}

@Composable
fun LevelScreen(
    level: Level,
    bundle: ContentBundle,
    settings: AppSettings,
    progressById: Map<String, CharacterProgress>,
    speech: SpeechReader,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onStartListen: (queue: List<String>, startIndex: Int) -> Unit,
    onPracticeQueue: (queue: List<String>, startIndex: Int) -> Unit,
    onOpenSentence: (Sentence) -> Unit,
    onOpenStoryReader: (Story) -> Unit,
    onOpenStoryWriter: (Story) -> Unit
) {
    val colors = LocalInkColors.current
    val accent = colors.languageAccent(settings.language)
    val characters = remember(bundle, level.id) { bundle.charactersFor(level.id) }
    val words = remember(bundle, level.id) { bundle.wordsFor(level.id) }
    val sentences = remember(bundle, level.id) { bundle.sentencesFor(level.id) }
    val stories = remember(bundle, level.id) { bundle.storiesFor(level.id) }
    val charIds = remember(characters) { characters.map { it.id } }
    val mastered = characters.count { progressById[it.id]?.mastered == true }
    var tab by remember(level.id) { mutableStateOf(LevelTab.CHARACTERS) }

    val weakest = remember(characters, progressById) {
        characters
            .mapNotNull { c -> progressById[c.id]?.takeIf { it.attempts > 0 }?.let { c to it } }
            .sortedWith(compareBy({ it.second.lastScore }, { it.second.bestScore }))
            .take(10)
            .map { it.first.id }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper)
    ) {
        InkTopBar(
            onBack = onBack,
            title = {
                Column {
                    Text(
                        text = levelDisplayName(level),
                        style = MaterialTheme.typography.title,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = levelShortName(level),
                        style = MaterialTheme.typography.caption,
                        color = colors.inkMuted
                    )
                }
            },
            actions = {
                InkIconButton(
                    icon = InkIcons.Search,
                    contentDescription = "Search",
                    onClick = onOpenSearch
                )
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "summary") {
                InkCard(padding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(
                            progress = if (characters.isEmpty()) 0f else mastered.toFloat() / characters.size,
                            size = 66.dp,
                            color = accent,
                            label = "$mastered/${characters.size}",
                            contentDescription = "$mastered of ${characters.size} characters mastered"
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Mastery", style = MaterialTheme.typography.bodyStrong, color = colors.ink)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (characters.isEmpty()) {
                                    "No characters in this level yet."
                                } else {
                                    "$mastered of ${characters.size} characters mastered"
                                },
                                style = MaterialTheme.typography.caption,
                                color = colors.inkSecondary
                            )
                            Spacer(Modifier.height(8.dp))
                            ProgressBar(
                                progress = if (characters.isEmpty()) 0f else mastered.toFloat() / characters.size,
                                color = accent,
                                height = 5.dp
                            )
                        }
                    }
                }
            }

            item(key = "practice") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(
                        text = "Practice level",
                        onClick = { if (charIds.isNotEmpty()) onPracticeQueue(charIds, 0) },
                        enabled = charIds.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    SecondaryButton(
                        text = "Listen & write",
                        icon = InkIcons.Speaker,
                        onClick = { if (charIds.isNotEmpty()) onStartListen(charIds, 0) },
                        enabled = charIds.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (weakest.isNotEmpty()) {
                        SecondaryButton(
                            text = "Practice weakest ${weakest.size}",
                            onClick = {
                                onPracticeQueue(weakest, 0)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item(key = "tabs") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LevelTab.entries.forEach { item ->
                        val count = when (item) {
                            LevelTab.CHARACTERS -> characters.size
                            LevelTab.WORDS -> words.size
                            LevelTab.SENTENCES -> sentences.size
                            LevelTab.STORIES -> stories.size
                        }
                        val selected = item == tab
                        val shape = RoundedCornerShape(50)
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(shape)
                                .background(if (selected) colors.accentSoft else colors.surface)
                                .border(1.dp, if (selected) accent else colors.border, shape)
                                .selectable(selected = selected, role = Role.Tab, onClick = { tab = item })
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${item.label} $count",
                                style = MaterialTheme.typography.label,
                                color = if (selected) colors.onAccentSoft else colors.inkSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            when (tab) {
                LevelTab.CHARACTERS -> {
                    if (characters.isEmpty()) {
                        item(key = "empty") {
                            EmptyState(
                                icon = InkIcons.Book,
                                title = "No characters yet",
                                message = "Characters for this level are still being prepared."
                            )
                        }
                    } else {
                        itemsIndexed(characters, key = { _, character -> character.id }) { index, character ->
                            CharacterRow(
                                character = character,
                                progress = progressById[character.id],
                                onClick = { onPracticeQueue(charIds, index) }
                            )
                        }
                    }
                }

                LevelTab.WORDS -> {
                    if (words.isEmpty()) {
                        item(key = "empty") {
                            EmptyState(
                                icon = InkIcons.Book,
                                title = "No words yet",
                                message = "Words will appear here when this level includes them."
                            )
                        }
                    } else {
                        items(words, key = { word -> word.id }) { word ->
                            val ids = word.characterIds.filter { bundle.character(it) != null }
                            InkCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = if (ids.isNotEmpty()) {
                                    { onPracticeQueue(ids, 0) }
                                } else null,
                                padding = PaddingValues(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(word.text, style = MaterialTheme.typography.title, color = colors.ink)
                                        if (settings.readingAids) {
                                            Text(
                                                word.reading,
                                                style = MaterialTheme.typography.reading,
                                                color = colors.inkSecondary
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(word.meaning, style = MaterialTheme.typography.caption, color = colors.inkMuted)
                                        val glyphs = ids.mapNotNull { bundle.character(it)?.glyph }
                                        if (glyphs.isNotEmpty()) {
                                            Spacer(Modifier.height(8.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                glyphs.forEach { glyph ->
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(Radius.xs))
                                                            .background(colors.sunken)
                                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                                    ) {
                                                        Text(
                                                            glyph,
                                                            style = MaterialTheme.typography.label,
                                                            color = colors.ink
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    SpeechButton(
                                        text = SpeechContent.word(word),
                                        speech = speech,
                                        settings = settings,
                                        contentLabel = "word"
                                    )
                                    if (ids.isNotEmpty()) {
                                        Icon(
                                            InkIcons.Chevron,
                                            contentDescription = null,
                                            tint = colors.inkMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                LevelTab.SENTENCES -> {
                    if (sentences.isEmpty()) {
                        item(key = "empty") {
                            EmptyState(
                                icon = InkIcons.Book,
                                title = "No sentences yet",
                                message = "Sentences will appear here when this level includes them."
                            )
                        }
                    } else {
                        items(sentences, key = { sentence -> sentence.id }) { sentence ->
                            InkCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onOpenSentence(sentence) },
                                padding = PaddingValues(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(sentence.text, style = MaterialTheme.typography.bodyStrong, color = colors.ink)
                                        if (settings.readingAids) {
                                            Text(
                                                sentence.reading,
                                                style = MaterialTheme.typography.reading,
                                                color = colors.inkSecondary
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(sentence.translation, style = MaterialTheme.typography.caption, color = colors.inkMuted)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    SpeechButton(
                                        text = SpeechContent.sentence(sentence),
                                        speech = speech,
                                        settings = settings,
                                        contentLabel = "sentence"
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
                    }
                }

                LevelTab.STORIES -> {
                    if (stories.isEmpty()) {
                        item(key = "empty") {
                            EmptyState(
                                icon = InkIcons.Book,
                                title = "No stories yet",
                                message = if (level.isAdvanced) {
                                    "Stories for this level are still being prepared."
                                } else {
                                    "Stories start at advanced levels."
                                }
                            )
                        }
                    } else {
                        items(stories, key = { story -> story.id }) { story ->
                            InkCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.weight(1f)) {
                                        Text(story.title, style = MaterialTheme.typography.title, color = colors.ink)
                                        if (story.reviewedBy == null) {
                                            Spacer(Modifier.height(4.dp))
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
                                        if (settings.readingAids) {
                                            Text(
                                                story.titleReading,
                                                style = MaterialTheme.typography.reading,
                                                color = colors.inkSecondary
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${story.paragraphs.size} paragraphs · ${story.characterIds.size} characters",
                                    style = MaterialTheme.typography.caption,
                                    color = colors.inkMuted
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SecondaryButton(
                                        text = "Read",
                                        onClick = { onOpenStoryReader(story) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    PrimaryButton(
                                        text = "Write",
                                        onClick = { onOpenStoryWriter(story) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "bottom-space") { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun CharacterRow(
    character: Character,
    progress: CharacterProgress?,
    onClick: () -> Unit
) {
    val colors = LocalInkColors.current
    InkCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        padding = PaddingValues(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlyphBox(glyph = character.glyph, size = 54.dp, fontSize = 31f)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = character.meaning,
                    style = MaterialTheme.typography.bodyStrong,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = character.reading,
                    style = MaterialTheme.typography.reading,
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                StatusPill(
                    mastered = progress?.mastered == true,
                    attempts = progress?.attempts ?: 0
                )
                if (progress != null && progress.attempts > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "best ${formatPercent(progress.bestScore)}",
                        style = MaterialTheme.typography.caption,
                        color = colors.inkMuted
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Icon(InkIcons.Chevron, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(18.dp))
        }
    }
}
