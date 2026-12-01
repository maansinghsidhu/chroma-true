package io.appfactory.chromatruelab.platform

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Offline Android TextToSpeech speaker for real-time color-blindness spoken readouts.
 */
class AccessibilityTtsSpeaker(context: Context) {
    private val lock = Any()
    private var tts: TextToSpeech? = null
    private var isReady: Boolean = false
    private var isShutdown: Boolean = false
    private var lastSpokenText: String = ""
    private var lastSpokenTimeMs: Long = 0L

    init {
        val appContext = context.applicationContext
        try {
            tts =
                TextToSpeech(appContext) { status ->
                    synchronized(lock) {
                        if (!isShutdown && status == TextToSpeech.SUCCESS) {
                            tts?.language = Locale.getDefault()
                            isReady = true
                        }
                    }
                }
        } catch (_: SecurityException) {
            isReady = false
        } catch (_: IllegalStateException) {
            isReady = false
        }
    }

    fun speakColor(
        cue: String,
        speechRate: Float = 1.0f,
        force: Boolean = false,
    ) {
        if (cue.isBlank()) return
        synchronized(lock) {
            val engine = tts
            if (!isShutdown && isReady && engine != null) {
                val now = System.currentTimeMillis()
                val cooledDown = now - lastSpokenTimeMs >= 1100L
                val changedOrStale = cue != lastSpokenText || now - lastSpokenTimeMs >= 2500L
                if (force || (cooledDown && changedOrStale)) {
                    lastSpokenText = cue
                    lastSpokenTimeMs = now
                    val safeRate = if (speechRate.isFinite()) speechRate.coerceIn(0.6f, 1.8f) else 1.0f
                    runCatching {
                        engine.setSpeechRate(safeRate)
                        engine.speak(cue, TextToSpeech.QUEUE_FLUSH, null, "chroma_color_cue")
                    }
                }
            }
        }
    }

    fun stop() {
        synchronized(lock) {
            runCatching { tts?.stop() }
        }
    }

    fun shutdown() {
        synchronized(lock) {
            isShutdown = true
            isReady = false
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
            tts = null
        }
    }
}
