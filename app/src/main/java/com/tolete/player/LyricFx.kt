package com.tolete.player

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.tolete.player.data.LyricAnimation
import com.tolete.player.data.LyricStageEffect
import com.tolete.player.data.LyricWord
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private const val MAX_CRACK_RAYS = 14
private const val CRACK_SEGS = 14
/** Índices (nos raios) onde passam as rachaduras em anel. */
private val CRACK_RINGS = intArrayOf(2, 4, 6, 9, 12)
/** Índices (nos raios) de onde saem ramificações laterais. */
private val CRACK_BRANCHES = intArrayOf(3, 7, 10)

/** {bkg}: quanto tempo (ms) depois da tela quebrar o glitch aparece por cima das rachaduras. */
private const val BROKEN_GLITCH_DELAY_MS = 3000f

// {dnd} Dentes-de-leão: posição (fração da largura), altura da haste e raio da cabeça (em dp),
// inclinação base da haste (fração da altura). Três no canto esquerdo, dois no direito.
private val DND_X = floatArrayOf(0.07f, 0.17f, 0.27f, 0.84f, 0.94f)
private val DND_STEM = floatArrayOf(250f, 175f, 125f, 205f, 140f)
private val DND_R = floatArrayOf(34f, 28f, 24f, 31f, 25f)
private val DND_LEAN = floatArrayOf(0.11f, 0.06f, -0.05f, -0.10f, -0.04f)
private const val DND_SPOKES = 32
private const val DND_CYCLE_MS = 12800f
/** Janela (ms) em que os fios de cada cabeça vão se soltando; maior = solta mais devagar. */
private const val DND_RELEASE_SPREAD_MS = 5000f
private const val DND_FLIGHT_MS = 4800f
/** Leque de filamentos da semente voando (ângulos de -72° a 72°). */
private val DND_FAN_SIN = FloatArray(9) { sin((-72f + it * 18f) * 0.017453292f) }
private val DND_FAN_COS = FloatArray(9) { cos((-72f + it * 18f) * 0.017453292f) }
/** Tufo na ponta de cada filamento da cabeça (6 pelinhos abertos em leque). */
private val DND_TUFT_SIN = FloatArray(6) { sin((-60f + it * 24f) * 0.017453292f) }
private val DND_TUFT_COS = FloatArray(6) { cos((-60f + it * 24f) * 0.017453292f) }

/** Trecho sem canto entre [startMs] e [endMs] (início da próxima linha). */
data class LyricIdle(val startMs: Long, val endMs: Long)

/**
 * Índice do backing vocal que deve aparecer SOZINHO em [positionMs]: ele tem tempo próprio e não há
 * linha normal ainda, ou o tempo dela já acabou. -1 = nenhum (se os tempos se cruzam, as duas
 * continuam aparecendo juntas pela regra normal).
 */
fun backingSoloAt(lines: List<com.tolete.player.data.LyricLine>, positionMs: Long): Int {
    var backing = -1
    var backingEnd = -1L
    for (i in lines.indices) {
        val l = lines[i]
        if (!l.isBackground || l.isTranslation || l.text.isBlank() || l.timeMs < 0L || l.timeMs > positionMs) continue
        if (backing >= 0 && l.timeMs < lines[backing].timeMs) continue
        val lastWord = l.words.maxOfOrNull { it.timeMs } ?: -1L
        backing = i
        backingEnd = if (l.endMs > l.timeMs) l.endMs else maxOf(lastWord, l.timeMs) + 1_500L
    }
    if (backing < 0) return -1
    var mainStart = -1L
    var mainEnd = -1L
    for (l in lines) {
        if (l.isBackground || l.isTranslation || l.timeMs < 0L || l.timeMs > positionMs || l.text.isBlank()) continue
        val timed = l.words.filter { it.timeMs >= 0L }
        val last = timed.maxByOrNull { it.timeMs }
        val end = when {
            // Palavra por palavra: a linha acaba quando a última palavra acaba.
            last != null && timed.size >= 2 && last.endMs > last.timeMs -> last.endMs
            l.endMs > l.timeMs -> l.endMs
            else -> Long.MAX_VALUE
        }
        if (positionMs < end) return -1
        mainStart = maxOf(mainStart, l.timeMs)
        mainEnd = maxOf(mainEnd, end)
    }
    if (positionMs <= backingEnd) return backing
    // O backing acabou e a próxima linha ainda não começou: se ele já tinha "passado à frente" da
    // linha anterior, fica na tela em vez de ela voltar por um instante.
    return if (mainStart >= 0L && lines[backing].timeMs > mainStart && backingEnd >= mainEnd) backing else -1
}

private const val IDLE_MIN_MS = 5_000L
private const val IDLE_EXIT_MS = 700f

/**
 * Devolve o trecho de espera em [positionMs], se ele tiver mais de 5 s: introdução ou intervalo entre
 * linhas. Em letras só por linha o fim do canto não é conhecido (o leitor usa o início da linha
 * seguinte), então ele é estimado pelo tamanho do texto.
 */
fun lyricIdleAt(lines: List<com.tolete.player.data.LyricLine>, positionMs: Long): LyricIdle? {
    var busyUntil = 0L
    var next = Long.MAX_VALUE
    // Primeiro a próxima entrada de texto; depois até quando dura o que já começou.
    for (line in lines) {
        if (line.isTranslation || line.timeMs < 0L) continue
        val silent = line.text.isBlank() && line.stageEffect == com.tolete.player.data.LyricStageEffect.NONE
        if (!silent && line.timeMs > positionMs && line.timeMs < next) next = line.timeMs
    }
    if (next == Long.MAX_VALUE) return null
    for (line in lines) {
        if (line.isTranslation || line.timeMs < 0L || line.timeMs > positionMs) continue
        if (line.text.isBlank() && line.stageEffect == com.tolete.player.data.LyricStageEffect.NONE) continue
        val timed = line.words.filter { it.timeMs >= 0L }
        val end = when {
            line.stageEffect != com.tolete.player.data.LyricStageEffect.NONE ->
                if (line.endMs > line.timeMs) line.endMs else next
            timed.size >= 2 -> {
                val last = timed.maxByOrNull { it.timeMs }!!
                val wordsEnd = if (last.endMs > last.timeMs) last.endMs else last.timeMs + 1_500L
                if (line.endMs > line.timeMs) minOf(line.endMs, wordsEnd) else wordsEnd
            }
            else -> {
                val guess = line.timeMs + (2_000L + line.text.length * 130L).coerceIn(4_000L, 10_000L)
                // Um fim explícito e anterior à próxima linha vale mais que a estimativa.
                if (line.endMs > line.timeMs && line.endMs < next - 50L) line.endMs else guess
            }
        }
        busyUntil = max(busyUntil, end)
    }
    return if (positionMs >= busyUntil && next - busyUntil >= IDLE_MIN_MS) LyricIdle(busyUntil, next) else null
}

/**
 * Motor procedural dos efeitos visuais de letra, compartilhado pelo Now Playing (Compose, via
 * nativeCanvas), pelo popup simples e pelas Letras Expressivas (Views). Assim {ble}, {bur} e os
 * efeitos de linha inteira ({fwk} {fir} {trl} {spk} {mix}) ficam idênticos em todo lugar.
 *
 * Tudo é determinístico (aleatoriedade vem de [hash01] + seed), sem alocação por quadro além de
 * Paths reaproveitados. Use UMA instância por View/Composable (não é thread-safe).
 */
class LyricFxPainter {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val tmpRect = RectF()
    private val hsv = FloatArray(3)

    private var fireGlowH = -1f
    private var fireGlow: LinearGradient? = null

    // ---------------------------------------------------------------------------------------------
    // Utilidades
    // ---------------------------------------------------------------------------------------------

    private fun hash01(a: Int, b: Int): Float {
        var h = a * 374761393 + b * 668265263 + 0x165667B1
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return (h and 0xFFFFFF) / 16777216f
    }

    private fun rgba(rgb: Int, alpha: Float): Int =
        (rgb and 0xFFFFFF) or ((alpha.coerceIn(0f, 1f) * 255f).toInt() shl 24)

    private fun hue(h: Float, s: Float, v: Float, alpha: Float): Int {
        hsv[0] = ((h % 360f) + 360f) % 360f
        hsv[1] = s
        hsv[2] = v
        return rgba(Color.HSVToColor(hsv), alpha)
    }

    private fun fill(color: Int) {
        p.shader = null
        p.style = Paint.Style.FILL
        p.color = color
    }

    private fun stroke(color: Int, width: Float) {
        p.shader = null
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.strokeJoin = Paint.Join.ROUND
        p.strokeWidth = width
        p.color = color
    }

    private fun smooth(x: Float): Float {
        val k = x.coerceIn(0f, 1f)
        return k * k * (3f - 2f * k)
    }

    /**
     * {mlt}: desenha o texto em fatias que afundam em ritmos diferentes, com gotas escorrendo e uma
     * poça embaixo. [drawText] desenha a palavra normal; [color] é lido depois dele.
     * Passado [MELT_MS] o quadro fica parado, derretido.
     */
    fun drawMelted(
        c: Canvas, x: Float, y: Float, w: Float, h: Float, elapsedMs: Float, seed: Int,
        alpha: Float, color: () -> Int, drawText: () -> Unit
    ) {
        val t = (elapsedMs / MELT_MS).coerceIn(0f, 1f)
        if (t <= 0f || w <= 1f || h <= 1f) { drawText(); return }
        val melt = t * t * (3f - 2f * t)
        val base = y + h * 0.8f
        val strips = (w / (h * 0.11f).coerceAtLeast(3f)).toInt().coerceIn(6, 90)
        val step = w / strips
        for (i in 0 until strips) {
            // Ruído suave: fatias vizinhas derretem em alturas parecidas.
            val n = 0.5f + 0.28f * sin(i * 0.55f + seed % 7) + 0.22f * sin(i * 0.23f + seed % 11)
            val left = if (i == 0) x - h else x + i * step
            val right = if (i == strips - 1) x + w + h else x + (i + 1) * step + 0.6f
            c.save()
            c.clipRect(left, y - h, right, y + h * 3f)
            c.translate(sin(i * 0.8f + elapsedMs / 230f) * h * 0.025f * melt * (1f - t), h * 0.14f * melt * n)
            c.scale(1f, 1f - 0.62f * melt * n.coerceIn(0f, 1f), x, base)
            drawText()
            c.restore()
        }
        val rgb = color() and 0xFFFFFF
        // Poça.
        fill(rgba(rgb, alpha * 0.85f * melt))
        val half = w * (0.3f + 0.28f * melt)
        tmpRect.set(x + w / 2f - half, base + h * (0.16f - 0.08f * melt), x + w / 2f + half, base + h * (0.16f + 0.1f * melt))
        c.drawOval(tmpRect, p)
        // Gotas escorrendo, cada uma no seu tempo.
        val drips = (w / (h * 0.45f)).toInt().coerceIn(3, 12)
        for (i in 0 until drips) {
            val k = ((t - hash01(seed, i + 400) * 0.45f) / 0.55f).coerceIn(0f, 1f)
            if (k <= 0f) continue
            val px = x + w * (i + 0.2f + 0.6f * hash01(seed, i + 420)) / drips
            val len = h * (0.2f + 0.75f * hash01(seed, i + 440)) * k * k
            val r = h * (0.035f + 0.035f * hash01(seed, i + 460))
            val from = base - h * 0.08f
            stroke(rgba(rgb, alpha), r * 1.3f)
            c.drawLine(px, from, px, from + len, p)
            fill(rgba(rgb, alpha))
            c.drawCircle(px, from + len, r * 1.15f, p)
            // Pingo que se solta e cai.
            if (i % 2 == 0 && k > 0.6f && t < 1f) {
                val fall = (k - 0.6f) / 0.4f
                fill(rgba(rgb, alpha * (1f - fall)))
                c.drawCircle(px, from + len + h * 0.9f * fall * fall, r, p)
            }
        }
    }

    /**
     * {bal}: a palavra infla como um balão, flutua com uma cordinha e estoura; depois do estouro ela
     * some. Mesmos parâmetros de [drawMelted].
     */
    fun drawBalloon(
        c: Canvas, x: Float, y: Float, w: Float, h: Float, elapsedMs: Float, seed: Int,
        alpha: Float, color: () -> Int, drawText: () -> Unit
    ) {
        if (elapsedMs <= 0f || w <= 1f || h <= 1f) { drawText(); return }
        val popAt = BALLOON_MS * 0.78f
        val inflate = (elapsedMs / 900f).coerceIn(0f, 1f)
        // Passa um pouco do tamanho e volta, como borracha.
        val grow = 1f - (1f - inflate) * (1f - inflate) + 0.12f * sin(inflate * 3.1416f)
        val float = ((elapsedMs - 500f) / (popAt - 500f)).coerceIn(0f, 1f)
        val at = elapsedMs.coerceAtMost(popAt)
        val sway = sin(at / 310f + seed % 5) * h * 0.14f * float
        val cx = x + w / 2f + sway
        val cy = y + h * 0.52f - h * 0.75f * (float * (2f - float))
        val rx = w / 2f + h * (0.12f + 0.34f * grow)
        val ry = h * (0.42f + 0.38f * grow)

        fun string(topX: Float, topY: Float, a: Float) {
            path.reset()
            path.moveTo(topX, topY)
            val length = h * 1.25f * inflate
            for (i in 1..10) {
                val k = i / 10f
                path.lineTo(topX + sin(k * 7f - elapsedMs / 170f) * h * 0.09f * k - sway * k * 0.6f, topY + length * k)
            }
            stroke(rgba(0xFFFFFF, a), (h * 0.025f).coerceAtLeast(1.5f))
            c.drawPath(path, p)
        }

        if (elapsedMs < popAt) {
            c.save()
            c.translate(cx - (x + w / 2f), cy - (y + h * 0.52f))
            c.scale(1f + 0.14f * grow, 1f + 0.14f * grow, x + w / 2f, y + h * 0.52f)
            drawText()
            c.restore()
            val rgb = color() and 0xFFFFFF
            val a = alpha * inflate
            tmpRect.set(cx - rx, cy - ry, cx + rx, cy + ry)
            fill(rgba(rgb, a * 0.26f))
            c.drawOval(tmpRect, p)
            stroke(rgba(rgb, a * 0.95f), (h * 0.04f).coerceAtLeast(2f))
            c.drawOval(tmpRect, p)
            // Brilho.
            stroke(rgba(0xFFFFFF, a * 0.75f), (h * 0.055f).coerceAtLeast(2f))
            tmpRect.set(cx - rx * 0.82f, cy - ry * 0.78f, cx + rx * 0.82f, cy + ry * 0.78f)
            c.drawArc(tmpRect, 198f, 42f, false, p)
            // Nó e cordinha.
            val knot = h * 0.09f
            path.reset()
            path.moveTo(cx, cy + ry - 1f)
            path.lineTo(cx - knot, cy + ry + knot * 1.3f)
            path.lineTo(cx + knot, cy + ry + knot * 1.3f)
            path.close()
            fill(rgba(rgb, a))
            c.drawPath(path, p)
            string(cx, cy + ry + knot * 1.3f, a * 0.85f)
            return
        }
        // Estouro: pedaços de borracha voam e a cordinha cai.
        val k = ((elapsedMs - popAt) / (BALLOON_MS - popAt)).coerceIn(0f, 1f)
        if (k >= 1f) return
        val rgb = color() and 0xFFFFFF
        val out = 1f - (1f - k) * (1f - k)
        for (i in 0 until 18) {
            val angle = i * 6.2832f / 18f + hash01(seed, i + 500)
            val reach = 1f + out * (0.5f + 0.9f * hash01(seed, i + 520))
            val px = cx + cos(angle) * rx * reach
            val py = cy + sin(angle) * ry * reach + h * 0.9f * k * k
            val side = h * (0.07f + 0.07f * hash01(seed, i + 540)) * (1f - k * 0.6f)
            stroke(rgba(rgb, alpha * (1f - k)), side)
            c.drawLine(px, py, px + cos(angle + 1.9f + k * 4f) * side * 2f, py + sin(angle + 1.9f + k * 4f) * side * 2f, p)
        }
        if (k < 0.35f) {
            stroke(rgba(0xFFFFFF, alpha * (1f - k / 0.35f)), h * 0.05f)
            tmpRect.set(cx - rx * (1f + k), cy - ry * (1f + k), cx + rx * (1f + k), cy + ry * (1f + k))
            c.drawOval(tmpRect, p)
        }
        c.save()
        c.translate(0f, h * 1.6f * k * k)
        string(cx, cy + ry, alpha * (1f - k))
        c.restore()
    }

    private var blastShaders: Array<android.graphics.RadialGradient>? = null

