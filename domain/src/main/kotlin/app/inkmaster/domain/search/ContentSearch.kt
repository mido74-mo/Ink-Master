package app.inkmaster.domain.search

import app.inkmaster.domain.language.Character
import app.inkmaster.domain.language.ContentBundle
import app.inkmaster.domain.language.Sentence
import app.inkmaster.domain.language.Story
import app.inkmaster.domain.language.Word
import java.text.Normalizer
import java.util.Locale

enum class SearchKind { CHARACTER, WORD, SENTENCE, STORY }

/** One offline search result. `primary` is the glyph/text/title shown first. */
data class SearchHit(
    val kind: SearchKind,
    val id: String,
    val levelId: String,
    val primary: String,
    val reading: String,
    val detail: String,
    val characterIds: List<String>,
    val reviewed: Boolean = true
)

/**
 * Pure, in-memory search over one language bundle. Build once per bundle and
 * reuse for every keystroke: matching glyph/text, readings (diacritic- and
 * space-insensitive), meanings/translations, and story paragraphs.
 *
 * Ranks: primary exact (0) > primary prefix (1) > primary contains (2) >
 * reading exact (3) > reading prefix (4) > reading contains (5) >
 * story body contains (6) > meaning/translation contains (7). Ties keep
 * kind order (character, word, sentence, story), level order, bundle order.
 */
class ContentSearchIndex private constructor(private val entries: List<Entry>) {

    fun search(query: String, limit: Int = DEFAULT_LIMIT): List<SearchHit> {
        if (query.isBlank() || limit <= 0) return emptyList()
        val qPrimary = primaryNormalize(query)
        val qPrimaryCompact = compact(qPrimary)
        val qFolded = detailKey(query)
        val qReading = compact(qFolded)
        if (qPrimary.isEmpty() && qReading.isEmpty()) return emptyList()

        val buckets = Array(RANK_COUNT) { ArrayList<Entry>() }
        for (entry in entries) {
            val rank = rankOf(entry, qPrimary, qPrimaryCompact, qFolded, qReading)
            if (rank >= 0) buckets[rank].add(entry)
        }

        val tieBreak = compareBy<Entry>(
            { it.hit.kind.ordinal },
            { it.levelOrder },
            { it.bundleOrder }
        )
        val result = ArrayList<SearchHit>(minOf(limit, 32))
        for (bucket in buckets) {
            if (bucket.isEmpty()) continue
            bucket.sortWith(tieBreak)
            for (entry in bucket) {
                result.add(entry.hit)
                if (result.size >= limit) return result
            }
        }
        return result
    }

    private class Entry(
        val hit: SearchHit,
        val levelOrder: Int,
        val bundleOrder: Int,
        val primaryNorm: String,
        val primaryCompact: String,
        val readingCompact: String,
        val detailNorm: String,
        val bodyNorm: String?
    )

