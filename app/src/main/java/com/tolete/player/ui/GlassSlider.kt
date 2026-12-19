package com.tolete.player.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private val GlassSliderHeight = 40.dp
private val GlassTrackHeight = 22.dp
private val GlassThumbSize = 28.dp

/**
 * Slider de vidro: o trilho é uma "cápsula" de vidro (fundo translúcido, brilho no topo e borda
 * clara) e o valor é um objeto de vidro arrastável dentro dela. Tem a mesma assinatura básica do
 * Slider do Material, então é só trocar. A cor de destaque vem do tema atual; as cores opcionais
 * permitem personalização sem acessar membros internos de SliderColors.
 */
@Composable
internal fun GlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    activeTrackColor: Color? = null,
    thumbColor: Color? = null,
    disabledActiveTrackColor: Color? = null,
    disabledThumbColor: Color? = null
) {
    val onChange by rememberUpdatedState(onValueChange)
    val onFinished by rememberUpdatedState(onValueChangeFinished)
    val start = valueRange.start
    val end = valueRange.endInclusive
    val fraction = if (end > start) ((value - start) / (end - start)).coerceIn(0f, 1f) else 0f
    var dragging by remember { mutableStateOf(false) }
    val thumbScale by animateFloatAsState(if (dragging) 1.12f else 1f, label = "glassThumbScale")
    val accent = if (LocalSettingsPmEnabled.current) LocalPm.current.accent else LocalAppColors.current.accent
    val activeColor = if (enabled) activeTrackColor ?: accent
    else disabledActiveTrackColor ?: activeTrackColor ?: accent
    val currentThumbColor = if (enabled) thumbColor ?: accent
    else disabledThumbColor ?: thumbColor ?: accent

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(GlassSliderHeight)
            .pointerInput(enabled, start, end, steps) {
                if (!enabled) return@pointerInput
                val pad = GlassThumbSize.toPx() / 2f
                detectTapGestures { offset ->
                    onChange(glassValueAt(offset.x, size.width.toFloat(), pad, start, end, steps))
                    onFinished?.invoke()
                }
            }
            .pointerInput(enabled, start, end, steps) {
                if (!enabled) return@pointerInput
                val pad = GlassThumbSize.toPx() / 2f
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        onChange(glassValueAt(offset.x, size.width.toFloat(), pad, start, end, steps))
                    },
                    onDragEnd = {
                        dragging = false
                        onFinished?.invoke()
                    },
                    onDragCancel = {
                        dragging = false
                        onFinished?.invoke()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        onChange(glassValueAt(change.position.x, size.width.toFloat(), pad, start, end, steps))
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val alpha = if (enabled) 1f else 0.45f
            drawGlassTrack(activeColor, alpha, steps)
            val pad = GlassThumbSize.toPx() / 2f
            val cx = pad + fraction * (size.width - 2f * pad)
            drawGlassFill(activeColor, alpha, from = 0f, to = cx)
            drawGlassThumb(currentThumbColor, alpha, cx, thumbScale)
        }
    }
}

/**
 * Versão com dois objetos arrastáveis (início e fim), para escolher um intervalo. Toca-se/arrasta-se
 * o objeto mais próximo do dedo; um nunca ultrapassa o outro.
 */
@Composable
internal fun GlassRangeSlider(
    value: ClosedFloatingPointRange<Float>,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    activeTrackColor: Color? = null,
    thumbColor: Color? = null,
    disabledActiveTrackColor: Color? = null,
    disabledThumbColor: Color? = null
) {
    val current by rememberUpdatedState(value)
    val onChange by rememberUpdatedState(onValueChange)
    val onFinished by rememberUpdatedState(onValueChangeFinished)
    val start = valueRange.start
    val end = valueRange.endInclusive
    fun frac(v: Float) = if (end > start) ((v - start) / (end - start)).coerceIn(0f, 1f) else 0f
    var dragging by remember { mutableStateOf(false) }
    var activeEnd by remember { mutableStateOf(false) }
    val thumbScale by animateFloatAsState(if (dragging) 1.12f else 1f, label = "glassRangeThumbScale")
    val accent = if (LocalSettingsPmEnabled.current) LocalPm.current.accent else LocalAppColors.current.accent
    val activeColor = if (enabled) activeTrackColor ?: accent
    else disabledActiveTrackColor ?: activeTrackColor ?: accent
    val currentThumbColor = if (enabled) thumbColor ?: accent
    else disabledThumbColor ?: thumbColor ?: accent

    fun applyThumb(v: Float) {
        val cur = current
        onChange(
            if (activeEnd) cur.start..max(v, cur.start)
            else minOf(v, cur.endInclusive)..cur.endInclusive
        )
    }

    fun pickThumb(v: Float) {
        val cur = current
        val dStart = abs(v - cur.start)
        val dEnd = abs(v - cur.endInclusive)
        activeEnd = if (dStart == dEnd) v > cur.start else dEnd < dStart
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(GlassSliderHeight)
            .pointerInput(enabled, start, end, steps) {
                if (!enabled) return@pointerInput
                val pad = GlassThumbSize.toPx() / 2f
                detectTapGestures { offset ->
                    val v = glassValueAt(offset.x, size.width.toFloat(), pad, start, end, steps)
                    pickThumb(v)
                    applyThumb(v)
                    onFinished?.invoke()
                }
            }
            .pointerInput(enabled, start, end, steps) {
                if (!enabled) return@pointerInput
                val pad = GlassThumbSize.toPx() / 2f
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        val v = glassValueAt(offset.x, size.width.toFloat(), pad, start, end, steps)
                        pickThumb(v)
                        applyThumb(v)
                    },
                    onDragEnd = {
                        dragging = false
                        onFinished?.invoke()
                    },
                    onDragCancel = {
                        dragging = false
                        onFinished?.invoke()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        applyThumb(glassValueAt(change.position.x, size.width.toFloat(), pad, start, end, steps))
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val alpha = if (enabled) 1f else 0.45f
            drawGlassTrack(activeColor, alpha, steps)
            val pad = GlassThumbSize.toPx() / 2f
            val span = size.width - 2f * pad
            val xs = pad + frac(value.start) * span
            val xe = pad + frac(value.endInclusive) * span
            drawGlassFill(activeColor, alpha, from = xs, to = xe)
            drawGlassThumb(currentThumbColor, alpha, xs, if (dragging && !activeEnd) thumbScale else 1f)
            drawGlassThumb(currentThumbColor, alpha, xe, if (dragging && activeEnd) thumbScale else 1f)
        }
    }
}

