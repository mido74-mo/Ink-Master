package app.inkmaster.domain.language

import app.inkmaster.domain.scoring.Tolerance
import app.inkmaster.domain.stroke.ExpectedStroke

enum class ScriptType { HANZI, KANA_KANJI, HANGUL }

enum class ReadingSystem { PINYIN, FURIGANA_ROMAJI, ROMANIZATION }

enum class LanguageId(val code: String, val displayName: String) {
    ZH("zh", "中文"),
    JA("ja", "日本語"),
    KO("ko", "한국어");

    companion object {
        fun fromCode(code: String): LanguageId =
            entries.firstOrNull { it.code == code } ?: error("Unknown language: $code")
    }
}

data class Level(
    val id: String,
    val language: LanguageId,
    val name: String,
    val order: Int,
    val isAdvanced: Boolean = false
)

data class Reading(
    val text: String,
    val romanization: String? = null
)

data class Character(
    val id: String,
    val language: LanguageId,
    val levelId: String,
    val glyph: String,
    val reading: String,
    val meaning: String,
    val strokes: List<ExpectedStroke>,
    val tags: List<String> = emptyList()
)

data class Word(
    val id: String,
    val language: LanguageId,
    val levelId: String,
    val text: String,
    val reading: String,
    val meaning: String,
    val characterIds: List<String> = emptyList()
)

data class Sentence(
    val id: String,
    val language: LanguageId,
    val levelId: String,
    val text: String,
    val reading: String,
    val translation: String,
    val characterIds: List<String> = emptyList()
)

data class StoryParagraph(
    val text: String,
    val reading: String,
    val translation: String
)

data class Story(
    val id: String,
    val language: LanguageId,
    val levelId: String,
    val title: String,
    val titleReading: String,
    val paragraphs: List<StoryParagraph>,
    val characterIds: List<String> = emptyList(),
    val reviewedBy: String? = null,
    val reviewedOn: String? = null
)

/** Read-only, language-scoped content bundle. One bundle maps to one shipped content DB/asset. */
data class ContentBundle(
    val language: LanguageId,
    val levels: List<Level>,
    val characters: List<Character>,
    val words: List<Word> = emptyList(),
    val sentences: List<Sentence> = emptyList(),
    val stories: List<Story> = emptyList()
) {
    fun charactersFor(levelId: String): List<Character> = characters.filter { it.levelId == levelId }
    fun character(id: String): Character? = characters.firstOrNull { it.id == id }
    fun sentencesFor(levelId: String): List<Sentence> = sentences.filter { it.levelId == levelId }
    fun storiesFor(levelId: String): List<Story> = stories.filter { it.levelId == levelId }
    fun wordsFor(levelId: String): List<Word> = words.filter { it.levelId == levelId }
}

interface LanguagePack {
    val id: LanguageId
    val displayName: String
    val scriptType: ScriptType
    val readingSystem: ReadingSystem
    val defaultTolerance: Tolerance
    fun levels(): List<Level>
    fun readingFor(text: String): Reading
}
