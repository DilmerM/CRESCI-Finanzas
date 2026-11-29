package com.cresci.finanzas.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import com.cresci.finanzas.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AssistantIntroState(
    val isAudioMode: Boolean = false,
    val isTourEnabled: Boolean = false,
    val isPlaying: Boolean = false,
    val progress: Float = 0f,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val wasSkipped: Boolean = false,
)

/**
 * Controla el audio de bienvenida del Asistente CRESCI en la barra inferior.
 * Se reproduce automáticamente al iniciar o reiniciar la app y se desactiva al terminar.
 */
class AssistantIntroPlayer(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(AssistantIntroState())
    val state: StateFlow<AssistantIntroState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var isPrepared = false
    private var isReleased = false
    private var currentTourEnabled = false

    @Volatile
    var hasTriggeredThisSession: Boolean = false
        private set

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pause()
        }
    }

    private val focusRequest: AudioFocusRequest = AudioFocusRequest.Builder(
        AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
    )
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        .setOnAudioFocusChangeListener(focusChangeListener)
        .build()

    fun startIntro() {
        if (isReleased || hasTriggeredThisSession) return
        hasTriggeredThisSession = true
        prepareAndStart(R.raw.cresci_introduccion, enableTour = true)
    }

    fun startCustomAudio(rawResId: Int, enableTour: Boolean = false) {
        if (isReleased) return
        hasTriggeredThisSession = true
        progressJob?.cancel()
        progressJob = null
        abandonFocus()
        val prev = mediaPlayer
        mediaPlayer = null
        isPrepared = false
        runCatching { prev?.stop() }
        runCatching { prev?.release() }
        prepareAndStart(rawResId, enableTour = enableTour)
    }

    fun togglePlayPause() {
        if (isReleased || !_state.value.isAudioMode) return
        val mp = mediaPlayer ?: return
        if (!isPrepared) return

        val playingNow = runCatching { mp.isPlaying }.getOrDefault(false)
        if (playingNow) {
            pauseInternal(mp)
        } else {
            resumeInternal(mp)
        }
    }

    fun pause() {
        val mp = mediaPlayer ?: return
        if (!isPrepared) return
        if (runCatching { mp.isPlaying }.getOrDefault(false)) {
            pauseInternal(mp)
        }
    }

    /**
     * Omite de inmediato el audio y recorrido guiado de bienvenida.
     */
    fun skipIntro() {
        if (isReleased) return
        hasTriggeredThisSession = true
        progressJob?.cancel()
        progressJob = null
        abandonFocus()
        isPrepared = false
        val mp = mediaPlayer
        mediaPlayer = null
        runCatching { mp?.stop() }
        runCatching { mp?.release() }
        _state.value = AssistantIntroState(
            isAudioMode = false,
            isPlaying = false,
            progress = 0f,
            positionMs = 0L,
            durationMs = 0L,
            wasSkipped = true,
        )
    }

    fun release() {
        if (isReleased) return
        isReleased = true
        progressJob?.cancel()
        progressJob = null
        abandonFocus()
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        isPrepared = false
        _state.value = AssistantIntroState()
        scope.cancel()
    }

    private fun prepareAndStart(
        rawResId: Int = R.raw.cresci_introduccion,
        enableTour: Boolean = true,
    ) {
        currentTourEnabled = enableTour
        val afd = runCatching {
            appContext.resources.openRawResourceFd(rawResId)
        }.getOrNull() ?: return

        val player = MediaPlayer()
        mediaPlayer = player

        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            player.setOnPreparedListener { mp ->
                if (isReleased) {
                    runCatching { mp.release() }
                    return@setOnPreparedListener
                }
                isPrepared = true
                _state.value = AssistantIntroState(
                    isAudioMode = true,
                    isTourEnabled = currentTourEnabled,
                    isPlaying = false,
                    progress = 0f,
                    positionMs = 0L,
                    durationMs = runCatching { mp.duration.toLong() }.getOrDefault(0L),
                    wasSkipped = false,
                )
                resumeInternal(mp)
            }
            player.setOnCompletionListener { mp ->
                finishIntroPlayback(mp)
            }
            player.setOnErrorListener { mp, _, _ ->
                finishIntroPlayback(mp)
                true
            }
            player.prepareAsync()
        } catch (_: Exception) {
            runCatching { player.release() }
            if (mediaPlayer === player) mediaPlayer = null
            _state.value = AssistantIntroState()
        } finally {
            runCatching { afd.close() }
        }
    }

    private fun resumeInternal(mp: MediaPlayer) {
        audioManager.requestAudioFocus(focusRequest)
        val started = runCatching {
            mp.start()
            true
        }.getOrDefault(false)

        if (started) {
            _state.value = _state.value.copy(isAudioMode = true, isPlaying = true)
            startProgressTicker()
        }
    }

    private fun pauseInternal(mp: MediaPlayer) {
        progressJob?.cancel()
        progressJob = null
        runCatching { mp.pause() }
        abandonFocus()
        val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(_state.value.positionMs)
        val dur = runCatching { mp.duration.toLong() }.getOrDefault(_state.value.durationMs)
        _state.value = _state.value.copy(
            isPlaying = false,
            progress = readProgress(mp),
            positionMs = pos,
            durationMs = dur,
        )
    }

    private fun finishIntroPlayback(mp: MediaPlayer) {
        progressJob?.cancel()
        progressJob = null
        abandonFocus()
        isPrepared = false
        runCatching { mp.release() }
        if (mediaPlayer === mp) mediaPlayer = null
        // Al concluir naturalmente, permite el emoji de despedida y oculta la cresta en modo normal.
        _state.value = AssistantIntroState(
            isAudioMode = false,
            isPlaying = false,
            progress = 1f,
            positionMs = _state.value.durationMs,
            durationMs = _state.value.durationMs,
            wasSkipped = false,
        )
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer ?: break
                if (!isPrepared) break
                val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(_state.value.positionMs)
                val dur = runCatching { mp.duration.toLong() }.getOrDefault(_state.value.durationMs)
                _state.value = _state.value.copy(
                    progress = readProgress(mp),
                    positionMs = pos,
                    durationMs = dur,
                )
                delay(60L)
            }
        }
    }

    private fun readProgress(mp: MediaPlayer): Float = runCatching {
        val duration = mp.duration
        if (duration <= 0) 0f
        else (mp.currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }.getOrDefault(_state.value.progress)

    private fun abandonFocus() {
        runCatching { audioManager.abandonAudioFocusRequest(focusRequest) }
    }
}