/** Converte a posição do dedo no valor (já "encaixado" nos passos, se houver). */
private fun glassValueAt(x: Float, width: Float, pad: Float, start: Float, end: Float, steps: Int): Float {
    val span = (width - 2f * pad).coerceAtLeast(1f)
    var f = ((x - pad) / span).coerceIn(0f, 1f)
    if (steps > 0) {
        val n = steps + 1
        f = (f * n).roundToInt().coerceIn(0, n) / n.toFloat()
    }
    return start + (end - start) * f
}

// ----------------------------------------------------------------------------------------------
// Desenho
// ----------------------------------------------------------------------------------------------

/** Cápsula de vidro: fundo translúcido, brilho no topo, borda clara e marcas dos passos. */
private fun DrawScope.drawGlassTrack(accent: Color, alpha: Float, steps: Int) {
    val trackH = GlassTrackHeight.toPx()
    val top = (size.height - trackH) / 2f
    val radius = CornerRadius(trackH / 2f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(0.22f * alpha), Color.White.copy(0.07f * alpha)),
            startY = top, endY = top + trackH
        ),
        topLeft = Offset(0f, top), size = Size(size.width, trackH), cornerRadius = radius
    )
    drawRoundRect(
        color = accent.copy(0.10f * alpha),
        topLeft = Offset(0f, top), size = Size(size.width, trackH), cornerRadius = radius
    )
    // reflexo de vidro no topo
    drawRoundRect(
        color = Color.White.copy(0.14f * alpha),
        topLeft = Offset(trackH * 0.4f, top + 1.5.dp.toPx()),
        size = Size(max(size.width - trackH * 0.8f, 0f), trackH * 0.3f),
        cornerRadius = CornerRadius(trackH * 0.15f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(0.65f * alpha), Color.White.copy(0.12f * alpha)),
            startY = top, endY = top + trackH
        ),
        topLeft = Offset(0f, top), size = Size(size.width, trackH), cornerRadius = radius,
        style = Stroke(1.2.dp.toPx())
    )
    if (steps in 1..24) {
        val pad = GlassThumbSize.toPx() / 2f
        for (i in 1..steps) {
            val x = pad + i / (steps + 1f) * (size.width - 2f * pad)
            drawCircle(Color.White.copy(0.28f * alpha), 1.5.dp.toPx(), Offset(x, size.height / 2f))
        }
    }
}

/** Parte "cheia" do trilho (do início até o objeto, ou entre os dois objetos). */
private fun DrawScope.drawGlassFill(accent: Color, alpha: Float, from: Float, to: Float) {
    val width = to - from
    if (width <= 0f) return
    val trackH = GlassTrackHeight.toPx()
    val top = (size.height - trackH) / 2f
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(accent.copy(0.30f * alpha), accent.copy(0.65f * alpha)),
            startX = from, endX = max(to, from + 1f)
        ),
        topLeft = Offset(from, top), size = Size(width, trackH), cornerRadius = CornerRadius(trackH / 2f)
    )
}

/** Objeto de vidro arrastável: esfera translúcida com borda clara e brilho especular. */
private fun DrawScope.drawGlassThumb(accent: Color, alpha: Float, cx: Float, scale: Float) {
    val cy = size.height / 2f
    val r = GlassThumbSize.toPx() / 2f * scale
    val center = Offset(cx, cy)
    drawCircle(Color.Black.copy(0.25f * alpha), r + 1.dp.toPx(), Offset(cx, cy + 1.5.dp.toPx()))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(0.95f * alpha), Color.White.copy(0.45f * alpha), accent.copy(0.40f * alpha)),
            center = Offset(cx - r * 0.3f, cy - r * 0.35f),
            radius = r * 1.5f
        ),
        radius = r, center = center
    )
    drawCircle(
        brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(0.9f * alpha), Color.White.copy(0.25f * alpha)),
            startY = cy - r, endY = cy + r
        ),
        radius = r, center = center, style = Stroke(1.2.dp.toPx())
    )
    drawOval(
        color = Color.White.copy(0.55f * alpha),
        topLeft = Offset(cx - r * 0.55f, cy - r * 0.82f),
        size = Size(r * 0.9f, r * 0.42f)
    )
}
