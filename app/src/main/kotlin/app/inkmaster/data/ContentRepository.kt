package app.inkmaster.data

import android.content.Context
import app.inkmaster.domain.content.ContentJson
import app.inkmaster.domain.language.ContentBundle
import app.inkmaster.domain.language.LanguageId
import java.util.concurrent.ConcurrentHashMap

/** Loads the bundled, offline JSON content assets. No network access exists. */
class ContentRepository(private val context: Context) {
    private val cache = ConcurrentHashMap<LanguageId, ContentBundle>()

    fun bundle(language: LanguageId): ContentBundle = cache.getOrPut(language) {
        val text = context.assets.open("content/${language.code}.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        ContentJson.decode(text)
    }

    fun attribution(): String =
        context.assets.open("ATTRIBUTION.txt")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
}
