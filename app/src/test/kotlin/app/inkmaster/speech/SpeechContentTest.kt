package app.inkmaster.speech

import app.inkmaster.domain.language.Character
import app.inkmaster.domain.language.LanguageId
import app.inkmaster.domain.language.Sentence
import app.inkmaster.domain.language.Story
import app.inkmaster.domain.language.StoryParagraph
import app.inkmaster.domain.language.Word
import org.junit.Assert.assertEquals
import org.junit.Test

class SpeechContentTest {

    @Test
    fun `bcp47 tags map each language to its standard locale`() {
        assertEquals("zh-CN", SpeechContent.bcp47(LanguageId.ZH))
        assertEquals("ja-JP", SpeechContent.bcp47(LanguageId.JA))
        assertEquals("ko-KR", SpeechContent.bcp47(LanguageId.KO))
    }

    @Test
    fun `labels name each language in English`() {
        assertEquals("Chinese (Mandarin)", SpeechContent.languageLabel(LanguageId.ZH))
        assertEquals("Japanese", SpeechContent.languageLabel(LanguageId.JA))
        assertEquals("Korean", SpeechContent.languageLabel(LanguageId.KO))
    }

    @Test
    fun `character word and sentence are trimmed`() {
        val character = Character(
            id = "zh-c-shui",
            language = LanguageId.ZH,
            levelId = "zh-a",
            glyph = " 水 ",
            reading = "shui",
            meaning = "water",
            strokes = emptyList()
        )
        assertEquals("水", SpeechContent.character(character))

        val word = Word("zh-w-ni", LanguageId.ZH, "zh-a", " 你好 ", "ni hao", "hello")
        assertEquals("你好", SpeechContent.word(word))

        val sentence = Sentence("zh-s-ni", LanguageId.ZH, "zh-a", " 你好。 ", "ni hao", "Hello")
        assertEquals("你好。", SpeechContent.sentence(sentence))
    }

    @Test
    fun `story reads title then every non-blank paragraph separated by newlines`() {
        val story = Story(
            id = "zh-story",
            language = LanguageId.ZH,
            levelId = "zh-a",
            title = " 水的一天 ",
            titleReading = "shui de yi tian",
            paragraphs = listOf(
                StoryParagraph(" 今天很热。 ", "jin tian hen re", "Today is hot."),
                StoryParagraph("   ", "blank", "blank"),
                StoryParagraph(" 我喝水。", "wo he shui", "I drink water.")
            )
        )
        assertEquals("水的一天\n今天很热。\n我喝水。", SpeechContent.story(story))
    }

    @Test
    fun `story with only blank paragraphs reads just its title`() {
        val story = Story(
            id = "zh-story",
            language = LanguageId.ZH,
            levelId = "zh-a",
            title = "标题",
            titleReading = "biao ti",
            paragraphs = listOf(StoryParagraph(" ", "", ""))
        )
        assertEquals("标题", SpeechContent.story(story))
    }
}
