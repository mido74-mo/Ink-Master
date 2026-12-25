package app.inkmaster.data

import app.inkmaster.domain.content.ContentJson
import app.inkmaster.domain.language.Character
import app.inkmaster.domain.language.ContentBundle
import app.inkmaster.domain.language.LanguageId
import app.inkmaster.domain.language.Level
import app.inkmaster.domain.stroke.ExpectedStroke
import app.inkmaster.domain.stroke.Point
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

class ContentRepositoryTest {

    private fun minimalBundle(language: LanguageId): ContentBundle {
        val code = language.code
        val levelId = "$code-l1"
        val characterId = "$code-c-1"
        return ContentBundle(
            language = language,
            levels = listOf(Level(levelId, language, "Level 1", 1, false)),
            characters = listOf(
                Character(
                    id = characterId,
                    language = language,
                    levelId = levelId,
                    glyph = "一",
                    reading = "yi",
                    meaning = "one",
                    strokes = listOf(
                        ExpectedStroke(0, listOf(Point(0.1f, 0.5f), Point(0.9f, 0.5f)))
                    ),
                    tags = listOf("test")
                )
            ),
            words = emptyList(),
            sentences = emptyList(),
            stories = emptyList()
        )
    }

    @Test
    fun `bundle loads on the IO dispatcher and is cached per language`() = runBlocking {
        val zh = minimalBundle(LanguageId.ZH)
        val calls = AtomicInteger()
        val readerThread = arrayOfNulls<String>(1)
        val callerThread = Thread.currentThread().name
        val executor = Executors.newSingleThreadExecutor()
        val dispatcher = executor.asCoroutineDispatcher()
        try {
            val repository = ContentRepository(
                readAsset = AssetReader { path ->
                    calls.incrementAndGet()
                    readerThread[0] = Thread.currentThread().name
                    assertEquals("content/zh.json", path)
                    ContentJson.encode(zh)
                },
                ioDispatcher = dispatcher
            )
            val first = repository.bundle(LanguageId.ZH)
            val second = repository.bundle(LanguageId.ZH)
            assertEquals(zh, first)
            assertSame(first, second)
            assertEquals(1, calls.get())
            assertNotEquals(callerThread, readerThread[0])
        } finally {
            dispatcher.close()
            executor.shutdownNow()
        }
    }

    @Test
    fun `attribution is loaded once and cached`() = runBlocking {
        val calls = AtomicInteger()
        val repository = ContentRepository(
            readAsset = AssetReader { path ->
                calls.incrementAndGet()
                assertEquals("ATTRIBUTION.txt", path)
                "Attribution text"
            },
            ioDispatcher = Dispatchers.Unconfined
        )
        assertEquals("Attribution text", repository.attribution())
        assertEquals("Attribution text", repository.attribution())
        assertEquals(1, calls.get())
    }

    @Test
    fun `read failure is wrapped and retry can succeed`() = runBlocking {
        val zh = minimalBundle(LanguageId.ZH)
        val calls = AtomicInteger()
        val repository = ContentRepository(
            readAsset = AssetReader {
                if (calls.incrementAndGet() == 1) throw IOException("asset unavailable")
                ContentJson.encode(zh)
            },
            ioDispatcher = Dispatchers.Unconfined
        )
        val error = assertThrows(ContentLoadException::class.java) {
            runBlocking { repository.bundle(LanguageId.ZH) }
        }
        assertTrue(error.cause is IOException)
        assertEquals(zh, repository.bundle(LanguageId.ZH))
        assertEquals(2, calls.get())
    }

    @Test
    fun `malformed content is wrapped and not cached`() = runBlocking {
        val calls = AtomicInteger()
        val ja = minimalBundle(LanguageId.JA)
        val repository = ContentRepository(
            readAsset = AssetReader {
                calls.incrementAndGet()
                if (calls.get() == 1) "{\"schemaVersion\": 99}" else ContentJson.encode(ja)
            },
            ioDispatcher = Dispatchers.Unconfined
        )
        val error = assertThrows(ContentLoadException::class.java) {
            runBlocking { repository.bundle(LanguageId.JA) }
        }
        assertTrue(error.cause is IllegalArgumentException)
        assertEquals(ja, repository.bundle(LanguageId.JA))
        assertEquals(2, calls.get())
    }

    @Test
    fun `content for a different language is rejected and not cached`() = runBlocking {
        val calls = AtomicInteger()
        val jaJson = ContentJson.encode(minimalBundle(LanguageId.JA))
        val repository = ContentRepository(
            readAsset = AssetReader {
                calls.incrementAndGet()
                jaJson
            },
            ioDispatcher = Dispatchers.Unconfined
        )
        val first = assertThrows(ContentLoadException::class.java) {
            runBlocking { repository.bundle(LanguageId.ZH) }
        }
        val second = assertThrows(ContentLoadException::class.java) {
            runBlocking { repository.bundle(LanguageId.ZH) }
        }
        assertTrue(first.message!!.contains("zh"))
        assertEquals(first.message, second.message)
        assertEquals(2, calls.get())
    }

    @Test
    fun `attribution failure is wrapped and can be retried`() = runBlocking {
        val calls = AtomicInteger()
        val repository = ContentRepository(
            readAsset = AssetReader {
                if (calls.incrementAndGet() == 1) throw IOException("asset unavailable")
                "Attribution"
            },
            ioDispatcher = Dispatchers.Unconfined
        )
        assertThrows(ContentLoadException::class.java) {
            runBlocking { repository.attribution() }
        }
        assertEquals("Attribution", repository.attribution())
        assertEquals(2, calls.get())
    }
}
