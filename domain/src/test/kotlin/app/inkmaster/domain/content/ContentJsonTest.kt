package app.inkmaster.domain.content

import app.inkmaster.domain.language.Character
import app.inkmaster.domain.language.ContentBundle
import app.inkmaster.domain.language.LanguageId
import app.inkmaster.domain.language.Level
import app.inkmaster.domain.language.Sentence
import app.inkmaster.domain.language.Story
import app.inkmaster.domain.language.StoryParagraph
import app.inkmaster.domain.language.Word
import app.inkmaster.domain.stroke.ExpectedStroke
import app.inkmaster.domain.stroke.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ContentJsonTest {

    private val bundle = ContentBundle(
        language = LanguageId.ZH,
        levels = listOf(
            Level("zh-hsk1", LanguageId.ZH, "HSK 1", 1, false),
            Level("zh-hsk2", LanguageId.ZH, "HSK 2", 2, false)
        ),
        characters = listOf(
            Character(
                id = "zh:char:一",
                language = LanguageId.ZH,
                levelId = "zh-hsk1",
                glyph = "一",
                reading = "yī",
                meaning = "one",
                strokes = listOf(ExpectedStroke(0, listOf(Point(0.1f, 0.5f), Point(0.9f, 0.5f)))),
                tags = listOf("hsk1", "numeral")
            ),
            Character(
                id = "zh:char:二",
                language = LanguageId.ZH,
                levelId = "zh-hsk1",
                glyph = "二",
                reading = "èr",
                meaning = "two",
                strokes = listOf(
                    ExpectedStroke(0, listOf(Point(0.3f, 0.35f), Point(0.7f, 0.35f))),
                    ExpectedStroke(1, listOf(Point(0.2f, 0.65f), Point(0.8f, 0.65f)))
                )
            )
        ),
        words = listOf(
            Word("zh:word:一二", LanguageId.ZH, "zh-hsk1", "一二", "yī èr", "one two", listOf("zh:char:一", "zh:char:二"))
        ),
        sentences = listOf(
            Sentence("zh:sent:1", LanguageId.ZH, "zh-hsk1", "一二。", "yī èr", "One, two.", listOf("zh:char:一", "zh:char:二"))
        ),
        stories = listOf(
            Story(
                id = "zh:story:1",
                language = LanguageId.ZH,
                levelId = "zh-hsk2",
                title = "一二",
                titleReading = "yī èr",
                paragraphs = listOf(StoryParagraph("一。", "yī", "One.")),
                characterIds = listOf("zh:char:一"),
                reviewedBy = "editor",
                reviewedOn = "2026-12-20"
            )
        )
    )

    @Test
    fun `encode then decode round trips`() {
        val decoded = ContentJson.decode(ContentJson.encode(bundle))
        assertEquals(bundle, decoded)
    }

    @Test
    fun `decode accepts missing optional collections`() {
        val raw = """
            {"schemaVersion":1,"language":"zh",
             "levels":[{"id":"zh-hsk1","name":"HSK 1","order":1}],
             "characters":[{"id":"zh:char:一","levelId":"zh-hsk1","glyph":"一","reading":"yī","meaning":"one",
               "strokes":[{"index":0,"points":[[0.1,0.5],[0.9,0.5]]}]}]}
        """.trimIndent()
        val decoded = ContentJson.decode(raw)
        assertEquals(1, decoded.characters.size)
        assertEquals(emptyList<Word>(), decoded.words)
        assertEquals(emptyList<Sentence>(), decoded.sentences)
        assertEquals(emptyList<Story>(), decoded.stories)
        assertEquals(1, decoded.characters.first().strokes.size)
    }

    @Test
    fun `unsupported schema is rejected`() {
        val raw = ContentJson.encode(bundle).replace("\"schemaVersion\": 1", "\"schemaVersion\": 9")
        val ex = assertThrows(UnsupportedContentVersionException::class.java) { ContentJson.decode(raw) }
        assertEquals(9, ex.found)
    }

    @Test
    fun `zero stroke character is rejected`() {
        val raw = """
            {"schemaVersion":1,"language":"zh",
             "levels":[{"id":"zh-hsk1","name":"HSK 1","order":1}],
             "characters":[{"id":"zh:char:一","levelId":"zh-hsk1","glyph":"一","reading":"yī","meaning":"one",
               "strokes":[]}]}
        """.trimIndent()
        val ex = assertThrows(ContentValidationException::class.java) { ContentJson.decode(raw) }
        org.junit.Assert.assertTrue(ex.message!!.contains("zh:char:一"))
    }

    @Test
    fun `duplicate character id is rejected`() {
        val dup = bundle.copy(characters = listOf(bundle.characters[0], bundle.characters[0]))
        assertThrows(ContentValidationException::class.java) {
            ContentJson.decode(ContentJson.encode(dup))
        }
    }

    @Test
    fun `unknown level reference is rejected`() {
        val bad = bundle.copy(
            characters = listOf(bundle.characters[0].copy(levelId = "zh-missing"))
        )
        assertThrows(ContentValidationException::class.java) {
            ContentJson.decode(ContentJson.encode(bad))
        }
    }

    @Test
    fun `unknown character reference in a word is rejected`() {
        val bad = bundle.copy(
            words = listOf(bundle.words[0].copy(characterIds = listOf("zh:char:missing")))
        )
        assertThrows(ContentValidationException::class.java) {
            ContentJson.decode(ContentJson.encode(bad))
        }
    }

    @Test
    fun `out of range stroke point is rejected`() {
        val raw = """
            {"schemaVersion":1,"language":"zh",
             "levels":[{"id":"zh-hsk1","name":"HSK 1","order":1}],
             "characters":[{"id":"zh:char:一","levelId":"zh-hsk1","glyph":"一","reading":"yī","meaning":"one",
               "strokes":[{"index":0,"points":[[0.1,0.5],[1.9,0.5]]}]}]}
        """.trimIndent()
        assertThrows(ContentValidationException::class.java) { ContentJson.decode(raw) }
    }

    @Test
    fun `stroke indices must be sequential`() {
        val raw = """
            {"schemaVersion":1,"language":"zh",
             "levels":[{"id":"zh-hsk1","name":"HSK 1","order":1}],
             "characters":[{"id":"zh:char:二","levelId":"zh-hsk1","glyph":"二","reading":"èr","meaning":"two",
               "strokes":[{"index":1,"points":[[0.1,0.5],[0.9,0.5]]}]}]}
        """.trimIndent()
        assertThrows(ContentValidationException::class.java) { ContentJson.decode(raw) }
    }

    @Test
    fun `unknown language is rejected`() {
        val raw = ContentJson.encode(bundle).replace("\"language\": \"zh\"", "\"language\": \"fr\"")
        assertThrows(ContentValidationException::class.java) { ContentJson.decode(raw) }
    }

    @Test
    fun `consecutive duplicate points are collapsed but endpoints survive`() {
        val raw = """
            {"schemaVersion":1,"language":"zh",
             "levels":[{"id":"zh-hsk1","name":"HSK 1","order":1}],
             "characters":[{"id":"zh:char:一","levelId":"zh-hsk1","glyph":"一","reading":"yī","meaning":"one",
               "strokes":[{"index":0,"points":[[0.1,0.5],[0.1,0.5],[0.9,0.5],[0.9,0.5]]}]}]}
        """.trimIndent()
        val decoded = ContentJson.decode(raw)
        assertEquals(
            listOf(Point(0.1f, 0.5f), Point(0.9f, 0.5f)),
            decoded.characters.first().strokes.first().points
        )
    }
}
