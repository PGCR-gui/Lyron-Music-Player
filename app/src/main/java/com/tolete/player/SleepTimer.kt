package com.tolete.player

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.Player
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Temporizador de sono / "parar depois de". Vive junto do player (processo do serviço), então continua
 * valendo com a tela apagada ou o app fechado. Três gatilhos, que podem coexistir:
 *  - tempo: depois de X minutos (opcionalmente esperando a música atual terminar e/ou baixando o volume);
 *  - músicas: depois de N músicas (a atual conta como a 1ª);
 *  - uma música específica da fila ("Parar após essa música").
 *
 * "Parar ao fim da música" usa ExoPlayer.setPauseAtEndOfMediaItems, que pausa exatamente na virada, sem
 * deixar o início da próxima tocar. O crossfade do serviço fica desligado enquanto isso está armado.
 * Tudo roda na thread principal (a mesma do player).
 */
object SleepTimer {
    data class State(
        /** Instante (SystemClock.elapsedRealtime) em que o tempo acaba; 0 = sem timer de tempo. */
        val timeEndsAt: Long = 0L,
        /** Músicas que ainda vão tocar (contando a atual); 0 = sem timer de músicas. */
        val songsLeft: Int = 0,
        /** Id da música da fila depois da qual o player para; null = nenhuma. */
        val stopAfterId: String? = null,
        /** Com o tempo esgotado, deixa a música atual terminar antes de parar. */
        val finishLast: Boolean = true,
        /** Diminui o volume aos poucos no fim da última música (ou ao parar por tempo). */
        val fadeOut: Boolean = false,
        /** O tempo já acabou e estamos esperando a música atual terminar. */
        val waitingLast: Boolean = false
    ) {
        val active: Boolean
            get() = timeEndsAt > 0L || songsLeft > 0 || stopAfterId != null || waitingLast
    }

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    /** true enquanto o player está configurado para pausar no fim da música atual. */
    @Volatile
    var stopAtEndArmed: Boolean = false
        private set

    @Volatile
    private var lastStoppedAt = 0L

    private val handler = Handler(Looper.getMainLooper())
    private var ticking = false
    private var fading = false
    private var rampStart = 0L

    private const val FADE_MS = 6_000L
    private const val TICK_MS = 200L

    private fun player() = PlaybackService.exoPlayerRef

    /** Música pausou agora há pouco por causa do timer (usado para não reiniciar a fila no STATE_ENDED). */
    fun recentlyStopped(): Boolean = SystemClock.elapsedRealtime() - lastStoppedAt < 2_000L

    // ------------------------------------------------------------------------------------------
    // API (thread principal)
    // ------------------------------------------------------------------------------------------

    /** Parar depois de [minutes] minutos. */
    fun startTime(minutes: Int, finishLast: Boolean, fadeOut: Boolean) {
        if (minutes <= 0) return
        val s = _state.value
        _state.value = s.copy(
            timeEndsAt = SystemClock.elapsedRealtime() + minutes * 60_000L,
            finishLast = finishLast,
            fadeOut = fadeOut,
            waitingLast = false
        )
        ensureTicking()
    }

    /** Parar depois de [count] músicas (a que está tocando conta como a primeira). */
    fun startSongs(count: Int, fadeOut: Boolean) {
        if (count <= 0) return
        val s = _state.value
        _state.value = s.copy(songsLeft = count, fadeOut = fadeOut)
        ensureTicking()
    }

    /** Liga/desliga "parar após essa música" para a música [mediaId] da fila. */
    fun toggleStopAfter(mediaId: String) {
        val s = _state.value
        _state.value = s.copy(stopAfterId = if (s.stopAfterId == mediaId) null else mediaId)
        ensureTicking()
    }

    /** Cancela tudo e devolve o player ao normal. */
    fun cancel() {
        _state.value = State()
        cleanup()
    }

    // ------------------------------------------------------------------------------------------
    // Chamado pelo serviço
    // ------------------------------------------------------------------------------------------

