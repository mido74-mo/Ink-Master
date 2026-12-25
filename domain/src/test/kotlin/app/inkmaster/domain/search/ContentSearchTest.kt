package app.inkmaster.domain.search

import app.inkmaster.domain.language.Character
import app.inkmaster.domain.language.ContentBundle
import app.inkmaster.domain.language.LanguageId
import app.inkmaster.domain.language.Level
import app.inkmaster.domain.language.Sentence
import app.inkmaster.domain.language.Story
import app.inkmaster.domain.language.StoryParagraph
import app.inkmaster.domain.language.Word
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentSearchTest {

    private fun char(id: String, levelId: String, glyph: String, reading: String, meaning: String) =
        Character(
            id = id,
            language = LanguageId.ZH,
            levelId = levelId,
            glyph = glyph,
            reading = reading,
            meaning = meaning,
            strokes = emptyList()
        )

    private val bundle = ContentBundle(
        language = LanguageId.ZH,
        levels = listOf(
            Level("zh-a", LanguageId.ZH, "Basics", 1),
            Level("zh-b", LanguageId.ZH, "More", 2)
        ),
        characters = listOf(
            char("zh-c-shui", "zh-a", "水", "shuǐ", "water"),
            char("zh-c-ren", "zh-a", "人", "rén", "person"),
            char("zh-c-hao-a", "zh-a", "佳", "jiā", "good"),
            char("zh-c-hao-b", "zh-b", "好", "hǎo", "good")
        ),
        words = listOf(
            Word("zh-w-shuiguo", LanguageId.ZH, "zh-a", "水果", "shuǐ guǒ", "fruit", listOf("zh-c-shui")),
            Word("zh-w-hao", LanguageId.ZH, "zh-b", "好", "hǎo", "good", listOf("zh-c-hao-b"))
        ),
        sentences = listOf(
            Sentence("zh-s-ni", LanguageId.ZH, "zh-a", "你好", "nǐ hǎo", "Hello", listOf("zh-c-ren")),
            Sentence("zh-s-shui", LanguageId.ZH, "zh-a", "我喝水", "wǒ hē shuǐ", "I drink water", listOf("zh-c-shui"))
        ),
        stories = listOf(
            Story(
                id = "zh-story-sun",
                language = LanguageId.ZH,
                levelId = "zh-a",
                title = "水的一天",
                titleReading = "shuǐ de yī tiān",
                paragraphs = listOf(
                    StoryParagraph("今天很热。", "jīn tiān hěn rè.", "Today is hot."),
                    StoryParagraph("我喝水。", "wǒ hē shuǐ.", "I drink water.")
                ),
                characterIds = listOf("zh-c-shui")
            ),
            Story(
                id = "zh-story-reviewed",
                language = LanguageId.ZH,
                levelId = "zh-b",
                title = "好朋友",
                titleReading = "hǎo péng you",
                paragraphs = listOf(
                    StoryParagraph("我们是好朋友。", "wǒ men shì hǎo péng you.", "We are good friends.")
                ),
                characterIds = listOf("zh-c-hao-b"),
                reviewedBy = "Teacher Li",
                reviewedOn = "2026-01-15"
            )
        )
    )

    private val index = ContentSearchIndex.from(bundle)

    @Test
    fun `blank queries return no hits`() {
        assertTrue(index.search("").isEmpty())
        assertTrue(index.search("   \t\n ").isEmpty())
        assertTrue(index.search("water", limit = 0).isEmpty())
    }

    @Test
    fun `glyph exact match outranks contains matches`() {
        val hits = index.search("水")
        assertEquals(SearchKind.CHARACTER, hits.first().kind)
        assertEquals("zh-c-shui", hits.first().id)
        assertTrue(hits.any { it.kind == SearchKind.WORD && it.id == "zh-w-shuiguo" })
        assertTrue(hits.any { it.kind == SearchKind.STORY && it.id == "zh-story-sun" })
    }

    @Test
    fun `readings match without diacritics case or spaces`() {
        val shui = index.search("SHUI")
        assertEquals(SearchKind.CHARACTER, shui.first().kind)
        assertEquals("zh-c-shui", shui.first().id)

        val niHao = index.search("NIHAO")
        assertTrue(niHao.any { it.kind == SearchKind.SENTENCE && it.id == "zh-s-ni" })

        val spaced = index.search("ni hao")
        assertTrue(spaced.any { it.kind == SearchKind.SENTENCE && it.id == "zh-s-ni" })
    }

    @Test
    fun `meanings and translations are searchable`() {
        val water = index.search("water")
        val waterCharacter = water.firstOrNull { it.kind == SearchKind.CHARACTER }
        assertEquals("zh-c-shui", waterCharacter?.id)
        assertTrue(water.any { it.kind == SearchKind.SENTENCE && it.id == "zh-s-shui" })
        // Story body matches rank above meaning/translation matches by design.
        assertTrue(water.indexOfFirst { it.kind == SearchKind.STORY } < water.indexOfFirst { it.kind == SearchKind.CHARACTER })

        val person = index.search("person")
        assertTrue(person.any { it.kind == SearchKind.CHARACTER && it.id == "zh-c-ren" })
    }

    @Test
    fun `characters sort before words for the same exact primary and level order breaks ties`() {
        val hao = index.search("好")
        val haoKinds = hao.filter { it.primary == "好" && (it.kind == SearchKind.CHARACTER || it.kind == SearchKind.WORD) }
        assertEquals(listOf(SearchKind.CHARACTER, SearchKind.WORD), haoKinds.map { it.kind })
        assertEquals("zh-c-hao-b", haoKinds.first().id)

        val good = index.search("good")
        val goodCharacters = good.filter { it.kind == SearchKind.CHARACTER && it.detail.contains("good") }
        assertEquals(listOf("zh-c-hao-a", "zh-c-hao-b"), goodCharacters.map { it.id })
    }

    @Test
    fun `story paragraphs are searchable and report review status`() {
        val bodyHits = index.search("Today is hot")
        val storyHit = bodyHits.firstOrNull { it.kind == SearchKind.STORY && it.id == "zh-story-sun" }
        assertTrue(storyHit != null)
        assertFalse(storyHit!!.reviewed)
        assertEquals("Story · 2 paragraphs", storyHit.detail)

        val reviewed = index.search("好朋友").first { it.id == "zh-story-reviewed" }
        assertTrue(reviewed.reviewed)
        assertEquals("Story · 1 paragraph", reviewed.detail)
    }

    @Test
    fun `result limit is respected`() {
        val hits = index.search("good", limit = 1)
        assertEquals(1, hits.size)
        assertTrue(index.search("a", limit = 3).size <= 3)
    }
}
