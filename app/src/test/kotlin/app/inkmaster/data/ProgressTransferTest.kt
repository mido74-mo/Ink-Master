package app.inkmaster.data

import app.inkmaster.domain.language.LanguageId
import app.inkmaster.domain.progress.CharacterProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTransferTest {

    private fun p(
        id: String,
        last: Long,
        score: Float = 88f,
        language: LanguageId = LanguageId.ZH,
        mastered: Boolean = false
    ) = CharacterProgress(
        contentId = id,
        language = language,
        bestScore = score,
        lastScore = score,
        attempts = 2,
        mastered = mastered,
        masteryStreak = 2,
        intervalIndex = 1,
        dueAtMillis = last + 86_400_000L,
        lastPracticedMillis = last
    )

    @Test
    fun `encode then decode round-trips every field`() {
        val items = listOf(
            p("zh-hsk1-yi", 1000L, 91f, mastered = true),
            p("ja-c-n5-ichi", 2000L, 76f, language = LanguageId.JA),
            p("ko-c-ga", 3000L, 84f, language = LanguageId.KO)
        )
        val json = ProgressTransfer.encode(items, exportedAtMillis = 50_000L, appVersion = "0.2.0")
        val (summary, plan) = ProgressTransfer.decodeAndPlan(emptyList(), json)
        assertEquals(3, summary.imported)
        assertEquals(0, summary.skipped)
        assertEquals(3, summary.totalInArchive)
        assertEquals(items.sortedBy { it.contentId }, plan.sortedBy { it.contentId })
        assertTrue(json.contains("\"schemaVersion\": 1"))
    }

    @Test
    fun `newer incoming record replaces an older local one`() {
        val existing = listOf(p("zh-hsk1-yi", 1000L, 70f))
        val incoming = listOf(p("zh-hsk1-yi", 2000L, 92f, mastered = true))
        val (summary, plan) = ProgressTransfer.decodeAndPlan(
            existing,
            ProgressTransfer.encode(incoming, 5000L, "0.2.0")
        )
        assertEquals(1, summary.imported)
        assertEquals(0, summary.skipped)
        assertEquals(1, plan.size)
        assertEquals(92f, plan.single().lastScore, 0f)
        assertTrue(plan.single().mastered)
    }

    @Test
    fun `older incoming record is skipped and never rolls progress back`() {
        val existing = listOf(p("zh-hsk1-yi", 2000L, 92f, mastered = true))
        val incoming = listOf(p("zh-hsk1-yi", 1000L, 70f))
        val (summary, plan) = ProgressTransfer.decodeAndPlan(
            existing,
            ProgressTransfer.encode(incoming, 5000L, "0.2.0")
        )
        assertEquals(0, summary.imported)
        assertEquals(1, summary.skipped)
        assertTrue(plan.isEmpty())
    }

    @Test
    fun `records with the same timestamp are accepted as-is and identical ones are not counted`() {
        val existing = listOf(p("a", 1000L, 80f))
        val newer = listOf(p("a", 1000L, 85f))
        val (s1, plan1) = ProgressTransfer.decodeAndPlan(existing, ProgressTransfer.encode(newer, 1L, "1"))
        assertEquals(1, s1.imported)
        assertEquals(85f, plan1.single().lastScore, 0f)

        val identical = listOf(p("a", 1000L, 80f))
        val (s2, plan2) = ProgressTransfer.decodeAndPlan(existing, ProgressTransfer.encode(identical, 1L, "1"))
        assertEquals(0, s2.imported)
        assertEquals(0, s2.skipped)
        assertTrue(plan2.isEmpty())
    }

    @Test
    fun `archive export is sorted by content id`() {
        val archive = ProgressTransfer.archive(
            listOf(p("z", 1L), p("a", 2L), p("m", 3L)),
            10L,
            "0.2.0"
        )
        assertEquals(listOf("a", "m", "z"), archive.items.map { it.contentId })
    }

    @Test
    fun `invalid archives are rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            ProgressTransfer.decodeAndPlan(emptyList(), "not json")
        }
        assertThrows(IllegalArgumentException::class.java) {
            ProgressTransfer.decodeAndPlan(emptyList(), "{\"schemaVersion\":99}")
        }
    }
}
