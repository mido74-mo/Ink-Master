package app.inkmaster.content

import app.inkmaster.domain.content.ContentJson
import app.inkmaster.domain.language.LanguageId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Validates the shipped offline content assets through the real domain parser. */
class ContentAssetsTest {

    private fun bundle(lang: LanguageId) =
        ContentJson.decode(File("src/main/assets/content/${lang.code}.json").readText(Charsets.UTF_8))

    @Test
    fun `all three language bundles parse and are non-trivial`() {
        for (lang in LanguageId.entries) {
            val b = bundle(lang)
            assertEquals(lang, b.language)
            assertTrue("$lang has no levels", b.levels.isNotEmpty())
            assertTrue("$lang has no characters", b.characters.size >= 15)
            assertTrue("$lang has no words", b.words.isNotEmpty())
            assertTrue("$lang has no sentences", b.sentences.isNotEmpty())
            val levelIds = b.levels.map { it.id }.toSet()
            assertEquals(b.levels.size, b.levels.map { it.order }.toSet().size)
            for (level in b.levels) {
                assertTrue(level.id.startsWith(lang.code))
                assertTrue(b.charactersFor(level.id).isNotEmpty())
            }
            for (c in b.characters) {
                assertTrue(c.levelId in levelIds)
                assertTrue("${c.id} has no strokes", c.strokes.isNotEmpty())
                assertEquals(c.strokes.indices.toList(), c.strokes.map { it.index })
                assertTrue(c.glyph.isNotBlank())
                assertTrue(c.reading.isNotBlank())
                assertTrue(c.meaning.isNotBlank())
                for (s in c.strokes) {
                    assertTrue(s.points.size >= 2)
                    assertTrue(s.points.all { it.x in 0f..1f && it.y in 0f..1f })
                }
            }
            val charIds = b.characters.map { it.id }.toSet()
            for (s in b.sentences) {
                assertTrue(s.translation.isNotBlank())
                assertTrue(s.reading.isNotBlank())
                assertTrue(s.characterIds.all { it in charIds })
                assertEquals(s.characterIds.size, s.characterIds.toSet().size)
            }
            for (w in b.words) {
                assertTrue(w.characterIds.all { it in charIds })
            }
            for (story in b.stories) {
                assertTrue(story.paragraphs.isNotEmpty())
                assertTrue(story.characterIds.all { it in charIds })
                for (p in story.paragraphs) {
                    assertTrue(p.text.isNotBlank())
                    assertTrue(p.reading.isNotBlank())
                    assertTrue(p.translation.isNotBlank())
                }
                if (story.reviewedBy != null) assertNotNull(story.reviewedOn)
            }
        }
    }

    @Test
    fun `content ids are globally unique and prefixed by language`() {
        val seen = HashSet<String>()
        for (lang in LanguageId.entries) {
            val b = bundle(lang)
            val ids = b.levels.map { it.id } +
                b.characters.map { it.id } +
                b.words.map { it.id } +
                b.sentences.map { it.id } +
                b.stories.map { it.id }
            for (id in ids) {
                assertTrue("duplicate id $id", seen.add(id))
                assertTrue("$id missing language prefix", id.startsWith("${lang.code}-"))
            }
        }
    }

    @Test
    fun `chinese bundle covers HSK 1 to 4 with complete per-level content`() {
        val zh = bundle(LanguageId.ZH)
        assertEquals(listOf("HSK 1", "HSK 2", "HSK 3", "HSK 4"), zh.levels.map { it.name })
        assertEquals(4, zh.levels.size)
        assertTrue("expected at least 1,000 characters", zh.characters.size >= 1000)
        assertTrue("expected at least 1,100 words", zh.words.size >= 1100)
        for (level in zh.levels) {
            assertTrue("${level.id} has no characters", zh.charactersFor(level.id).isNotEmpty())
            assertTrue("${level.id} has no words", zh.wordsFor(level.id).isNotEmpty())
            assertTrue("${level.id} has no sentences", zh.sentencesFor(level.id).isNotEmpty())
        }
        val advanced = zh.levels.filter { it.isAdvanced }
        assertEquals(listOf("zh-hsk3", "zh-hsk4"), advanced.map { it.id })
        for (level in advanced) {
            assertTrue("${level.id} has no story", zh.storiesFor(level.id).isNotEmpty())
        }
        // Starter IDs stay stable for existing saved progress and golden fixtures.
        val charIds = zh.characters.map { it.id }.toSet()
        assertTrue(charIds.containsAll(listOf("zh-hsk1-yi", "zh-hsk2-huo", "zh-hsk3-ming")))
        val words = zh.words.associateBy { it.id }
        assertEquals("zh-hsk1", words.getValue("zh-w-jintian").levelId)
        assertEquals("zh-hsk1", words.getValue("zh-w-zhongguo").levelId)
        assertTrue(zh.characters.all { it.reading.isNotBlank() && it.meaning.isNotBlank() })
        assertTrue(zh.words.all { it.meaning.length <= 120 })
    }

    @Test
    fun `chinese bundle includes advanced stories and flags unreviewed stories honestly`() {
        val zh = bundle(LanguageId.ZH)
        val advanced = zh.levels.filter { it.isAdvanced }
        assertTrue(advanced.isNotEmpty())
        val stories = advanced.flatMap { zh.storiesFor(it.id) }
        assertTrue(stories.isNotEmpty())
        val unreviewed = stories.filter { it.reviewedBy == null }
        assertTrue(unreviewed.all { it.reviewedOn == null })
        // Stories have not been reviewed by a human teacher yet.
        assertTrue(stories.any { it.reviewedBy == null })
    }

    @Test
    fun `attribution lists the shipped sources`() {
        val text = File("src/main/assets/ATTRIBUTION.txt").readText(Charsets.UTF_8)
        assertTrue(text.contains("hanzi-writer-data"))
        assertTrue(text.contains("Make Me a Hanzi"))
        assertTrue(text.contains("complete-hsk-vocabulary"))
        assertTrue(text.contains("CC-CEDICT"))
        assertTrue(text.contains("CC BY-SA 4.0"))
        assertTrue(text.contains("Unihan"))
        assertTrue(text.contains("Unicode License v3"))
        assertFalse(text.isBlank())
        for (name in listOf("ARPHICPL.TXT", "CC-BY-SA-4.0.txt", "UNICODE-LICENSE.txt")) {
            assertTrue("$name missing", File("src/main/assets/$name").exists())
        }
        assertTrue(File("src/main/assets/content/ja.json").exists())
        assertTrue(File("src/main/assets/content/ko.json").exists())
    }
}
