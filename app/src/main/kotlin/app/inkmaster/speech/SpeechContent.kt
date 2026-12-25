package app.inkmaster.speech

import app.inkmaster.domain.language.Character
import app.inkmaster.domain.language.ContentBundle
import app.inkmaster.domain.language.LanguageId
import app.inkmaster.domain.language.Sentence
import app.inkmaster.domain.language.Story
import app.inkmaster.domain.language.Word

/**
 * Pure mapping from content records to the text handed to the device's
 * text-to-speech engine. No Android imports so it is unit-testable on the JVM.
 */
object SpeechContent {
    fun bcp47(language: LanguageId): String = when (language) {
        LanguageId.ZH -> "zh-CN"
        LanguageId.JA -> "ja-JP"
        LanguageId.KO -> "ko-KR"
    }

    fun languageLabel(language: LanguageId): String = when (language) {
        LanguageId.ZH -> "Chinese (Mandarin)"
        LanguageId.JA -> "Japanese"
        LanguageId.KO -> "Korean"
    }

    fun character(character: Character): String = character.glyph.trim()

    fun word(word: Word): String = word.text.trim()

    fun sentence(sentence: Sentence): String = sentence.text.trim()

    /** Title followed by every paragraph, separated by line breaks so the voice pauses. */
    fun story(story: Story): String = buildString {
        append(story.title.trim())
        story.paragraphs.forEach { paragraph ->
            val text = paragraph.text.trim()
            if (text.isNotEmpty()) {
                if (isNotEmpty()) append('\n')
                append(text)
            }
        }
    }
}
