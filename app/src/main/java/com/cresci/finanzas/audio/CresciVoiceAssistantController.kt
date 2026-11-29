package com.cresci.finanzas.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class VoiceListeningState(
    val isListening: Boolean = false,
    val partialText: String = "",
    val errorMessage: String? = null,
)

/**
 * Controla el reconocimiento de voz nativo de Android (SpeechRecognizer) para
 * dictar ventas, gastos y consultas directamente desde la barra verde de Asistente CRESCI.
 */
class CresciVoiceAssistantController(
    private val context: Context,
    private val onRecognized: (String) -> Unit,
) {
    private val _state = MutableStateFlow(VoiceListeningState())
    val state: StateFlow<VoiceListeningState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var stoppedByUser = false
    private var deliveredResult = false

    fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _state.value = VoiceListeningState(
                isListening = false,
                errorMessage = "Dictado por voz no disponible en este dispositivo",
            )
            return
        }

        // Reiniciar instancia previa si existía
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
        stoppedByUser = false
        deliveredResult = false

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.update { it.copy(isListening = true, errorMessage = null) }
            }

            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull()?.trim().orEmpty()
                if (text.isNotBlank()) {
                    _state.update { it.copy(partialText = text) }
                }
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val final = matches?.firstOrNull()?.trim().orEmpty()
                    .ifBlank { _state.value.partialText.trim() }
                _state.value = VoiceListeningState(isListening = false)
                if (final.isNotBlank() && !deliveredResult) {
                    deliveredResult = true
                    onRecognized(final)
                }
            }

            override fun onError(error: Int) {
                val buffered = _state.value.partialText.trim()
                if (buffered.isNotBlank() && !deliveredResult) {
                    deliveredResult = true
                    _state.value = VoiceListeningState(isListening = false)
                    onRecognized(buffered)
                    return
                }

                val isSilentCancel = stoppedByUser ||
                    error == SpeechRecognizer.ERROR_NO_MATCH ||
                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                    error == SpeechRecognizer.ERROR_CLIENT

                val friendlyError = when {
                    isSilentCancel && stoppedByUser -> null
                    error == SpeechRecognizer.ERROR_AUDIO -> "Error de audio del micrófono"
                    error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Falta permiso de micrófono"
                    error == SpeechRecognizer.ERROR_NETWORK || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Conecta internet o habilita voz sin conexión para dictar"
                    error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        "Micrófono en pausa. Toca hablar cuando quieras continuar."
                    else -> "No se pudo completar el reconocimiento de voz"
                }
                _state.value = VoiceListeningState(
                    isListening = false,
                    errorMessage = friendlyError,
                )
            }
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-HN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "es")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }

        _state.value = VoiceListeningState(isListening = true, partialText = "", errorMessage = null)
        runCatching {
            speechRecognizer?.startListening(intent)
        }.onFailure {
            _state.value = VoiceListeningState(
                isListening = false,
                errorMessage = "No se pudo iniciar el micrófono",
            )
        }
    }

    fun stopListening() {
        if (!_state.value.isListening) return
        stoppedByUser = true
        val buffered = _state.value.partialText.trim()
        runCatching { speechRecognizer?.stopListening() }
        // Si ya había texto parcial y el usuario pulsó Parar, procesamos de inmediato si el listener tarda
        if (buffered.isNotBlank() && !deliveredResult) {
            deliveredResult = true
            _state.value = VoiceListeningState(isListening = false)
            onRecognized(buffered)
        } else {
            _state.update { it.copy(isListening = false) }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun release() {
        runCatching { speechRecognizer?.cancel() }
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
    }
}
