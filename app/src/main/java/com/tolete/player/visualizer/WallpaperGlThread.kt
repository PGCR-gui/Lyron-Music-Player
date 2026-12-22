package com.tolete.player.visualizer

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES30
import android.opengl.GLUtils
import android.os.SystemClock
import android.util.Log
import android.view.SurfaceHolder
import com.tolete.player.PlaybackService
import java.io.File
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit

/**
 * Thread de renderização do papel de parede animado (dona do contexto EGL).
 *
 * - Tocando música: roda o projectM (via [MilkRenderer]) com o PCM do [AudioTap].
 * - Sem tocar (depois de [IDLE_GRACE_MS] de tolerância para trocas de faixa): mostra a foto padrão.
 *
 * A troca de preset aqui é independente da do Tocando agora: relógio de parede (uptime), sem exigir
 * que o papel de parede fique visível sem interrupções.
 */
internal class WallpaperGlThread(
    private val context: Context,
    private val holder: SurfaceHolder,
    private val coverMode: Boolean = false
) : Thread("LyronWallpaperGL") {

    private companion object {
        const val TAG = "LyronWallpaper"
        /** Padrão: ~30 quadros/s — um papel de parede fica o dia todo ligado, então economiza bateria. */
        const val FRAME_MS_30 = 33L
        /** Modo 60 fps (opcional, gasta mais bateria). */
        const val FRAME_MS_60 = 16L
        /** Só mostra a foto depois de ficar tanto tempo sem tocar (evita piscar entre faixas/pausas curtas). */
        const val IDLE_GRACE_MS = 4_000L
        /** Libera o projectM se o papel de parede ficar tanto tempo escondido. */
        const val FREE_MILK_AFTER_HIDDEN_MS = 60_000L
        const val CONFIG_REFRESH_MS = 1_000L
        /** Duração da dissolução entre a foto e o visual (nos dois sentidos). */
        const val FADE_MS = 800L

        const val VERTEX_SHADER = """#version 300 es
layout(location = 0) in vec2 aPos;
layout(location = 1) in vec2 aUv;
uniform vec4 uCrop;
out vec2 vUv;
void main() {
    gl_Position = vec4(aPos, 0.0, 1.0);
    vUv = aUv * uCrop.zw + uCrop.xy;
}"""
        const val FRAGMENT_SHADER = """#version 300 es
precision mediump float;
in vec2 vUv;
uniform sampler2D uTex;
uniform float uAlpha;
out vec4 outColor;
void main() {
    outColor = vec4(texture(uTex, vUv).rgb, uAlpha);
}"""
    }

    private val wakeSignal = Semaphore(0)
    @Volatile private var running = true

    @Volatile
    var visible = false
        set(value) {
            field = value
            wake()
        }

    fun wake() {
        wakeSignal.release()
    }

    fun shutdown() {
        running = false
        wake()
        try { join(2_000) } catch (_: InterruptedException) { }
    }

    private fun pause(ms: Long) {
        try { wakeSignal.tryAcquire(ms, TimeUnit.MILLISECONDS) } catch (_: InterruptedException) { }
        wakeSignal.drainPermits()
    }

    // ---------- EGL ----------
    private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var width = 0
    private var height = 0

    // ---------- estado ----------
    private var milk: MilkRenderer? = null
    /** fps com que o projectM atual foi criado (30 ou 60); mudar o modo recria o projectM. */
    private var milkFps = 30
    @Volatile private var milkFailed = false
    private var audioAcquired = false
    private var presetsAll: List<String> = emptyList()
    private var currentPreset: String? = null
    private var lastSwitchAt = 0L
    private var lastPlayingAt = 0L
    private var hiddenSince = 0L
    private var cfg: WallpaperPrefs.Config? = null
    private var cfgReadAt = 0L

    // ---------- foto padrão ----------
    private var program = 0
    private var vao = 0
    private var vbo = 0
    private var texture = 0
    private var texStamp = ""
    private var texW = 0
    private var texH = 0
    private var idleDirty = true
    private var coverStamp = ""

    // ---------- transições foto <-> visual ----------
    /** O último quadro desenhado foi do visual? (false = foto ou nada ainda) */
    private var lastStageVisual = false
    private var visualStartAt = 0L
    private var fadeOutStartAt = 0L

    override fun run() {
        try {
            if (!initEgl()) {
                Log.e(TAG, "EGL indisponível")
                return
            }
            loop()
        } catch (t: Throwable) {
            Log.e(TAG, "falha no papel de parede", t)
        } finally {
            try { releaseMilk() } catch (_: Throwable) { }
            try { releaseImageGl() } catch (_: Throwable) { }
            teardownEgl()
        }
    }

    private fun loop() {
        while (running) {
            if (!visible) {
                val now = SystemClock.uptimeMillis()
                if (hiddenSince == 0L) hiddenSince = now
                stopAudio()
                if (milk != null && now - hiddenSince > FREE_MILK_AFTER_HIDDEN_MS) releaseMilk()
                idleDirty = true // ao voltar a ficar visível, redesenha
                pause(1_000)
                continue
            }
            if (hiddenSince != 0L) {
                hiddenSince = 0L
                milkFailed = false
            }

            val now = SystemClock.uptimeMillis()
            if (now - cfgReadAt >= CONFIG_REFRESH_MS || cfg == null) {
                cfg = WallpaperPrefs.read(context)
                cfgReadAt = now
            }
            val resized = updateSize()

            val lyronPlaying = PlaybackService.isPlayingNow
            val playing = lyronPlaying
            if (coverMode) {
                if (milk != null) releaseMilk()
                stopAudio()
                // Mídia externa tem prioridade quando há uma sessão tocando e o listener foi autorizado.
                // Sem acesso/capa externa, preserva o comportamento do Lyron.
                val externalPath = com.tolete.player.ExternalMediaArtwork.currentArtworkPath(context)
                val coverPath = externalPath?.takeIf { File(it).isFile }
                    ?: PlaybackService.currentArtworkPath?.takeIf { playing && File(it).isFile }
                if (coverPath != null) drawCoverImage(coverPath) else drawIdleIfNeeded(resized)
                pause(if (playing) 500 else 1_000)
                continue
            }
            // Áudio de outros apps (opcional): o visual reage também quando outro app está tocando.
            val playingAny = lyronPlaying || (externalEnabled(now) && AudioTap.externalSounding())
            if (playingAny) lastPlayingAt = now
            val showVisual = !milkFailed &&
                (playingAny || (milk != null && now - lastPlayingAt < IDLE_GRACE_MS))

            if (showVisual) {
                drawVisual(now, resized)
                val frameMs = if (cfg?.fps60 == true) FRAME_MS_60 else FRAME_MS_30
                val spent = SystemClock.uptimeMillis() - now
                if (spent < frameMs) pause(frameMs - spent)
            } else if (milk != null && !milkFailed) {
                // A música parou: dissolve o visual para a foto antes de liberar o projectM.
                fadeOutToImage(now, resized)
                val spent = SystemClock.uptimeMillis() - now
                if (spent < FRAME_MS_30) pause(FRAME_MS_30 - spent)
            } else {
                if (milk != null) releaseMilk()
                stopAudio()
                fadeOutStartAt = 0L
                drawIdleIfNeeded(resized)
                pause(500)
            }
        }
    }

    private var externalCheckAt = 0L
    private var externalOn = false

    /** Opção "reagir a outros apps" ligada e com a captura viva? (consulta as prefs no máx. 1x/s) */
    private fun externalEnabled(now: Long): Boolean {
        if (now - externalCheckAt >= CONFIG_REFRESH_MS) {
            externalCheckAt = now
            externalOn = com.tolete.player.ExternalAudioCapture.serviceRunning &&
                com.tolete.player.ExternalAudioCapture.isEnabled(context)
        }
        return externalOn
    }

    private fun drawCoverImage(path: String) {
        val file = File(path)
        val stamp = "$path:${file.lastModified()}:${file.length()}"
        if (stamp != coverStamp) {
            loadTexture(path)
            texStamp = "cover:$stamp"
            coverStamp = stamp
        }
        drawImage(overlay = false, alpha = 1f)
        EGL14.eglSwapBuffers(eglDisplay, eglSurface)
        idleDirty = true
    }

    // ---------- visual (projectM) ----------

    private fun drawVisual(now: Long, resized: Boolean) {
        val config = cfg ?: return
        val wantedFps = if (config.fps60) 60 else 30
        // Trocou o modo de fps: recria o projectM com a nova taxa, mantendo o preset em exibição.
        val keepPreset = if (milk != null && milkFps != wantedFps) currentPreset else null
        if (milk != null && milkFps != wantedFps) releaseMilk()
        var r = milk
        if (r == null) {
            r = createMilk(now, config, wantedFps, keepPreset) ?: return
        } else if (resized) {
            r.onSurfaceChanged(null, width, height)
        }
        startAudio()
        fadeOutStartAt = 0L
        if (!lastStageVisual) {
            lastStageVisual = true
            visualStartAt = now
        }
        applyPresetSwitching(now, r, config)
        r.onDrawFrame(null)
        // Foto -> visual: a foto some aos poucos por cima do visual.
        val t = (now - visualStartAt) / FADE_MS.toFloat()
        if (t < 1f) {
            ensureIdleTexture()
            drawImage(overlay = true, alpha = 1f - smoothStep(t))
        }
        EGL14.eglSwapBuffers(eglDisplay, eglSurface)
        idleDirty = true // quando o visual acabar, a foto precisa ser redesenhada
    }

    /** Visual -> foto: a foto aparece aos poucos por cima do visual; no fim, libera o projectM. */
    private fun fadeOutToImage(now: Long, resized: Boolean) {
        val r = milk ?: return
        if (fadeOutStartAt == 0L) fadeOutStartAt = now
        stopAudio() // sem áudio o visual só "respira" durante a dissolução
        if (resized) r.onSurfaceChanged(null, width, height)
        r.onDrawFrame(null)
        val t = ((now - fadeOutStartAt) / FADE_MS.toFloat()).coerceIn(0f, 1f)
        ensureIdleTexture()
        drawImage(overlay = true, alpha = smoothStep(t))
        EGL14.eglSwapBuffers(eglDisplay, eglSurface)
        if (t >= 1f) {
            releaseMilk()
            fadeOutStartAt = 0L
            idleDirty = true // o próximo ciclo redesenha a foto inteira (igual ao último quadro)
        }
    }

    private fun smoothStep(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }

    private fun createMilk(now: Long, config: WallpaperPrefs.Config, fps: Int, keepPreset: String?): MilkRenderer? {
        presetsAll = MilkPresetStore.list(context)
        milkFps = fps
        val r = MilkRenderer(MilkPresetStore.dir(context).absolutePath, null, fps)
        r.presets = presetsAll
        r.locked = false
        r.onFailure = { milkFailed = true }
        r.onSurfaceCreated(null, null)
        r.onSurfaceChanged(null, width, height)
        val first = keepPreset?.takeIf { File(it).exists() }
            ?: WallpaperPrefs.pickFirst(context, presetsAll, config)
        if (first != null) {
            r.forcedPresetPath = first
            currentPreset = first
            WallpaperPrefs.saveLast(context, first)
        }
        lastSwitchAt = now
        milk = r
        return r
    }

    /**
     * Troca de preset do papel de parede. Usa só o relógio (uptime): o tempo continua correndo
     * mesmo com o papel de parede escondido, e a troca acontece no primeiro quadro visível depois
     * de vencido o intervalo.
     */
    private fun applyPresetSwitching(now: Long, r: MilkRenderer, config: WallpaperPrefs.Config) {
        if (config.mode == WallpaperPrefs.Mode.FIXED) {
            val wanted = config.fixedPreset?.takeIf { File(it).exists() }
            if (wanted != null && wanted != currentPreset) {
                r.forcedPresetPath = wanted
                currentPreset = wanted
                lastSwitchAt = now
            }
            return
        }
        val intervalMs = config.intervalSec * 1000L
        if (intervalMs <= 0L || now - lastSwitchAt < intervalMs) return
        lastSwitchAt = now
        val next = WallpaperPrefs.pickNext(context, presetsAll, config, currentPreset) ?: return
        if (next != currentPreset) {
            r.forcedSmooth = true // troca automática: dissolve entre os presets
            r.forcedPresetPath = next
            currentPreset = next
            WallpaperPrefs.saveLast(context, next)
        }
    }

    private fun releaseMilk() {
        milk?.let { try { it.release() } catch (_: Throwable) { } }
        milk = null
        currentPreset = null
        lastStageVisual = false
    }

    private fun startAudio() {
        if (!audioAcquired) {
            AudioTap.resetReader()
            AudioTap.acquire()
            audioAcquired = true
        }
    }

    private fun stopAudio() {
        if (audioAcquired) {
            AudioTap.release()
            audioAcquired = false
        }
    }

    // ---------- foto padrão ----------

    private fun drawIdleIfNeeded(resized: Boolean) {
        val stamp = idleStamp(idleImagePath())
        if (!idleDirty && !resized && stamp == texStamp) return
        ensureIdleTexture()
        drawImage(overlay = false, alpha = 1f)
        EGL14.eglSwapBuffers(eglDisplay, eglSurface)
        idleDirty = false
    }

    /** Identifica a foto atual (caminho + data), para recarregar a textura só quando mudar. */
    private fun idleStamp(path: String?): String =
        if (path == null) "asset:default" else File(path).let { "$path:${it.lastModified()}:${it.length()}" }

    private fun ensureIdleTexture() {
        val path = idleImagePath()
        val stamp = idleStamp(path)
        if (stamp != texStamp) {
            loadTexture(path)
            texStamp = stamp
        }
    }

    private fun idleImagePath(): String? =
        if (coverMode) cfg?.coverImagePath else cfg?.imagePath

    /** Abre a foto do usuário ou, se não houver, a foto padrão que vem dentro do app. */
    private fun openImage(path: String?): InputStream? {
        if (path != null) return try { File(path).inputStream() } catch (_: Exception) { null }
        try { return context.assets.open(WallpaperPrefs.DEFAULT_ASSET) } catch (_: Exception) { }
        val splashId = context.resources.getIdentifier("app_icon_splash", "drawable", context.packageName)
        return try {
            context.resources.openRawResource(if (splashId != 0) splashId else com.tolete.player.R.drawable.ic_dashboard_foreground)
        } catch (_: Exception) { null }
    }

    private fun ensureImageGl() {
        if (program != 0) return
        program = linkProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        val vertices = floatArrayOf(
            // x, y, u, v  (triangle strip)
            -1f, -1f, 0f, 1f,
            1f, -1f, 1f, 1f,
            -1f, 1f, 0f, 0f,
            1f, 1f, 1f, 0f
        )
        val buffer = ByteBuffer.allocateDirect(vertices.size * 4).order(ByteOrder.nativeOrder())
            .asFloatBuffer().apply { put(vertices); position(0) }
        val ids = IntArray(1)
        GLES30.glGenVertexArrays(1, ids, 0); vao = ids[0]
        GLES30.glGenBuffers(1, ids, 0); vbo = ids[0]
        GLES30.glBindVertexArray(vao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, buffer, GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 16, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, 16, 8)
        GLES30.glBindVertexArray(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
    }

    /** Carrega a foto padrão como textura (reduzida ao tamanho da tela); sem foto, fica só o fundo preto. */
    private fun loadTexture(path: String?) {
        ensureImageGl()
        if (texture != 0) {
            GLES30.glDeleteTextures(1, intArrayOf(texture), 0)
            texture = 0
        }
        texW = 0
        texH = 0
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openImage(path)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return
            val maxTex = IntArray(1).also { GLES30.glGetIntegerv(GLES30.GL_MAX_TEXTURE_SIZE, it, 0) }[0]
                .coerceIn(1024, 4096)
            val want = maxOf(width, height, 1)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= want && bounds.outHeight / (sample * 2) >= want) sample *= 2
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxTex) sample *= 2
            val bmp = openImage(path)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return
            val ids = IntArray(1)
            GLES30.glGenTextures(1, ids, 0)
            texture = ids[0]
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texture)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
            GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
            texW = bmp.width
            texH = bmp.height
            bmp.recycle()
        } catch (t: Throwable) {
            Log.w(TAG, "não foi possível carregar a foto padrão", t)
            if (texture != 0) {
                GLES30.glDeleteTextures(1, intArrayOf(texture), 0)
                texture = 0
            }
        }
    }

    /**
     * Desenha a foto. Com [overlay] = false, limpa a tela e desenha opaca; com true, desenha por cima
     * do que já está na tela (o quadro do visual) com a opacidade [alpha] — usado nas dissoluções.
     */
    private fun drawImage(overlay: Boolean, alpha: Float) {
        // O projectM pode ter deixado o estado do GL alterado: define tudo que o desenho usa.
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glViewport(0, 0, width, height)
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glDisable(GLES30.GL_SCISSOR_TEST)
        GLES30.glDisable(GLES30.GL_STENCIL_TEST)
        if (overlay) {
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        } else {
            GLES30.glDisable(GLES30.GL_BLEND)
            GLES30.glClearColor(0f, 0f, 0f, 1f)
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        }
        if (texture == 0 || texW <= 0 || texH <= 0 || width <= 0 || height <= 0) return

        // "Preencher": a foto cobre a tela inteira, cortando o excesso (centralizado).
        val screenAspect = width.toFloat() / height
        val imageAspect = texW.toFloat() / texH
        var scaleU = 1f
        var scaleV = 1f
        if (imageAspect > screenAspect) scaleU = screenAspect / imageAspect else scaleV = imageAspect / screenAspect

        GLES30.glUseProgram(program)
        GLES30.glUniform4f(
            GLES30.glGetUniformLocation(program, "uCrop"),
            (1f - scaleU) / 2f, (1f - scaleV) / 2f, scaleU, scaleV
        )
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texture)
        GLES30.glUniform1i(GLES30.glGetUniformLocation(program, "uTex"), 0)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(program, "uAlpha"), alpha.coerceIn(0f, 1f))
        GLES30.glBindVertexArray(vao)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        GLES30.glBindVertexArray(0)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    private fun linkProgram(vertexSrc: String, fragmentSrc: String): Int {
        fun compile(type: Int, src: String): Int {
            val shader = GLES30.glCreateShader(type)
            GLES30.glShaderSource(shader, src)
            GLES30.glCompileShader(shader)
            val ok = IntArray(1)
            GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, ok, 0)
            if (ok[0] == 0) {
                Log.e(TAG, "shader: " + GLES30.glGetShaderInfoLog(shader))
                GLES30.glDeleteShader(shader)
                return 0
            }
            return shader
        }
        val vs = compile(GLES30.GL_VERTEX_SHADER, vertexSrc)
        val fs = compile(GLES30.GL_FRAGMENT_SHADER, fragmentSrc)
        if (vs == 0 || fs == 0) return 0
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vs)
        GLES30.glAttachShader(prog, fs)
        GLES30.glLinkProgram(prog)
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        val ok = IntArray(1)
        GLES30.glGetProgramiv(prog, GLES30.GL_LINK_STATUS, ok, 0)
        if (ok[0] == 0) {
            Log.e(TAG, "programa: " + GLES30.glGetProgramInfoLog(prog))
            GLES30.glDeleteProgram(prog)
            return 0
        }
        return prog
    }

    private fun releaseImageGl() {
        if (texture != 0) GLES30.glDeleteTextures(1, intArrayOf(texture), 0)
        if (vbo != 0) GLES30.glDeleteBuffers(1, intArrayOf(vbo), 0)
        if (vao != 0) GLES30.glDeleteVertexArrays(1, intArrayOf(vao), 0)
        if (program != 0) GLES30.glDeleteProgram(program)
        texture = 0; vbo = 0; vao = 0; program = 0
    }

    // ---------- EGL ----------

    private fun initEgl(): Boolean {
        eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        if (eglDisplay == EGL14.EGL_NO_DISPLAY) return false
        val version = IntArray(2)
        if (!EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) return false
        val attribs = intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, EGLExt.EGL_OPENGL_ES3_BIT_KHR,
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_DEPTH_SIZE, 16,
            EGL14.EGL_NONE
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val count = IntArray(1)
        if (!EGL14.eglChooseConfig(eglDisplay, attribs, 0, configs, 0, 1, count, 0) || count[0] <= 0) return false
        val config = configs[0] ?: return false
        eglContext = EGL14.eglCreateContext(
            eglDisplay, config, EGL14.EGL_NO_CONTEXT,
            intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0
        )
        if (eglContext == EGL14.EGL_NO_CONTEXT) return false
        eglSurface = EGL14.eglCreateWindowSurface(
            eglDisplay, config, holder.surface, intArrayOf(EGL14.EGL_NONE), 0
        )
        if (eglSurface == EGL14.EGL_NO_SURFACE) return false
        if (!EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) return false
        EGL14.eglSwapInterval(eglDisplay, 1)
        updateSize()
        return true
    }

    /** Relê o tamanho da superfície; devolve true se mudou desde a última leitura. */
    private fun updateSize(): Boolean {
        val out = IntArray(1)
        EGL14.eglQuerySurface(eglDisplay, eglSurface, EGL14.EGL_WIDTH, out, 0)
        val w = out[0]
        EGL14.eglQuerySurface(eglDisplay, eglSurface, EGL14.EGL_HEIGHT, out, 0)
        val h = out[0]
        val changed = w != width || h != height
        width = w
        height = h
        return changed
    }

    private fun teardownEgl() {
        stopAudio()
        if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
            EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            if (eglSurface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(eglDisplay, eglSurface)
            if (eglContext != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(eglDisplay, eglContext)
            EGL14.eglTerminate(eglDisplay)
        }
        eglDisplay = EGL14.EGL_NO_DISPLAY
        eglContext = EGL14.EGL_NO_CONTEXT
        eglSurface = EGL14.EGL_NO_SURFACE
    }
}
