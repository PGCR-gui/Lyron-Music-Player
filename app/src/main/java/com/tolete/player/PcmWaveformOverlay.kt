package com.tolete.player

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.hardware.input.InputManager
import android.os.Build
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.RoundedCorner
import android.view.View
import android.view.WindowManager
import androidx.compose.ui.graphics.toArgb
import com.tolete.player.ui.MusicViewModel.AppThemeId
import com.tolete.player.ui.colorsFromArt
import com.tolete.player.ui.colorsFromSeed
import com.tolete.player.ui.staticTheme
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Overlay de PCM desenhado nas bordas da tela; os nomes de tema usam o mesmo catálogo WaveformTheme da seekbar.
 * São 4 janelas finas (topo, base, esquerda, direita) para não cobrir o centro da tela.
 */
object PcmWaveformOverlay {
    /** Preferência do formato: AROUND (em volta), SIDES (laterais) ou FLAT (topo e base). */
    const val KEY_LAYOUT = "pcm_wave_layout"

    private const val BANDS = 48
    private const val FFT = 2048

    private val views = ArrayList<EdgeView>()
    private var manager: WindowManager? = null
    private var signature: String? = null
    private val state = State()
    /** Janela de tela cheia das letras, quando houver: o waveform entra nela em vez de abrir outras. */
    private var host: android.widget.FrameLayout? = null

    fun attachHost(next: android.widget.FrameLayout) {
        removeViews()
        host = next
        // Se o waveform já estava ligado, volta imediatamente, sem esperar o próximo show().
        if (manager != null) show(next.context)
    }

    fun detachHost(old: android.widget.FrameLayout) {
        if (host !== old) return
        removeViews()
        host = null
    }
    @Volatile private var themeAccent: Int? = null
    private var accentKey: String? = null

    val hasAccent: Boolean get() = themeAccent != null

