package com.tolete.player.visualizer

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Outline
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.view.ViewOutlineProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.delay
import java.io.File
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.random.Random

/**
 * Memória do preset exibido: sobrevive a minimizar o Tocando agora, voltar para a capa do álbum
 * e a recriações do contexto GL (menus que pausam a superfície), e fica salva no armazenamento
 * para valer também depois de reabrir o app.
 */
object MilkSession {
    private const val PREFS = "tolete"
    private const val KEY = "milk_last_preset"
    @Volatile private var cached: String? = null
    @Volatile private var loaded = false

    /**
     * Faixa para a qual o preset atual foi sorteado (modo "trocar por música"): ligar o visualizador
     * de novo na MESMA faixa mantém o preset; só uma faixa nova sorteia outro.
     */
    @Volatile var presetTrackId: String? = null

    fun last(context: Context): String? {
        if (!loaded) {
            cached = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY, null)?.takeIf { it.isNotBlank() }
            loaded = true
        }
        return cached
    }

    fun remember(context: Context, path: String?) {
        if (path.isNullOrBlank() || path == cached) return
        cached = path
        loaded = true
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, path).apply()
    }
}

/** Renderer: roda na thread do GL. Toda chamada ao projectM acontece aqui. */
internal class MilkRenderer(
    private val texturePath: String,
    /** Último preset exibido (de [MilkSession]); é retomado em vez de sortear outro. */
    initialPresetPath: String? = null,
    /** Taxa de quadros que o projectM deve assumir (o papel de parede usa 30 ou 60). */
    private val fps: Int = 60
) : GLSurfaceView.Renderer {

    @Volatile var presets: List<String> = emptyList()
    @Volatile var locked: Boolean = false
    @Volatile var paused: Boolean = false
    @Volatile var forcedPresetPath: String? = null
    /** Se a troca para [forcedPresetPath] deve ser uma dissolução suave do projectM (padrão: corte seco). */
    @Volatile var forcedSmooth: Boolean = false
    @Volatile var onFailure: (() -> Unit)? = null
    /** Chamado na thread principal quando o preset ativo muda (auto ou manual). */
    @Volatile var onPresetChanged: ((String?) -> Unit)? = null
    @Volatile var currentPresetPath: String? = initialPresetPath

    private var handle = 0L
    /** Já há um preset carregado NESTE contexto GL (zera quando o contexto é recriado). */
    private var presetLoadedInContext = false
    private var width = 0
    private var height = 0
    private var loadedList: List<String> = emptyList()
    private var index = -1
    private var lastSwitch = 0L
    private var failed = false
    private val pcm = FloatArray(MAX_FRAMES * 2)

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        // Contexto GL novo: o da instância antiga já foi destruído junto com o contexto antigo.
        handle = 0L
        loadedList = emptyList()
        index = -1
        presetLoadedInContext = false
    }

    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
        width = w
        height = h
        if (failed || w <= 0 || h <= 0) return
        if (handle == 0L) {
            handle = try {
                ProjectMNative.nativeCreate(w, h, texturePath, 32, 24, fps)
            } catch (t: Throwable) {
                Log.e("ProjectM", "nativeCreate falhou", t); 0L
            }
            if (handle == 0L) {
                failed = true
                Handler(Looper.getMainLooper()).post { onFailure?.invoke() }
                return
            }
            AudioTap.resetReader()
        } else {
            ProjectMNative.nativeResize(handle, w, h)
        }
    }

    override fun onDrawFrame(gl: GL10?) {
        if (handle == 0L) {
            GLES30.glClearColor(0f, 0f, 0f, 1f)
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
            return
        }

        // Forçar um preset específico (menu Visualizer)
        val forced = forcedPresetPath
        if (forced != null) {
            forcedPresetPath = null
            val smooth = forcedSmooth && presetLoadedInContext
            val i = presets.indexOf(forced).takeIf { it >= 0 }
                ?: presets.indexOfFirst { it.endsWith(File(forced).name) }.takeIf { it >= 0 }
            if (i != null) loadPreset(i, smooth = smooth)
            else if (File(forced).exists()) {
                index = -1
                lastSwitch = SystemClock.uptimeMillis()
                ProjectMNative.nativeLoadPreset(handle, forced, smooth)
                presetLoadedInContext = true
                currentPresetPath = forced
                notifyPresetChanged(forced)
            }
        }

        // Lista de presets mudou (ou primeira vez / contexto GL recriado). Retoma o último preset
        // exibido; só sorteia um quando não há nenhum salvo (ou ele não existe mais).
        // A troca automática por tempo/música é feita por quem usa o MilkVisualizer.
        val list = presets
        if (list !== loadedList) {
            loadedList = list
            if (list.isNotEmpty()) {
                val saved = currentPresetPath
                val savedIndex = saved?.let { s ->
                    list.indexOf(s).takeIf { it >= 0 }
                        ?: list.indexOfFirst { it.endsWith(File(s).name) }.takeIf { it >= 0 }
                }
                when {
                    // Só a lista mudou e o preset já está no ar: não reinicia a animação.
                    savedIndex != null && presetLoadedInContext -> index = savedIndex
                    savedIndex != null -> loadPreset(savedIndex, smooth = false)
                    saved != null && !presetLoadedInContext && File(saved).exists() -> {
                        index = -1
                        lastSwitch = SystemClock.uptimeMillis()
                        ProjectMNative.nativeLoadPreset(handle, saved, false)
                        presetLoadedInContext = true
                        notifyPresetChanged(saved)
                    }
                    !locked -> loadPreset(Random.nextInt(list.size), smooth = false)
                    index < 0 -> loadPreset(0, smooth = false)
                }
            }
        }

        // Continua animando mesmo pausado (sem PCM novo o preset segue a animação interna)
        val n = AudioTap.drain(pcm, MAX_FRAMES)
        if (n > 0) ProjectMNative.nativeAddPcm(handle, pcm, n)
        ProjectMNative.nativeRender(handle)
    }

    private fun loadPreset(i: Int, smooth: Boolean) {
        val path = loadedList.getOrNull(i) ?: return
        index = i
        lastSwitch = SystemClock.uptimeMillis()
        currentPresetPath = path
        presetLoadedInContext = true
        if (File(path).exists()) ProjectMNative.nativeLoadPreset(handle, path, smooth)
        notifyPresetChanged(path)
    }

    private fun notifyPresetChanged(path: String?) {
        val cb = onPresetChanged ?: return
        Handler(Looper.getMainLooper()).post { cb(path) }
    }

    /** Chamar via GLSurfaceView.queueEvent (precisa do contexto GL ativo). */
    fun release() {
        if (handle != 0L) {
            try { ProjectMNative.nativeDestroy(handle) } catch (_: Throwable) {}
            handle = 0L
        }
    }

    private companion object {
        const val MAX_FRAMES = 2048
    }
}

