package app.inkmaster.data

import android.content.Context
import app.inkmaster.domain.content.ContentJson
import app.inkmaster.domain.language.ContentBundle
import app.inkmaster.domain.language.LanguageId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/** Raised when bundled content or attribution cannot be read or decoded. */
class ContentLoadException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Reads one UTF-8 asset by its APK-relative path. Injectable for JVM tests. */
fun interface AssetReader {
    fun read(path: String): String
}

/**
 * Loads the bundled, offline JSON content assets. No network access exists.
 * Reads and JSON decoding happen on [ioDispatcher], never on the main thread.
 */
class ContentRepository(
    private val readAsset: AssetReader,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    constructor(context: Context) : this(
        AssetReader { path ->
            context.assets.open(path)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
        }
    )

    private val cache = ConcurrentHashMap<LanguageId, ContentBundle>()

    @Volatile
    private var attributionCache: String? = null

    suspend fun bundle(language: LanguageId): ContentBundle {
        cache[language]?.let { return it }
        return withContext(ioDispatcher) {
            cache[language]?.let { return@withContext it }
            val path = contentPath(language)
            val loaded = try {
                ContentJson.decode(readAsset.read(path))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw ContentLoadException("Could not load content for ${language.code}.", e)
            }
            if (loaded.language != language) {
                throw ContentLoadException(
                    "Content file for ${language.code} declared ${loaded.language.code}."
                )
            }
            cache[language] = loaded
            loaded
        }
    }

    suspend fun attribution(): String {
        attributionCache?.let { return it }
        return withContext(ioDispatcher) {
            attributionCache?.let { return@withContext it }
            val loaded = try {
                readAsset.read(ATTRIBUTION_PATH)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw ContentLoadException("Could not load attribution.", e)
            }
            attributionCache = loaded
            loaded
        }
    }

    companion object {
        const val ATTRIBUTION_PATH: String = "ATTRIBUTION.txt"

        fun contentPath(language: LanguageId): String = "content/${language.code}.json"
    }
}
