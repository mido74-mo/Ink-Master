package app.inkmaster.speech

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.inkmaster.domain.language.LanguageId
import java.util.Locale

enum class SpeechStatus { INITIALIZING, READY, FAILED }

/**
 * Thin wrapper around the device's text-to-speech engine. It never opens a
 * network connection: it prefers installed offline voices, and if none is
 * available it still lets the engine try its own local default. Compose reads
 * [status] and [speakingText] to render speaker buttons.
 */
class SpeechReader(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var released = false
    private var utteranceCounter = 0L
    private var activeUtteranceId: String? = null
    private var pendingText: String? = null
    private var pendingLanguage: LanguageId? = null
    private var configuredLanguage: LanguageId? = null

    var status by mutableStateOf(SpeechStatus.INITIALIZING)
        private set

    /** Trimmed text of the utterance currently being spoken, or null. */
    var speakingText by mutableStateOf<String?>(null)
        private set

    init {
        try {
            val engine = TextToSpeech(appContext) { initStatus ->
                mainHandler.post { onEngineInit(initStatus) }
            }
            tts = engine
        } catch (_: Throwable) {
            status = SpeechStatus.FAILED
        }
    }

    private fun onEngineInit(initStatus: Int) {
        if (released) return
        if (initStatus != TextToSpeech.SUCCESS) {
            status = SpeechStatus.FAILED
            pendingText = null
            pendingLanguage = null
            return
        }
        val engine = tts ?: return
        configureListener(engine)
        status = SpeechStatus.READY
        val text = pendingText
        val language = pendingLanguage
        pendingText = null
        pendingLanguage = null
        if (text != null && language != null) {
            speakOnReady(text, language)
        }
    }

    private fun configureListener(engine: TextToSpeech) {
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                mainHandler.post {
                    if (utteranceId != null && utteranceId == activeUtteranceId) {
                        speakingText = currentUtteranceText
                    }
                }
            }

            override fun onDone(utteranceId: String?) {
                finishUtterance(utteranceId)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                finishUtterance(utteranceId)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                finishUtterance(utteranceId)
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                finishUtterance(utteranceId)
            }
        })
    }

    private var currentUtteranceText: String? = null

    private fun finishUtterance(utteranceId: String?) {
        mainHandler.post {
            if (utteranceId != null && utteranceId == activeUtteranceId) {
                activeUtteranceId = null
                speakingText = null
            }
        }
    }

    fun speak(text: String, language: LanguageId) {
        if (released) return
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        when (status) {
            SpeechStatus.INITIALIZING -> {
                pendingText = trimmed
                pendingLanguage = language
            }
            SpeechStatus.READY -> speakOnReady(trimmed, language)
            SpeechStatus.FAILED -> Unit
        }
    }

    /** Starts [text], or stops it if it is already the active utterance. */
    fun toggle(text: String, language: LanguageId) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        if (speakingText == trimmed) stop() else speak(trimmed, language)
    }

    fun stop() {
        pendingText = null
        pendingLanguage = null
        activeUtteranceId = null
        currentUtteranceText = null
        speakingText = null
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        if (released) return
        released = true
        stop()
        runCatching { tts?.shutdown() }
        tts = null
        mainHandler.removeCallbacksAndMessages(null)
    }

    private fun speakOnReady(text: String, language: LanguageId) {
        val engine = tts ?: return
        ensureLanguage(engine, language)
        val id = "ink-${++utteranceCounter}"
        activeUtteranceId = id
        currentUtteranceText = text
        speakingText = text
        val result = runCatching {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
        }.getOrDefault(TextToSpeech.ERROR)
        if (result != TextToSpeech.SUCCESS && activeUtteranceId == id) {
            activeUtteranceId = null
            currentUtteranceText = null
            speakingText = null
        }
    }

    private fun ensureLanguage(engine: TextToSpeech, language: LanguageId) {
        if (configuredLanguage == language) return
        val locale = Locale.forLanguageTag(SpeechContent.bcp47(language))
        val voices = runCatching { engine.voices }.getOrNull().orEmpty()
        val offline = voices
            .filter { it.locale.language.equals(locale.language, ignoreCase = true) }
            .filter { !it.isNetworkConnectionRequired }
            .sortedWith(
                compareByDescending<Voice> { it.locale == locale }
                    .thenByDescending { it.quality }
                    .thenBy { it.name }
            )
        var configured = false
        val preferred = offline.firstOrNull()
        if (preferred != null) {
            configured = runCatching {
                engine.setVoice(preferred) == TextToSpeech.SUCCESS
            }.getOrDefault(false)
        }
        if (!configured) {
            val availability = runCatching { engine.setLanguage(locale) }
                .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            configured = availability >= TextToSpeech.LANG_AVAILABLE
        }
        if (configured) configuredLanguage = language
    }
}
