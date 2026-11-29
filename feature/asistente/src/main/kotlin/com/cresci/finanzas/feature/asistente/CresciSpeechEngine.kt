package com.cresci.finanzas.feature.asistente

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.cresci.finanzas.core.model.UuidV7
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Motor local de voz activa (Text-to-Speech) para Cresci Automatic.
 * Lee respuestas conversacionales en español sin necesidad de conexión externa.
 */
class CresciSpeechEngine(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private var tts: TextToSpeech? = null
    private var isShutdown = false
    private var pendingSpeak: PendingSpeak? = null
    private var activeCallback: ((Boolean) -> Unit)? = null
    private var activeExpectsReply: Boolean = false
    private var activeUtteranceId: String? = null

    private data class PendingSpeak(
        val text: String,
        val expectsReply: Boolean,
        val onFinished: ((Boolean) -> Unit)?,
    )

    init {
        tts = TextToSpeech(appContext) { status ->
            if (isShutdown) return@TextToSpeech
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                val hnLocale = Locale("es", "HN")
                val esLocale = Locale("es")
                val res = engine.setLanguage(hnLocale)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(esLocale)
                }
                engine.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                engine.setSpeechRate(1.03f)
                engine.setPitch(1.0f)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        mainHandler.post {
                            if (utteranceId == activeUtteranceId) {
                                _isSpeaking.value = true
                            }
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post {
                            if (utteranceId == activeUtteranceId) {
                                _isSpeaking.value = false
                                val cb = activeCallback
                                val replyFlag = activeExpectsReply
                                activeCallback = null
                                activeUtteranceId = null
                                cb?.invoke(replyFlag)
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        handleError(utteranceId)
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        handleError(utteranceId)
                    }

                    private fun handleError(utteranceId: String?) {
                        mainHandler.post {
                            if (utteranceId == activeUtteranceId) {
                                _isSpeaking.value = false
                                activeCallback = null
                                activeUtteranceId = null
                            }
                        }
                    }
                })
                _isReady.value = true
                pendingSpeak?.let { pending ->
                    pendingSpeak = null
                    speak(pending.text, pending.expectsReply, pending.onFinished)
                }
            }
        }
    }

    fun speak(
        rawText: String,
        expectsReply: Boolean = false,
        onFinished: ((expectsReply: Boolean) -> Unit)? = null,
    ) {
        if (isShutdown) return
        val cleanText = sanitizeForSpeech(rawText)
        if (cleanText.isBlank()) return

        if (!_isReady.value) {
            pendingSpeak = PendingSpeak(cleanText, expectsReply, onFinished)
            return
        }

        val engine = tts ?: return
        val utteranceId = UuidV7.generate()
        activeUtteranceId = utteranceId
        activeCallback = onFinished
        activeExpectsReply = expectsReply
        _isSpeaking.value = true

        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }
        val result = engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        if (result == TextToSpeech.ERROR) {
            _isSpeaking.value = false
            activeCallback = null
            activeUtteranceId = null
        }
    }

    fun stop() {
        pendingSpeak = null
        activeCallback = null
        activeUtteranceId = null
        _isSpeaking.value = false
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        isShutdown = true
        pendingSpeak = null
        activeCallback = null
        activeUtteranceId = null
        _isSpeaking.value = false
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }

    private fun sanitizeForSpeech(text: String): String {
        return text
            .replace(Regex("""L\.\s*(\d[\d,]*)\.00\b""")) { m ->
                "${m.groupValues[1].replace(",", "")} lempiras"
            }
            .replace(Regex("""L\.\s*(\d[\d,]*)\.(\d{2})\b""")) { m ->
                "${m.groupValues[1].replace(",", "")} lempiras con ${m.groupValues[2]} centavos"
            }
            .replace("•", ", ")
            .replace("|", ", ")
            .replace("360°", "360 grados")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }
}