    /** Com o Now Playing na frente o waveform das bordas não aparece (e não gasta desenho). */
    val suppressed: Boolean
        get() = LyricsPopupOverlay.nowPlayingOpen && !LyricsPopupOverlay.fullscreenVisualizerOpen &&
            androidx.lifecycle.ProcessLifecycleOwner.get().lifecycle.currentState
                .isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)

    /**
     * Cor de destaque do tema escolhido, como no app (rememberAppColors): nos temas Dinâmico e Foto
     * vem da capa enquanto toca. [artPath] deve ser null quando nada está tocando.
     * Lê a imagem da capa, então chame fora da thread principal.
     */
    @Synchronized
    fun refreshAccent(context: Context, artPath: String?) {
        val prefs = context.getSharedPreferences("tolete", Context.MODE_PRIVATE)
        val raw = prefs.getString("app_theme", AppThemeId.DYNAMIC.name)
        val id = if (raw == "AQUA_LIGHT") AppThemeId.AQUA
            else AppThemeId.values().firstOrNull { it.name == raw } ?: AppThemeId.DYNAMIC
        val seed = prefs.getInt("dynamic_default_color", 0xFF009889.toInt())
        val art = artPath?.takeIf { id == AppThemeId.DYNAMIC || id == AppThemeId.PHOTO }
        val key = "${id.name} $seed $art"
        if (key == accentKey && themeAccent != null) return
        val idle = colorsFromSeed(androidx.compose.ui.graphics.Color(seed))
        val colors = when {
            art != null -> colorsFromArt(art, idle)
            id == AppThemeId.DYNAMIC -> idle
            else -> staticTheme(id)
        }
        themeAccent = colors.accent.toArgb()
        accentKey = key
    }

    /** Espectro de 48 faixas (graves -> agudos) a partir do PCM estéreo intercalado. */
    fun spectrum(pcm: FloatArray, frames: Int, sampleRate: Int): FloatArray {
        val out = FloatArray(BANDS)
        if (frames <= 0) return out
        val re = FloatArray(FFT)
        val im = FloatArray(FFT)
        val n = min(FFT, frames)
        val first = frames - n
        for (i in 0 until n) {
            val window = 0.5f - 0.5f * cos(2.0 * Math.PI * i / (n - 1).coerceAtLeast(1)).toFloat()
            re[i] = (pcm[(first + i) * 2] + pcm[(first + i) * 2 + 1]) * 0.5f * window
        }
        fft(re, im)
        val rate = sampleRate.coerceAtLeast(8000).toFloat()
        val low = 45f
        val high = min(14000f, rate * 0.48f)
        for (b in 0 until BANDS) {
            val f0 = low * (high / low).pow(b / BANDS.toFloat())
            val f1 = low * (high / low).pow((b + 1) / BANDS.toFloat())
            val k0 = (f0 * FFT / rate).toInt().coerceIn(1, FFT / 2 - 1)
            val k1 = (f1 * FFT / rate).toInt().coerceIn(k0, FFT / 2 - 1)
            var peak = 0f
            for (k in k0..k1) peak = max(peak, sqrt(re[k] * re[k] + im[k] * im[k]))
            // Compensa a queda natural de energia nos agudos.
            val db = 20f * log10(peak * 4f / n + 1e-6f) + 18f * b / BANDS
            out[b] = ((db + 52f) / 46f).coerceIn(0f, 1f).pow(1.6f)
        }
        return out
    }

    private fun fft(re: FloatArray, im: FloatArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
            j = j or bit
            if (i < j) { val t = re[i]; re[i] = re[j]; re[j] = t }
        }
        var len = 2
        while (len <= n) {
            val angle = -2.0 * Math.PI / len
            val wr = cos(angle).toFloat()
            val wi = sin(angle).toFloat()
            for (start in 0 until n step len) {
                var cr = 1f
                var ci = 0f
                for (k in 0 until len / 2) {
                    val a = start + k
                    val b = a + len / 2
                    val tr = re[b] * cr - im[b] * ci
                    val ti = re[b] * ci + im[b] * cr
                    re[b] = re[a] - tr; im[b] = im[a] - ti
                    re[a] += tr; im[a] += ti
                    val next = cr * wr - ci * wi
                    ci = cr * wi + ci * wr
                    cr = next
                }
            }
            len = len shl 1
        }
    }

    @Suppress("DEPRECATION")
    fun show(context: Context) {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(context)) return
        if (suppressed) { removeViews(); return }
        val app = context.applicationContext
        val wm = app.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val prefs = app.getSharedPreferences("tolete", Context.MODE_PRIVATE)
        val layout = prefs.getString(KEY_LAYOUT, "AROUND") ?: "AROUND"
        state.theme = prefs.getString("pcm_waveform_theme", "BARS") ?: "BARS"

        state.color = com.tolete.player.ui.WaveColors.get(app, com.tolete.player.ui.WaveColors.PCM)
        val display = wm.defaultDisplay
        val metrics = DisplayMetrics().also { display.getRealMetrics(it) }
        val d = app.resources.displayMetrics.density
        var radius = 32f * d
        if (Build.VERSION.SDK_INT >= 31) {
            display.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.let { radius = it.radius.toFloat() }
        }
        val w = metrics.widthPixels
        val h = metrics.heightPixels
        val next = "$layout $w $h $radius ${System.identityHashCode(host)}"
        if (next == signature) return
        removeViews()

        state.layout = layout
        state.width = w.toFloat()
        state.height = h.toFloat()
        state.radius = radius
        state.density = d
        state.rebuild()

        // Uma só janela: opacidades de janelas sobrepostas se somam e o Android bloqueia o toque.
        host?.let { box ->
            val view = EdgeView(app, state, 0f, 0f, hosted = true)
            box.addView(view, android.widget.FrameLayout.LayoutParams(-1, -1))
            views.add(view)
            manager = wm
            signature = next
            return
        }

        val depth = (DEPTH_DP * d).toInt()
        val cap = max(depth, radius.toInt() + 1)
        // left, top, largura, altura de cada janela; elas não se sobrepõem.
        val areas = ArrayList<IntArray>()
        when (layout) {
            "SIDES" -> {
                areas.add(intArrayOf(0, 0, depth, h))
                areas.add(intArrayOf(w - depth, 0, depth, h))
            }
            "FLAT" -> {
                areas.add(intArrayOf(0, 0, w, depth))
                areas.add(intArrayOf(0, h - depth, w, depth))
            }
            else -> {
                areas.add(intArrayOf(0, 0, w, cap))
                areas.add(intArrayOf(0, h - cap, w, cap))
                areas.add(intArrayOf(0, cap, depth, h - cap * 2))
                areas.add(intArrayOf(w - depth, cap, depth, h - cap * 2))
            }
        }

        // Android 12+: sem isso o sistema bloqueia os toques que atravessam o overlay.
        val opacity = if (Build.VERSION.SDK_INT >= 31) {
            (app.getSystemService(Context.INPUT_SERVICE) as InputManager).maximumObscuringOpacityForTouch
        } else 1f

        manager = wm
        try {
            for (area in areas) {
                val lp = WindowManager.LayoutParams(
                    area[2], area[3],
                    if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    android.graphics.PixelFormat.TRANSLUCENT
                )
                lp.gravity = Gravity.TOP or Gravity.LEFT
                lp.x = area[0]
                lp.y = area[1]
                lp.alpha = opacity
                if (Build.VERSION.SDK_INT >= 28) {
                    lp.layoutInDisplayCutoutMode =
                        if (Build.VERSION.SDK_INT >= 30) WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                        else WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
                if (Build.VERSION.SDK_INT >= 30) lp.fitInsetsTypes = 0
                val view = EdgeView(app, state, area[0].toFloat(), area[1].toFloat())
                wm.addView(view, lp)
                views.add(view)
            }
            signature = next
        } catch (_: Exception) {
            hide()
        }
    }

    fun update(amps: FloatArray, theme: String = "BARS") {
        state.target = amps.copyOf()
        themeAccent?.let { state.accent = it }
        state.theme = theme
        views.forEach { it.postInvalidateOnAnimation() }
    }

    fun hide() {
        removeViews()
        manager = null
        state.reset()
    }

    private fun removeViews() {
        views.forEach {
            try {
                val parent = it.parent
                if (parent is android.view.ViewGroup) parent.removeView(it) else manager?.removeView(it)
            } catch (_: Exception) { }
        }
        views.clear()
        signature = null
    }

    private const val DEPTH_DP = 38f

    /** Ponto na borda, direção para dentro da tela e distância do centro daquela borda (0..1). */
    private class Slot(val x: Float, val y: Float, val nx: Float, val ny: Float, val t: Float)

    private class State {
        var layout = "AROUND"
        var theme = "BARS"
        var color = "DEFAULT"
        val caps = LedCaps()
        var accent = 0xFF009889.toInt()
        var width = 0f
        var height = 0f
        var radius = 0f
        var density = 1f
        var target = FloatArray(BANDS)
        val level = FloatArray(BANDS)
        val peak = FloatArray(BANDS)
        var lastStep = 0L
        var edges: List<List<Slot>> = emptyList()
        /** Contorno único no formato "em volta", para o líquido não quebrar nos cantos. */
        var ring: List<Slot> = emptyList()

        fun reset() {
            target = FloatArray(BANDS)
            level.fill(0f)
            peak.fill(0f)
        }

        /** Sobe rápido e desce devagar, uma vez por quadro (as 4 janelas compartilham o resultado). */
        fun step(now: Long): Boolean {
            var moving = false
            if (now - lastStep >= 12L) {
                lastStep = now
                for (i in 0 until BANDS) {
                    val goal = if (i < target.size) target[i] else 0f
                    level[i] += (goal - level[i]) * (if (goal > level[i]) 0.55f else 0.2f)
                    peak[i] = max(level[i], peak[i] - 0.012f)
                }
            }
            for (i in 0 until BANDS) if (i < target.size && abs(target[i] - level[i]) > 0.005f) moving = true
            if (caps.step(BANDS, now) { b ->
                    val t = b / (BANDS - 1f)
                    level[b] * (1f - 0.85f * t * t)
                }) moving = true
            return moving
        }

        fun rebuild() {
            val d = density
            val pitch = 7f * d
            val inset = 2f * d
            val result = ArrayList<List<Slot>>()
            val around = layout == "AROUND"
            // Onde a parte reta começa: no modo "em volta" o arco cobre o resto.
            val start = if (around) radius else radius * 0.7f

            fun straight(length: Float, make: (Float, Float) -> Slot) {
                val usable = length - start * 2f
                if (usable <= 0f) return
                val count = (usable / pitch).toInt().coerceAtLeast(1)
                result.add((0..count).map { i ->
                    val pos = start + usable * i / count
                    make(pos, (abs(pos - length / 2f) / (length / 2f)).coerceIn(0f, 1f))
                })
            }
            if (layout != "SIDES") {
                straight(width) { p, t -> Slot(p, inset, 0f, 1f, t) }
                straight(width) { p, t -> Slot(p, height - inset, 0f, -1f, t) }
            }
            if (layout != "FLAT") {
                straight(height) { p, t -> Slot(inset, p, 1f, 0f, t) }
                straight(height) { p, t -> Slot(width - inset, p, -1f, 0f, t) }
            }
            if (around && radius > pitch) {
                val r = radius - inset
                val count = (Math.PI.toFloat() / 2f * r / pitch).toInt().coerceAtLeast(2)
                fun corner(cx: Float, cy: Float, from: Double) {
                    result.add((1 until count).map { i ->
                        val a = from + Math.PI / 2 * i / count
                        val c = cos(a).toFloat()
                        val s = sin(a).toFloat()
                        Slot(cx + r * c, cy + r * s, -c, -s, 1f)
                    })
                }
                corner(radius, radius, Math.PI)
                corner(width - radius, radius, Math.PI * 1.5)
                corner(width - radius, height - radius, 0.0)
                corner(radius, height - radius, Math.PI * 0.5)
            }
            edges = result
            ring = if (around && result.size == 8) {
                result[0] + result[5] + result[3] + result[6] + result[1].asReversed() +
                    result[7] + result[2].asReversed() + result[4]
            } else emptyList()
        }
    }

    private class EdgeView(
        context: Context,
        private val state: State,
        private val originX: Float,
        private val originY: Float,
        private val hosted: Boolean = false
    ) : View(context) {
        private val location = IntArray(2)
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val path = Path()

        private fun alpha(color: Int, a: Int) = Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val moving = state.step(android.os.SystemClock.uptimeMillis())
            canvas.save()
            if (hosted) {
                getLocationOnScreen(location)
                canvas.translate(-location[0].toFloat(), -location[1].toFloat())
            } else canvas.translate(-originX, -originY)
            draw(canvas, state.theme, state.density)
            canvas.restore()
            if (moving) postInvalidateOnAnimation()
        }

        /** Valor de uma posição: graves no centro da borda, agudos (menores) nas pontas. */
        private fun value(levels: FloatArray, t: Float): Float =
            levels[(t * (BANDS - 1)).toInt().coerceIn(0, BANDS - 1)] * (1f - 0.85f * t * t)

        private fun drawLiquid(canvas: Canvas, d: Float, rgbPhase: Float?, accent: Int) {
            val closed = state.ring.isNotEmpty()
            val contours = if (closed) listOf(state.ring) else state.edges
            val time = (android.os.SystemClock.uptimeMillis() % 1_000_000L) / 1000f
            val shader = rgbPhase?.let { phase ->
                val colors = IntArray(7) { Color.HSVToColor(floatArrayOf((it % 6) * 60f, 0.85f, 1f)) }
                android.graphics.SweepGradient(state.width / 2f, state.height / 2f, colors, null).apply {
                    setLocalMatrix(android.graphics.Matrix().apply {
                        setRotate(phase, state.width / 2f, state.height / 2f)
                    })
                }
            }
            fun tint(alpha: Int) {
                paint.shader = shader
                paint.color = if (shader == null) alpha(accent, alpha) else Color.argb(alpha, 255, 255, 255)
            }
            for (edge in contours) {
                val n = edge.size
                if (n < 2) continue
                val raw = FloatArray(n) { value(state.level, edge[it].t) }
                val smooth = FloatArray(n) { i ->
                    val a = raw[if (i > 0) i - 1 else if (closed) n - 1 else 0]
                    val b = raw[if (i < n - 1) i + 1 else if (closed) 0 else n - 1]
                    (a + 2f * raw[i] + b) / 4f
                }
                fun length(i: Int, scale: Float, shift: Float): Float =
                    (2.5f * d + smooth[i] * 30f * d * scale +
                        sin(i * 0.55f - time * 4f + shift) * 1.8f * d * (0.35f + smooth[i])).coerceIn(d, 35f * d)
                /** Superfície suave passando pelos meios entre pontos vizinhos. */
                fun surface(scale: Float, shift: Float) {
                    path.reset()
                    for (i in 0 until n) {
                        val s = edge[i]
                        val len = length(i, scale, shift)
                        val x = s.x + s.nx * len
                        val y = s.y + s.ny * len
                        if (i == 0) path.moveTo(x, y) else {
                            val p = edge[i - 1]
                            val pl = length(i - 1, scale, shift)
                            val px = p.x + p.nx * pl
                            val py = p.y + p.ny * pl
                            path.quadTo(px, py, (px + x) / 2f, (py + y) / 2f)
                        }
                    }
                    val last = edge[n - 1]
                    val len = length(n - 1, scale, shift)
                    path.lineTo(last.x + last.nx * len, last.y + last.ny * len)
                }
                fun body(scale: Float, shift: Float, alpha: Int) {
                    surface(scale, shift)
                    if (closed) {
                        path.close()
                        path.moveTo(edge[0].x, edge[0].y)
                        for (i in 1 until n) path.lineTo(edge[i].x, edge[i].y)
                        path.fillType = Path.FillType.EVEN_ODD
                    } else {
                        for (i in n - 1 downTo 0) path.lineTo(edge[i].x, edge[i].y)
                        path.fillType = Path.FillType.WINDING
                    }
                    path.close()
                    paint.style = Paint.Style.FILL
                    tint(alpha)
                    canvas.drawPath(path, paint)
                }
                body(1.12f, 2.4f, 95)
                body(0.82f, 0f, 210)
                surface(0.66f, 0f)
                paint.shader = null
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.2f * d
                paint.color = Color.argb(140, 255, 255, 255)
                canvas.drawPath(path, paint)
                paint.style = Paint.Style.FILL
                for (i in 1 until n - 1) {
                    if (smooth[i] > 0.45f && smooth[i] > smooth[i - 1] && smooth[i] >= smooth[i + 1]) {
                        val lift = (time * 1.4f + i * 0.17f) % 1f
                        val s = edge[i]
                        val at = (length(i, 1.12f, 2.4f) + 6f * d * lift).coerceAtMost(36f * d)
                        tint(230)
                        canvas.drawCircle(s.x + s.nx * at, s.y + s.ny * at, 2.2f * d * (1f - lift), paint)
                    }
                }
                paint.shader = null
            }
        }

        private fun draw(canvas: Canvas, theme: String, d: Float) {
            val multi = state.color == "MULTI"
            val accent = if (multi) Color.WHITE
                else com.tolete.player.ui.WaveColors.customArgb(state.color) ?: state.accent
            // Uma volta completa de cores a cada 4 s nos temas multicoloridos.
            val rgbPhase = (android.os.SystemClock.uptimeMillis() % 4000L) * 0.09f
            // No multicolor um degradê circular girando tinge tudo o que for desenhado.
            paint.shader = if (multi) android.graphics.SweepGradient(
                state.width / 2f, state.height / 2f,
                IntArray(7) { Color.HSVToColor(floatArrayOf((it % 6) * 60f, 0.82f, 1f)) }, null
            ).apply {
                setLocalMatrix(android.graphics.Matrix().apply {
                    setRotate(rgbPhase, state.width / 2f, state.height / 2f)
                })
            } else null
            val maxLen = 34f * d
            val stroke = 2.4f * d

            fun line(s: Slot, from: Float, to: Float, c: Int, sw: Float, cap: Paint.Cap = Paint.Cap.ROUND) {
                paint.style = Paint.Style.STROKE
                paint.color = c
                paint.strokeWidth = sw
                paint.strokeCap = cap
                canvas.drawLine(s.x + s.nx * from, s.y + s.ny * from, s.x + s.nx * to, s.y + s.ny * to, paint)
            }
            fun dot(s: Slot, at: Float, c: Int, r: Float) {
                paint.style = Paint.Style.FILL
                paint.color = c
                canvas.drawCircle(s.x + s.nx * at, s.y + s.ny * at, r, paint)
            }
            fun filled(edge: List<Slot>, scale: Float, c: Int, jagged: Boolean) {
                path.reset()
                edge.forEachIndexed { i, s ->
                    var len = d + value(state.level, s.t) * maxLen * scale
                    if (jagged && i % 2 == 1) len *= 0.6f
                    val x = s.x + s.nx * len
                    val y = s.y + s.ny * len
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                for (i in edge.indices.reversed()) path.lineTo(edge[i].x, edge[i].y)
                path.close()
                paint.style = Paint.Style.FILL
                paint.color = c
                canvas.drawPath(path, paint)
            }

            if (theme.startsWith("LIQUID")) {
                drawLiquid(canvas, d, if (multi) rgbPhase else null, accent)
                return
            }

            for (edge in state.edges) {
                var previous: Slot? = null
                var previousLen = 0f
                when (theme) {
                    "SILHOUETTE", "AURORA" -> {
                        filled(edge, 1f, alpha(accent, 70), false)
                        filled(edge, 0.72f, alpha(accent, 110), false)
                        filled(edge, 0.46f, alpha(accent, 220), false)
                    }
                    "STUDIO" -> filled(edge, 1f, alpha(accent, 220), true)
                    "HILLS" -> {
                        filled(edge, 1f, alpha(accent, 110), false)
                        filled(edge, 0.55f, alpha(accent, 220), false)
                    }
                }
                edge.forEachIndexed { index, s ->
                    val c = accent
                    val v = value(state.level, s.t)
                    val len = v * maxLen
                    // Ponto de repouso, como no vídeo de referência.
                    dot(s, 0f, c, 1.2f * d)
                    if (theme == "EQUALIZER" || theme == "IMPACT_CAPS") {
                        val band = (s.t * (BANDS - 1)).toInt().coerceIn(0, BANDS - 1)
                        val cap = state.caps.pos.getOrNull(band) ?: 0f
                        if (cap > 0.04f) {
                            val at = (cap * maxLen + 2.5f * d).coerceAtMost(35f * d)
                            line(s, at, at + 2.2f * d, c, stroke * 1.4f, Paint.Cap.BUTT)
                        }
                    }
                    if (len >= d) when (theme) {
                        "SILHOUETTE", "AURORA", "STUDIO", "HILLS" -> Unit
                        "EQUALIZER", "IMPACT_CAPS" -> {
                            var at = 0f
                            while (at < len) { line(s, at, min(at + 3f * d, len), c, stroke * 1.4f, Paint.Cap.BUTT); at += 4.5f * d }
                        }
                        "DOT_MATRIX" -> {
                            var at = 4f * d
                            while (at <= len) { dot(s, at, c, 1.4f * d); at += 4f * d }
                        }
                        "NEON" -> {
                            line(s, 0f, len, alpha(c, 65), stroke * 2.8f)
                            line(s, 0f, len, c, stroke)
                        }
                        "SPIKES" -> {
                            line(s, 0f, len, c, stroke * 0.7f)
                            line(s, 0f, len * 0.45f, Color.WHITE, stroke * 0.7f)
                        }
                        "STRIPES" -> for (layer in 0..2) line(s, 0f, len * (1f - layer * 0.23f), alpha(c, 90 + layer * 70), stroke * 0.8f)
                        "MIRROR" -> {
                            line(s, 0f, len, alpha(c, 130), stroke)
                            line(s, 0f, len * 0.55f, c, stroke)
                        }
                        "WAVE_LINE" -> Unit
                        "MESH", "MESH_RGB" -> line(s, 0f, len, c, stroke * 0.5f)
                        else -> line(s, 0f, len, c, stroke)
                    }
                    val p = previous
                    if (p != null && (theme == "WAVE_LINE" || theme.startsWith("MESH"))) {
                        val tip = if (theme == "WAVE_LINE" && index % 2 == 0) len * 0.35f else len
                        paint.style = Paint.Style.STROKE
                        paint.strokeWidth = if (theme.startsWith("MESH")) d else 2f * d
                        paint.color = if (theme.startsWith("MESH")) alpha(c, 130) else c
                        canvas.drawLine(p.x + p.nx * previousLen, p.y + p.ny * previousLen, s.x + s.nx * tip, s.y + s.ny * tip, paint)
                        previousLen = tip
                    } else previousLen = len
                    previous = s
                }
            }
        }
    }
}