private tailrec fun Context.findLifecycleOwner(): LifecycleOwner? = when (this) {
    is LifecycleOwner -> this
    is ContextWrapper -> baseContext.findLifecycleOwner()
    else -> null
}

/**
 * Visualizador .milk. Ocupa o espaço que o Modifier der (use o mesmo tamanho da capa).
 * Quem chama decide quando mostrar/ocultar e trata o toque (para desligar).
 */
@Composable
fun MilkVisualizer(
    presets: List<String>,
    intervalSeconds: Int,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
    isPlaying: Boolean = true,
    /** Liga o contador de troca por tempo (modo "por tempo"); ao vencer chama [onAutoSwitchDue]. */
    autoSwitchEnabled: Boolean = false,
    /**
     * Pedido de troca automática. O contador soma só o tempo em que o preset é visto SEGUIDO e
     * com a música tocando; qualquer interrupção (menu por cima, app em segundo plano, voltar
     * para a capa, minimizar o Tocando agora, bloquear o preset, trocar de preset) zera.
     */
    onAutoSwitchDue: () -> Unit = {},
    /**
     * Quando false (ex.: menu Compose aberto), pausa o GLSurfaceView e esconde a superfície.
     * GLSurfaceView desenha numa janela separada e “fura” overlays/menus de vidro.
     */
    surfaceActive: Boolean = true,
    forcePresetPath: String? = null,
    onFailure: () -> Unit = {},
    onCurrentPreset: (String?) -> Unit = {}
) {
    val context = LocalContext.current
    val radiusPx = with(LocalDensity.current) { cornerRadius.toPx() }

    val renderer = remember {
        MilkRenderer(MilkPresetStore.dir(context).absolutePath, MilkSession.last(context))
    }
    var shownPreset by remember { mutableStateOf<String?>(renderer.currentPresetPath) }
    val owner = context.findLifecycleOwner()
    var appResumed by remember {
        mutableStateOf(owner?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) ?: true)
    }
    val glView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(3)
            setEGLConfigChooser(8, 8, 8, 8, 16, 0)
            preserveEGLContextOnPause = false
            // Mantém o GL abaixo dos overlays Compose (ainda assim menus exigem pause)
            setZOrderOnTop(false)
            setZOrderMediaOverlay(false)
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY // quem dá o ritmo é o laço abaixo
            // cantos arredondados iguais aos da capa
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, radiusPx)
                }
            }
            clipToOutline = true
        }
    }

    SideEffect {
        renderer.presets = presets
        renderer.locked = locked
        // Mantém a animação dos presets mesmo com a música pausada
        renderer.paused = false
        if (forcePresetPath != null) renderer.forcedPresetPath = forcePresetPath
        renderer.onFailure = onFailure
        renderer.onPresetChanged = { path ->
            if (path != null) {
                MilkSession.remember(context, path)
                shownPreset = path
            }
            onCurrentPreset(path)
        }
        onCurrentPreset(renderer.currentPresetPath)
    }

    // Contador de troca automática: soma só o tempo de visualização SEGUIDA do preset.
    // Reinicia (a chave do efeito muda) quando: a superfície é pausada por um menu, o app sai de
    // primeiro plano, o preset é bloqueado/trocado, ou o visualizador sai da tela (o efeito morre).
    // Música pausada não conta (e não troca), mas também não zera o contador.
    val playingNow by rememberUpdatedState(isPlaying)
    val onDue by rememberUpdatedState(onAutoSwitchDue)
    LaunchedEffect(glView, surfaceActive, appResumed, locked, autoSwitchEnabled, intervalSeconds, shownPreset) {
        if (!surfaceActive || !appResumed || locked || !autoSwitchEnabled || intervalSeconds <= 0) {
            return@LaunchedEffect
        }
        var viewedMs = 0L
        var last = SystemClock.uptimeMillis()
        while (true) {
            delay(250)
            val now = SystemClock.uptimeMillis()
            if (playingNow) viewedMs += now - last
            last = now
            if (viewedMs >= intervalSeconds * 1000L) {
                viewedMs = 0L
                onDue()
            }
        }
    }

    // Só captura PCM enquanto a música está tocando (ao pausar o preset continua animando sem áudio novo)
    DisposableEffect(isPlaying, surfaceActive) {
        val need = isPlaying && surfaceActive
        if (need) {
            AudioTap.resetReader()
            AudioTap.acquire()
        }
        onDispose { if (need) AudioTap.release() }
    }

    // Pausa/esconde a superfície enquanto um menu Compose está por cima
    DisposableEffect(surfaceActive, glView) {
        if (surfaceActive) {
            glView.visibility = android.view.View.VISIBLE
            try { glView.onResume() } catch (_: Throwable) { }
        } else {
            glView.visibility = android.view.View.INVISIBLE
            try { glView.onPause() } catch (_: Throwable) { }
        }
        onDispose { }
    }

    // ~60 quadros/s só com a superfície ativa
    LaunchedEffect(glView, surfaceActive) {
        if (!surfaceActive) return@LaunchedEffect
        while (true) {
            glView.requestRender()
            delay(16)
        }
    }

    // pausa/retoma o GL junto com a Activity
    DisposableEffect(owner, glView) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_PAUSE -> {
                    appResumed = false
                    glView.onPause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    appResumed = true
                    if (surfaceActive) glView.onResume()
                }
                else -> {}
            }
        }
        owner?.lifecycle?.addObserver(obs)
        onDispose {
            owner?.lifecycle?.removeObserver(obs)
            glView.queueEvent { renderer.release() } // destrói o projectM na thread do GL
            glView.onPause()
        }
    }

    AndroidView(factory = { glView }, modifier = modifier)
}