    companion object {
        const val DEFAULT_LIMIT = 60
        private const val RANK_COUNT = 8
        private val COMBINING_MARKS = Regex("\\p{Mn}+")
        private val WHITESPACE = Regex("\\s+")

        private fun primaryNormalize(value: String): String =
            Normalizer.normalize(value, Normalizer.Form.NFC)
                .lowercase(Locale.ROOT)
                .trim()

        private fun foldNormalize(value: String): String =
            COMBINING_MARKS.replace(
                Normalizer.normalize(value, Normalizer.Form.NFD),
                ""
            ).lowercase(Locale.ROOT).trim()

        private fun compact(value: String): String = value.filterNot { it.isWhitespace() }

        private fun detailKey(value: String): String =
            WHITESPACE.replace(foldNormalize(value), " ")

        fun from(bundle: ContentBundle): ContentSearchIndex {
            val levelOrder = bundle.levels.associate { it.id to it.order }
            val entries = ArrayList<Entry>(
                bundle.characters.size + bundle.words.size +
                    bundle.sentences.size + bundle.stories.size
            )
            var order = 0

            fun add(
                hit: SearchHit,
                reading: String,
                detail: String,
                body: String? = null
            ) {
                val primaryNorm = primaryNormalize(hit.primary)
                val bodyNorm = body?.let { detailKey(it) }
                entries.add(
                    Entry(
                        hit = hit,
                        levelOrder = levelOrder[hit.levelId] ?: Int.MAX_VALUE,
                        bundleOrder = order++,
                        primaryNorm = primaryNorm,
                        primaryCompact = compact(primaryNorm),
                        readingCompact = compact(foldNormalize(reading)),
                        detailNorm = detailKey(detail),
                        bodyNorm = bodyNorm
                    )
                )
            }

            bundle.characters.forEach { character ->
                val hit = character.hit()
                add(hit, character.reading, character.meaning)
            }
            bundle.words.forEach { word ->
                add(word.hit(), word.reading, word.meaning)
            }
            bundle.sentences.forEach { sentence ->
                add(sentence.hit(), sentence.reading, sentence.translation)
            }
            bundle.stories.forEach { story ->
                val paragraphs = story.paragraphs.size
                val detail = "Story · $paragraphs ${if (paragraphs == 1) "paragraph" else "paragraphs"}"
                val body = buildString {
                    story.paragraphs.forEach { paragraph ->
                        append(primaryNormalize(paragraph.text)).append('\n')
                        append(foldNormalize(paragraph.reading)).append('\n')
                        append(foldNormalize(paragraph.translation)).append('\n')
                    }
                }
                val hit = SearchHit(
                    kind = SearchKind.STORY,
                    id = story.id,
                    levelId = story.levelId,
                    primary = story.title,
                    reading = story.titleReading,
                    detail = detail,
                    characterIds = story.characterIds,
                    reviewed = story.reviewedBy != null
                )
                add(hit, story.titleReading, detail, body)
            }
            return ContentSearchIndex(entries)
        }

        private fun Character.hit() = SearchHit(
            kind = SearchKind.CHARACTER,
            id = id,
            levelId = levelId,
            primary = glyph,
            reading = reading,
            detail = meaning,
            characterIds = listOf(id)
        )

        private fun Word.hit() = SearchHit(
            kind = SearchKind.WORD,
            id = id,
            levelId = levelId,
            primary = text,
            reading = reading,
            detail = meaning,
            characterIds = characterIds
        )

        private fun Sentence.hit() = SearchHit(
            kind = SearchKind.SENTENCE,
            id = id,
            levelId = levelId,
            primary = text,
            reading = reading,
            detail = translation,
            characterIds = characterIds
        )

        private fun Story.hit() = SearchHit(
            kind = SearchKind.STORY,
            id = id,
            levelId = levelId,
            primary = title,
            reading = titleReading,
            detail = "",
            characterIds = characterIds,
            reviewed = reviewedBy != null
        )

        private fun rankOf(
            entry: Entry,
            qPrimary: String,
            qPrimaryCompact: String,
            qFolded: String,
            qReading: String
        ): Int {
            val primary = entry.primaryNorm
            val primaryCompact = entry.primaryCompact
            val primaryRank = when {
                primary == qPrimary ||
                    (qPrimaryCompact.isNotEmpty() && primaryCompact == qPrimaryCompact) -> 0
                primary.startsWith(qPrimary) ||
                    (qPrimaryCompact.isNotEmpty() && primaryCompact.startsWith(qPrimaryCompact)) -> 1
                primary.contains(qPrimary) ||
                    (qPrimaryCompact.isNotEmpty() && primaryCompact.contains(qPrimaryCompact)) -> 2
                else -> -1
            }
            if (primaryRank >= 0) return primaryRank

            val reading = entry.readingCompact
            if (reading.isNotEmpty() && qReading.isNotEmpty()) {
                val readingRank = when {
                    reading == qReading -> 3
                    reading.startsWith(qReading) -> 4
                    reading.contains(qReading) -> 5
                    else -> -1
                }
                if (readingRank >= 0) return readingRank
            }
            if (entry.bodyNorm != null && qFolded.isNotEmpty() && entry.bodyNorm.contains(qFolded)) {
                return 6
            }
            if (entry.detailNorm.isNotEmpty() && qFolded.isNotEmpty() &&
                entry.detailNorm.contains(qFolded)
            ) {
                return 7
            }
            return -1
        }
    }
}
