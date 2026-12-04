package com.tolete.player

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.tolete.player.data.LyricAnimation
import com.tolete.player.data.LyricStageEffect
import com.tolete.player.data.LyricWord
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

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
        alpha: Float = 1f
    ) {
        if (w <= 1f || h <= 1f || alpha <= 0.01f) return
        val resolved = if (effect == LyricStageEffect.MIX) {
            when (abs(seed) % 7) {
                0 -> LyricStageEffect.FIREWORKS
                1 -> LyricStageEffect.FIRE
                2 -> LyricStageEffect.TRAILS
                3 -> LyricStageEffect.SPARKS
                4 -> LyricStageEffect.RAIN
                5 -> LyricStageEffect.SNOW
                else -> LyricStageEffect.PETALS
            }
        } else effect
        val fadeIn = smooth(tMs / 320f)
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
            else -> Unit
        }
        p.shader = null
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
        const val BLEED_MS = 1800L
        const val BURN_MS = 1600L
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

    // ---------------------------------------------------------------------------------------------
    // Efeito de PALAVRA {crc}: linha da rachadura
    // ---------------------------------------------------------------------------------------------

    /** Risco branco em zigue-zague no meio da palavra, que aparece no instante da quebra e some rápido. */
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
 * {fal} queda (cai para fora da tela), {asc} ascensão (sobe para fora da tela) e {crc} quebrar
 * (quebra no meio). Funções puras, compartilhadas por Now Playing, popup e vídeo, para os três
 * ficarem idênticos.
 */
object LyricLeaveFx {
    /** Duração da saída vertical de {fal}/{asc}. */
    const val LEAVE_MS = 900f
    /** Tempo em que só a rachadura aparece, antes de as metades se separarem. */
    const val CRACK_PRE_MS = 140f
    /** Duração da rachadura (a linha branca some antes disso). */
    const val CRACK_LINE_MS = 220f
    /** Duração total da quebra, até as metades saírem de cena. */
    const val CRACK_MS = 1150f

    /** Deslocamentos horizontais (frações da amplitude) dos pontos do zigue-zague da rachadura. */
    val CRACK_OFFSETS = floatArrayOf(0f, -0.9f, 0.8f, -0.7f, 0.9f, -0.8f, 0.7f, 0f)

    fun isLeave(a: LyricAnimation): Boolean =
        a == LyricAnimation.FAL || a == LyricAnimation.ASC || a == LyricAnimation.CRC

    /** ms depois do fim da palavra em que o efeito deixa de mudar (palavra já fora de cena). */
    fun settleMs(a: LyricAnimation): Long = when (a) {
        LyricAnimation.FAL, LyricAnimation.ASC -> LEAVE_MS.toLong() + 40L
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
        val k = (elapsedMs / LEAVE_MS).coerceIn(0f, 1f)
        val e = k * k // acelera, como na gravidade (ou ganhando impulso, na subida)
        return (if (a == LyricAnimation.ASC) -1f else 1f) * e * distancePx
    }

    /** Inclinação (graus, sentido horário positivo) durante a saída. */
    fun leaveRot(a: LyricAnimation, elapsedMs: Float): Float {
        val k = (elapsedMs / LEAVE_MS).coerceIn(0f, 1f)
        val e = k * k
        return if (a == LyricAnimation.ASC) -8f * e else 16f * e
    }

    /** Opacidade da saída: fica cheia na maior parte do caminho e some perto do fim. */
    fun leaveAlpha(elapsedMs: Float): Float {
        val k = (elapsedMs / LEAVE_MS).coerceIn(0f, 1f)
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