    /** Gradientes de raio 1 (branco quente, fogo, brasa, fumaça), criados uma vez e escalados no canvas. */
    private fun blast(): Array<android.graphics.RadialGradient> = blastShaders ?: arrayOf(
        intArrayOf(0xFFFFFFFF.toInt(), 0xF0FFF3B0.toInt(), 0x00FFC040),
        intArrayOf(0xFFFFE070.toInt(), 0xE0FF7A10.toInt(), 0x00E03000),
        intArrayOf(0xFFFF6A18.toInt(), 0xB0A81C04.toInt(), 0x00400000),
        intArrayOf(0xD0504844.toInt(), 0x90383432.toInt(), 0x00282624)
    ).map { colors ->
        android.graphics.RadialGradient(0f, 0f, 1f, colors, floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
    }.toTypedArray().also { blastShaders = it }

    private fun puff(c: Canvas, kind: Int, x: Float, y: Float, r: Float, alpha: Float) {
        if (alpha <= 0.01f || r <= 0.5f) return
        fill(rgba(0xFFFFFF, alpha))
        p.shader = blast()[kind]
        c.save()
        c.translate(x, y)
        c.scale(r, r)
        c.drawCircle(0f, 0f, 1f, p)
        c.restore()
        p.shader = null
    }

    /**
     * Explosão da palavra: clarão, bola de fogo que esfria, onda de choque, estilhaços e faíscas
     * que caem com a gravidade e fumaça subindo.
     */
    fun drawWordBurst(c: Canvas, x: Float, y: Float, w: Float, h: Float, elapsedMs: Float, seed: Int, density: Float, alpha: Float) {
        if (elapsedMs < 0f || elapsedMs >= BURST_MS || alpha <= 0.01f) return
        val t = elapsedMs / BURST_MS
        val cx = x + w * 0.5f
        val cy = y + h * 0.52f
        val unit = h.coerceAtLeast(12f * density)
        val halfW = (w * 0.5f).coerceAtMost(unit * 2.5f)
        val out = 1f - (1f - (t * 1.9f).coerceAtMost(1f)).let { it * it * it }

        // Fumaça (atrás de tudo): aparece quando o fogo começa a apagar.
        val smokeK = ((t - 0.16f) / 0.84f).coerceIn(0f, 1f)
        if (smokeK > 0f) for (i in 0 until 11) {
            val px = cx + (hash01(seed, i + 300) - 0.5f) * (halfW * 2f + unit) * (0.7f + 0.5f * smokeK)
            val py = cy - unit * (0.1f + 1.5f * smokeK * (0.5f + hash01(seed, i + 320)))
            puff(c, 3, px, py, unit * (0.35f + 0.65f * smokeK), alpha * 0.75f * (1f - smokeK) * (smokeK * 5f).coerceAtMost(1f))
        }
        // Bola de fogo.
        val fire = (1f - t / 0.62f).coerceAtLeast(0f)
        if (fire > 0f) for (i in 0 until 16) {
            val angle = i * 2.3999632f + hash01(seed, i) * 0.7f
            val dist = out * (0.25f + 0.75f * hash01(seed, i + 20))
            val px = cx + cos(angle) * dist * (halfW + unit * 0.55f)
            val py = cy + sin(angle) * dist * unit * 0.95f - unit * 0.35f * t
            val kind = if (t < 0.16f && i % 3 == 0) 0 else if (t < 0.34f) 1 else 2
            puff(c, kind, px, py, unit * (0.32f + 0.55f * hash01(seed, i + 40)) * (0.45f + out * 0.75f), alpha * fire)
        }
        // Clarão inicial.
        val flash = (1f - elapsedMs / 150f).coerceAtLeast(0f)
        puff(c, 0, cx, cy, unit * 1.3f + halfW, alpha * flash)
        // Onda de choque.
        val ring = (elapsedMs / 420f).coerceAtMost(1f)
        if (ring < 1f) {
            val rx = halfW + unit * 2.1f * (1f - (1f - ring) * (1f - ring))
            stroke(rgba(0xFFF1D6, alpha * (1f - ring) * 0.85f), (5f * density) * (1f - ring) + density * 0.5f)
            tmpRect.set(cx - rx, cy - rx * 0.55f, cx + rx, cy + rx * 0.55f)
            c.drawOval(tmpRect, p)
        }
        // Faíscas riscando o ar.
        val sec = elapsedMs / 1000f
        for (i in 0 until 38) {
            val life = 0.45f + hash01(seed, i + 60) * 0.55f
            val k = t / life
            if (k >= 1f) continue
            val angle = hash01(seed, i + 80) * 6.2832f
            val speed = unit * (2.8f + 4.6f * hash01(seed, i + 100))
            val drag = (1f - kotlin.math.exp(-sec * 4f)) / 4f
            val px = cx + cos(angle) * (speed * drag * 1.6f + halfW * out * 0.4f)
            val py = cy + sin(angle) * speed * drag + unit * 1.9f * sec * sec
            val tail = unit * 0.45f * (1f - k)
            val color = if (k < 0.3f) 0xFFF6C8 else if (k < 0.65f) 0xFFA428 else 0xE8440C
            stroke(rgba(color, alpha * (1f - k)), density * (2.2f - 1.4f * k))
            c.drawLine(px, py, px - cos(angle) * tail, py - sin(angle) * tail + unit * 0.12f * k, p)
        }
        // Estilhaços girando.
        for (i in 0 until 10) {
            val angle = -3.1416f * hash01(seed, i + 200)
            val speed = unit * (2.2f + 2.6f * hash01(seed, i + 210))
            val px = cx + cos(angle) * speed * sec * 1.3f
            val py = cy + sin(angle) * speed * sec + unit * 4.2f * sec * sec
            val side = unit * (0.06f + 0.08f * hash01(seed, i + 220))
            fill(rgba(if (i % 3 == 0) 0xFF8A20 else 0x2A2220, alpha * (1f - t)))
            c.save()
            c.rotate(sec * 720f * (hash01(seed, i + 230) - 0.5f), px, py)
            c.drawRect(px - side, py - side * 0.6f, px + side, py + side * 0.6f, p)
            c.restore()
        }
        p.shader = null
    }

    // ---------------------------------------------------------------------------------------------
    // Espera: trechos sem canto
    // ---------------------------------------------------------------------------------------------

    /** Versão contida (altura de uma linha): três pontos que se enchem e somem na entrada da letra. */
    fun drawIdleLine(c: Canvas, cx: Float, cy: Float, unit: Float, idle: LyricIdle, positionMs: Long, color: Int, alpha: Float = 1f) {
        val inside = (positionMs - idle.startMs).toFloat()
        val left = (idle.endMs - positionMs).toFloat()
        if (inside < 0f || left <= 0f) return
        val fadeOut = (left / IDLE_EXIT_MS).coerceIn(0f, 1f)
        val a = alpha * (inside / 400f).coerceIn(0f, 1f) * fadeOut
        val progress = (inside / (idle.endMs - idle.startMs)).coerceIn(0f, 1f)
        val close = 1f - fadeOut
        val gap = unit * 0.85f * (1f - close)
        for (i in 0 until 3) {
            val k = (progress * 3f - i).coerceIn(0f, 1f)
            val bounce = sin(positionMs / 260f - i * 0.9f)
            val px = cx + (i - 1) * gap
            val py = cy - bounce * unit * 0.12f * k * (1f - close)
            fill(rgba(color, a * 0.25f))
            c.drawCircle(px, py, unit * 0.2f, p)
            fill(rgba(color, a * (0.35f + 0.65f * k)))
            c.drawCircle(px, py, unit * 0.2f * (0.35f + 0.65f * k) * (1f + 0.12f * bounce), p)
        }
    }

    /** Versão de tela cheia: ondas, anel de contagem, poeira luminosa, que esmaecem na entrada da letra. */
    fun drawIdleStage(c: Canvas, w: Float, h: Float, idle: LyricIdle, positionMs: Long, color: Int, density: Float, alpha: Float = 1f) {
        val inside = (positionMs - idle.startMs).toFloat()
        val left = (idle.endMs - positionMs).toFloat()
        if (inside < 0f || left <= 0f || w <= 1f || h <= 1f) return
        val fadeOut = (left / IDLE_EXIT_MS).coerceIn(0f, 1f)
        val a = alpha * (inside / 600f).coerceIn(0f, 1f) * fadeOut
        val progress = (inside / (idle.endMs - idle.startMs)).coerceIn(0f, 1f)
        val close = 1f - fadeOut
        val cx = w / 2f
        val cy = h / 2f
        val base = min(w, h) * 0.24f * (1f - 0.55f * close)
        val beat = 0.5f + 0.5f * sin(positionMs / 420f)
        // Poeira subindo.
        for (i in 0 until 46) {
            val phase = (positionMs / (5200f + 4200f * hash01(i, 7)) + hash01(i, 11)) % 1f
            val px = w * hash01(i, 13) + sin(positionMs / 900f + i) * 12f * density
            fill(rgba(color, a * 0.55f * sin(phase * 3.1416f)))
            c.drawCircle(px, h * (1f - phase), density * (1f + 2.4f * hash01(i, 17)), p)
        }
        // Ondas saindo do centro.
        for (i in 0 until 4) {
            val k = (positionMs / 2600f + i / 4f) % 1f
            stroke(rgba(color, a * 0.3f * (1f - k)), density * 2f)
            c.drawCircle(cx, cy, base + max(w, h) * 0.4f * k, p)
        }
        // Anel de contagem: os traços acendem até a próxima linha.
        val ticks = 60
        for (i in 0 until ticks) {
            val angle = i * 6.2832f / ticks - 1.5708f
            val lit = i < progress * ticks
            val len = density * (7f + if (lit) 9f * (0.5f + 0.5f * sin(positionMs / 210f + i * 0.55f)) else 0f)
            stroke(rgba(color, a * if (lit) 0.95f else 0.2f), density * 3f)
            c.drawLine(cx + cos(angle) * base, cy + sin(angle) * base,
                cx + cos(angle) * (base + len), cy + sin(angle) * (base + len), p)
        }
        fill(rgba(color, a * 0.1f))
        c.drawCircle(cx, cy, base * (0.72f + 0.1f * beat), p)
        for (i in 0 until 3) {
            val bounce = sin(positionMs / 260f - i * 0.9f)
            fill(rgba(color, a * (0.6f + 0.4f * bounce.coerceAtLeast(0f))))
            c.drawCircle(cx + (i - 1) * base * 0.34f * (1f - close), cy - bounce * base * 0.08f, base * 0.085f, p)
        }
        p.shader = null
    }

    // ---------------------------------------------------------------------------------------------
    // Efeitos de LINHA INTEIRA
    // ---------------------------------------------------------------------------------------------

    /**
     * Desenha o efeito de linha na área (0,0)-(w,h) do [c]. [tMs] = ms desde que a linha começou
     * (ou desde que o efeito entrou na tela). [alpha] multiplica tudo (fade externo).
     */
    fun drawStage(
        c: Canvas,
        effect: LyricStageEffect,
        w: Float,
        h: Float,
        tMs: Long,
        seed: Int,
        density: Float,
        alpha: Float = 1f,
        stageDurationMs: Long = 0L
    ) {
        if (w <= 1f || h <= 1f || alpha <= 0.01f) return
        val resolved = if (effect == LyricStageEffect.MIX) {
            when (abs(seed) % 8) {
                0 -> LyricStageEffect.FIREWORKS
                1 -> LyricStageEffect.FIRE
                2 -> LyricStageEffect.TRAILS
                3 -> LyricStageEffect.SPARKS
                4 -> LyricStageEffect.RAIN
                5 -> LyricStageEffect.SNOW
                6 -> LyricStageEffect.PETALS
                else -> LyricStageEffect.CELESTIAL
            }
        } else effect
        // {brk}: o impacto tem que ser seco, sem aparecer devagar.
        val fadeIn = if (resolved == LyricStageEffect.CRACKED || resolved == LyricStageEffect.BROKEN_GLITCH) 1f
        else smooth(tMs / 320f)
        val a = alpha * fadeIn
        val t = tMs.toFloat()
        when (resolved) {
            LyricStageEffect.FIREWORKS -> fireworks(c, w, h, t, seed, density, a)
            LyricStageEffect.FIRE -> fireWall(c, w, h, t, seed, density, a)
            LyricStageEffect.TRAILS -> lightTrails(c, w, h, t, seed, density, a)
            LyricStageEffect.SPARKS -> sparkles(c, w, h, t, seed, density, a)
            LyricStageEffect.RAIN -> rain(c, w, h, t, seed, density, a)
            LyricStageEffect.SNOW -> snow(c, w, h, t, seed, density, a)
            LyricStageEffect.PETALS -> petals(c, w, h, t, seed, density, a)
            LyricStageEffect.CRACKED -> brokenScreen(c, w, h, t, seed, density, a)
            LyricStageEffect.CELESTIAL -> celestial(c, w, h, t, seed, density, a)
            LyricStageEffect.GLITCH -> glitch(c, w, h, t, seed, density, a)
            LyricStageEffect.BROKEN_GLITCH -> brokenGlitch(c, w, h, t, seed, density, a)
            LyricStageEffect.DANDELION -> dandelions(c, w, h, t, seed, density, a, stageDurationMs)
            else -> Unit
        }
        p.shader = null
    }

    // ---------------------------------------------------------------------------------------------
    // {glc} Glitch
    // ---------------------------------------------------------------------------------------------

    private var scanShader: BitmapShader? = null
    private var scanPitch = -1

    /** Textura 1×N repetida (1 linha escura + linhas vazias): scanlines de CRT numa só chamada de desenho. */
    private fun scanlineShader(d: Float): BitmapShader {
        val pitch = (3f * d).roundToInt().coerceAtLeast(3)
        var sh = scanShader
        if (sh == null || scanPitch != pitch) {
            val bmp = Bitmap.createBitmap(1, pitch, Bitmap.Config.ARGB_8888)
            bmp.setPixel(0, 0, 0xFF000000.toInt())
            sh = BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
            scanShader = sh
            scanPitch = pitch
        }
        return sh
    }

    /**
     * Envelope (0..1) das rajadas de glitch: no máximo uma rajada curta por janela de ~1,1 s, em
     * instantes pseudoaleatórios, e algumas janelas ficam calmas. Entre as rajadas só sobra um
     * chiado leve, então não há strobe contínuo.
     */
    private fun glitchBurst(t: Float, seed: Int): Float {
        if (t < 0f) return 0f
        val slot = (t / 1100f).toInt()
        if (hash01(seed, slot * 7 + 3) < 0.22f) return 0f
        val within = t - slot * 1100f
        val start = hash01(seed, slot * 7 + 1) * 560f
        val len = 150f + hash01(seed, slot * 7 + 2) * 400f
        val k = (within - start) / len
        if (k <= 0f || k >= 1f) return 0f
        return sin(k * 3.1415927f)
    }

    /**
     * Interferência digital: scanlines de CRT, faixa de tracking de VHS, blocos de compressão
     * corrompidos, fatias com divisão RGB (ciano/magenta) deslocadas e chuvisco. O quadro "congela"
     * a ~24 fps (cada quadro é determinístico), como um sinal ruim de verdade.
     * [power] escala tudo (0..~1,3); [boost] força uma rajada (usado na entrada do {bkg}).
     */
    private fun glitch(
        c: Canvas, w: Float, h: Float, t: Float, seed: Int, d: Float, a: Float,
        power: Float = 1f, boost: Float = 0f
    ) {
        val burst = max(glitchBurst(t, seed), boost.coerceIn(0f, 1f))
        val level = (0.20f + 0.80f * burst) * power
        if (level <= 0.01f) return
        val frame = (t / 42f).toInt()
        val fs = seed + frame * 7919

        // 1) scanlines de CRT, rolando devagar
        val pitch = (3f * d).roundToInt().coerceAtLeast(3).toFloat()
        p.style = Paint.Style.FILL
        p.shader = scanlineShader(d)
        p.color = Color.argb((255f * (0.05f + 0.10f * level) * a).toInt().coerceIn(0, 255), 0, 0, 0)
        c.save()
        c.translate(0f, (t / 55f) % pitch)
        c.drawRect(0f, -pitch, w, h, p)
        c.restore()
        p.shader = null

        // 2) faixa de tracking descendo, com chuvisco na borda de baixo
        val bandH = h * 0.14f
        val bandY = ((t * 0.32f) % (h + bandH)) - bandH
        fill(rgba(0xFFFFFF, a * 0.035f * level))
        c.drawRect(0f, bandY, w, bandY + bandH, p)
        val dashes = (6 + 26 * level).toInt()
        for (i in 0 until dashes) {
            val x = hash01(fs, 100 + i) * w
            val len = (6f + hash01(fs, 200 + i) * 50f) * d
            val y = bandY + bandH - hash01(fs, 300 + i) * 18f * d
            fill(rgba(0xFFFFFF, a * (0.18f + 0.30f * hash01(fs, 350 + i)) * level))
            c.drawRect(x, y, x + len, y + 1.2f * d, p)
        }

        // 3) blocos de compressão corrompidos (presos a uma grade, como macroblocos)
        val cell = 14f * d
        val blocks = (2 + 12 * level).toInt()
        for (i in 0 until blocks) {
            val bx = (hash01(fs, 400 + i) * w / cell).toInt() * cell
            val by = (hash01(fs, 410 + i) * h / cell).toInt() * cell
            val bw = cell * (1 + (hash01(fs, 420 + i) * 4f).toInt())
            val bh = cell * (1 + (hash01(fs, 430 + i) * 2f).toInt())
            val pick = hash01(fs, 440 + i)
            val col = when {
                pick < 0.40f -> 0x00EFFF
                pick < 0.75f -> 0xFF31A8
                pick < 0.90f -> 0xFFFFFF
                else -> 0x000000
            }
            fill(rgba(col, a * (0.12f + 0.30f * hash01(fs, 450 + i)) * level))
            c.drawRect(bx, by, bx + bw, by + bh, p)
        }

        // 4) fatias deslocadas com divisão RGB: um canal vai para cada lado
        val slices = (2 + 8 * level).toInt()
        for (i in 0 until slices) {
            val y = (hash01(fs, 10 + i * 5) * h / (2f * d)).toInt() * 2f * d
            val sh = (2f + hash01(fs, 11 + i * 5) * (10f + 36f * level)) * d
            val maxShift = w * (0.012f + 0.16f * level)
            val shift = (hash01(fs, 12 + i * 5) - 0.5f) * 2f * maxShift
            val x0 = w * hash01(fs, 13 + i * 5) * 0.5f
            val x1 = x0 + w * (0.30f + 0.70f * hash01(fs, 14 + i * 5))
            val al = a * (0.16f + 0.34f * hash01(fs, 15 + i * 5)) * (0.5f + 0.5f * level)
            fill(rgba(0x00EFFF, al))
            c.drawRect(x0 + shift, y, x1 + shift, y + sh, p)
            fill(rgba(0xFF31A8, al))
            c.drawRect(x0 - shift * 0.6f, y + sh * 0.15f, x1 - shift * 0.6f, y + sh, p)
            fill(rgba(0xFFFFFF, al * 0.9f))
            val core = (x1 - x0) * (0.25f + 0.50f * hash01(fs, 16 + i * 5))
            c.drawRect(x0 + shift * 0.2f, y + sh * 0.38f, x0 + shift * 0.2f + core, y + sh * 0.62f, p)
        }

        // 5) chuvisco: pontinhos brancos, só nas rajadas
        val specks = (40f * burst * power).toInt()
        for (i in 0 until specks) {
            val x = hash01(fs, 600 + i) * w
            val y = hash01(fs, 650 + i) * h
            val sz = (1f + 1.6f * hash01(fs, 700 + i)) * d
            fill(rgba(0xFFFFFF, a * (0.25f + 0.35f * hash01(fs, 750 + i))))
            c.drawRect(x, y, x + sz, y + sz, p)
        }

        // 6) clarão discreto, só no pico de uma rajada (sem piscar continuamente)
        if (burst > 0.85f && hash01(fs, 991) > 0.70f) {
            fill(rgba(0xFFFFFF, a * 0.07f * level))
            c.drawRect(0f, 0f, w, h, p)
        }
    }

    // ---------------------------------------------------------------------------------------------
    // {bkg} Tela quebrada + glitch
    // ---------------------------------------------------------------------------------------------

    /**
     * A tela quebra de imediato ([brokenScreen]) e, [BROKEN_GLITCH_DELAY_MS] depois, o glitch aparece
     * por cima das rachaduras: entra com uma rajada forte, o vidro treme e as rachaduras ganham
     * divisão RGB durante as rajadas.
     */
    private fun brokenGlitch(c: Canvas, w: Float, h: Float, t: Float, seed: Int, d: Float, a: Float) {
        val gt = t - BROKEN_GLITCH_DELAY_MS
        if (gt <= 0f) {
            brokenScreen(c, w, h, t, seed, d, a)
            return
        }
        val ramp = smooth(gt / 350f)
        val onset = (1f - gt / 700f).coerceIn(0f, 1f)
        val power = ramp * (0.85f + 0.50f * onset)
        val burst = max(glitchBurst(gt, seed), onset)
        val frame = (gt / 42f).toInt()
        val jitter = burst * (hash01(seed + frame * 7919, 77) - 0.5f) * 10f * d
        c.save()
        c.translate(jitter, 0f)
        brokenScreen(c, w, h, t, seed, d, a, split = power * (0.35f + 0.65f * burst))
        c.restore()
        glitch(c, w, h, gt, seed, d, a, power = power, boost = onset)
    }

    /** Foguetes sobem deixando rastro e explodem em dois anéis de faíscas com rastro e gravidade. */
    private fun fireworks(c: Canvas, w: Float, h: Float, t: Float, seed: Int, d: Float, a: Float) {
        val slots = 4
        for (s in 0 until slots) {
            val cycle = 1750f + hash01(seed, s * 7) * 650f
            val shifted = t + hash01(seed, s * 11 + 1) * cycle
            val n = (shifted / cycle).toInt()
            val local = shifted - n * cycle
            val cx = w * (0.13f + 0.74f * hash01(seed + n * 31, s * 13 + 2))
            val cy = h * (0.14f + 0.38f * hash01(seed + n * 17, s * 13 + 3))
            val baseHue = hash01(seed + n * 5, s * 3 + 9) * 360f
            val launch = 520f
            if (local < launch) {
                val k = local / launch
                val e = 1f - (1f - k) * (1f - k)
                val x = cx + sin(k * 7f + s) * 5f * d * (1f - k)
                val y = h + (cy - h) * e
                for (i in 0..9) {
                    val kk = (k - i * 0.03f).coerceAtLeast(0f)
                    val ee = 1f - (1f - kk) * (1f - kk)
                    val tx = cx + sin(kk * 7f + s) * 5f * d * (1f - kk)
                    val ty = h + (cy - h) * ee
                    fill(rgba(0xFFD9A0, a * (1f - i / 10f) * 0.75f))
                    c.drawCircle(tx, ty, (2.1f - i * 0.15f).coerceAtLeast(0.6f) * d, p)
                }
                fill(rgba(0xFFFFFF, a))
                c.drawCircle(x, y, 2.4f * d, p)
            } else {
                val bt = local - launch
                val life = 1250f
                if (bt >= life) continue
                val tau = bt / 1000f
                // clarão do estouro
                if (bt < 170f) {
                    val fk = bt / 170f
                    fill(rgba(0xFFFFFF, a * (1f - fk) * 0.55f))
                    c.drawCircle(cx, cy, (10f + 46f * fk) * d, p)
                    fill(hue(baseHue, 0.5f, 1f, a * (1f - fk) * 0.35f))
                    c.drawCircle(cx, cy, (18f + 72f * fk) * d, p)
                }
                val lifeK = bt / life
                val fade = (1f - lifeK).let { it * it }
                val grav = 210f * d
                for (ring in 0..1) {
                    val cnt = if (ring == 0) 30 else 18
                    val speed = if (ring == 0) 205f else 118f
                    val col0 = if (ring == 0) baseHue else baseHue + 150f
                    for (i in 0 until cnt) {
                        val ang = i * (2f * Math.PI.toFloat() / cnt) + hash01(seed + n, i + ring * 50) * 0.35f
                        val v = speed * (0.82f + 0.36f * hash01(seed + n * 3, i * 2 + ring * 90)) * d
                        val drag = 2.4f
                        val d1 = v * (1f - exp(-drag * tau)) / drag
                        val tp = (tau - 0.05f).coerceAtLeast(0f)
                        val d0 = v * (1f - exp(-drag * tp)) / drag
                        val x1 = cx + cos(ang) * d1
                        val y1 = cy + sin(ang) * d1 + 0.5f * grav * tau * tau
                        val x0 = cx + cos(ang) * d0
                        val y0 = cy + sin(ang) * d0 + 0.5f * grav * tp * tp
                        val twinkle = 0.75f + 0.25f * sin(bt / 45f + i * 1.7f)
                        val col = hue(col0 + i * 5f, 0.8f, 1f, a * fade * twinkle)
                        stroke(col, (2.4f - 1.4f * lifeK) * d)
                        c.drawLine(x0, y0, x1, y1, p)
                        fill(rgba(0xFFFFFF, a * fade * twinkle * 0.9f))
                        c.drawCircle(x1, y1, (1.5f - 0.7f * lifeK) * d, p)
                    }
                }
            }
        }
    }

    /** Muro de chamas na base da área, com brilho, três camadas de línguas e brasas subindo. */
    private fun fireWall(c: Canvas, w: Float, h: Float, t: Float, seed: Int, d: Float, a: Float) {
        // Em tela cheia (Letras Expressivas) as chamas ficam limitadas a uma faixa na base.
        val fh = min(h, 340f * d)
        if (fireGlow == null || fireGlowH != h) {
            fireGlowH = h
            fireGlow = LinearGradient(
                0f, h, 0f, h - fh * 0.75f,
                intArrayOf(0x88FF5A14.toInt(), 0x33FF3A10, 0x00FF3A10),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        p.style = Paint.Style.FILL
        p.color = Color.argb((255 * a).toInt().coerceIn(0, 255), 255, 255, 255)
        p.shader = fireGlow
        c.drawRect(0f, h - fh * 0.75f, w, h, p)
        p.shader = null

        val n = (w / (34f * d)).toInt().coerceIn(7, 16)
        val slot = w / n
        val layers = intArrayOf(0xFFD9230F.toInt(), 0xFFFF7A1A.toInt(), 0xFFFFD34D.toInt())
        val layerAlpha = floatArrayOf(0.62f, 0.74f, 0.88f)
        for (layer in 0..2) {
            for (i in 0 until n) {
                val hs = hash01(seed, i * 5 + 1)
                val bx = slot * (i + 0.5f) + (hash01(seed, i * 5 + 2) - 0.5f) * slot * 0.5f
                val flick = 0.68f + 0.22f * sin(t / (90f + hs * 70f) + hs * 12f) + 0.10f * sin(t / 41f + i * 2.3f)
                val tall = fh * (0.34f + 0.34f * hash01(seed, i * 5 + 3)) * flick * (1f - layer * 0.26f)
                val bw = slot * (1.45f - layer * 0.32f)
                val sway = sin(t / 240f + i * 1.7f + hs * 6f) * bw * 0.30f
                val baseY = h + 3f * d
                val tipX = bx + sway
                val tipY = h - tall
                path.reset()
                path.moveTo(bx - bw * 0.5f, baseY)
                path.cubicTo(
                    bx - bw * 0.62f, h - tall * 0.38f,
                    tipX - bw * 0.14f, h - tall * 0.72f,
                    tipX, tipY
                )
                path.cubicTo(
                    tipX + bw * 0.14f, h - tall * 0.66f,
                    bx + bw * 0.62f, h - tall * 0.32f,
                    bx + bw * 0.5f, baseY
                )
                path.close()
                fill(rgba(layers[layer], a * layerAlpha[layer]))
                c.drawPath(path, p)
            }
        }
        // brasas
        for (j in 0 until 24) {
            val per = 1500f + hash01(seed, j * 3 + 40) * 1700f
            val ph = ((t / per) + hash01(seed, j * 3 + 41)) % 1f
            val x = w * hash01(seed, j * 3 + 42) + sin(ph * 9f + j) * 14f * d
            val y = h - ph * fh * (0.95f + 0.6f * hash01(seed, j * 3 + 43))
            val r = (1.1f + 1.6f * hash01(seed, j * 3 + 44)) * d * (1f - ph * 0.5f)
            val tw = 0.65f + 0.35f * sin(t / 70f + j * 1.9f)
            fill(rgba(0xFFB347, a * (1f - ph) * tw))
            c.drawCircle(x, y, r, p)
            fill(rgba(0xFF8A1F, a * (1f - ph) * tw * 0.28f))
            c.drawCircle(x, y, r * 2.6f, p)
        }
    }

    /** Orbes neon que desenham curvas suaves com rabos longos e afilados. */
    private fun lightTrails(c: Canvas, w: Float, h: Float, t: Float, seed: Int, d: Float, a: Float) {
        val orbs = 7
        val seg = 28
        val dt = 24f
        for (i in 0 until orbs) {
            val sp = 0.00046f + hash01(seed, i * 9) * 0.00042f
            val ph1 = hash01(seed, i * 9 + 1) * 6.283f
            val ph2 = hash01(seed, i * 9 + 2) * 6.283f
            val fx = 0.9f + hash01(seed, i * 9 + 3) * 0.5f
            val fy = 1.15f + hash01(seed, i * 9 + 4) * 0.7f
            val ax = 0.30f + 0.17f * hash01(seed, i * 9 + 5)
            val ay = 0.26f + 0.16f * hash01(seed, i * 9 + 6)
            val hu = hash01(seed, i * 9 + 7) * 360f + t / 40f
            var prevX = trailX(t, w, ax, sp, fx, ph1, ph2)
            var prevY = trailY(t, h, ay, sp, fy, ph1, ph2)
            val headX = prevX
            val headY = prevY
            val baseCol = hue(hu, 0.62f, 1f, 1f)
            for (k in 1..seg) {
                val tt = t - k * dt
                val x = trailX(tt, w, ax, sp, fx, ph1, ph2)
                val y = trailY(tt, h, ay, sp, fy, ph1, ph2)
                val f = 1f - k / seg.toFloat()
                stroke(
                    rgba(baseCol, a * f * f * 0.85f),
                    (0.8f + 5.2f * f) * d
                )
                c.drawLine(prevX, prevY, x, y, p)
                prevX = x
                prevY = y
            }
            fill(rgba(baseCol, a * 0.20f))
            c.drawCircle(headX, headY, 13f * d, p)
            fill(rgba(baseCol, a * 0.5f))
            c.drawCircle(headX, headY, 6f * d, p)
            fill(rgba(0xFFFFFF, a * 0.95f))
            c.drawCircle(headX, headY, 2.6f * d, p)
        }
    }

    private fun trailX(tt: Float, w: Float, ax: Float, sp: Float, fx: Float, ph1: Float, ph2: Float): Float =
        w * (0.5f + ax * sin(tt * sp * fx + ph1) + 0.08f * sin(tt * sp * 3.1f + ph2))

    private fun trailY(tt: Float, h: Float, ay: Float, sp: Float, fy: Float, ph1: Float, ph2: Float): Float =
        h * (0.5f + ay * sin(tt * sp * fy + ph2) + 0.07f * cos(tt * sp * 2.6f + ph1))

    /** Estrelas de 4 pontas que piscam e sobem devagar, mais poeira dourada. */
    private fun sparkles(c: Canvas, w: Float, h: Float, t: Float, seed: Int, d: Float, a: Float) {
        for (i in 0 until 26) {
            val period = 1500f + hash01(seed, i * 6) * 2000f
            val ph = ((t + hash01(seed, i * 6 + 1) * period) % period) / period
            val tw = sin(ph * Math.PI.toFloat())
            if (tw <= 0.02f) continue
            val x = w * hash01(seed, i * 6 + 2)
            val y = h * hash01(seed, i * 6 + 3) - ph * 20f * d
            val size = (5f + 10f * hash01(seed, i * 6 + 4)) * d * (0.35f + 0.65f * tw)
            val tone = hash01(seed, i * 6 + 5)
            val col = when {
                tone < 0.55f -> 0xFFF2B0
                tone < 0.85f -> 0xFFFFFF
                else -> 0xFFC2E8
            }
            fill(rgba(col, a * 0.16f * tw))
            c.drawCircle(x, y, size * 1.5f, p)
            val thin = size * 0.2f
            path.reset()
            path.moveTo(0f, -size)
            path.lineTo(thin, -thin)
            path.lineTo(size, 0f)
            path.lineTo(thin, thin)
            path.lineTo(0f, size)
            path.lineTo(-thin, thin)
            path.lineTo(-size, 0f)
            path.lineTo(-thin, -thin)
            path.close()
            c.save()
            c.translate(x, y)
            c.rotate(ph * 50f)
            fill(rgba(col, a * (0.55f + 0.45f * tw)))
            c.drawPath(path, p)
            c.restore()
        }
        for (j in 0 until 34) {
            val period = 900f + hash01(seed, j * 4 + 200) * 1500f
            val ph = ((t + hash01(seed, j * 4 + 201) * period) % period) / period
            val tw = sin(ph * Math.PI.toFloat())
            val x = w * hash01(seed, j * 4 + 202)
            val y = h * hash01(seed, j * 4 + 203) - ph * 12f * d
            fill(rgba(0xFFE6A0, a * tw * 0.8f))
            c.drawCircle(x, y, (0.9f + 0.9f * hash01(seed, j)) * d, p)
        }
    }

    /** Chuva inclinada em 3 camadas de profundidade, com respingos (ondulações) perto da base. */
    private fun rain(c: Canvas, w: Float, h: Float, t: Float, seed: Int, d: Float, a: Float) {
        val n = (w / (6f * d)).toInt().coerceIn(45, 130)
        val wind = 0.20f
        for (i in 0 until n) {
            val layer = i % 3
            val r1 = hash01(seed, i * 5)
            val r2 = hash01(seed, i * 5 + 1)
            val r3 = hash01(seed, i * 5 + 2)
            val len = (11f + 9f * layer + 8f * r3) * d
            val cycle = h + len * 2f
            val speed = (0.55f + 0.30f * layer + 0.25f * r1) * h * 0.0010f   // px por ms
            val y = ((t * speed + r2 * cycle) % cycle) - len
            val x0 = w * r1 + r3 * 40f * d
            val x = (((x0 + y * wind) % w) + w) % w
            stroke(rgba(0xCDE3FF, a * (0.20f + 0.15f * layer)), (0.7f + 0.55f * layer) * d)
            c.drawLine(x - len * wind, y - len, x, y, p)
        }
        // ondulações onde as gotas batem
        for (j in 0 until 16) {
            val per = 650f + hash01(seed, j * 3 + 500) * 600f
            val ph = ((t / per) + hash01(seed, j * 3 + 501)) % 1f
            val x = w * hash01(seed, j * 3 + 502)
            val y = h - (5f + hash01(seed, j * 3 + 503) * 0.10f * h / d) * d
            val rx = (3f + 13f * ph) * d
            val ry = rx * 0.30f
            stroke(rgba(0xDCEBFF, a * (1f - ph) * 0.5f), 1.1f * d)
            tmpRect.set(x - rx, y - ry, x + rx, y + ry)
            c.drawOval(tmpRect, p)
        }
    }

    /** Neve: flocos macios com halo, balanço lateral, 3 camadas; os maiores viram cristais girando. */
    private fun snow(c: Canvas, w: Float, h: Float, t: Float, seed: Int, d: Float, a: Float) {
        val n = (w / (7f * d)).toInt().coerceIn(40, 95)
        for (i in 0 until n) {
            val layer = i % 3
            val r1 = hash01(seed, i * 6)
            val r2 = hash01(seed, i * 6 + 1)
            val r3 = hash01(seed, i * 6 + 2)
            val size = (1.3f + 1.4f * layer + 1.4f * r3) * d
            val cycle = h + 24f * d
            val speed = (22f + 20f * layer + 14f * r2) * d / 1000f
            val y = ((t * speed + r1 * cycle) % cycle) - 12f * d
            val sway = sin(t / (900f + 500f * r2) + i * 1.3f) * (12f + 10f * layer) * d
            val x = ((w * r1 * 1.37f % w + sway) % w + w) % w
            val al = a * (0.50f + 0.12f * layer)
            fill(rgba(0xEAF4FF, al * 0.14f))
            c.drawCircle(x, y, size * 2.3f, p)
            if (layer == 2 && size > 3.4f * d) {
                val rot = t / 1800f + i
                stroke(rgba(0xFFFFFF, al), 1.1f * d)
                for (k in 0 until 3) {
                    val ang = rot + k * (Math.PI.toFloat() / 3f)
                    val dx = cos(ang) * size * 1.9f
                    val dy = sin(ang) * size * 1.9f
                    c.drawLine(x - dx, y - dy, x + dx, y + dy, p)
                }
                fill(rgba(0xFFFFFF, al))
                c.drawCircle(x, y, size * 0.45f, p)
            } else {
                fill(rgba(0xFFFFFF, al))
                c.drawCircle(x, y, size, p)
            }
        }
    }

    private val petalPath = Path().apply {
        moveTo(0f, -1f)
        cubicTo(0.55f, -1.05f, 1.0f, -0.2f, 0.25f, 0.95f)
        quadTo(0f, 1.12f, -0.25f, 0.95f)
        cubicTo(-1.0f, -0.2f, -0.55f, -1.05f, 0f, -1f)
        close()
    }

    /** Pétalas levadas pelo vento: derivam na diagonal, balançam, giram e "viram" (achatam) em 3D. */
    private fun petals(c: Canvas, w: Float, h: Float, t: Float, seed: Int, d: Float, a: Float) {
        // rajadas de vento (arcos finos atravessando a tela)
        for (k in 0 until 4) {
            val per = 2600f + hash01(seed, k * 9 + 700) * 1800f
            val ph = ((t / per) + hash01(seed, k * 9 + 701)) % 1f
            val y = h * (0.15f + 0.7f * hash01(seed, k * 9 + 702))
            val x = -w * 0.3f + ph * w * 1.6f
            val len = w * 0.32f
            val fade = sin(ph * Math.PI.toFloat())
            path.reset()
            path.moveTo(x, y)
            path.quadTo(x + len * 0.5f, y - 16f * d, x + len, y + 4f * d)
            stroke(rgba(0xFFFFFF, a * 0.10f * fade), 1.4f * d)
            c.drawPath(path, p)
        }
        val cols = intArrayOf(0xFFB7C5, 0xFFD1DC, 0xFF9DB4, 0xFFE4EC, 0xF7A8BE)
        val n = 30
        val mx = 24f * d
        for (i in 0 until n) {
            val r1 = hash01(seed, i * 7)
            val r2 = hash01(seed, i * 7 + 1)
            val r3 = hash01(seed, i * 7 + 2)
            val r4 = hash01(seed, i * 7 + 3)
            val r5 = hash01(seed, i * 7 + 4)
            val size = (6f + 7f * r3) * d
            val cw = w + 2f * mx
            val ch = h + 2f * mx
            val vx = (60f + 90f * r4) * d / 1000f
            val vy = (26f + 40f * r5) * d / 1000f
            val x = ((r1 * cw + t * vx) % cw) - mx
            val y = ((r2 * ch + t * vy) % ch) - mx + sin(t / (700f + 500f * r5) + i * 1.9f) * 20f * d
            val rot = t / (650f + 700f * r4) + r1 * 6.283f
            val flip = 0.35f + 0.65f * abs(cos(t / (380f + 280f * r3) + i * 2.3f))
            val col = cols[i % cols.size]
            c.save()
            c.translate(x, y)
            c.rotate(Math.toDegrees(rot.toDouble()).toFloat())
            c.scale(size * 0.62f, size * flip)
            fill(rgba(col, a * 0.88f))
            c.drawPath(petalPath, p)
            // nervura central
            stroke(rgba(0xFFFFFF, a * 0.30f), 0.12f)
            c.drawLine(0f, -0.7f, 0f, 0.8f, p)
            c.restore()
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Efeitos de PALAVRA: {ble} sangrar e {bur} queimar
    // ---------------------------------------------------------------------------------------------

    companion object {
        const val BURST_MS = 1300f
        const val MELT_MS = 2800f
        const val BALLOON_MS = 3200f
        const val BLEED_MS = 1800L
        const val BURN_MS = 1600L
        /** Tempo até a geada de {frz} assentar; depois a palavra fica congelada (quadro parado). */
        const val FREEZE_MS = 1500L
        /** Duração do glitch de {bug}; depois disso a palavra volta ao normal. */
        const val GLITCH_MS = 2400L
        /** Duração da água de {wat} (entra, escorre e vai diminuindo até secar). */
        const val WATER_MS = 3600L
    }

    /**
     * Sangrar: poça escura na base da palavra, respingos no começo e gotas que escorrem com a
     * cabeça arredondada, caem e somem. [l,t,r,b] = caixa do texto (topo do ascent até o descent).
     */
    fun drawBleed(
        c: Canvas,
        l: Float, t: Float, r: Float, b: Float,
        elapsedMs: Float,
        seed: Int,
        density: Float,
        alpha: Float = 1f
    ) {
        if (elapsedMs < 0f || elapsedMs >= BLEED_MS || alpha <= 0.01f) return
        val d = density
        val bw = (r - l).coerceAtLeast(8f * d)
        val bh = (b - t).coerceAtLeast(8f * d)
        val env = if (elapsedMs > 1400f) 1f - (elapsedMs - 1400f) / 400f else 1f
        val a = alpha * env.coerceIn(0f, 1f)
        val baseY = t + bh * 0.80f

        // poça fina escorrendo pela base
        stroke(rgba(0x7A0A12, a * 0.55f * smooth(elapsedMs / 220f)), 3.4f * d)
        c.drawLine(l + bw * 0.04f, baseY, r - bw * 0.04f, baseY, p)

        // respingos
        if (elapsedMs < 520f) {
            val k = elapsedMs / 520f
            for (i in 0 until 9) {
                val ang = hash01(seed, i * 3) * 6.283f
                val dist = (bh * 0.55f + 22f * d * hash01(seed, i * 3 + 1)) * (1f - (1f - k) * (1f - k))
                val x = (l + r) / 2f + cos(ang) * dist * (bw / bh).coerceIn(0.6f, 2.4f)
                val y = (t + b) / 2f + sin(ang) * dist * 0.75f
                fill(rgba(0xB3101E, a * (1f - k) * 0.9f))
                c.drawCircle(x, y, (1.2f + 2.4f * hash01(seed, i * 3 + 2)) * d * (1f - k * 0.4f), p)
            }
        }

        val n = (bw / (15f * d)).toInt().coerceIn(3, 10)
        for (i in 0 until n) {
            val x = l + bw * (0.06f + 0.88f * ((i + hash01(seed, i * 7) * 0.7f) / n.toFloat()).coerceIn(0f, 1f))
            val delay = hash01(seed, i * 7 + 1) * 330f
            val tt = elapsedMs - delay
            if (tt <= 0f) continue
            val wd = (2.0f + 2.1f * hash01(seed, i * 7 + 2)) * d
            val maxLen = bh * (0.45f + 0.95f * hash01(seed, i * 7 + 3))
            val grow = smooth(tt / (700f + 500f * hash01(seed, i * 7 + 4)))
            // depois do tempo de crescimento a cabeça se solta e cai acelerando
            val fallStart = 1050f + 200f * hash01(seed, i * 7 + 5)
            var len = maxLen * grow
            var headDrop = 0f
            var dropA = 1f
            if (tt > fallStart) {
                val fk = (tt - fallStart) / 420f
                headDrop = fk * fk * bh * 1.1f
                dropA = (1f - fk).coerceIn(0f, 1f)
            }
            val headY = baseY + len + headDrop
            // corpo da gota (afina para cima)
            val bodyA = a * (if (tt > fallStart) dropA else 1f)
            stroke(rgba(0x8E0C17, bodyA * 0.95f), wd * 0.8f)
            c.drawLine(x, baseY, x, headY - wd * 0.6f, p)
            stroke(rgba(0xC4162A, bodyA * 0.55f), wd * 0.38f)
            c.drawLine(x - wd * 0.15f, baseY, x - wd * 0.15f, headY - wd * 0.9f, p)
            // cabeça arredondada + brilho
            fill(rgba(0xB3101E, bodyA))
            c.drawCircle(x, headY, wd * 0.95f, p)
            fill(rgba(0xFFB3BA, bodyA * 0.55f))
            c.drawCircle(x - wd * 0.3f, headY - wd * 0.35f, wd * 0.28f, p)
        }
        p.shader = null
    }

    /**
     * Queimar: halo quente, línguas de fogo em 3 camadas subindo da base da palavra e brasas.
     */
    fun drawBurn(
        c: Canvas,
        l: Float, t: Float, r: Float, b: Float,
        elapsedMs: Float,
        seed: Int,
        density: Float,
        alpha: Float = 1f
    ) {
        if (elapsedMs < 0f || elapsedMs >= BURN_MS || alpha <= 0.01f) return
        val d = density
        val bw = (r - l).coerceAtLeast(8f * d)
        val bh = (b - t).coerceAtLeast(8f * d)
        val env = smooth(elapsedMs / 180f) * (if (elapsedMs > 1100f) 1f - (elapsedMs - 1100f) / 500f else 1f)
        val a = alpha * env.coerceIn(0f, 1f)
        if (a <= 0.01f) return
        val cx = (l + r) / 2f
        val cy = (t + b) / 2f

        // halo quente (3 elipses translúcidas = brilho macio sem shader por quadro)
        for (i in 0..2) {
            val g = 1f + i * 0.34f
            tmpRect.set(cx - bw * 0.62f * g, cy - bh * 0.78f * g, cx + bw * 0.62f * g, cy + bh * 0.72f * g)
            fill(rgba(0xFF6A00, a * (0.13f - i * 0.035f)))
            c.drawOval(tmpRect, p)
        }

        val n = (bw / (11f * d)).toInt().coerceIn(4, 18)
        val slot = bw / n
        val baseY = t + bh * 0.86f
        val cols = intArrayOf(0xFFD9230F.toInt(), 0xFFFF7A1A.toInt(), 0xFFFFD34D.toInt())
        val la = floatArrayOf(0.60f, 0.72f, 0.82f)
        for (layer in 0..2) {
            for (i in 0 until n) {
                val hs = hash01(seed, i * 5 + 11)
                val bx = l + slot * (i + 0.5f)
                val flick = 0.70f + 0.22f * sin(elapsedMs / (80f + hs * 60f) + hs * 9f) + 0.1f * sin(elapsedMs / 37f + i * 2.1f)
                val tall = bh * (0.62f + 0.62f * hash01(seed, i * 5 + 12)) * flick * (1f - layer * 0.27f) * env
                val fw = slot * (1.7f - layer * 0.38f)
                val sway = sin(elapsedMs / 200f + i * 1.9f) * fw * 0.30f
                val tipX = bx + sway
                val tipY = baseY - tall
                path.reset()
                path.moveTo(bx - fw * 0.5f, baseY)
                path.cubicTo(bx - fw * 0.6f, baseY - tall * 0.4f, tipX - fw * 0.13f, baseY - tall * 0.74f, tipX, tipY)
                path.cubicTo(tipX + fw * 0.13f, baseY - tall * 0.68f, bx + fw * 0.6f, baseY - tall * 0.34f, bx + fw * 0.5f, baseY)
                path.close()
                fill(rgba(cols[layer], a * la[layer]))
                c.drawPath(path, p)
            }
        }
        // brasas subindo
        for (j in 0 until 11) {
            val per = 700f + hash01(seed, j * 3 + 60) * 700f
            val ph = ((elapsedMs / per) + hash01(seed, j * 3 + 61)) % 1f
            val x = l + bw * hash01(seed, j * 3 + 62) + sin(ph * 8f + j) * 6f * d
            val y = baseY - ph * bh * (1.0f + 0.9f * hash01(seed, j * 3 + 63))
            val tw = 0.6f + 0.4f * sin(elapsedMs / 60f + j * 1.7f)
            fill(rgba(0xFFB347, a * (1f - ph) * tw))
            c.drawCircle(x, y, (1.0f + 1.3f * hash01(seed, j * 3 + 64)) * d * (1f - ph * 0.5f), p)
        }
        p.shader = null
    }


    /**
     * Congelar: a palavra ESFRIA e vira gelo (contraste de propósito com o [drawBurn]: frio × quente).
     * Uma frente de geada varre a palavra da esquerda para a direita deixando um véu azul-claro
     * translúcido; cristais de gelo nascem no topo, pingentes pendem da base e faíscas de cristal
     * brilham. Depois de [FREEZE_MS] o quadro fica parado — a palavra segue congelada até o fim da linha.
     */
    fun drawFreeze(
        c: Canvas,
        l: Float, t: Float, r: Float, b: Float,
        elapsedMs: Float,
        seed: Int,
        density: Float,
        alpha: Float = 1f
    ) {
        if (elapsedMs < 0f || alpha <= 0.01f) return
        val d = density
        val bw = (r - l).coerceAtLeast(8f * d)
        val bh = (b - t).coerceAtLeast(8f * d)
        val el = min(elapsedMs, FREEZE_MS.toFloat())
        val a = alpha * smooth(el / 160f).coerceIn(0f, 1f)
        if (a <= 0.01f) return
        val g = easeOut3(min(el, 1000f) / 1000f)
        val sweepX = l + bw * 1.3f * g
        val cx = (l + r) / 2f
        val cy = (t + b) / 2f
        val baseY = t + bh * 0.86f
        val topY = t + bh * 0.14f
        val reach = bw * 0.3f + 8f * d

        // aura fria (3 elipses translúcidas, como o halo quente do queimar)
        for (i in 0..2) {
            val gg = 1f + i * 0.34f
            tmpRect.set(cx - bw * 0.62f * gg, cy - bh * 0.78f * gg, cx + bw * 0.62f * gg, cy + bh * 0.72f * gg)
            fill(rgba(0x66C8FF, a * (0.14f - i * 0.04f) * g))
            c.drawOval(tmpRect, p)
        }

        // véu de geada: cobre a palavra até onde a frente já chegou
        val veilR = min(sweepX, r + 2f * d)
        if (veilR > l) {
            tmpRect.set(l - 2f * d, t + bh * 0.10f, veilR, b - bh * 0.02f)
            fill(rgba(0xBFEAFF, a * 0.20f))
            c.drawRoundRect(tmpRect, 4f * d, 4f * d, p)
        }
        // frente de geada brilhante enquanto avança
        if (g < 1f && sweepX <= r + 4f * d) {
            stroke(rgba(0xFFFFFF, a * 0.6f * (1f - g)), 2f * d)
            c.drawLine(sweepX, t + bh * 0.08f, sweepX, b, p)
        }

        // pingentes de gelo pendurados na base
        val n = (bw / (10f * d)).toInt().coerceIn(4, 20)
        for (i in 0 until n) {
            val x = l + bw * ((i + 0.15f + 0.7f * hash01(seed, i * 5 + 21)) / n).coerceIn(0f, 1f)
            val gi = smooth(((sweepX - x) / reach).coerceIn(0f, 1f))
            if (gi <= 0f) continue
            val wd = (2.2f + 2.4f * hash01(seed, i * 5 + 22)) * d
            val len = bh * (0.22f + 0.62f * hash01(seed, i * 5 + 23)) * gi
            val tipX = x + wd * 0.3f * (hash01(seed, i * 5 + 24) - 0.5f)
            path.reset()
            path.moveTo(x - wd, baseY - d)
            path.lineTo(x + wd, baseY - d)
            path.lineTo(tipX, baseY + len)
            path.close()
            fill(rgba(0xCFF1FF, a * 0.88f))
            c.drawPath(path, p)
            stroke(rgba(0x7CCBFF, a * 0.75f), 0.8f * d)
            c.drawPath(path, p)
            stroke(rgba(0xFFFFFF, a * 0.85f), 0.9f * d)
            c.drawLine(x - wd * 0.35f, baseY, x - wd * 0.05f, baseY + len * 0.8f, p)
        }

        // cristais de gelo subindo do topo
        val m = (bw / (14f * d)).toInt().coerceIn(3, 14)
        for (i in 0 until m) {
            val x = l + bw * ((i + 0.2f + 0.6f * hash01(seed, i * 5 + 41)) / m).coerceIn(0f, 1f)
            val gi = smooth(((sweepX - x) / reach).coerceIn(0f, 1f))
            if (gi <= 0f) continue
            val wd = (1.6f + 1.8f * hash01(seed, i * 5 + 42)) * d
            val len = bh * (0.12f + 0.30f * hash01(seed, i * 5 + 43)) * gi
            path.reset()
            path.moveTo(x - wd, topY + d)
            path.lineTo(x + wd, topY + d)
            path.lineTo(x, topY - len)
            path.close()
            fill(rgba(0xE8F8FF, a * 0.85f))
            c.drawPath(path, p)
            stroke(rgba(0x9ADBFF, a * 0.7f), 0.7f * d)
            c.drawPath(path, p)
        }

        // faíscas de cristal
        for (j in 0 until 6) {
            val x = l + bw * hash01(seed, j * 3 + 80)
            if (x > sweepX) continue
            val y = t + bh * (0.10f + 0.80f * hash01(seed, j * 3 + 81))
            val tw = 0.55f + 0.45f * sin(el / 180f + j * 2.3f)
            val sz = (1.6f + 2.2f * hash01(seed, j * 3 + 82)) * d * tw
            stroke(rgba(0xFFFFFF, a * tw * 0.95f), 0.9f * d)
            c.drawLine(x - sz * 1.6f, y, x + sz * 1.6f, y, p)
            c.drawLine(x, y - sz * 1.6f, x, y + sz * 1.6f, p)
            c.drawLine(x - sz * 0.8f, y - sz * 0.8f, x + sz * 0.8f, y + sz * 0.8f, p)
            c.drawLine(x - sz * 0.8f, y + sz * 0.8f, x + sz * 0.8f, y - sz * 0.8f, p)
        }
        p.shader = null
    }

    // {brk} Tela quebrada (vidro rachado em tela cheia)
    // ---------------------------------------------------------------------------------------------

    private val crackPts = FloatArray(MAX_CRACK_RAYS * (CRACK_SEGS + 1) * 2)
    private val crackReach = FloatArray(MAX_CRACK_RAYS)

    private fun easeOut3(x: Float): Float {
        val k = 1f - x.coerceIn(0f, 1f)
        return 1f - k * k * k
    }

    /**
     * Vidro de tela rachado, todo procedural: um impacto principal (e um menor, logo depois) de onde
     * saem rachaduras radiais irregulares que se espalham até as bordas, anéis de trincas quebrados,
     * ramificações laterais, estilhaços que refletem luz e lascas que caem. Fica na tela enquanto a
     * linha durar, com um brilho sutil nos estilhaços.
     */
    private fun brokenScreen(
        c: Canvas, w: Float, h: Float, t: Float, seed: Int, d: Float, a: Float,
        split: Float = 0f
    ) {
        val minSide = min(w, h)
        for (k in 0 until 2) {
            val delay = if (k == 0) 0f else 240f + hash01(seed, 91) * 140f
            val tt = t - delay
            if (tt < 0f) continue
            val scale = if (k == 0) 1f else 0.6f
            val sd = seed + k * 7919
            val cx = w * (0.20f + 0.60f * hash01(sd, 1))
            val cy = h * (0.20f + 0.60f * hash01(sd, 2))
            val farthest = sqrt(max(cx, w - cx) * max(cx, w - cx) + max(cy, h - cy) * max(cy, h - cy))
            val rayLen = farthest * 1.05f * scale
            val rays = (9 + (hash01(sd, 3) * 5f).toInt()).coerceAtMost(MAX_CRACK_RAYS)
            val twoPi = 6.2831855f
            val spin = hash01(sd, 4) * twoPi

            // 1) geometria dos raios (polilinhas com desvios) e o quanto cada um já cresceu
            var segLenAvg = 0f
            for (r in 0 until rays) {
                val ang0 = (r + (hash01(sd, 10 + r) - 0.5f) * 0.55f) * (twoPi / rays) + spin
                val len = rayLen * (0.72f + 0.5f * hash01(sd, 30 + r))
                val grow = easeOut3(tt / (360f + 240f * hash01(sd, 50 + r)))
                crackReach[r] = grow * CRACK_SEGS
                val seg = len / CRACK_SEGS
                segLenAvg += seg
                var x = cx
                var y = cy
                var ang = ang0
                var o = r * (CRACK_SEGS + 1) * 2
                crackPts[o] = x; crackPts[o + 1] = y
                for (i in 1..CRACK_SEGS) {
                    ang += (hash01(sd + r * 131, 200 + i) - 0.5f) * 0.30f
                    val sl = seg * (0.75f + 0.5f * hash01(sd + r * 17, 300 + i))
                    x += cos(ang) * sl
                    y += sin(ang) * sl
                    o += 2
                    crackPts[o] = x; crackPts[o + 1] = y
                }
            }
            segLenAvg /= rays

            // 2) estilhaços que pegam luz (faces entre raios vizinhos e anéis), com brilho sutil
            val settle = smooth((tt - 140f) / 260f)
            for (j in CRACK_RINGS.indices) {
                val i1 = CRACK_RINGS[j]
                val i0 = if (j == 0) 1 else CRACK_RINGS[j - 1]
                for (r in 0 until rays) {
                    val r2 = if (r + 1 == rays) 0 else r + 1
                    if (crackReach[r] < i1 || crackReach[r2] < i1) continue
                    val hh = hash01(sd + r * 29, 600 + j)
                    if (hh > 0.62f) continue
                    val shimmer = 0.5f + 0.5f * sin(t / 650f + hash01(sd + r, 650 + j) * twoPi)
                    val fa = (0.020f + 0.055f * hash01(sd + r * 7, 620 + j) + 0.030f * shimmer) * a * settle
                    val a0 = (r * (CRACK_SEGS + 1) + i0) * 2
                    val a1 = (r * (CRACK_SEGS + 1) + i1) * 2
                    val b0 = (r2 * (CRACK_SEGS + 1) + i0) * 2
                    val b1 = (r2 * (CRACK_SEGS + 1) + i1) * 2
                    path.reset()
                    path.moveTo(crackPts[a0], crackPts[a0 + 1])
                    path.lineTo(crackPts[a1], crackPts[a1 + 1])
                    path.lineTo(crackPts[b1], crackPts[b1 + 1])
                    path.lineTo(crackPts[b0], crackPts[b0 + 1])
                    path.close()
                    fill(rgba(0xDFF1FF, fa))
                    c.drawPath(path, p)
                }
            }

            // 3) todas as rachaduras num único Path: raios, ramificações e anéis quebrados
            path.reset()
            for (r in 0 until rays) {
                val base = r * (CRACK_SEGS + 1) * 2
                val reach = crackReach[r]
                val full = reach.toInt().coerceAtMost(CRACK_SEGS)
                path.moveTo(crackPts[base], crackPts[base + 1])
                for (i in 1..full) path.lineTo(crackPts[base + i * 2], crackPts[base + i * 2 + 1])
                if (full < CRACK_SEGS) {
                    val f = reach - full
                    val o0 = base + full * 2
                    val o1 = o0 + 2
                    path.lineTo(crackPts[o0] + (crackPts[o1] - crackPts[o0]) * f, crackPts[o0 + 1] + (crackPts[o1 + 1] - crackPts[o0 + 1]) * f)
                }
                // ramificações laterais curtas
                for (bi in CRACK_BRANCHES) {
                    if (reach <= bi + 0.5f || hash01(sd + r * 5, 700 + bi) > 0.55f) continue
                    val o = base + bi * 2
                    val ox = crackPts[o]
                    val oy = crackPts[o + 1]
                    val dir = atan2(oy - crackPts[o - 1], ox - crackPts[o - 2])
                    val side = if (hash01(sd + r, 720 + bi) < 0.5f) -1f else 1f
                    val ang = dir + side * (0.55f + 0.45f * hash01(sd + r, 740 + bi))
                    val bl = segLenAvg * (2.0f + 2.2f * hash01(sd + r, 760 + bi)) *
                        easeOut3((reach - bi) / 3f)
                    val mx = ox + cos(ang) * bl * 0.5f + (hash01(sd + r, 780 + bi) - 0.5f) * bl * 0.25f
                    val my = oy + sin(ang) * bl * 0.5f + (hash01(sd + r, 781 + bi) - 0.5f) * bl * 0.25f
                    path.moveTo(ox, oy)
                    path.lineTo(mx, my)
                    path.lineTo(ox + cos(ang) * bl, oy + sin(ang) * bl)
                }
            }
            for (j in CRACK_RINGS.indices) {
                val i = CRACK_RINGS[j]
                for (r in 0 until rays) {
                    val r2 = if (r + 1 == rays) 0 else r + 1
                    if (crackReach[r] < i + 1f || crackReach[r2] < i + 1f) continue
                    if (hash01(sd + r * 3, 800 + j) > 0.72f) continue // anéis incompletos, como vidro de verdade
                    val o1 = (r * (CRACK_SEGS + 1) + i) * 2
                    val o2 = (r2 * (CRACK_SEGS + 1) + i) * 2
                    val x1 = crackPts[o1]; val y1 = crackPts[o1 + 1]
                    val x2 = crackPts[o2]; val y2 = crackPts[o2 + 1]
                    val jit = (hash01(sd + r * 3, 820 + j) - 0.5f) * 0.22f
                    val mx = (x1 + x2) * 0.5f - (y2 - y1) * jit
                    val my = (y1 + y2) * 0.5f + (x2 - x1) * jit
                    path.moveTo(x1, y1)
                    path.lineTo(mx, my)
                    path.lineTo(x2, y2)
                }
            }
            // divisão RGB das rachaduras (só quando o glitch do {bkg} está ativo)
            if (split > 0.02f) {
                val off = (1.2f + 4.5f * split) * d
                val sa = 0.75f * a * split.coerceAtMost(1f)
                c.save()
                c.translate(-off, 0f)
                stroke(rgba(0x00F0FF, sa), 1.5f * d)
                c.drawPath(path, p)
                c.restore()
                c.save()
                c.translate(off, 0f)
                stroke(rgba(0xFF2FA8, sa), 1.5f * d)
                c.drawPath(path, p)
                c.restore()
            }
            // sombra, linha clara e fio brilhante no centro de cada rachadura
            c.save()
            c.translate(0.9f * d, 1.2f * d)
            stroke(rgba(0x000000, 0.42f * a), 2.5f * d)
            c.drawPath(path, p)
            c.restore()
            stroke(rgba(0xE8F4FF, 0.86f * a), 1.2f * d)
            c.drawPath(path, p)
            stroke(rgba(0xFFFFFF, 0.95f * a), 0.5f * d)
            c.drawPath(path, p)

            // 4) ponto de impacto: clarão rápido + cratera de vidro moído
            if (tt < 220f) {
                val f = 1f - tt / 220f
                fill(rgba(0xFFFFFF, 0.50f * f * a))
                c.drawCircle(cx, cy, minSide * 0.20f * scale * (1.35f - 0.75f * f), p)
                fill(rgba(0xFFFFFF, 0.85f * f * a))
                c.drawCircle(cx, cy, minSide * 0.07f * scale * (1.2f - 0.5f * f), p)
            }
            val r0 = minSide * 0.017f * scale
            path.reset()
            for (v in 0 until 9) {
                val ang = v * (twoPi / 9f)
                val rr = r0 * (0.65f + 0.7f * hash01(sd, 900 + v))
                val x = cx + cos(ang) * rr
                val y = cy + sin(ang) * rr
                if (v == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            fill(rgba(0x080C12, 0.66f * a * settle))
            c.drawPath(path, p)
            stroke(rgba(0xFFFFFF, 0.8f * a * settle), 0.8f * d)
            c.drawPath(path, p)

            // 5) lascas de vidro que se soltam e caem
            for (ch in 0 until 7) {
                val t0 = 380f + ch * 70f + hash01(sd, 950 + ch) * 130f
                val local = tt - t0
                if (local <= 0f || local > 1500f) continue
                val r = (hash01(sd, 960 + ch) * rays).toInt().coerceAtMost(rays - 1)
                val idx = 3 + (hash01(sd, 970 + ch) * 4f).toInt()
                val o = (r * (CRACK_SEGS + 1) + idx) * 2
                val sec = local / 1000f
                val x = crackPts[o] + (hash01(sd, 980 + ch) - 0.5f) * 0.18f * w * sec
                val y = crackPts[o + 1] + 0.5f * h * 2.0f * sec * sec
                val sz = (4f + 6f * hash01(sd, 990 + ch)) * d
                val fa = (1f - local / 1500f).coerceIn(0f, 1f) * 0.85f * a
                c.save()
                c.rotate(local * 0.22f * (if (ch % 2 == 0) 1f else -1f), x, y)
                path.reset()
                path.moveTo(x - sz, y + sz * 0.7f)
                path.lineTo(x + sz * 0.2f, y - sz)
                path.lineTo(x + sz, y + sz * 0.5f)
                path.close()
                fill(rgba(0xE8F4FF, fa))
                c.drawPath(path, p)
                stroke(rgba(0xFFFFFF, fa), 0.6f * d)
                c.drawPath(path, p)
                c.restore()
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // {bug} Glitch só na palavra
    // ---------------------------------------------------------------------------------------------

    /**
     * Intensidade (0..1) do glitch da palavra: entrada forte, depois rajadas curtas em instantes
     * pseudoaleatórios com um chiado leve entre elas; some nos últimos 500 ms.
     */
    private fun wordGlitchLevel(el: Float, seed: Int): Float {
        if (el < 0f || el >= GLITCH_MS) return 0f
        val slot = (el / 420f).toInt()
        val start = hash01(seed, slot * 5 + 1) * 160f
        val len = 90f + hash01(seed, slot * 5 + 2) * 190f
        val k = (el - slot * 420f - start) / len
        val burst = if (hash01(seed, slot * 5 + 3) < 0.18f || k <= 0f || k >= 1f) 0f
        else sin(k * 3.1415927f)
        val intro = (1f - el / 360f).coerceIn(0f, 1f)
        val env = 1f - smooth((el - (GLITCH_MS - 500f)) / 500f)
        return (max(burst, intro) * 0.85f + 0.15f) * env
    }

    /** Tremida horizontal (px) que o desenhista da palavra aplica ao texto durante as rajadas de {bug}. */
    fun glitchShift(elapsedMs: Float, seed: Int, density: Float): Float {
        val lvl = wordGlitchLevel(elapsedMs, seed)
        if (lvl <= 0.2f) return 0f
        val frame = (elapsedMs / 42f).toInt()
        return (hash01(seed + frame * 7919, 77) - 0.5f) * 2f * 4.5f * density * lvl
    }

    /**
     * {bug}: fatias com divisão RGB (ciano/magenta) deslocadas, blocos corrompidos, riscos que
     * escapam da palavra, scanlines e chuvisco por cima da caixa [l,t,r,b] da palavra. O quadro
     * "congela" a ~22 fps, como um sinal ruim.
     */
    fun drawWordGlitch(
        c: Canvas,
        l: Float, t: Float, r: Float, b: Float,
        elapsedMs: Float,
        seed: Int,
        density: Float,
        alpha: Float = 1f
    ) {
        if (elapsedMs < 0f || elapsedMs >= GLITCH_MS || alpha <= 0.01f) return
        val lvl = wordGlitchLevel(elapsedMs, seed)
        if (lvl <= 0.02f) return
        val d = density
        val bw = (r - l).coerceAtLeast(8f * d)
        val bh = (b - t).coerceAtLeast(8f * d)
        val fs = seed + (elapsedMs / 45f).toInt() * 7919
        val a = alpha

        // scanlines dentro da caixa
        val pitch = max(3f * d, 2f)
        fill(rgba(0x000000, a * (0.08f + 0.14f * lvl)))
        var sy = t + (elapsedMs / 50f) % pitch
        while (sy < b) {
            c.drawRect(l, sy, r, sy + max(1f, pitch * 0.35f), p)
            sy += pitch
        }

        // fatias deslocadas com divisão RGB
        val slices = (2 + 5 * lvl).toInt()
        for (i in 0 until slices) {
            val y = t + hash01(fs, 10 + i * 5) * bh * 0.9f
            val sh = bh * (0.05f + 0.16f * hash01(fs, 11 + i * 5))
            val shift = (hash01(fs, 12 + i * 5) - 0.5f) * 2f * bw * 0.22f * lvl
            val x0 = l + bw * hash01(fs, 13 + i * 5) * 0.4f
            val x1 = x0 + bw * (0.35f + 0.60f * hash01(fs, 14 + i * 5))
            val al = a * (0.24f + 0.32f * hash01(fs, 15 + i * 5)) * (0.4f + 0.6f * lvl)
            fill(rgba(0x00EFFF, al))
            c.drawRect(x0 + shift, y, x1 + shift, y + sh, p)
            fill(rgba(0xFF31A8, al))
            c.drawRect(x0 - shift * 0.6f, y + sh * 0.2f, x1 - shift * 0.6f, y + sh, p)
            fill(rgba(0xFFFFFF, al * 0.8f))
            val core = (x1 - x0) * (0.25f + 0.45f * hash01(fs, 16 + i * 5))
            c.drawRect(x0 + shift * 0.2f, y + sh * 0.38f, x0 + shift * 0.2f + core, y + sh * 0.62f, p)
        }

        // riscos finos que escapam da palavra
        val tears = (1 + 3 * lvl).toInt()
        for (i in 0 until tears) {
            val y = t + hash01(fs, 120 + i) * bh
            val x0 = l - bw * 0.25f * hash01(fs, 130 + i)
            val x1 = r + bw * 0.25f * hash01(fs, 140 + i)
            fill(rgba(if (i % 2 == 0) 0x00EFFF else 0xFFFFFF, a * (0.30f + 0.30f * hash01(fs, 150 + i)) * lvl))
            c.drawRect(x0, y, x1, y + 1.3f * d, p)
        }

        // blocos de compressão corrompidos (presos a uma grade)
        val cell = max(4f * d, bh * 0.20f)
        val blocks = (1 + 6 * lvl).toInt()
        for (i in 0 until blocks) {
            val bx = l + (hash01(fs, 400 + i) * bw / cell).toInt() * cell
            val by = t + (hash01(fs, 410 + i) * bh / cell).toInt() * cell
            val bwid = cell * (1 + (hash01(fs, 420 + i) * 3f).toInt())
            val pick = hash01(fs, 440 + i)
            val col = when {
                pick < 0.40f -> 0x00EFFF
                pick < 0.75f -> 0xFF31A8
                pick < 0.90f -> 0xFFFFFF
                else -> 0x000000
            }
            fill(rgba(col, a * (0.22f + 0.30f * hash01(fs, 450 + i)) * lvl))
            c.drawRect(bx, by, bx + bwid, by + cell, p)
        }

        // chuvisco
        val specks = (14f * lvl).toInt()
        for (i in 0 until specks) {
            val x = l + hash01(fs, 600 + i) * bw
            val y = t + hash01(fs, 650 + i) * bh
            val sz = (1f + 1.4f * hash01(fs, 700 + i)) * d
            fill(rgba(0xFFFFFF, a * (0.30f + 0.35f * hash01(fs, 750 + i))))
            c.drawRect(x, y, x + sz, y + sz, p)
        }

        // clarão discreto no pico
        if (lvl > 0.9f && hash01(fs, 991) > 0.65f) {
            fill(rgba(0xFFFFFF, a * 0.10f * lvl))
            c.drawRect(l, t, r, b, p)
        }
    }

    // ---------------------------------------------------------------------------------------------
    // {wat} Água escorrendo da palavra (torneira / cachoeira)
    // ---------------------------------------------------------------------------------------------

    /**
     * {wat}: película d'água na base da palavra e vários fios que escorrem para baixo como uma
     * cachoeira, com reflexos que descem, cabeças arredondadas e gotas que se soltam e caem. Entra
     * em ~400 ms, corre e vai secando nos últimos 700 ms de [WATER_MS].
     */
    fun drawWater(
        c: Canvas,
        l: Float, t: Float, r: Float, b: Float,
        elapsedMs: Float,
        seed: Int,
        density: Float,
        alpha: Float = 1f
    ) {
        if (elapsedMs < 0f || elapsedMs >= WATER_MS || alpha <= 0.01f) return
        val d = density
        val bw = (r - l).coerceAtLeast(8f * d)
        val bh = (b - t).coerceAtLeast(8f * d)
        val env = smooth(elapsedMs / 380f) * (1f - smooth((elapsedMs - (WATER_MS - 700f)) / 700f))
        val a = alpha * env
        if (a <= 0.01f) return
        val baseY = t + bh * 0.86f

        // película d'água ao longo da base
        stroke(rgba(0x4FC3F7, a * 0.55f), 3.2f * d)
        c.drawLine(l + bw * 0.03f, baseY, r - bw * 0.03f, baseY, p)
        stroke(rgba(0xE1F5FE, a * 0.55f), 1.1f * d)
        c.drawLine(l + bw * 0.05f, baseY - 1.3f * d, r - bw * 0.05f, baseY - 1.3f * d, p)

        val n = (bw / (10f * d)).toInt().coerceIn(4, 16)
        val segs = 6
        for (i in 0 until n) {
            val fx = ((i + 0.15f + 0.7f * hash01(seed, i * 9)) / n.toFloat()).coerceIn(0f, 1f)
            val x = l + bw * (0.04f + 0.92f * fx)
            val tt = elapsedMs - hash01(seed, i * 9 + 1) * 420f
            if (tt <= 0f) continue
            val wd = (2.0f + 2.8f * hash01(seed, i * 9 + 2)) * d
            val reach = bh * (1.3f + 1.6f * hash01(seed, i * 9 + 3))
            val grow = smooth(tt / 520f)
            val len = reach * grow
            if (len < 1f) continue
            val swayAmp = 1.2f * d * (1f + len / bh) * sin(tt / 240f + hash01(seed, i * 9 + 4) * 6.2831855f)

            // corpo do fio (6 trechos que esmaecem para baixo)
            for (j in 0 until segs) {
                val f0 = j / segs.toFloat()
                val f1 = (j + 1) / segs.toFloat()
                val fade = 1f - 0.75f * f0
                stroke(rgba(0x39A9E8, a * 0.62f * fade), wd)
                c.drawLine(x + swayAmp * f0, baseY + len * f0, x + swayAmp * f1, baseY + len * f1, p)
            }

            // reflexos que descem pelo fio
            val speed = (0.18f + 0.20f * hash01(seed, i * 9 + 5)) * bh
            for (q in 0..1) {
                val pos = ((tt * speed / 1000f) * 3.2f + q * len * 0.5f + hash01(seed, i * 9 + 6) * len) % len
                val dl = min(len - pos, (4f + 5f * hash01(seed, i * 9 + 7)) * d)
                val fade = 1f - 0.75f * (pos / len)
                stroke(rgba(0xFFFFFF, a * 0.75f * fade), max(0.8f, wd * 0.35f))
                val f = pos / len
                c.drawLine(x + swayAmp * f - wd * 0.15f, baseY + pos, x + swayAmp * f - wd * 0.15f, baseY + pos + dl, p)
            }

            if (grow >= 1f) {
                // cabeça arredondada do fio e gotas que se soltam dela
                fill(rgba(0x39A9E8, a * 0.55f))
                c.drawCircle(x + swayAmp, baseY + len, wd * 0.75f, p)
                val cyc = 900f + 500f * hash01(seed, i * 9 + 8)
                val u = (tt + hash01(seed, i * 9 + 9) * cyc) % cyc
                val fall = u / 1000f
                val dy = fall * fall * bh * 3.2f
                val da = (1f - u / cyc).coerceIn(0f, 1f)
                fill(rgba(0x81D4FA, a * 0.85f * da))
                c.drawCircle(x + swayAmp, baseY + len + wd + dy, wd * 0.55f * (1f - 0.3f * u / cyc), p)
            }
        }
        p.shader = null
    }

    // ---------------------------------------------------------------------------------------------
    // {lov} Corações flutuantes a partir da palavra
    // ---------------------------------------------------------------------------------------------

    /** Corações sobem continuamente a partir da palavra, com balanço lateral e fade suave. */
    fun drawFloatingHearts(
        c: Canvas,
        l: Float, t: Float, r: Float, b: Float,
        elapsedMs: Float,
        seed: Int,
        density: Float,
        alpha: Float = 1f
    ) {
        if (elapsedMs < 0f || alpha <= 0.01f) return
        val d = density
        val bw = (r - l).coerceAtLeast(8f * d)
        val bh = (b - t).coerceAtLeast(8f * d)
        val cycle = 1900f
        val heart = path
        for (i in 0 until 9) {
            val phase = ((elapsedMs + hash01(seed, i * 7 + 1) * cycle) % cycle) / cycle
            val rise = phase * (bh * 1.65f + 45f * d)
            val xBase = l + bw * (0.12f + 0.76f * hash01(seed, i * 7 + 2))
            val x = xBase + sin(elapsedMs / (210f + hash01(seed, i * 7 + 3) * 170f) + i * 1.7f) * bw * 0.08f
            val y = b - rise
            if (y < t - 25f * d || y > b + 4f * d) continue
            val fade = (smooth(phase / 0.14f) * (1f - smooth((phase - 0.72f) / 0.28f))).coerceIn(0f, 1f)
            val size = (5.5f + 5f * hash01(seed, i * 7 + 4)) * d * (0.72f + 0.28f * sin(phase * 3.1415927f))
            val color = when (i % 3) { 0 -> 0xFFFF5C8A; 1 -> 0xFFFF8FB1; else -> 0xFFFFD1E0 }
            heart.reset()
            heart.moveTo(0f, size * 0.92f)
            heart.cubicTo(-size * 1.45f, size * 0.05f, -size * 1.05f, -size * 0.95f, -size * 0.42f, -size * 0.78f)
            heart.cubicTo(-size * 0.12f, -size * 0.70f, 0f, -size * 0.38f, 0f, -size * 0.18f)
            heart.cubicTo(0f, -size * 0.38f, size * 0.12f, -size * 0.70f, size * 0.42f, -size * 0.78f)
            heart.cubicTo(size * 1.05f, -size * 0.95f, size * 1.45f, size * 0.05f, 0f, size * 0.92f)
            heart.close()
            c.save()
            c.translate(x, y)
            c.rotate((hash01(seed, i * 7 + 5) - 0.5f) * 24f + sin(elapsedMs / 430f + i) * 9f)
            fill(rgba(color.toInt(), alpha * fade * 0.92f))
            c.drawPath(heart, p)
            fill(rgba(0xFFFFFF, alpha * fade * 0.68f))
            c.drawCircle(-size * 0.38f, -size * 0.42f, size * 0.12f, p)
            c.restore()
        }
        p.shader = null
    }

    // ---------------------------------------------------------------------------------------------
    // {dnd} Dentes-de-leão no canto de baixo, soltando sementes (o "papus") ao vento
    // ---------------------------------------------------------------------------------------------

    private val dndLines = FloatArray(64)
    private var dndTipX = 0f
    private var dndTipY = 0f
    private var dndTilt = 0f

    /** Vento global (~-1..1 mais uma brisa constante para a direita): rajadas lentas e tremor rápido. */
    private fun dndWind(t: Float): Float =
        0.30f + 0.55f * sin(t / 1700f) + 0.30f * sin(t / 610f + 1.7f) + 0.12f * sin(t / 230f + 0.4f)

    /** Integral de [dndWind] (ms·unidade): quanto o vento empurrou uma semente entre dois instantes. */
    private fun dndWindDisp(t: Float): Float =
        0.30f * t - 0.55f * 1700f * cos(t / 1700f) - 0.30f * 610f * cos(t / 610f + 1.7f) -
            0.12f * 230f * cos(t / 230f + 0.4f)

    /** Posição (centro da cabeça) e inclinação da planta no instante [t]; resultado em dndTipX/Y/Tilt. */
    private fun dndPlantTip(t: Float, bx: Float, baseY: Float, stemH: Float, lean: Float, phase: Float) {
        val dx = (lean + dndWind(t - phase) * 0.13f + 0.012f * sin(t / 140f + phase)) * stemH
        dndTipX = bx + dx
        dndTipY = baseY - stemH * 0.97f + abs(dx) * 0.18f
        dndTilt = Math.toDegrees(atan2(dx.toDouble(), stemH.toDouble())).toFloat()
    }

    /** Folha serrilhada do dente-de-leão, apontando para [angDeg] (0 = direita, negativo = para cima). */
    private fun dndLeaf(c: Canvas, x: Float, y: Float, angDeg: Float, len: Float, wid: Float, color: Int, rib: Int) {
        val teeth = 6
        path.reset()
        path.moveTo(0f, 0f)
        for (i in 1..teeth) {
            val sm = (i - 0.55f) / teeth
            val sv = i / teeth.toFloat()
            path.lineTo(len * sm, -wid * sin(3.1415927f * sm) * (1f - 0.35f * sm) * 0.5f)
            path.lineTo(len * sv, -wid * sin(3.1415927f * sv) * (1f - 0.35f * sv))
        }
        for (i in teeth - 1 downTo 1) {
            val sv = i / teeth.toFloat()
            val sm = (i + 0.45f) / teeth
            path.lineTo(len * sm, wid * sin(3.1415927f * sm) * (1f - 0.35f * sm) * 0.5f)
            path.lineTo(len * sv, wid * sin(3.1415927f * sv) * (1f - 0.35f * sv))
        }
        path.close()
        c.save()
        c.translate(x, y)
        c.rotate(angDeg)
        fill(color)
        c.drawPath(path, p)
        stroke(rib, max(0.8f, wid * 0.05f))
        c.drawLine(0f, 0f, len * 0.94f, 0f, p)
        c.restore()
    }

    /** Semente voando: achene escuro, haste fina e o leque de filamentos (papus), com brilho suave. */
    private fun dndSeed(c: Canvas, x: Float, y: Float, rotDeg: Float, s: Float, alpha: Float) {
        val rad = rotDeg * 0.017453292f
        val cs = cos(rad)
        val sn = sin(rad)
        val tx = x + 9f * s * sn
        val ty = y - 9f * s * cs
        dndLines[0] = x; dndLines[1] = y; dndLines[2] = tx; dndLines[3] = ty
        for (j in 0 until 9) {
            val lx = DND_FAN_SIN[j] * 7f * s
            val ly = -9f * s - DND_FAN_COS[j] * 7f * s
            val o = 4 + j * 4
            dndLines[o] = tx
            dndLines[o + 1] = ty
            dndLines[o + 2] = x + lx * cs - ly * sn
            dndLines[o + 3] = y + lx * sn + ly * cs
        }
        fill(rgba(0xFFFFFF, alpha * 0.10f))
        c.drawCircle(tx, ty, 8f * s, p)
        stroke(rgba(0xF4F8FF, alpha * 0.92f), max(0.7f, s * 0.13f))
        c.drawLines(dndLines, 0, 40, p)
        fill(rgba(0x5E4E3A, alpha * 0.9f))
        c.drawCircle(x, y, 1.1f * s, p)
    }

    private fun dandelions(c: Canvas, w: Float, h: Float, t: Float, seed: Int, d: Float, a: Float, stageDurationMs: Long) {
        // Em telas baixas as plantas encolhem para não passar de ~30% da altura.
        val dd = d * min(1f, h * 0.30f / (DND_STEM[0] * d))
        val baseY = h + 3f * d
        val n = DND_X.size
        val wind = dndWind(t)

        // 1) grama nos dois cantos (balança com o vento)
        for (side in 0..1) {
            val blades = if (side == 0) 9 else 6
            val x0 = if (side == 0) 0f else w * 0.78f
            val span = if (side == 0) w * 0.34f else w * 0.22f
            for (i in 0 until blades) {
                val bx = x0 + span * (i + hash01(seed, 1500 + side * 20 + i)) / blades
                val len = (16f + 34f * hash01(seed, 1520 + side * 20 + i)) * dd
                val bw = (2.6f + 2.2f * hash01(seed, 1540 + side * 20 + i)) * dd
                val sway = (wind * 0.30f + 0.06f * sin(t / 200f + i)) * len +
                    (hash01(seed, 1560 + side * 20 + i) - 0.5f) * len * 0.3f
                path.reset()
                path.moveTo(bx - bw, baseY)
                path.quadTo(bx + sway * 0.25f, baseY - len * 0.6f, bx + sway, baseY - len)
                path.quadTo(bx + sway * 0.35f + bw * 0.3f, baseY - len * 0.55f, bx + bw, baseY)
                path.close()
                fill(rgba(if (i % 2 == 0) 0x2F7A3E else 0x3F9150, a * 0.88f))
                c.drawPath(path, p)
            }
        }

        // 2) folhas serrilhadas na base e hastes
        for (pl in 0 until n) {
            val stemH = DND_STEM[pl] * dd
            val bx = w * DND_X[pl] + (hash01(seed, 1600 + pl) - 0.5f) * 8f * d
            val phase = pl * 370f
            for (j in 0 until 3) {
                val base = when (j) { 0 -> -152f; 1 -> -82f; else -> -28f }
                val ang = base + dndWind(t - phase - j * 90f) * 5f + (hash01(seed, 1620 + pl * 3 + j) - 0.5f) * 14f
                val len = (62f + 40f * hash01(seed, 1650 + pl * 3 + j)) * dd * (if (j == 1) 0.8f else 1f)
                dndLeaf(c, bx, baseY, ang, len, 11f * dd, rgba(0x2E7A3E, a * 0.92f), rgba(0x8AD479, a * 0.45f))
            }
            dndPlantTip(t, bx, baseY, stemH, DND_LEAN[pl], phase)
            val dx = dndTipX - bx
            path.reset()
            path.moveTo(bx, baseY)
            path.cubicTo(bx, baseY - stemH * 0.45f, bx + dx * 0.55f, baseY - stemH * 0.80f, dndTipX, dndTipY)
            stroke(rgba(0x3E8E4D, a * 0.95f), 2.6f * dd)
            c.drawPath(path, p)
            stroke(rgba(0x93D67F, a * 0.55f), 1.0f * dd)
            c.drawPath(path, p)
        }

        // 3) cabeças (bolas de sementes): fios com tufo na ponta; os que já se soltaram somem daqui
        for (pl in 0 until n) {
            val stemH = DND_STEM[pl] * dd
            val bx = w * DND_X[pl] + (hash01(seed, 1600 + pl) - 0.5f) * 8f * d
            val r = DND_R[pl] * dd
            dndPlantTip(t, bx, baseY, stemH, DND_LEAN[pl], pl * 370f)
            val sd = seed + pl * 131
            c.save()
            c.translate(dndTipX, dndTipY)
            c.rotate(dndTilt)
            var attached = 0
            for (i in 0 until DND_SPOKES) {
                val u: Float
                val rel: Float
                if (stageDurationMs > 0L) {
                    u = t
                    rel = stageDurationMs * (0.58f + hash01(sd, i * 7 + 2) * 0.30f)
                } else {
                    val off = hash01(sd, i * 7 + 1) * 3500f
                    u = (t + off) % DND_CYCLE_MS
                    rel = 500f + hash01(sd, i * 7 + 2) * DND_RELEASE_SPREAD_MS
                }
                if (u >= rel) continue
                attached++
                val grow = smooth(if (stageDurationMs > 0L) (u / (stageDurationMs * 0.22f)).coerceIn(0f, 1f) else u / 500f)
                val th = i * 2.3999632f + (hash01(sd, i * 7 + 3) - 0.5f) * 0.4f
                val z = hash01(sd, i * 7 + 4) * 2f - 1f
                val ln = r * (sqrt(1f - z * z) * 0.96f + 0.04f) * 0.95f * grow
                val ct = cos(th)
                val st = sin(th)
                val ex = ct * ln
                val ey = st * ln
                dndLines[0] = 0f; dndLines[1] = 0f; dndLines[2] = ex; dndLines[3] = ey
                val tl = r * 0.26f
                for (k in 0 until 6) {
                    val dxk = ct * DND_TUFT_COS[k] - st * DND_TUFT_SIN[k]
                    val dyk = st * DND_TUFT_COS[k] + ct * DND_TUFT_SIN[k]
                    val o = 4 + k * 4
                    dndLines[o] = ex
                    dndLines[o + 1] = ey
                    dndLines[o + 2] = ex + dxk * tl
                    dndLines[o + 3] = ey + dyk * tl
                }
                stroke(rgba(0xEEF3FA, a * 0.60f), max(0.7f, 0.8f * dd))
                c.drawLines(dndLines, 0, 28, p)
            }
            if (attached > 0) {
                fill(rgba(0xFFFFFF, a * 0.06f * attached / DND_SPOKES))
                c.drawCircle(0f, 0f, r * 1.1f, p)
            }
            // miolo do capítulo (aparece mesmo com poucas sementes)
            fill(rgba(0xD8DEE8, a * 0.45f))
            c.drawCircle(0f, 0f, r * 0.10f, p)
            fill(rgba(0x6B5B3A, a * 0.85f))
            c.drawCircle(0f, 0f, r * 0.05f, p)
            c.restore()
        }

        // 4) sementes voando: sobem e abrem para os lados, empurradas pelas rajadas de vento
        for (pl in 0 until n) {
            val stemH = DND_STEM[pl] * dd
            val bx = w * DND_X[pl] + (hash01(seed, 1600 + pl) - 0.5f) * 8f * d
            val r = DND_R[pl] * dd
            val sd = seed + pl * 131
            for (i in 0 until DND_SPOKES) {
                val off = hash01(sd, i * 7 + 1) * 3500f
                val rel = if (stageDurationMs > 0L) {
                    stageDurationMs * (0.58f + hash01(sd, i * 7 + 2) * 0.30f)
                } else {
                    val u = (t + off) % DND_CYCLE_MS
                    500f + hash01(sd, i * 7 + 2) * DND_RELEASE_SPREAD_MS + u * 0f
                }
                val tauMs = t - rel
                if (tauMs < 0f || tauMs > DND_FLIGHT_MS) continue
                val tau = tauMs / 1000f
                val tr = t - tauMs

                // origem: ponta do fio no instante em que ele se soltou
                dndPlantTip(tr, bx, baseY, stemH, DND_LEAN[pl], pl * 370f)
                val th = i * 2.3999632f + (hash01(sd, i * 7 + 3) - 0.5f) * 0.4f
                val z = hash01(sd, i * 7 + 4) * 2f - 1f
                val ln = r * (sqrt(1f - z * z) * 0.96f + 0.04f) * 0.95f
                val tilt = dndTilt * 0.017453292f
                val lx = cos(th) * ln
                val ly = sin(th) * ln
                val ox = dndTipX + lx * cos(tilt) - ly * sin(tilt)
                val oy = dndTipY + lx * sin(tilt) + ly * cos(tilt)

                val rU = hash01(sd, i * 7 + 5)
                val rV = hash01(sd, i * 7 + 6)
                val rW = hash01(sd, i * 7 + 7)
                val up = 52f + 70f * rU                    // dp/s para cima
                val vx = (rV - 0.42f) * 100f               // dp/s para os lados (-42..+58)
                val wob = 6f + 12f * rW
                val x = ox + (
                    vx * tau +
                        sin(tau * (1.6f + rW * 1.4f) + rV * 6.2831855f) * wob * (0.4f + 0.3f * tau) +
                        (dndWindDisp(t) - dndWindDisp(tr)) * 0.034f
                    ) * dd
                val y = oy - (up * tau * (1f - 0.02f * tau) + sin(tau * (2.1f + rU) + rW * 6.2831855f) * 4f) * dd

                val fin = smooth(tauMs / 250f)
                val fout = 1f - smooth((tauMs - 0.6f * DND_FLIGHT_MS) / (0.4f * DND_FLIGHT_MS))
                val al = a * fin * fout
                if (al <= 0.01f) continue
                val sz = (1.1f + 0.6f * rW) * dd * (1f - 0.18f * tauMs / DND_FLIGHT_MS)
                val rot = ((vx + dndWind(t) * 34f) * 0.35f).coerceIn(-38f, 38f) +
                    14f * sin(tau * (1.3f + rV) + rU * 6.2831855f)
                dndSeed(c, x, y, rot, sz, al)
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Efeito de PALAVRA {crc}: linha da rachadura
    // ---------------------------------------------------------------------------------------------

    /** Risco branco em zigue-zague no meio da palavra, que aparece no instante da quebra e some rápido. */

    // ---------------------------------------------------------------------------------------------
    // {ceu} Celestial: dois feixes de luz lado a lado + nuvens suaves
    // ---------------------------------------------------------------------------------------------

    private fun celestial(c: Canvas, w: Float, h: Float, t: Float, seed: Int, d: Float, a: Float) {
        ensureCelestialShaders(h)

        // --- Nuvens: aglomerados de "puffs" macios, em duas camadas, derivando bem devagar ---
        for (i in 0 until 5) {
            val r1 = hash01(seed, 1100 + i)
            val r2 = hash01(seed, 1110 + i)
            val r3 = hash01(seed, 1120 + i)
            val cw = w * (0.42f + 0.30f * r3)
            val span = w + cw * 2f
            val cx = ((r1 + t / (45000f + 25000f * r2)) % 1f) * span - cw
            val cy = h * (0.05f + 0.20f * r2)
            val ca = a * (0.13f + 0.08f * r3) * (0.85f + 0.15f * sin(t / 3000f + i))
            cloud(c, cx, cy, cw, seed * 31 + i, ca)
        }

        // --- Dois feixes de luz lado a lado, saindo do topo e abrindo em cone ---
        val layerW = floatArrayOf(1f, 0.78f, 0.56f, 0.36f, 0.18f)
        val layerA = floatArrayOf(0.05f, 0.07f, 0.10f, 0.14f, 0.20f)
        for (k in 0 until 2) {
            val sd = seed + k * 97
            val grow = smooth((t - k * 140f) / 1100f)
            if (grow <= 0.01f) continue
            val sway = sin(t / 3600f + k * 2.1f)
            val topX = w * (0.27f + 0.46f * k) + sway * w * 0.012f
            val botX = topX + (if (k == 0) -1f else 1f) * w * 0.05f + sway * w * 0.02f
            val len = h * 0.97f * grow
            val shimmer = 0.82f + 0.18f * sin(t / 700f + k * 1.9f)
            val halfTop = w * 0.028f
            val halfBot = w * 0.15f * (0.9f + 0.1f * sin(t / 2100f + k))

            // camadas empilhadas (larga e fria por fora -> estreita e quente no núcleo)
            for (m in layerW.indices) {
                val ht = halfTop * layerW[m]
                val hb = halfBot * layerW[m]
                path.reset()
                path.moveTo(topX - ht, -2f * d)
                path.lineTo(topX + ht, -2f * d)
                path.lineTo(botX + hb, len)
                path.lineTo(botX - hb, len)
                path.close()
                shade(if (m < 2) beamCool else beamWarm, a * layerA[m] * shimmer * 1.6f)
                c.drawPath(path, p)
            }

            // raios finos em leque a partir do topo
            for (s in 0 until 4) {
                val ang = (hash01(sd, 60 + s) - 0.5f) * 1.1f
                val length = h * (0.35f + 0.40f * hash01(sd, 70 + s))
                val ex = topX + sin(ang) * length
                val ey = cos(ang) * length
                val hw = 3f * d
                val nx = cos(ang) * hw
                val ny = -sin(ang) * hw
                path.reset()
                path.moveTo(topX - nx, -ny)
                path.lineTo(topX + nx, ny)
                path.lineTo(ex, ey)
                path.close()
                fill(rgba(0xFFF4DC, a * 0.07f * grow * (0.6f + 0.4f * sin(t / 500f + s * 2f + k))))
                c.drawPath(path, p)
            }

            // clarão na origem do feixe
            glow(c, topX, 0f, w * 0.22f, h * 0.10f, a * 0.50f * shimmer * grow)
            glow(c, topX, 0f, w * 0.08f, h * 0.035f, a * 0.70f * grow)

            // partículas douradas caindo dentro do feixe
            for (j in 0 until 14) {
                val speed = 2600f + 1600f * hash01(sd, 100 + j)
                val uj = (t / speed + hash01(sd, 110 + j)) % 1f
                val y = len * (0.20f + 0.75f * uj)
                val f = if (len > 1f) y / len else 0f
                val hw = halfTop + (halfBot - halfTop) * f
                val px = topX + (botX - topX) * f + (hash01(sd, 120 + j) - 0.5f) * 2f * hw * 0.75f
                val tw = 0.5f + 0.5f * sin(t / 180f + j * 1.7f)
                val pa = a * grow * sin(uj * 3.1415927f) * (0.35f + 0.65f * tw)
                val sz = (1.2f + 1.4f * hash01(sd, 130 + j)) * d
                fill(rgba(0xFFE9A8, pa * 0.30f))
                c.drawCircle(px, y, sz * 2.6f, p)
                fill(rgba(0xFFF6D0, pa * 0.95f))
                c.drawCircle(px, y, sz, p)
            }
        }

        // faixa de luz horizontal no topo (como no céu aberto)
        glow(c, w * 0.5f, 0f, w * 0.55f, 4f * d, a * 0.35f * smooth(t / 600f))
    }

    // --- suporte do {ceu}: shaders em cache e desenho de nuvem ---

    private var beamH = -1f
    private var beamWarm: LinearGradient? = null
    private var beamCool: LinearGradient? = null
    private var unitGlow: RadialGradient? = null

    private fun ensureCelestialShaders(h: Float) {
        if (unitGlow == null) {
            unitGlow = RadialGradient(
                0f, 0f, 1f,
                intArrayOf(Color.argb(255, 255, 250, 238), Color.argb(150, 255, 248, 232), Color.argb(0, 255, 248, 232)),
                floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP
            )
        }
        if (beamWarm == null || beamH != h) {
            beamH = h
            beamWarm = LinearGradient(
                0f, 0f, 0f, h,
                intArrayOf(Color.argb(255, 255, 246, 220), Color.argb(190, 255, 244, 214), Color.argb(70, 255, 240, 200), Color.argb(0, 255, 240, 200)),
                floatArrayOf(0f, 0.3f, 0.7f, 1f), Shader.TileMode.CLAMP
            )
            beamCool = LinearGradient(
                0f, 0f, 0f, h,
                intArrayOf(Color.argb(255, 205, 224, 255), Color.argb(190, 200, 220, 255), Color.argb(70, 195, 215, 255), Color.argb(0, 195, 215, 255)),
                floatArrayOf(0f, 0.3f, 0.7f, 1f), Shader.TileMode.CLAMP
            )
        }
    }

    /** Preenche com um shader; o alpha do paint modula o alpha do gradiente. */
    private fun shade(s: Shader?, alpha: Float) {
        p.shader = s
        p.style = Paint.Style.FILL
        p.color = Color.argb((alpha.coerceIn(0f, 1f) * 255f).toInt(), 255, 255, 255)
    }

    /** Mancha de luz macia (elipse com gradiente radial) centrada em ([cx],[cy]). */
    private fun glow(c: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, alpha: Float) {
        if (alpha <= 0.005f) return
        shade(unitGlow, alpha)
        c.save()
        c.translate(cx, cy)
        c.scale(rx, ry)
        c.drawCircle(0f, 0f, 1f, p)
        c.restore()
    }

    /** Nuvem: base achatada + fileira de puffs mais altos no meio (silhueta de cúmulo). */
    private fun cloud(c: Canvas, cx: Float, cy: Float, cw: Float, seed: Int, alpha: Float) {
        val n = 7
        val ch = cw * 0.22f
        glow(c, cx, cy + ch * 0.15f, cw * 0.52f, ch * 0.55f, alpha * 0.8f)
        for (j in 0 until n) {
            val u = (j + 0.5f) / n
            val env = sin(3.1415927f * u)
            val r1 = hash01(seed, 10 + j)
            val r2 = hash01(seed, 30 + j)
            val px = cx + (u - 0.5f) * cw * 0.9f + (r1 - 0.5f) * cw * 0.05f
            val py = cy - env * ch * (0.35f + 0.65f * r2)
            val rx = cw * (0.13f + 0.08f * r1) * (0.55f + 0.45f * env)
            glow(c, px, py, rx, rx * 0.72f, alpha * (0.7f + 0.3f * r2))
        }
    }

    // ---------------------------------------------------------------------------------------------
    // {div} Ascensão divina: auréola + asas batendo (em cima da palavra que sobe)
    // ---------------------------------------------------------------------------------------------

    /**
     * Auréola (anel dourado achatado, em perspectiva) acima da palavra e par de asas de penas que
     * batem devagar. [l]/[t]/[r]/[b] = bounds do texto no canvas local (origem no canto da palavra).
     * [elapsedMs] desde o disparo da saída.
     */
    fun drawDivine(c: Canvas, l: Float, t: Float, r: Float, b: Float, elapsedMs: Float, seed: Int, d: Float, a: Float) {
        if (a <= 0.01f) return
        val mid = (l + r) * 0.5f
        val th = (b - t).coerceAtLeast(8f * d)
        val tw = (r - l).coerceAtLeast(12f * d)
        val appear = smooth(elapsedMs / 260f)
        val aa = a * appear

        // --- Asas: saem das laterais da palavra, na altura do meio do texto ---
        val wingLen = (th * 1.25f + tw * 0.30f).coerceAtMost(th * 3.2f)
        val baseY = t + th * 0.55f
        val baseOff = tw * 0.5f + th * 0.05f
        fill(rgba(0xFFF6D5, 0.14f * aa))
        c.drawCircle(mid - baseOff, baseY, th * 0.35f, p)
        c.drawCircle(mid + baseOff, baseY, th * 0.35f, p)
        drawWing(c, mid - baseOff, baseY, -1f, wingLen * (0.7f + 0.3f * appear), elapsedMs, d, aa)
        drawWing(c, mid + baseOff, baseY, 1f, wingLen * (0.7f + 0.3f * appear), elapsedMs, d, aa)

        // --- Auréola: elipse flutuando levemente sobre a cabeça ---
        val hrx = (th * 0.50f + tw * 0.05f).coerceAtLeast(th * 0.35f).coerceAtMost(tw * 0.6f + th * 0.3f)
        val hry = hrx * 0.28f
        val hy = t - th * 0.14f + sin(elapsedMs / 320f) * th * 0.035f
        val thick = (th * 0.085f).coerceAtLeast(2f * d)
        // brilho difuso
        tmpRect.set(mid - hrx * 1.25f, hy - hry * 1.9f, mid + hrx * 1.25f, hy + hry * 1.9f)
        fill(rgba(0xFFF3B0, 0.16f * aa))
        c.drawOval(tmpRect, p)
        tmpRect.set(mid - hrx, hy - hry, mid + hrx, hy + hry)
        stroke(rgba(0xFFE08A, 0.25f * aa), thick * 2.6f)
        c.drawOval(tmpRect, p)
        // anel
        stroke(rgba(0xFFC93C, 0.95f * aa), thick)
        c.drawOval(tmpRect, p)
        // luz no topo e sombra dourada embaixo (volume)
        p.strokeCap = Paint.Cap.ROUND
        stroke(rgba(0xFFF8D0, 0.95f * aa), thick * 0.38f)
        c.drawArc(tmpRect, 200f, 140f, false, p)
        stroke(rgba(0xD99A1A, 0.75f * aa), thick * 0.35f)
        c.drawArc(tmpRect, 20f, 140f, false, p)
        // brilhinho que pisca na borda
        val tw2 = 0.5f + 0.5f * sin(elapsedMs / 200f)
        val sx = mid + hrx * 0.72f
        val sy = hy - hry * 0.65f
        val ss = th * (0.10f + 0.10f * tw2)
        stroke(rgba(0xFFFFFF, 0.9f * aa * tw2), 1.2f * d)
        c.drawLine(sx - ss, sy, sx + ss, sy, p)
        c.drawLine(sx, sy - ss, sx, sy + ss, p)

        // --- Faíscas douradas soltas pelas asas ---
        for (i in 0 until 8) {
            val k = (elapsedMs / (700f + 300f * hash01(seed, i)) + hash01(seed, 20 + i)) % 1f
            val side = if (i % 2 == 0) -1f else 1f
            val sx2 = mid + side * (baseOff + wingLen * (0.2f + 0.7f * hash01(seed, 40 + i)))
            val sy2 = baseY - wingLen * 0.5f + k * wingLen * 1.2f
            fill(rgba(0xFFE9A8, 0.8f * aa * (1f - k)))
            c.drawCircle(sx2, sy2, (1f + 1.4f * hash01(seed, 60 + i)) * d, p)
        }
    }

    /**
     * Uma asa de penas, desenhada sempre para +x e espelhada por [dir]. Três fileiras (longas atrás,
     * médias, coberteiras curtas na frente) em leque, que abre/fecha e sobe/desce a cada batida; as
     * fileiras da frente batem com um pequeno atraso, o que dá o balanço natural da asa.
     */
    private fun drawWing(c: Canvas, baseX: Float, baseY: Float, dir: Float, len: Float, elapsed: Float, d: Float, aa: Float) {
        c.save()
        c.translate(baseX, baseY)
        c.scale(dir, 1f)
        for (row in 0 until 3) {
            val n = when (row) { 0 -> 7; 1 -> 6; else -> 5 }
            val rowScale = when (row) { 0 -> 1f; 1 -> 0.66f; else -> 0.40f }
            val rowAlpha = when (row) { 0 -> 0.62f; 1 -> 0.78f; else -> 0.90f }
            val tint = when (row) { 0 -> 0xF1ECFF; 1 -> 0xFFFFFF; else -> 0xFFF8E6 }
            val f = sin(elapsed / 230f - row * 0.35f) // ~1,4 s por batida completa
            for (i in 0 until n) {
                val u = i / (n - 1f)
                val ang = (-78f + 108f * u) * (0.9f + 0.1f * f) - 16f * f
                val lf = len * rowScale * (0.68f + 0.32f * sin(u * 3.1415927f * 0.85f + 0.35f))
                val fw = lf * 0.16f
                c.save()
                c.rotate(ang)
                path.reset()
                path.moveTo(0f, 0f)
                path.cubicTo(lf * 0.3f, -fw, lf * 0.85f, -fw * 0.9f, lf, 0f)
                path.cubicTo(lf * 0.85f, fw * 0.9f, lf * 0.3f, fw, 0f, 0f)
                path.close()
                fill(rgba(tint, rowAlpha * aa))
                c.drawPath(path, p)
                stroke(rgba(0xD9C9A0, 0.55f * aa), 0.8f * d)
                c.drawPath(path, p)
                stroke(rgba(0xE8D8B0, 0.5f * aa), 0.7f * d)
                c.drawLine(lf * 0.08f, 0f, lf * 0.9f, 0f, p)
                c.restore()
            }
        }
        c.restore()
    }


    fun drawCrackLine(c: Canvas, mid: Float, top: Float, bottom: Float, amp: Float, alpha: Float, widthPx: Float) {
        if (alpha <= 0.01f) return
        val n = LyricLeaveFx.CRACK_OFFSETS.size - 1
        path.reset()
        for (i in 0..n) {
            val x = mid + LyricLeaveFx.CRACK_OFFSETS[i] * amp
            val y = top + (bottom - top) * i / n
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        stroke(rgba(0xFFFFFF, alpha * 0.95f), widthPx)
        c.drawPath(path, p)
    }
}

/**
 * Efeitos de palavra que acontecem quando a palavra COMPLETA (termina de ser cantada):
 * {fal} queda, {asc}/{div} ascensão (divina com auréola/asas) e {crc} quebrar.
 * Funções puras, compartilhadas por Now Playing, popup e vídeo.
 */
object LyricLeaveFx {
    /** Duração da saída vertical de {fal}/{asc}/{div}. */
    const val LEAVE_MS = 900f
    /** {div} sobe mais devagar que {asc}: dá tempo de ver as asas batendo. */
    const val DIV_LEAVE_MS = 1500f

    /** Duração da saída vertical para a animação [a]. */
    fun leaveMs(a: LyricAnimation): Float = if (a == LyricAnimation.DIV) DIV_LEAVE_MS else LEAVE_MS
    /** Tempo em que só a rachadura aparece, antes de as metades se separarem. */
    const val CRACK_PRE_MS = 140f
    /** Duração da rachadura (a linha branca some antes disso). */
    const val CRACK_LINE_MS = 220f
    /** Duração total da quebra, até as metades saírem de cena. */
    const val CRACK_MS = 1150f

    /** Deslocamentos horizontais (frações da amplitude) dos pontos do zigue-zague da rachadura. */
    val CRACK_OFFSETS = floatArrayOf(0f, -0.9f, 0.8f, -0.7f, 0.9f, -0.8f, 0.7f, 0f)

    fun isLeave(a: LyricAnimation): Boolean =
        a == LyricAnimation.FAL || a == LyricAnimation.ASC || a == LyricAnimation.CRC ||
            a == LyricAnimation.DIV

    /** true se a saída sobe ({asc} ou {div}). */
    fun isAscent(a: LyricAnimation): Boolean =
        a == LyricAnimation.ASC || a == LyricAnimation.DIV

    /** ms depois do fim da palavra em que o efeito deixa de mudar (palavra já fora de cena). */
    fun settleMs(a: LyricAnimation): Long = when (a) {
        LyricAnimation.FAL, LyricAnimation.ASC -> LEAVE_MS.toLong() + 40L
        LyricAnimation.DIV -> DIV_LEAVE_MS.toLong() + 40L
        LyricAnimation.CRC -> CRACK_MS.toLong() + 40L
        else -> 0L
    }

    /**
     * Instante em que a palavra [idx] termina de ser cantada (mesma regra do preenchimento do karaokê
     * da tela Tocando agora): fim explícito → início da próxima palavra → fim da linha → +1,2 s, limitado
     * a 2,2 s para notas muito longas. -1 se a palavra não tem tempo.
     */
    fun wordEndMs(words: List<LyricWord>, idx: Int, lineEndMs: Long): Long {
        val cur = words[idx]
        if (cur.timeMs < 0L) return -1L
        var nextTimed = -1L
        for (j in idx + 1 until words.size) {
            val t = words[j].timeMs
            if (t > cur.timeMs) { nextTimed = t; break }
        }
        val candidate = when {
            cur.endMs > cur.timeMs -> cur.endMs
            nextTimed > cur.timeMs -> nextTimed
            lineEndMs > cur.timeMs -> lineEndMs
            else -> cur.timeMs + 1_200L
        }
        return minOf(candidate, cur.timeMs + 2_200L)
    }

    /** Deslocamento vertical da saída: positivo (para baixo) em {fal}, negativo (para cima) em {asc}. */
    fun leaveDy(a: LyricAnimation, elapsedMs: Float, distancePx: Float): Float {
        val k = (elapsedMs / leaveMs(a)).coerceIn(0f, 1f)
        val e = k * k // acelera, como na gravidade (ou ganhando impulso, na subida)
        return (if (isAscent(a)) -1f else 1f) * e * distancePx
    }

    /** Inclinação (graus, sentido horário positivo) durante a saída. */
    fun leaveRot(a: LyricAnimation, elapsedMs: Float): Float {
        val k = (elapsedMs / leaveMs(a)).coerceIn(0f, 1f)
        val e = k * k
        return if (isAscent(a)) -8f * e else 16f * e
    }

    /** Opacidade da saída: fica cheia na maior parte do caminho e some perto do fim. */
    fun leaveAlpha(elapsedMs: Float): Float = leaveAlpha(LyricAnimation.ASC, elapsedMs)

    /** Igual a [leaveAlpha], mas respeitando a duração própria de cada animação (ex.: {div}). */
    fun leaveAlpha(a: LyricAnimation, elapsedMs: Float): Float {
        val k = (elapsedMs / leaveMs(a)).coerceIn(0f, 1f)
        return (1f - (k - 0.55f) / 0.45f).coerceIn(0f, 1f)
    }

    /**
     * Pose de uma metade da palavra quebrada. [out]: 0 = dx, 1 = dy, 2 = rotação (graus), 3 = opacidade,
     * 4 = opacidade da linha da rachadura. A rotação deve ser aplicada em torno da base da borda EXTERNA
     * da metade (esquerda: canto inferior esquerdo; direita: canto inferior direito): as pontas de dentro
     * sobem formando um "Λ" e depois as metades caem e somem.
     */
    fun crackPose(elapsedMs: Float, leftHalf: Boolean, w: Float, h: Float, out: FloatArray) {
        val dir = if (leftHalf) -1f else 1f
        val k = ((elapsedMs - CRACK_PRE_MS) / (CRACK_MS - CRACK_PRE_MS)).coerceIn(0f, 1f)
        val open = (k * 4f).coerceIn(0f, 1f)
        val e = k * k
        out[0] = dir * (0.03f * w * open + 0.10f * w * e)
        out[1] = 0.04f * h * open + 1.6f * h * e
        out[2] = dir * (14f * open + 16f * e)
        out[3] = (1f - (k - 0.55f) / 0.45f).coerceIn(0f, 1f)
        out[4] = (1f - elapsedMs / CRACK_LINE_MS).coerceIn(0f, 1f)
    }

    fun crackAmp(textHeight: Float): Float = textHeight * 0.10f

    /**
     * Região de UMA metade da palavra, recortada pela rachadura em zigue-zague em x = [mid]. As duas
     * metades compartilham a mesma borda, então juntas cobrem a palavra inteira antes de se separarem.
     * [top]/[bottom] = altura do texto (onde o zigue-zague acontece); [padY] estende a região além disso.
     */
    fun crackHalfPath(
        out: Path, left: Float, right: Float, top: Float, bottom: Float,
        mid: Float, leftHalf: Boolean, amp: Float, padY: Float
    ) {
        out.reset()
        val edge = if (leftHalf) left else right
        out.moveTo(edge, top - padY)
        out.lineTo(mid, top - padY)
        val n = CRACK_OFFSETS.size - 1
        for (i in 0..n) out.lineTo(mid + CRACK_OFFSETS[i] * amp, top + (bottom - top) * i / n)
        out.lineTo(mid, bottom + padY)
        out.lineTo(edge, bottom + padY)
        out.close()
    }
}

/**
 * {sli} Deslizar: a palavra cai de fora do topo da tela até o seu lugar (acelerando, como na gravidade)
 * e dá um pequeno quique ao pousar. Todos os renderizadores usam as mesmas fórmulas; cada um só informa
 * a distância (px) do lugar da palavra até a borda de cima da tela/vídeo.
 */
object LyricSlideFx {
    /** Tempo da queda até o lugar. */
    const val FALL_MS = 460f
    /** Quique ao pousar. */
    const val BOUNCE_MS = 240f
    /** ms em que o efeito deixa de mudar visualmente. */
    const val SETTLE_MS = 740L

    /** 1 = totalmente fora do topo, 0 = no lugar. */
    fun remaining(elapsedMs: Float): Float {
        val k = (elapsedMs / FALL_MS).coerceIn(0f, 1f)
        return 1f - k * k
    }

    /** Deslocamento vertical (px, negativo = sobe) do quique depois de pousar. */
    fun bounceDy(elapsedMs: Float, sizePx: Float): Float {
        val u = (elapsedMs - FALL_MS) / BOUNCE_MS
        if (u <= 0f || u >= 1f) return 0f
        return -sizePx * 0.18f * sin(u * 3.1415927f) * (1f - u)
    }

    /** Deslocamento vertical total: [distanceToTopPx] = do topo da palavra até a borda superior (+ altura dela). */
    fun dy(elapsedMs: Float, distanceToTopPx: Float, sizePx: Float): Float =
        -remaining(elapsedMs) * distanceToTopPx + bounceDy(elapsedMs, sizePx)
}