    fun onTransition(reason: Int) {
        val s = _state.value
        if (!s.active && !stopAtEndArmed) return
        // Virada automática com o "pausar no fim" armado = o player acabou de parar no fim da música.
        if (stopAtEndArmed && (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT)
        ) {
            onStoppedAtEnd()
            return
        }
        if (s.songsLeft > 0 && (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK)
        ) {
            _state.value = s.copy(songsLeft = (s.songsLeft - 1).coerceAtLeast(1))
        }
        ensureTicking()
    }

    /** O player pausou no fim da música por causa do timer: acabou. */
    fun onStoppedAtEnd() {
        lastStoppedAt = SystemClock.elapsedRealtime()
        _state.value = State()
        cleanup()
    }

    // ------------------------------------------------------------------------------------------
    // Motor
    // ------------------------------------------------------------------------------------------

    private val tick = object : Runnable {
        override fun run() {
            ticking = false
            tickOnce()
            if (_state.value.active && !ticking) {
                ticking = true
                handler.postDelayed(this, TICK_MS)
            }
        }
    }

    private fun ensureTicking() {
        if (!ticking) {
            ticking = true
            handler.postDelayed(tick, TICK_MS)
        }
        // Aplica já o estado "armado" sem esperar o 1º tick.
        tickOnce()
    }

    private fun tickOnce() {
        val p = player()
        var s = _state.value
        if (!s.active) { cleanup(); return }
        if (p == null) return
        val now = SystemClock.elapsedRealtime()

        if (s.timeEndsAt > 0L && !s.waitingLast && now >= s.timeEndsAt) {
            if (s.finishLast && p.isPlaying) {
                s = s.copy(timeEndsAt = 0L, waitingLast = true)
                _state.value = s
            } else {
                s = s.copy(timeEndsAt = 0L)
                _state.value = s
                stopNow(p, s.fadeOut)
                if (!s.active) return
            }
        }

        val armed = s.waitingLast || s.songsLeft == 1 ||
            (s.stopAfterId != null && p.currentMediaItem?.mediaId == s.stopAfterId)
        if (armed != stopAtEndArmed) {
            stopAtEndArmed = armed
            try { p.setPauseAtEndOfMediaItems(armed) } catch (_: Throwable) { }
        }

        // Fade-out no fim da última música.
        if (armed && s.fadeOut && p.isPlaying) {
            val dur = p.duration
            if (dur > 0L) {
                val rem = dur - p.currentPosition
                if (rem in 1..FADE_MS) {
                    p.volume = (rem.toFloat() / FADE_MS).coerceIn(0f, 1f)
                    fading = true
                } else if (fading && rem > FADE_MS) {
                    p.volume = 1f
                    fading = false
                }
            }
        } else if (fading) {
            try { p.volume = 1f } catch (_: Throwable) { }
            fading = false
        }
    }

    /** Para agora; com [fade] baixa o volume em ~4 s antes de pausar. */
    private fun stopNow(p: androidx.media3.exoplayer.ExoPlayer, fade: Boolean) {
        if (!fade || !p.isPlaying) {
            try { p.pause() } catch (_: Throwable) { }
            lastStoppedAt = SystemClock.elapsedRealtime()
            return
        }
        rampStart = SystemClock.elapsedRealtime()
        val ramp = object : Runnable {
            override fun run() {
                val pl = player() ?: return
                val k = ((SystemClock.elapsedRealtime() - rampStart) / 4_000f).coerceIn(0f, 1f)
                try { pl.volume = 1f - k } catch (_: Throwable) { }
                if (k >= 1f) {
                    try { pl.pause() } catch (_: Throwable) { }
                    try { pl.volume = 1f } catch (_: Throwable) { }
                    lastStoppedAt = SystemClock.elapsedRealtime()
                } else {
                    handler.postDelayed(this, 40)
                }
            }
        }
        handler.post(ramp)
    }

    private fun cleanup() {
        handler.removeCallbacks(tick)
        ticking = false
        val p = player()
        if (stopAtEndArmed) {
            stopAtEndArmed = false
            try { p?.setPauseAtEndOfMediaItems(false) } catch (_: Throwable) { }
        }
        if (fading) {
            fading = false
            try { p?.volume = 1f } catch (_: Throwable) { }
        }
    }
}
