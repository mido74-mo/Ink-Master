package app.inkmaster.content

import app.inkmaster.domain.content.ContentJson
import app.inkmaster.domain.language.ContentBundle
import app.inkmaster.domain.language.LanguageId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Validates the shipped offline content assets through the real domain parser. */
class ContentAssetsTest {

    private fun bundle(lang: LanguageId): ContentBundle = bundles.getValue(lang)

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
                assertTrue("${level.id} has no characters", b.charactersFor(level.id).isNotEmpty())
                assertTrue("${level.id} has no words", b.wordsFor(level.id).isNotEmpty())
                assertTrue("${level.id} has no sentences", b.sentencesFor(level.id).isNotEmpty())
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
                assertTrue(s.characterIds.isNotEmpty())
                assertTrue(s.characterIds.all { it in charIds })
                assertEquals(s.characterIds.size, s.characterIds.toSet().size)
            }
            for (w in b.words) {
                assertTrue(w.characterIds.isNotEmpty())
                assertTrue(w.characterIds.all { it in charIds })
                assertTrue(w.reading.isNotBlank())
                assertTrue(w.meaning.isNotBlank())
            }
            for (story in b.stories) {
                assertTrue(story.paragraphs.isNotEmpty())
                assertTrue(story.characterIds.isNotEmpty())
                assertTrue(story.characterIds.all { it in charIds })
                assertTrue(story.titleReading.isNotBlank())
                for (p in story.paragraphs) {
                    assertTrue(p.text.isNotBlank())
                    assertTrue(p.reading.isNotBlank())
                    assertTrue(p.translation.isNotBlank())
                }
                if (story.reviewedBy != null) assertNotNull(story.reviewedOn)
                if (story.reviewedOn != null) assertNotNull(story.reviewedBy)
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
    fun `chinese bundle covers HSK 1 to 6 with complete per-level content`() {
        val zh = bundle(LanguageId.ZH)
        assertEquals(
            listOf("HSK 1", "HSK 2", "HSK 3", "HSK 4", "HSK 5", "HSK 6"),
            zh.levels.map { it.name },
        )
        assertEquals(6, zh.levels.size)
        assertTrue("expected at least 2,500 characters", zh.characters.size >= 2500)
        assertTrue("expected at least 4,900 words", zh.words.size >= 4900)
        assertTrue("expected at least 50 sentences", zh.sentences.size >= 50)
        for (level in zh.levels) {
            assertTrue("${level.id} has no characters", zh.charactersFor(level.id).isNotEmpty())
            assertTrue("${level.id} has no words", zh.wordsFor(level.id).isNotEmpty())
            assertTrue("${level.id} has no sentences", zh.sentencesFor(level.id).isNotEmpty())
        }
        val advanced = zh.levels.filter { it.isAdvanced }
        assertEquals(listOf("zh-hsk3", "zh-hsk4", "zh-hsk5", "zh-hsk6"), advanced.map { it.id })
        val basic = zh.levels.filterNot { it.isAdvanced }
        assertEquals(listOf("zh-hsk1", "zh-hsk2"), basic.map { it.id })
        for (level in basic) {
            assertTrue("${level.id} must not have stories", zh.storiesFor(level.id).isEmpty())
        }
        for (level in advanced) {
            assertTrue("${level.id} has fewer than 3 stories", zh.storiesFor(level.id).size >= 3)
        }
        assertTrue("expected at least 12 stories", zh.stories.size >= 12)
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
    fun `japanese bundle covers kana plus JLPT N5 to N1 with complete per-level content`() {
        val ja = bundle(LanguageId.JA)
        assertEquals(
            listOf("Hiragana & Katakana", "JLPT N5", "JLPT N4", "JLPT N3", "JLPT N2", "JLPT N1"),
            ja.levels.map { it.name },
        )
        assertEquals(
            listOf("ja-kana", "ja-n5", "ja-n4", "ja-n3", "ja-n2", "ja-n1"),
            ja.levels.map { it.id },
        )
        assertEquals(
            listOf(false, false, false, true, true, true),
            ja.levels.map { it.isAdvanced },
        )
        assertTrue("expected at least 2,700 characters", ja.characters.size >= 2700)
        assertTrue("expected at least 7,600 words", ja.words.size >= 7600)
        assertTrue("expected at least 9,500 sentences", ja.sentences.size >= 9500)
        val glyphs = ja.characters.map { it.glyph }.toSet()
        assertTrue(glyphs.containsAll(listOf("あ", "ア", "ん", "一", "日", "語")))
        assertTrue("expected all 185 KanjiVG kana", ja.characters.count { it.levelId == "ja-kana" } >= 185)
        val ids = ja.characters.map { it.id }.toSet()
        assertTrue(ids.containsAll(listOf("ja-c-kana-a-h", "ja-c-kana-a-k", "ja-c-n5-ichi")))
        assertTrue(ja.words.any { it.id == "ja-w-yamakawa" })
        assertTrue(ja.sentences.any { it.id == "ja-s-kana-ohayou" })
        val tatoeba = ja.sentences.filter { it.id.startsWith("ja-s-t") }
        assertTrue("expected Tatoeba example sentences", tatoeba.size >= 9000)
        assertTrue(tatoeba.all { it.reading.isNotBlank() && !it.reading.contains("{") })
        val advanced = ja.levels.filter { it.isAdvanced }
        for (level in ja.levels) {
            val stories = ja.storiesFor(level.id)
            if (level.isAdvanced) {
                assertTrue("${level.id} has fewer than 3 stories", stories.size >= 3)
            } else {
                assertTrue("${level.id} must not have stories", stories.isEmpty())
            }
        }
        assertTrue(ja.stories.size >= 9)
        assertTrue(ja.stories.all { it.reviewedBy == null && it.reviewedOn == null })
        assertTrue(advanced.map { it.id } == listOf("ja-n3", "ja-n2", "ja-n1"))
        assertTrue(ja.words.all { it.meaning.length <= 120 })
        // No Japanese character ID collides with a Mandarin-style ID.
        val zhIds = bundle(LanguageId.ZH).characters.map { it.id }.toSet()
        assertTrue(ja.characters.map { it.id }.none { it in zhIds })
    }

    @Test
    fun `korean bundle covers Hangul basics and TOPIK levels with syllable strokes`() {
        val ko = bundle(LanguageId.KO)
        assertEquals(
            listOf("Hangul basics", "TOPIK 1-2", "TOPIK 3-4", "TOPIK 5-6"),
            ko.levels.map { it.name },
        )
        assertEquals(
            listOf("ko-hangul", "ko-topik12", "ko-topik34", "ko-topik56"),
            ko.levels.map { it.id },
        )
        assertEquals(
            listOf(false, false, true, true),
            ko.levels.map { it.isAdvanced },
        )
        assertTrue("expected at least 1,100 characters", ko.characters.size >= 1100)
        assertTrue("expected at least 5,500 words", ko.words.size >= 5500)
        assertTrue("expected at least 5,700 sentences", ko.sentences.size >= 5700)
        assertTrue("expected 40 modern jamo", ko.characters.count { it.levelId == "ko-hangul" && it.tags.contains("hangul") } >= 40)
        val byGlyph = ko.characters.associateBy { it.glyph }
        assertEquals("ko-c-ga", byGlyph.getValue("가").id)
        assertEquals("ko-hangul", byGlyph.getValue("가").levelId)
        assertEquals("ko-topik12", byGlyph.getValue("바").levelId)
        val words = ko.words.associateBy { it.id }
        assertEquals("ko-topik12", words.getValue("ko-w-bada").levelId)
        assertEquals("ko-topik12", words.getValue("ko-w-agi").levelId)
        assertEquals("ko-hangul", words.getValue("ko-w-nara").levelId)
        for (level in ko.levels) {
            val stories = ko.storiesFor(level.id)
            if (level.isAdvanced) {
                assertTrue("${level.id} has fewer than 3 stories", stories.size >= 3)
            } else {
                assertTrue("${level.id} must not have stories", stories.isEmpty())
            }
        }
        assertTrue(ko.stories.size >= 6)
        assertTrue(ko.stories.all { it.reviewedBy == null && it.reviewedOn == null })
        assertTrue(ko.words.all { it.reading.isNotBlank() })
    }

    @Test
    fun `attribution lists the shipped sources`() {
        val text = File("src/main/assets/ATTRIBUTION.txt").readText(Charsets.UTF_8)
        for (needle in listOf(
            "hanzi-writer-data",
            "Make Me a Hanzi",
            "complete-hsk-vocabulary",
            "CC-CEDICT",
            "CC BY-SA 4.0",
            "Unihan",
            "Unicode License v3",
            "OpenJLPT",
            "KanjiVG",
            "CC BY-SA 3.0",
            "Tatoeba",
            "CC BY 2.0 FR",
            "JMdict",
            "KANJIDIC2",
            "EDRDG",
            "PZDA",
            "NIKL",
            "KOGL",
            "Revised Romanization",
        )) {
            assertTrue("attribution missing $needle", text.contains(needle))
        }
        assertFalse(text.isBlank())
        for (name in listOf(
            "ARPHICPL.TXT",
            "CC-BY-SA-4.0.txt",
            "CC-BY-SA-3.0.txt",
            "UNICODE-LICENSE.txt",
            "OPENJLPT-NOTICE.txt",
            "PZDA-LICENSE.txt",
            "PZDA-CREDITS.md",
        )) {
            assertTrue("$name missing", File("src/main/assets/$name").exists())
        }
        assertTrue(File("src/main/assets/content/ja.json").exists())
        assertTrue(File("src/main/assets/content/ko.json").exists())
    }

    // Decoding the 19 MB of JSON is expensive; parse each bundle once for all tests.
    private val bundles: Map<LanguageId, ContentBundle> by lazy {
        LanguageId.entries.associateWith { lang ->
            ContentJson.decode(
                File("src/main/assets/content/${lang.code}.json").readText(Charsets.UTF_8)
            )
        }
    }
}
