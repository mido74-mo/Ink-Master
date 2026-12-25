package app.inkmaster.content

import app.inkmaster.domain.content.ContentJson
import app.inkmaster.domain.search.ContentSearchIndex
import app.inkmaster.domain.search.SearchHit
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guards the offline search requirement against the real shipped assets:
 * after the index is built and warmed, each query must stay well under 100 ms.
 */
class ContentSearchLatencyTest {

    private fun load(code: String) =
        ContentJson.decode(File("src/main/assets/content/$code.json").readText(Charsets.UTF_8))

    @Test
    fun `shipped japanese bundle searches in under 100 milliseconds after warmup`() {
        val bundle = load("ja")
        val rows = bundle.characters.size + bundle.words.size + bundle.sentences.size + bundle.stories.size
        assertTrue("Expected a large shipped bundle, got $rows rows", rows >= 1500)

        val index = ContentSearchIndex.from(bundle)
        val firstChar = bundle.characters.first()
        val firstWord = bundle.words.first()
        val firstSentence = bundle.sentences.first()
        val firstStory = bundle.stories.first()
        val paragraphSnippet = firstStory.paragraphs.first().text.take(6)
        val meaningSnippet = firstWord.meaning.split(' ', ';', ',').firstOrNull { it.length >= 3 }
            ?: firstChar.meaning.take(4)

        val queries = listOf(
            firstChar.glyph,
            firstChar.reading,
            firstWord.text,
            firstSentence.reading,
            firstStory.title,
            paragraphSnippet,
            meaningSnippet
        ).filter { it.isNotBlank() }

        repeat(200) { i ->
            for (query in queries) index.search(query)
        }

        val timings = ArrayList<Pair<String, Long>>()
        for (query in queries) {
            val started = System.nanoTime()
            val hits: List<SearchHit> = index.search(query)
            val elapsedMs = (System.nanoTime() - started) / 1_000_000.0
            timings.add(query to elapsedMs.toLong())
            assertTrue("Query '$query' returned no hits", hits.isNotEmpty())
        }

        val worst = timings.maxByOrNull { it.second }!!
        println("Search latency over $rows rows: $timings")
        assertTrue(
            "Slowest query '${worst.first}' took ${worst.second} ms (limit 100 ms)",
            worst.second < 100L
        )
    }
}
