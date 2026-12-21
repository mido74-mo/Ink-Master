package app.inkmaster.domain.progress

import app.inkmaster.domain.json.JsonShapeException
import app.inkmaster.domain.language.LanguageId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressCodecTest {

    private val archive = ProgressArchive(
        exportedAtMillis = 1_766_000_000_000L,
        appVersion = "0.1.0",
        items = listOf(
            CharacterProgress(
                contentId = "zh:char:一",
                language = LanguageId.ZH,
                bestScore = 96.5f,
                lastScore = 88.1f,
                attempts = 7,
                mastered = true,
                masteryStreak = 4,
                intervalIndex = 2,
                dueAtMillis = 1_766_259_200_000L,
                lastPracticedMillis = 1_765_741_600_000L
            ),
            CharacterProgress(
                contentId = "ja:char:一",
                language = LanguageId.JA,
                bestScore = 73.25f,
                lastScore = 40.0f,
                attempts = 1,
                mastered = false,
                masteryStreak = 0,
                intervalIndex = 0,
                dueAtMillis = 1_766_086_400_000L,
                lastPracticedMillis = 1_766_000_000_000L
            )
        )
    )

    @Test
    fun `export produces versioned json`() {
        val json = ProgressCodec.encode(archive)
        assertTrue(json.contains("\"schemaVersion\": 1"))
        assertTrue(json.contains("\"appVersion\": \"0.1.0\""))
        assertTrue(json.contains("zh:char:一"))
        assertTrue(json.contains("ja:char:一"))
    }

    @Test
    fun `round trip restores identical state`() {
        val decoded = ProgressCodec.decode(ProgressCodec.encode(archive))
        assertEquals(archive, decoded)
    }

    @Test
    fun `same glyph in different languages stays isolated`() {
        val decoded = ProgressCodec.decode(ProgressCodec.encode(archive))
        val zh = decoded.items.single { it.contentId == "zh:char:一" }
        val ja = decoded.items.single { it.contentId == "ja:char:一" }
        assertEquals(LanguageId.ZH, zh.language)
        assertEquals(LanguageId.JA, ja.language)
        assertEquals(7, zh.attempts)
        assertEquals(1, ja.attempts)
    }

    @Test
    fun `bad schema version is rejected`() {
        val raw = ProgressCodec.encode(archive).replace("\"schemaVersion\": 1", "\"schemaVersion\": 2")
        val ex = assertThrows(UnsupportedSchemaVersionException::class.java) {
            ProgressCodec.decode(raw)
        }
        assertEquals(2, ex.found)
    }

    @Test
    fun `unknown language is rejected`() {
        val raw = ProgressCodec.encode(archive).replace("\"language\": \"ja\"", "\"language\": \"fr\"")
        assertThrows(ProgressValidationException::class.java) { ProgressCodec.decode(raw) }
    }

    @Test
    fun `duplicate content ids are rejected`() {
        val item = archive.items.first()
        val dup = archive.copy(items = listOf(item, item))
        assertThrows(ProgressValidationException::class.java) {
            ProgressCodec.decode(ProgressCodec.encode(dup))
        }
    }

    @Test
    fun `score out of range is rejected`() {
        val bad = archive.copy(items = listOf(archive.items.first().copy(bestScore = 140f)))
        assertThrows(ProgressValidationException::class.java) {
            ProgressCodec.decode(ProgressCodec.encode(bad))
        }
    }

    @Test
    fun `missing required field is rejected`() {
        val raw = """{"schemaVersion":1,"exportedAtMillis":1,"appVersion":"x"}"""
        assertThrows(JsonShapeException::class.java) { ProgressCodec.decode(raw) }
    }

    @Test
    fun `malformed json is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { ProgressCodec.decode("{not json") }
    }
}
