package com.tolete.player.ui

import androidx.compose.ui.draw.alpha
import android.content.Intent
import com.tolete.player.LyricsPopupOverlay
import com.tolete.player.LyricSlideFx
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.positionInWindow

import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import com.tolete.player.ui.MusicViewModel.AudioOutputBackend

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioManager
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.Crossfade
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Share
import androidx.media3.common.Player
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.rememberCoroutineScope
import com.tolete.player.data.LyricsSearchResult
import com.tolete.player.data.UpdateManager
import com.tolete.player.data.durationLabel
import com.tolete.player.data.isFromNewerLyron
import com.tolete.player.data.newerLyronWarning
import com.tolete.player.data.LyricsSource
import com.tolete.player.data.LyricsType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.State
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.provider.Settings
import android.net.Uri
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import androidx.compose.ui.text.font.Font
import androidx.compose.runtime.DisposableEffect
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import android.app.Activity
import coil.compose.AsyncImage
import coil.ImageLoader
import coil.decode.GifDecoder
import coil.request.ImageRequest
import com.tolete.player.R
import com.tolete.player.data.LyricLine
import com.tolete.player.data.LyricAnimation
import com.tolete.player.LyricLeaveFx
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalConfiguration
import com.tolete.player.data.LyricStageEffect
import com.tolete.player.data.LyricsEmbedder
import com.tolete.player.data.LyricsSubtitleExporter
import com.tolete.player.data.LyricsSubtitleStyle
import com.tolete.player.data.LyricsExtractor
import com.tolete.player.data.Track
import com.tolete.player.video.LyricsVideoGenerator
import com.tolete.player.video.WaveformExtractor
import com.tolete.player.video.LyricsVideoStyle
import com.tolete.player.visualizer.AudioTap
import com.tolete.player.visualizer.MilkSession
import com.tolete.player.visualizer.MilkVisualizer
import com.tolete.player.visualizer.ProjectMNative
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

/**
 * Até 2 linhas de letra; reduz a fonte automaticamente até o texto caber
 * na largura disponível (quebra suave na 2ª linha se necessário).
 */
/**
 * Contorno das letras desenhado com o MESMO método do popup de letras: Paint nativo em modo
 * STROKE (junta arredondada) por baixo e o preenchimento por cima. A largura do traço é dobrada
 * porque metade fica escondida sob o preenchimento: a borda visível tem [borderWidthDp] dp.
 */
@Composable
private fun rememberLyricTypeface(
    family: FontFamily?,
    weight: FontWeight,
    italic: Boolean
): android.graphics.Typeface {
    val resolver = androidx.compose.ui.platform.LocalFontFamilyResolver.current
    val state = remember(family, weight, italic) {
        resolver.resolve(
            family,
            weight,
            if (italic) androidx.compose.ui.text.font.FontStyle.Italic
            else androidx.compose.ui.text.font.FontStyle.Normal,
            androidx.compose.ui.text.font.FontSynthesis.All
        )
    }
    return (state.value as? android.graphics.Typeface) ?: android.graphics.Typeface.DEFAULT
}

private class LyricLayoutHolder {
    var layout: android.text.StaticLayout? = null
    var baseline = 0f
}

/** Texto de várias linhas, centralizado, com contorno (linhas simples / sem karaokê). */
@Composable
private fun OutlinedLyricText(
    text: String,
    color: Color,
    borderColor: Color,
    borderWidthDp: Float,
    fontSize: androidx.compose.ui.unit.TextUnit,
    fontFamily: FontFamily?,
    fontWeight: FontWeight,
    italic: Boolean,
    lineHeightMul: Float,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE
) {
    val tf = rememberLyricTypeface(fontFamily, fontWeight, italic)
    val density = LocalDensity.current
    val sizePx = with(density) { fontSize.toPx() }
    val strokePx = borderWidthDp * 2f * density.density
    val paint = remember { android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
    val holder = remember { LyricLayoutHolder() }
    androidx.compose.ui.layout.Layout(
        content = {},
        modifier = modifier.drawBehind {
            val sl = holder.layout ?: return@drawBehind
            drawIntoCanvas { c ->
                val nc = c.nativeCanvas
                if (strokePx > 0f) {
                    paint.style = android.graphics.Paint.Style.STROKE
                    paint.strokeWidth = strokePx
                    paint.strokeJoin = android.graphics.Paint.Join.ROUND
                    paint.color = borderColor.copy(alpha = borderColor.alpha * color.alpha).toArgb()
                    sl.draw(nc)
                }
                paint.style = android.graphics.Paint.Style.FILL
                paint.strokeWidth = 0f
                paint.color = color.toArgb()
                sl.draw(nc)
            }
        },
        measurePolicy = { _, constraints ->
            paint.textSize = sizePx
            paint.typeface = tf
            val w = if (constraints.hasBoundedWidth) constraints.maxWidth
            else paint.measureText(text).toInt().coerceAtLeast(1)
            val natural = paint.fontMetricsInt.let { it.descent - it.ascent }
            val sl = android.text.StaticLayout.Builder
                .obtain(text, 0, text.length, paint, w.coerceAtLeast(1))
                .setAlignment(android.text.Layout.Alignment.ALIGN_CENTER)
                .setIncludePad(false)
                .setLineSpacing((lineHeightMul * sizePx - natural).coerceAtLeast(0f), 1f)
                .setMaxLines(maxLines)
                .setEllipsize(android.text.TextUtils.TruncateAt.END)
                .build()
            holder.layout = sl
            layout(constraints.constrainWidth(w), constraints.constrainHeight(sl.height)) {}
        }
    )
}

/** Uma palavra do karaokê com contorno (mesmo Paint STROKE + FILL do popup) e efeitos de pintura. */
@Composable
private fun OutlinedWordText(
    text: String,
    color: Color,
    borderColor: Color,
    borderWidthDp: Float,
    fontSize: androidx.compose.ui.unit.TextUnit,
    fontFamily: FontFamily?,
    fontWeight: FontWeight,
    italic: Boolean,
    lineHeightMul: Float,
    shadow: androidx.compose.ui.graphics.Shadow?,
    modifier: Modifier = Modifier,
    /** Sombra longa (extrusão diagonal): comprimento em px e cor. 0 = desligada. */
    extrudePx: Float = 0f,
    extrudeColor: Color = Color.Transparent,
    /**
     * Efeito "digitar": só os primeiros [revealChars] caracteres aparecem, mas o espaço da palavra
     * inteira já é reservado — assim a linha não encolhe/cresce (antes o texto era cortado e a
     * largura mudava a cada letra). -1 = mostra tudo.
     */
    revealChars: Int = -1
) {
    val tf = rememberLyricTypeface(fontFamily, fontWeight, italic)
    val density = LocalDensity.current
    val sizePx = with(density) { fontSize.toPx() }
    val strokePx = borderWidthDp * 2f * density.density
    val paint = remember { android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
    val holder = remember { LyricLayoutHolder() }
    androidx.compose.ui.layout.Layout(
        content = {},
        modifier = modifier.drawBehind {
            drawIntoCanvas { c ->
                val nc = c.nativeCanvas
                paint.textSize = sizePx
                paint.typeface = tf
                val clipped = revealChars in 0 until text.length
                if (clipped) {
                    val revealX = paint.measureText(text, 0, revealChars)
                    nc.save()
                    nc.clipRect(-sizePx, -sizePx * 2f, revealX + strokePx * 0.5f, holder.baseline + sizePx * 2f)
                }
                // Sombra longa: cópias deslocadas na diagonal, da mais distante para a mais próxima.
                if (extrudePx > 0.5f && extrudeColor.alpha > 0.01f) {
                    val steps = (extrudePx / 1.5f).toInt().coerceIn(2, 18)
                    paint.style = android.graphics.Paint.Style.FILL
                    paint.strokeWidth = 0f
                    paint.color = extrudeColor.toArgb()
                    for (i in steps downTo 1) {
                        val d = extrudePx * i / steps
                        nc.drawText(text, d * 0.6f, holder.baseline + d * 0.8f, paint)
                    }
                }
                if (strokePx > 0f) {
                    paint.style = android.graphics.Paint.Style.STROKE
                    paint.strokeWidth = strokePx
                    paint.strokeJoin = android.graphics.Paint.Join.ROUND
                    paint.color = borderColor.copy(alpha = borderColor.alpha * color.alpha).toArgb()
                    // Com contorno, a sombra/brilho vai no traço (o preenchimento fica nítido por cima).
                    if (shadow != null && shadow.blurRadius > 0f) {
                        paint.setShadowLayer(shadow.blurRadius, shadow.offset.x, shadow.offset.y, shadow.color.toArgb())
                    }
                    nc.drawText(text, 0f, holder.baseline, paint)
                    if (shadow != null) paint.clearShadowLayer()
                }
                paint.style = android.graphics.Paint.Style.FILL
                paint.strokeWidth = 0f
                paint.color = color.toArgb()
                if (shadow != null && strokePx <= 0f && shadow.blurRadius > 0f) {
                    paint.setShadowLayer(shadow.blurRadius, shadow.offset.x, shadow.offset.y, shadow.color.toArgb())
                }
                nc.drawText(text, 0f, holder.baseline, paint)
                if (shadow != null) paint.clearShadowLayer()
                if (clipped) nc.restore()
            }
        },
        measurePolicy = { _, constraints ->
            paint.textSize = sizePx
            paint.typeface = tf
            val fm = paint.fontMetrics
            val asc = -fm.ascent
            val desc = fm.descent
            val w = Math.ceil(paint.measureText(text).toDouble()).toInt().coerceAtLeast(1)
            val h = Math.ceil((lineHeightMul * sizePx).toDouble()).toInt().coerceAtLeast(1)
            // Entrelinha distribuída de forma proporcional ao ascent/descent (como o Text do Compose).
            val extra = (h - (asc + desc)).coerceAtLeast(0f)
            holder.baseline = extra * asc / (asc + desc) + asc
            layout(constraints.constrainWidth(w), constraints.constrainHeight(h)) {}
        }
    )
}

@Composable
private fun AutoSizeSingleLineLyric(
    text: String,
    baseFontSize: androidx.compose.ui.unit.TextUnit,
    fontFamily: androidx.compose.ui.text.font.FontFamily?,
    color: Color,
    modifier: Modifier = Modifier,
    minFontSizeSp: Float = 11f,
    maxLines: Int = 2,
    borderColor: Color = Color.Black,
    borderWidth: Float = 0f
) {
    val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()
    BoxWithConstraints(modifier = modifier) {
        val maxWidthPx = constraints.maxWidth
        // Busca binária: maior fonte em que o texto cabe em até [maxLines] linhas.
        val fontSizeSp = remember(text, baseFontSize, maxWidthPx, fontFamily, maxLines) {
            if (text.isEmpty() || maxWidthPx <= 0) {
                baseFontSize.value.coerceAtLeast(minFontSizeSp)
            } else {
                var lo = minFontSizeSp
                var hi = baseFontSize.value.coerceAtLeast(minFontSizeSp)
                var best = lo
                repeat(14) {
                    val mid = (lo + hi) / 2f
                    val layout = textMeasurer.measure(
                        text = androidx.compose.ui.text.AnnotatedString(text),
                        style = androidx.compose.ui.text.TextStyle(
                            fontSize = mid.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = fontFamily,
                            textAlign = TextAlign.Center
                        ),
                        constraints = androidx.compose.ui.unit.Constraints(
                            maxWidth = maxWidthPx
                        ),
                        maxLines = maxLines,
                        softWrap = true,
                        overflow = TextOverflow.Clip
                    )
                    val fits = !layout.hasVisualOverflow && layout.lineCount <= maxLines
                    if (fits) {
                        best = mid
                        lo = mid
                    } else {
                        hi = mid
                    }
                }
                best
            }
        }
        if (borderWidth > 0f) {
            OutlinedLyricText(
                text = text,
                color = color,
                borderColor = borderColor,
                borderWidthDp = borderWidth,
                fontSize = fontSizeSp.sp,
                fontFamily = fontFamily,
                fontWeight = FontWeight.Medium,
                italic = false,
                lineHeightMul = 1.25f,
                maxLines = maxLines,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Text(
                text = text,
                textAlign = TextAlign.Center,
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.Medium,
                color = color,
                maxLines = maxLines,
                softWrap = true,
                overflow = TextOverflow.Ellipsis,
                fontFamily = fontFamily,
                lineHeight = (fontSizeSp * 1.25f).sp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun formatSampleRate(hz: Int): String =
    if (hz <= 0) "—"
    else if (hz % 1000 == 0) "${hz / 1000} kHz"
    else String.format(Locale.getDefault(), "%.1f kHz", hz / 1000.0)

private fun formatChannels(n: Int): String = when (n) {
    0 -> "—"
    1 -> "Mono"
    2 -> "Estéreo"
    6 -> "5.1"
    8 -> "7.1"
    else -> "$n canais"
}

private fun technicalInfo(t: Track): List<String> = buildList {
    if (t.bitrate > 0) add("${Math.round(t.bitrate / 1000.0)} kbps")
    if (t.sampleRate > 0) add(formatSampleRate(t.sampleRate))
    if (t.bitDepth > 0) add("${t.bitDepth}-bit")
    // codec shown as icon instead of text when available
    if (t.channels > 0) add(formatChannels(t.channels))
}

/** O parser já grava em endMs o prazo de 1,5 s do backing vocal; não somar outra janela. */
/**
 * Índices (principal, backing, tradução) das linhas ativas em [pos]; -1 = nenhuma.
 * A tradução ({tr}) é ligada à linha principal pela ORDEM das linhas, nunca por tempo.
 * Sem alocações: roda a cada quadro dentro de um derivedStateOf.
 */
/**
 * Índices ativos: principais sobrepostas + backing + tradução.
 * Várias linhas "comuns" com o mesmo tempo (ou que ainda não expiraram) ficam ativas juntas.
 */
private data class ActiveLineSet(
    val mainIndices: List<Int>,
    val bgIdx: Int,
    val trIdx: Int
)

private fun isMainLineVisible(line: LyricLine, positionMs: Long): Boolean {
    if (line.timeMs < 0 || positionMs < line.timeMs) return false
    val parsedEnd = line.endMs.takeIf { it > line.timeMs }
    var lastTimedWord = -1L
    for (w in line.words) if (w.timeMs > lastTimedWord) lastTimedWord = w.timeMs
    val expiration = parsedEnd
        ?: ((if (lastTimedWord >= 0L) lastTimedWord else line.timeMs).coerceAtLeast(0L) + 2_200L)
    return positionMs <= expiration
}

private fun computeActiveLineIndices(synced: List<LyricLine>, pos: Long): ActiveLineSet {
    if (synced.isEmpty()) return ActiveLineSet(emptyList(), -1, -1)
    val solo = com.tolete.player.backingSoloAt(synced, pos)
    if (solo >= 0) return ActiveLineSet(emptyList(), solo, -1)
    val mains = mutableListOf<Int>()
    var lastBgIdx = -1
    var lastStartedMain = -1
    for (i in synced.indices) {
        val l = synced[i]
        if (l.timeMs > pos) break
        when {
            l.isTranslation -> Unit
            l.isBackground -> {
                if (isBackingLineVisible(l, pos)) lastBgIdx = i
            }
            else -> lastStartedMain = i
        }
    }
    // Só a linha mais recente fica sozinha na tela. Uma linha anterior só aparece junto se o tempo FINAL
    // dela vier explicitamente DEPOIS do início da mais recente (sobreposição declarada na letra).
    if (lastStartedMain >= 0) {
        val newest = synced[lastStartedMain]
        for (i in 0 until lastStartedMain) {
            val l = synced[i]
            if (l.isTranslation || l.isBackground) continue
            if (l.endMs > l.timeMs && l.endMs > newest.timeMs && pos <= l.endMs) mains += i
        }
        mains += lastStartedMain
    }
    val primaryMain = mains.lastOrNull() ?: -1
    val trIdx = if (primaryMain >= 0) pairedTranslationIndex(synced, primaryMain) else -1
    return ActiveLineSet(mains, lastBgIdx, trIdx)
}

private fun isBackingLineVisible(line: LyricLine, positionMs: Long): Boolean {
    val parsedEnd = line.endMs.takeIf { it > line.timeMs }
    // Maior tempo de palavra sem alocar listas (roda a cada quadro).
    var lastTimedWord = -1L
    for (w in line.words) if (w.timeMs > lastTimedWord) lastTimedWord = w.timeMs
    val expiration = parsedEnd ?: ((if (lastTimedWord >= 0L) lastTimedWord else line.timeMs).coerceAtLeast(0L) + 1_500L)
    return positionMs <= expiration
}

/**
 * Para efeitos de tela cheia iguais em linhas consecutivas, devolve o início do bloco
 * (primeira linha do run) para manter a animação contínua sem reiniciar.
 */
internal data class ContinuousStageRun(
    val effect: LyricStageEffect,
    val startTimeMs: Long,
    val durationMs: Long,
    val key: String
)

internal fun continuousStageRun(
    lines: List<LyricLine>,
    activeIndex: Int
): ContinuousStageRun? {
    if (activeIndex !in lines.indices) return null
    val effect = lines[activeIndex].stageEffect
    if (effect == LyricStageEffect.NONE) return null
    var startIdx = activeIndex
    while (startIdx > 0) {
        val prev = lines[startIdx - 1]
        if (prev.isTranslation || prev.isBackground) {
            startIdx--
            continue
        }
        if (prev.stageEffect != effect) break
        startIdx--
    }
    // Pula traduções/backing no início do run
    while (startIdx < activeIndex &&
        (lines[startIdx].isTranslation || lines[startIdx].isBackground)
    ) {
        startIdx++
    }
    val startLine = lines[startIdx]
    val nextLineStart = (startIdx + 1 until lines.size).firstOrNull {
        !lines[it].isTranslation && !lines[it].isBackground && lines[it].timeMs > startLine.timeMs
    }?.let { lines[it].timeMs }
    val endTime = startLine.endMs.takeIf { it > startLine.timeMs } ?: nextLineStart
        ?: startLine.words.mapNotNull { it.endMs.takeIf { e -> e > startLine.timeMs } }.maxOrNull()
        ?: (startLine.timeMs + 4_000L)
    return ContinuousStageRun(
        effect = effect,
        startTimeMs = startLine.timeMs,
        durationMs = (endTime - startLine.timeMs).coerceAtLeast(500L),
        key = "${effect.name}|${startLine.timeMs}"
    )
}

@Composable
private fun LyricStageEffectFadeLayer(
    run: ContinuousStageRun?,
    positionMs: Long,
    modifier: Modifier = Modifier
) {
    var lastRun by remember { mutableStateOf<ContinuousStageRun?>(null) }
    LaunchedEffect(run) {
        if (run != null) lastRun = run
    }
    val alpha by animateFloatAsState(
        targetValue = if (run == null) 0f else 1f,
        animationSpec = tween(durationMillis = if (run == null) 400 else 0),
        label = "lyricStageFadeOut"
    )
    LaunchedEffect(run, alpha) {
        if (run == null && alpha <= 0f) lastRun = null
    }
    val visibleRun = run ?: lastRun ?: return
    LyricStageEffectOverlay(
        effect = visibleRun.effect,
        lineKey = visibleRun.key,
        startOffsetMs = (positionMs - visibleRun.startTimeMs).coerceAtLeast(0L),
        stageDurationMs = visibleRun.durationMs,
        modifier = modifier.graphicsLayer { this.alpha = alpha }
    )
}

private fun codecDrawableRes(codec: String?): Int? {
    if (codec.isNullOrBlank()) return null
    val c = codec.lowercase()
    return when {
        c.contains("mp3") || c.contains("mpeg") -> R.drawable.mp3
        c.contains("flac") -> R.drawable.flac
        c.contains("aac") || c.contains("m4a") -> R.drawable.aac
        c.contains("alac") -> R.drawable.alac
        c.contains("wav") || c.contains("pcm") -> R.drawable.wav
        c.contains("ogg") || c.contains("vorbis") || c.contains("opus") -> R.drawable.ogg
        c.contains("dsd") || c.contains("dsf") || c.contains("dff") -> R.drawable.dsd
        else -> null
    }
}

/** Fundo borrado isolado — evita refazer blur a cada atualização de posição. */
@Composable
private fun NowPlayingBlurredBackground(artPath: String?) {
    Crossfade(
        targetState = artPath,
        animationSpec = tween(500),
        label = "background",
        modifier = Modifier.fillMaxSize()
    ) { art ->
        if (art != null) {
            AsyncImage(
                model = File(art),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(14.dp, BlurredEdgeTreatment.Unbounded)
            )
        } else {
            Box(Modifier.fillMaxSize().background(AppGradient))
        }
    }
}

@Composable
fun NowPlayingScreen(
    track: Track,
    isPlaying: Boolean,
    playButtonIsPlaying: Boolean = isPlaying,
    shuffle: Boolean,
    repeatMode: Int = Player.REPEAT_MODE_OFF,
    queue: List<Track>,
    isFavorite: Boolean,
    lyricsFontPath: String? = null,
    lyricsTranslationFontPath: String? = null,
    getPosition: () -> Long,
    /** Duração real do player (Media3); usada quando a tag do arquivo está ausente (ex.: Dolby). */
    playerDurationMs: Long = 0L,
    onClose: () -> Unit,
    onPrevious: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit = {},
    onSkipToQueueItem: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit = {},
    onToggleFavoriteTrack: (Track) -> Unit = {},
    onDeleteTrack: (Track) -> Unit = {},
    onPlayNextFromQueue: (Track) -> Unit = {},
    pinnedQueueIds: Set<String> = emptySet(),
    onTogglePinQueue: (Track) -> Unit = {},
    isFavoriteCheck: (String) -> Boolean = { false },
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onAddTracksToPlaylist: (List<Track>) -> Unit = {},
    onEditTags: () -> Unit = {},
    onEditLyrics: () -> Unit = {},
    onAddToBlacklist: () -> Unit = {},
    artistNames: List<String>,
    onOpenArtist: (String) -> Unit,
    onOpenContainingFolder: () -> Unit = {},
    /** Gêneros da faixa (já divididos pelo separador do app) e navegação ao tocar num gênero. */
    genreNames: List<String> = emptyList(),
    onOpenGenre: (String) -> Unit = {},
    onOpenAlbum: () -> Unit,
    loadLyrics: suspend () -> List<LyricLine>,
    searchLyrics: suspend (String, String) -> List<LyricsSearchResult> = { _, _ -> emptyList() },
    embedLyricsResult: suspend (LyricsSearchResult, com.tolete.player.data.LyricsEmbedder.Target, Boolean) -> List<LyricLine> = { _, _, _ -> emptyList() },
    appColors: AppColors = DefaultAppColors,
    milkPresets: List<String> = emptyList(),
    onDeletePreset: (String) -> Unit = {},
    milkIntervalSec: Int = 30,
    milkSwitchMode: String = "TIME",
    milkPresetOrder: String = "RANDOM",
    milkFavoritesOnly: Boolean = false,
    lyricsFontSize: Float = 22f,
    lyricsPrimaryColor: Int = 0xFFFFFFFF.toInt(),
    lyricsSecondaryColor: Int = 0x66FFFFFF,
    lyricsBorderColor: Int = 0xFF000000.toInt(),
    lyricsBorderWidth: Float = 0f,
    lyricsBackingBorderColor: Int = lyricsBorderColor,
    lyricsBackingBorderWidth: Float = lyricsBorderWidth,
    lyricsTranslationBorderColor: Int = lyricsBorderColor,
    lyricsTranslationBorderWidth: Float = lyricsBorderWidth,
    lyricsTranslationColor: Int = 0xFFB0BEC5.toInt(),
    lyricsBackingColor: Int = 0xFFCE93D8.toInt(),
    lyricsBackingSecondaryColor: Int = 0x99CE93D8.toInt(),
    playCount: Int = 0,
    firstPlayedAt: Long? = null,
    lastPlayedAt: Long = 0L,
    lyricsPopupEnabled: Boolean = false,
    onLyricsPopupEnabledChange: (Boolean) -> Unit = {},
    seekBarStyle: SeekBarStyle = SeekBarStyle.Standard,
    seekWaveformTheme: WaveformTheme = WaveformTheme.BARS,
    liveWaveformEnabled: Boolean = false,
    liveWaveformFps: Int = 30,
    immersiveNowPlaying: Boolean = false,
    getPlaybackSpeed: () -> Float = { 1f },
    onPlaybackSpeed: (Float) -> Unit = {},
    lyricsEmphasisFontPath: String? = null,
    lyricsBackingFontPath: String? = null,
    audioOutputMode: AudioOutputBackend = AudioOutputBackend.DEFAULT,
    lastFmUsername: String? = null,
    libraryTracks: List<Track> = emptyList(),
    openLastFmTrackInfo: Boolean = false,
    onLastFmTrackInfoConsumed: () -> Unit = {},
    openLyricsSearchRequested: Boolean = false,
    onLyricsSearchRequestConsumed: () -> Unit = {},
    openNewtonLyricsRequested: Boolean = false,
    onNewtonLyricsRequestConsumed: () -> Unit = {},
    openNewtonQueueRequested: Boolean = false,
    onNewtonQueueRequestConsumed: () -> Unit = {}
) {
    // Mantém a tela acesa enquanto o Now Playing estiver aberto
    KeepScreenOn()

    var showFullscreenVisualizer by remember { mutableStateOf(false) }
    DisposableEffect(showFullscreenVisualizer) {
        LyricsPopupOverlay.fullscreenVisualizerOpen = showFullscreenVisualizer
        onDispose { LyricsPopupOverlay.fullscreenVisualizerOpen = false }
    }

    // Modo imersivo: esconde barra de status e de navegação enquanto o Now Playing estiver aberto
    val view = LocalView.current
    DisposableEffect(immersiveNowPlaying || showFullscreenVisualizer) {
        if (!immersiveNowPlaying && !showFullscreenVisualizer) {
            return@DisposableEffect onDispose { }
        }
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevBehavior = controller?.systemBarsBehavior
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            if (prevBehavior != null) controller.systemBarsBehavior = prevBehavior
        }
    }

    // Visualizador .milk: liga ao tocar na capa, desliga ao tocar no visualizador
    var showVisualizer by remember { mutableStateOf(false) }
    var presetLocked by remember { mutableStateOf(false) }
    var forcePresetPath by remember { mutableStateOf<String?>(null) }
    var currentPresetPath by remember { mutableStateOf<String?>(null) }
    var showPresetPicker by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(getPosition()) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var showExactJump by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showShareAudioDialog by remember { mutableStateOf(false) }
    val nowPlayingMenuScrollState = rememberScrollState()
    var showTechDetails by remember { mutableStateOf(false) }
    var techPillShowsPreset by remember(track.id) { mutableStateOf(false) }
    // Com o visualizador ProjectM ativo a pill fica no menu de presets e não volta sozinha para as
    // informações técnicas (nem ao trocar de faixa); só muda se o usuário arrastar a pill.
    var pillInfoWhileVisualizer by remember { mutableStateOf(false) }
    LaunchedEffect(showVisualizer) { pillInfoWhileVisualizer = false }
    val pillShowsPreset = milkPresets.isNotEmpty() &&
        (if (showVisualizer) !pillInfoWhileVisualizer else techPillShowsPreset)
    var showLastFmTrackInfo by remember(track.id) { mutableStateOf(false) }
    var showOutputInfo by remember { mutableStateOf(false) }
    var showPlaybackSpeedDialog by remember { mutableStateOf(false) }
    var playbackSpeedDraft by remember { mutableFloatStateOf(getPlaybackSpeed().coerceIn(0.25f, 2f)) }
    var pendingDeleteTrack by remember { mutableStateOf<Track?>(null) }
    var showArtistMenu by remember(track.id) { mutableStateOf(false) }
    var showLyricsSearch by remember { mutableStateOf(false) }
    var showLyricsContributionDialog by remember(track.id) { mutableStateOf(false) }
    var lyricsSyncByDraft by remember(track.id) { mutableStateOf("") }
    var pendingLyricsContribution by remember(track.id) { mutableStateOf<List<LyricLine>?>(null) }
    var showFullLyrics by remember { mutableStateOf(false) }
    var showVideoDialog by remember { mutableStateOf(false) }
    var videoProgressHidden by remember { mutableStateOf(false) }

    LaunchedEffect(openLastFmTrackInfo, track.id) {
        if (openLastFmTrackInfo) {
            showLastFmTrackInfo = true
            onLastFmTrackInfoConsumed()
        }
    }
    LaunchedEffect(openLyricsSearchRequested) {
        if (openLyricsSearchRequested) {
            showLyricsSearch = true
            onLyricsSearchRequestConsumed()
        }
    }
    var showEqualizer by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }
    val sleepState by com.tolete.player.SleepTimer.state.collectAsState()
    // Isola o estado por faixa: Compose não pode reutilizar a letra da faixa anterior enquanto
    // o carregamento local da próxima faixa ainda está em andamento.
    var lyrics by remember(track.id) { mutableStateOf<List<LyricLine>>(emptyList()) }
    LaunchedEffect(openNewtonLyricsRequested, track.id) {
        if (openNewtonLyricsRequested) {
            val loaded = try { loadLyrics() } catch (_: Exception) { emptyList() }
            lyrics = loaded
            if (loaded.isEmpty()) showLyricsSearch = true else showFullLyrics = true
            onNewtonLyricsRequestConsumed()
        }
    }
    LaunchedEffect(openNewtonQueueRequested, track.id) {
        if (openNewtonQueueRequested) {
            showQueue = true
            onNewtonQueueRequestConsumed()
        }
    }
    // Animação de coração grande sobre a capa (favoritar / desfavoritar)
    var heartBurst by remember { mutableStateOf<Boolean?>(null) } // true = fav, false = unfav, null = idle
    var prevFavorite by remember(track.id) { mutableStateOf(isFavorite) }
    // Direção e variedade da animação de troca de capa
    var artNavForward by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val secretPrefs = remember(context) {
        context.getSharedPreferences("tolete", Context.MODE_PRIVATE)
    }
    var pendingSubtitleContent by remember { mutableStateOf<String?>(null) }
    var pendingSubtitleExtension by remember { mutableStateOf("ass") }
    var showSubtitleFormatDialog by remember { mutableStateOf(false) }
    val subtitleDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val content = pendingSubtitleContent
        val extension = pendingSubtitleExtension
        pendingSubtitleContent = null
        if (uri != null && !content.isNullOrBlank()) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val output = context.contentResolver.openOutputStream(uri)
                            ?: throw IllegalStateException("Não foi possível abrir o destino escolhido")
                        output.use { it.write(content.toByteArray(Charsets.UTF_8)) }
                    }
                    Toast.makeText(context, "Arquivo .$extension salvo", Toast.LENGTH_SHORT).show()
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    Log.e("SubtitleExport", "Falha ao gravar legenda .$extension", error)
                    Toast.makeText(context, "Falha ao salvar o arquivo .$extension", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    var showCastDialog by remember { mutableStateOf(false) }
    var pendingAssImport by remember { mutableStateOf<Pair<Track, List<LyricLine>>?>(null) }
    val assImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        // A faixa é fixada aqui: se a música trocar antes de confirmar, a letra não vai para a errada.
        val target = track
        if (uri != null) scope.launch {
            val lines = withContext(Dispatchers.IO) {
                try {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    val utf16 = bytes != null && bytes.size > 1 &&
                        (bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() ||
                            bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte())
                    bytes?.let {
                        com.tolete.player.data.LyricsAssImporter.parse(
                            String(it, if (utf16) Charsets.UTF_16 else Charsets.UTF_8)
                        )
                    }.orEmpty()
                } catch (e: Exception) {
                    Log.e("SubtitleImport", "Falha ao ler o ASS", e)
                    emptyList()
                }
            }
            if (lines.isEmpty()) {
                Toast.makeText(context, "Nenhuma fala encontrada nesse arquivo ASS", Toast.LENGTH_LONG).show()
            } else pendingAssImport = target to lines
        }
    }
    fun startSubtitleExport(asAss: Boolean, progressiveFill: Boolean = true) {
        showSubtitleFormatDialog = false
        scope.launch {
            val extension = if (asAss) "ass" else "srt"
            try {
                val sourceLines = try {
                    if (lyrics.isNotEmpty()) lyrics
                    else withContext(Dispatchers.IO) {
                        val external = LyricsEmbedder.loadExternalLrc(track)
                        if (external.isNotEmpty()) external else LyricsExtractor.loadEmbedded(context, track)
                    }
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    emptyList()
                }
                if (sourceLines.isEmpty()) {
                    Toast.makeText(context, "Nenhuma letra sincronizada encontrada", Toast.LENGTH_LONG).show()
                    return@launch
                }
                val style = LyricsSubtitleStyle(
                    fontName = lyricsFontPath?.substringAfterLast('/')?.substringBeforeLast('.')
                        ?.takeIf { it.isNotBlank() } ?: "Arial",
                    fontSizeSp = lyricsFontSize,
                    primaryArgb = lyricsPrimaryColor,
                    secondaryArgb = lyricsSecondaryColor,
                    outlineArgb = lyricsBorderColor,
                    outlineWidthDp = lyricsBorderWidth
                )
                val content = withContext(Dispatchers.Default) {
                    if (asAss) LyricsSubtitleExporter.toAss(sourceLines, style, progressiveFill)
                    else LyricsSubtitleExporter.toSrt(sourceLines, style)
                }
                if (content.isBlank()) {
                    Toast.makeText(context, "A letra não tem timestamps para exportar", Toast.LENGTH_LONG).show()
                    return@launch
                }
                pendingSubtitleContent = content
                pendingSubtitleExtension = extension
                val safeName = "${track.artist} - ${track.title}"
                    .replace(Regex("""[\\/:*?"<>|]"""), "_")
                    .replace(Regex("[\\p{Cntrl}]"), "_")
                    .take(120)
                    .trim()
                    .ifBlank { "letra" }
                subtitleDocumentLauncher.launch("$safeName.$extension")
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                pendingSubtitleContent = null
                Log.e("SubtitleExport", "Falha ao preparar ou iniciar exportação .$extension", error)
                Toast.makeText(context, "Não foi possível exportar .$extension", Toast.LENGTH_LONG).show()
            }
        }
    }
    val animatedCoverPrefKey = remember(track.albumKey, track.album, track.albumArtist, track.artist, track.id) {
        animatedCoverPreferenceKey(track)
    }
    var animatedCoverUriText by remember(secretPrefs, animatedCoverPrefKey) {
        mutableStateOf(secretPrefs.getString(animatedCoverPrefKey, null))
    }
    var pendingAnimatedCoverPrefKey by remember { mutableStateOf<String?>(null) }
    // Escolha só desta música: null = segue o álbum; ORIGINAL = capa própria parada; senão, um Uri.
    val trackCoverPrefKey = remember(track.id) { animatedCoverTrackPreferenceKey(track) }
    var trackCoverChoice by remember(trackCoverPrefKey) {
        mutableStateOf(secretPrefs.getString(trackCoverPrefKey, null))
    }
    var showAnimatedCoverDialog by remember { mutableStateOf(false) }
    val effectiveCoverUriText = when (trackCoverChoice) {
        null -> animatedCoverUriText
        TRACK_COVER_ORIGINAL -> null
        else -> trackCoverChoice
    }
    fun setTrackCover(value: String?) {
        val previous = trackCoverChoice?.takeIf { it != TRACK_COVER_ORIGINAL }
        secretPrefs.edit().apply {
            if (value == null) remove(trackCoverPrefKey) else putString(trackCoverPrefKey, value)
        }.apply()
        trackCoverChoice = value
        previous?.let { releaseAnimatedCoverPermissionIfUnused(context, Uri.parse(it)) }
    }
    LaunchedEffect(animatedCoverPrefKey) {
        if (!secretPrefs.contains(animatedCoverPrefKey)) {
            val legacyUri = secretPrefs.getString("secret_animated_cover_uri", null)
            if (!legacyUri.isNullOrBlank()) {
                secretPrefs.edit().putString(animatedCoverPrefKey, legacyUri)
                    .remove("secret_animated_cover_uri").apply()
                animatedCoverUriText = legacyUri
            }
        }
    }
    val animatedCoverPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) {
            pendingAnimatedCoverPrefKey = null
        } else scope.launch {
            val targetPrefKey = pendingAnimatedCoverPrefKey ?: animatedCoverPrefKey
            // A capa de single (só desta música) também pode ser uma imagem parada.
            val forTrack = targetPrefKey.startsWith(TRACK_COVER_PREFIX)
            val validationError = withContext(Dispatchers.IO) {
                val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
                if (forTrack && mime.startsWith("image/") && mime != "image/gif") null
                else validateAnimatedCover(context, uri)
            }
            if (validationError != null) {
                Toast.makeText(context, validationError, Toast.LENGTH_LONG).show()
                pendingAnimatedCoverPrefKey = null
            } else {
                val previousUri = secretPrefs.getString(targetPrefKey, null)?.let(Uri::parse)
                try {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: Exception) { }
                secretPrefs.edit().putString(targetPrefKey, uri.toString()).apply()
                if (targetPrefKey == animatedCoverPrefKey) animatedCoverUriText = uri.toString()
                if (targetPrefKey == trackCoverPrefKey) trackCoverChoice = uri.toString()
                pendingAnimatedCoverPrefKey = null
                if (previousUri != null && previousUri != uri) {
                    releaseAnimatedCoverPermissionIfUnused(context, previousUri)
                }
            }
        }
    }
    // Retorno do app auxiliar (Lyron Toolbox): ao voltar com sucesso, grava a
    // capa baixada e atualiza o Now Playing na hora, sem precisar reabrir o
    // dialogo. Se vier RESULT_OK sem caminho (ou cancelado), procura o arquivo
    // ja salvo na pasta Lyron/Animated Covers pelo nome do album.
    val animatedCoverDownloaderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        scope.launch {
            val found: java.io.File? = withContext(Dispatchers.IO) {
                val outPath = if (result.resultCode == Activity.RESULT_OK) {
                    result.data?.getStringExtra("output_path")
                } else null
                val fromExtra = outPath?.takeIf { it.isNotBlank() }?.let { path ->
                    val f = java.io.File(path)
                    if (f.isFile && f.length() > 0) f else null
                }
                fromExtra ?: findAnimatedCoverInFolder(track)
            }
            if (found != null) {
                val uriText = found.toURI().toString()
                secretPrefs.edit().putString(animatedCoverPrefKey, uriText).apply()
                animatedCoverUriText = uriText
                Toast.makeText(context, "Capa animada aplicada: ${found.name}", Toast.LENGTH_LONG).show()
            } else if (result.resultCode == Activity.RESULT_OK) {
                Toast.makeText(context, "Baixador concluiu, mas a capa nao foi encontrada na pasta Lyron/Animated Covers.", Toast.LENGTH_LONG).show()
            }
        }
    }
    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
        if (granted) onLyricsPopupEnabledChange(true)
    }
    var milkPresetFavorites by remember {
        mutableStateOf(
            context.getSharedPreferences("tolete", android.content.Context.MODE_PRIVATE)
                .getStringSet("milk_preset_favs", emptySet())?.toSet() ?: emptySet()
        )
    }
    LaunchedEffect(milkPresetFavorites) {
        context.getSharedPreferences("tolete", android.content.Context.MODE_PRIVATE)
            .edit().putStringSet("milk_preset_favs", milkPresetFavorites).apply()
    }

    fun chooseAutomaticPreset(): String? {
        val pool = if (milkFavoritesOnly) {
            milkPresets.filter { java.io.File(it).name in milkPresetFavorites }
        } else milkPresets
        if (pool.isEmpty()) return null
        if (milkPresetOrder == "SEQUENTIAL") {
            // Ordem alfabética pelo nome do arquivo, a partir do preset atual
            val ordered = pool.sortedBy {
                java.io.File(it).nameWithoutExtension.lowercase(java.util.Locale.ROOT)
            }
            val currentIndex = ordered.indexOf(currentPresetPath)
            return if (currentIndex < 0) ordered.first()
            else ordered[(currentIndex + 1) % ordered.size]
        }
        return pool.filterNot { it == currentPresetPath }.ifEmpty { pool }.randomOrNull()
    }

    // Modo por música: não consulta o intervalo. Se o visualizador for ligado depois da mudança,
    // escolhe um preset do pool atual; se já estava ligado, troca na transição da faixa.
    LaunchedEffect(
        track.id, milkSwitchMode, showVisualizer, milkPresets,
        milkPresetOrder, milkFavoritesOnly, milkPresetFavorites, presetLocked
    ) {
        if (milkSwitchMode == "TRACK" && showVisualizer && !presetLocked) {
            // Religar o visualizador na MESMA faixa (voltou da capa / reabriu o Tocando agora)
            // mantém o preset que estava; só uma faixa nova sorteia outro.
            if (MilkSession.presetTrackId != track.id) {
                MilkSession.presetTrackId = track.id
                chooseAutomaticPreset()?.let { if (it != currentPresetPath) forcePresetPath = it }
            }
        }
    }

    // Modo por tempo: o contador fica no MilkVisualizer (soma só o tempo em que o preset é visto
    // seguidamente) e chama de volta aqui; troca apenas o preset, nunca a música.

    LaunchedEffect(isFavorite, track.id) {
        if (isFavorite != prevFavorite) {
            heartBurst = isFavorite
            prevFavorite = isFavorite
            // favoritar: ~0.9s; desfavoritar.gif: 1.1s
            kotlinx.coroutines.delay(if (isFavorite) 900L else 1100L)
            heartBurst = null
        }
    }

    // Posição da UI geral (menos frequente) + posição fina para karaokê em tela cheia
    val lyricsPositionState = remember { mutableLongStateOf(getPosition()) }
    var lyricsPosition by lyricsPositionState
    // Enquanto arrasta ou logo após seek, não deixa o ticker do player puxar a barra de volta
    var isDraggingSeek by remember { mutableStateOf(false) }
    var pendingSeekMs by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(track.id, isPlaying) {
        position = getPosition()
        lyricsPosition = position
        // Não zera pendingSeekMs aqui: um seek feito pausado ainda precisa confirmar
        var pendingSince = if (pendingSeekMs != null) System.currentTimeMillis() else 0L
        while (true) {
            // Atualização a cada frame: 48–80 ms fazia a palavra avançar em blocos visíveis
            // e a transição podia ser substituída antes de terminar em versos curtos.
            delay(if (isPlaying) (if (showFullLyrics) 16 else 32) else 100)
            val p = getPosition()
            lyricsPosition = p
            if (isDraggingSeek || dragFraction != null) continue
            val pending = pendingSeekMs
            if (pending != null) {
                if (pendingSince == 0L) pendingSince = System.currentTimeMillis()
                // Confirma quando o player chega perto do alvo, ou desiste após ~1,5s
                if (kotlin.math.abs(p - pending) <= 250L || System.currentTimeMillis() - pendingSince > 1500L) {
                    pendingSeekMs = null
                    pendingSince = 0L
                    position = p
                }
                continue
            }
            pendingSince = 0L
            if (!isPlaying) {
                // Pausado: sincroniza se o player mudou (seek externo / rota de áudio)
                if (kotlin.math.abs(p - position) > 80L) position = p
                continue
            }
            // Em reprodução: atualiza com limiar menor para a seekbar não "saltar"
            if (kotlin.math.abs(p - position) >= 80L || p < position) {
                position = p
            }
        }
    }

    // Carrega letras sempre que a faixa muda — limpa na hora para não “vazar” a letra anterior.
    // A leitura do disco corre SEPARADA da carga completa (que pode ficar presa na rede) e, como no
    // popup, continua tentando enquanto a tela não tiver letra. Antes desistia após ~10 s e a letra
    // já salva só aparecia saindo e voltando para esta tela.
    LaunchedEffect(track.id) {
        lyrics = emptyList()
        launch {
            var waitMs = 400L
            while (lyrics.isEmpty()) {
                kotlinx.coroutines.delay(waitMs)
                if (lyrics.isNotEmpty()) break
                val found = withContext(Dispatchers.IO) {
                    try {
                        com.tolete.player.data.LyricsAutoFetch.loadLocal(context.applicationContext, track)
                    } catch (e: Exception) {
                        Log.w("NowPlayingLyrics", "falha ao ler a letra de ${track.title}", e)
                        emptyList()
                    }
                }
                if (found.isNotEmpty() && lyrics.isEmpty()) {
                    Log.w("NowPlayingLyrics", "letra de ${track.title} só apareceu na releitura")
                    lyrics = found
                }
                waitMs = (waitMs + 600L).coerceAtMost(3_000L)
            }
        }
        val loaded = try {
            loadLyrics()
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            emptyList()
        }
        // Um resultado vazio nunca apaga uma letra que outra leitura já encontrou.
        if (loaded.isNotEmpty()) lyrics = loaded
    }

    // O popup (ou outra rotina) pode baixar/gravar a letra DEPOIS da carga inicial desta tela.
    // Antes só havia 4 releituras nos primeiros ~10 s; depois disso a letra só aparecia ao trocar
    // de faixa. Agora qualquer letra baixada/gravada (LyricsAutoFetch.revision) recarrega a tela.
    val lyricsRevision by com.tolete.player.data.LyricsAutoFetch.revision.collectAsState()
    LaunchedEffect(track.id, lyricsRevision) {
        val id = track.id
        val found = withContext(Dispatchers.IO) {
            com.tolete.player.data.LyricsAutoFetch.loadLocal(context.applicationContext, track)
        }
        if (found.isNotEmpty() && id == track.id) lyrics = found
    }

    val duration = when {
        playerDurationMs > 0L -> playerDurationMs
        track.duration > 0L -> track.duration
        else -> 1L
    }
    val fraction = dragFraction ?: (position.toFloat() / duration).coerceIn(0f, 1f)

    // ── Waveform da seekbar: só trabalha quando esse estilo está ativo ─────────────
    val seekWaveActive = seekBarStyle == SeekBarStyle.Waveform
    val liveWaveActive = seekWaveActive && liveWaveformEnabled
    val seekPeaksDurationMs = if (track.duration > 0L) track.duration else playerDurationMs
    var seekPeaks by remember(track.id) {
        mutableStateOf<FloatArray?>(
            if (seekWaveActive && !liveWaveformEnabled && seekPeaksDurationMs > 0L)
                WaveformExtractor.seekCached(track.id, seekPeaksDurationMs)
            else null
        )
    }
    var seekPeaksFailed by remember(track.id) { mutableStateOf(false) }
    // Envelope estático só quando NÃO está em modo ao vivo
    LaunchedEffect(track.id, seekPeaksDurationMs, seekWaveActive, liveWaveformEnabled) {
        if (!seekWaveActive || liveWaveformEnabled || seekPeaksDurationMs <= 0L || seekPeaks != null) return@LaunchedEffect
        if (WaveformExtractor.seekKnownFailed(track.id, seekPeaksDurationMs)) {
            seekPeaksFailed = true
            return@LaunchedEffect
        }
        seekPeaksFailed = false
        val result = withContext(Dispatchers.IO) {
            WaveformExtractor.extractForSeekBar(
                context = context.applicationContext,
                uri = track.uri,
                key = track.id,
                durationMs = seekPeaksDurationMs,
                cancelled = { !isActive }
            )
        }
        if (result != null) seekPeaks = result else seekPeaksFailed = true
    }

    // ── Waveform ao vivo (posição atual): snapshot do AudioTap a N fps ────────────
    // Buffer de PCM reutilizado (evita alocação a cada frame). ~0,6 s a 48 kHz.
    val livePcmBuf = remember { FloatArray(32_000 * 2) }
    // Estado suavizado: as barras ficam no lugar (só mudam de altura), como no vídeo de fundo branco.
    val liveSmoothed = remember { FloatArray(480) }
    var livePeaks by remember { mutableStateOf<FloatArray?>(null) }
    // Mantém o AudioTap alimentado enquanto a seekbar ao vivo estiver ativa
    DisposableEffect(liveWaveActive) {
        if (liveWaveActive) AudioTap.acquire()
        onDispose { if (liveWaveActive) AudioTap.release() }
    }
    LaunchedEffect(liveWaveActive, liveWaveformFps, isPlaying) {
        if (!liveWaveActive) {
            livePeaks = null
            return@LaunchedEffect
        }
        val periodMs = (1000L / liveWaveformFps.coerceIn(30, 90)).coerceAtLeast(8L)
        while (isActive) {
            if (isPlaying) {
                // Usa o áudio que está tocando agora, sem antecipar a animação da waveform.
                val frames = AudioTap.snapshotRecent(livePcmBuf, 24_000)
                if (frames > 32) {
                    // ~480 colunas no máximo; o SeekBar reduz depois conforme a largura
                    // Suavização forte + decay → as barras “pulsam no lugar” em vez de deslizarem.
                    livePeaks = pcmToLiveSpectrumAmpsSmoothed(
                        pcm = livePcmBuf,
                        frames = frames,
                        sampleRate = AudioTap.effectiveSampleRate(),
                        cols = 480,
                        smoothed = liveSmoothed,
                        attack = 0.56f,
                        release = 0.14f
                    )
                }
            } else {
                // Em pausa: decai suavemente para o silêncio
                var any = false
                for (i in liveSmoothed.indices) {
                    if (liveSmoothed[i] > 0.04f) {
                        liveSmoothed[i] *= 0.92f
                        any = true
                    } else {
                        liveSmoothed[i] = 0.04f
                    }
                }
                if (any) livePeaks = liveSmoothed.copyOf()
            }
            delay(periodMs)
        }
    }
    // Quando ao vivo, usamos livePeaks; senão o envelope estático
    val effectivePeaks = if (liveWaveActive) livePeaks else seekPeaks
    val effectivePeaksFailed = if (liveWaveActive) false else seekPeaksFailed

    val shownPosition = dragFraction?.let { (it * duration).toLong() } ?: position

    // Linha ativa (só sincronizadas com timeMs >= 0)
    val synced = remember(lyrics) { lyrics.filter { it.timeMs >= 0 } }
    // Linhas ativas simultâneas: principal + tradução + backing.
    // A tradução ({tr}) é ligada à linha principal pela ORDEM das linhas (a tradução logo depois,
    // ou logo antes no mesmo instante), nunca por comparação de tempo — assim ela sempre aparece
    // junto da principal e jamais ocupa o lugar dela.
    // A linha ativa usa a posição FINA (a mesma do karaokê) e não a posição "grossa" da UI dividida
    // por 50 ms: antes a troca de linha podia atrasar dezenas de ms — bem visível em letras rápidas.
    // O derivedStateOf só invalida a tela quando a linha de fato muda (não a cada quadro).
    val activeIdxState = remember(synced, isPlaying) {
        derivedStateOf {
            val pos = if (isPlaying) lyricsPosition else position
            computeActiveLineIndices(synced, pos)
        }
    }
    val activeSet = activeIdxState.value
    val activeMainLines = remember(synced, activeSet) {
        activeSet.mainIndices.mapNotNull { synced.getOrNull(it) }
    }
    // Se o player ainda estiver antes do primeiro timestamp (ou só houver backing/tradução
    // ativa), não deixe o painel parecer sem letra: mostre a próxima linha principal disponível.
    val visibleMainLines = remember(activeMainLines, synced, activeSet) {
        activeMainLines.ifEmpty {
            // Backing sozinho: não puxa a próxima linha principal para a tela.
            if (activeSet.bgIdx >= 0) emptyList() else listOfNotNull(synced.firstOrNull {
                !it.isBackground && !it.isTranslation && it.text.isNotBlank()
            })
        }
    }
    val activeLine = activeMainLines.lastOrNull()
    val activeBgLine = synced.getOrNull(activeSet.bgIdx)
    val activeTrLine = synced.getOrNull(activeSet.trIdx)

    val lyricsFont = remember(lyricsFontPath) {
        BuiltInFonts.resolveFamily(lyricsFontPath)
    }
    val lyricsTranslationFont = remember(lyricsTranslationFontPath, lyricsFontPath) {
        BuiltInFonts.resolveFamily(lyricsTranslationFontPath) ?: BuiltInFonts.resolveFamily(lyricsFontPath)
    }
    val lyricsBackingFont = remember(lyricsBackingFontPath, lyricsFontPath) {
        BuiltInFonts.resolveFamily(lyricsBackingFontPath) ?: BuiltInFonts.resolveFamily(lyricsFontPath)
    }
    val lyricsEmphasisFont = remember(lyricsEmphasisFontPath, lyricsFontPath) {
        BuiltInFonts.resolveFamily(lyricsEmphasisFontPath)
    }

    val layout = rememberLayoutScale()
    val isLandscape = layout.widthDp > layout.heightDp
    val hPad = when { isLandscape -> 10.dp; layout.compact -> 14.dp; else -> layout.dp(24) }
    val titleSp = when { isLandscape -> 17.sp; layout.compact -> 20.sp; else -> layout.sp(24) }
    val artistSp = when { isLandscape -> 12.sp; layout.compact -> 14.sp; else -> layout.sp(16) }
    val playBtn = when { isLandscape -> 48.dp; layout.compact -> 56.dp; else -> layout.dp(64) }
    val sideBtn = when { isLandscape -> 38.dp; layout.compact -> 44.dp; else -> layout.dp(52) }
    val iconSm = when { isLandscape -> 30.dp; layout.compact -> 36.dp; else -> layout.dp(40) }
    val topBarH = when { isLandscape -> 40.dp; layout.compact -> 48.dp; else -> 56.dp }

    val playerMenuBackdrop = rememberGraphicsLayer()
    var playerMenuBackdropOrigin by remember {
        mutableStateOf<androidx.compose.ui.geometry.Offset>(androidx.compose.ui.geometry.Offset.Zero)
    }
    // Não captura o GLSurfaceView do visualizer no backdrop de vidro — gera artefatos
    // e o Surface fura o menu. Com preset aberto, usa menu sem sample do GL.
    val capturePlayerBackdrop = LocalMenuVisualStyle.current == MenuVisualStyle.GLASS &&
        GlassConfig.quality != GlassQuality.LIGHT &&
        (showMenu || showArtistMenu || showQueue) &&
        !showVisualizer

    CompositionLocalProvider(
        LocalGlassBackdrop provides playerMenuBackdrop,
        LocalGlassBackdropOrigin provides playerMenuBackdropOrigin
    ) {
    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { playerMenuBackdropOrigin = it.positionOnScreen() }
            .drawWithContent {
                if (capturePlayerBackdrop) {
                    playerMenuBackdrop.record { this@drawWithContent.drawContent() }
                    drawLayer(playerMenuBackdrop)
                } else {
                    drawContent()
                }
            }
            .background(Color(0xFF0B0B14))
            .clickable(interactionSource = null, indication = null, onClick = {})
    ) {
        // Composable isolado: só redesenha quando a capa muda, não a cada tick de posição.
        NowPlayingBlurredBackground(artPath = track.artPath)
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(0.35f), Color.Black.copy(0.50f), Color.Black.copy(0.75f))
                    )
                )
        )

        // Efeito de linha ({fwk} {fir} {trl} {spk} {mix} {brk} {glc} {bkg} {dnd}…): tela inteira,
        // POR CIMA da capa e do visualizador (inclusive o de tela cheia, que usa zIndex 5), sempre
        // que a linha ativa tiver efeito. O Canvas não trata toque, então os botões continuam
        // funcionando por baixo. Mesmo efeito em linhas consecutivas continua sem reiniciar.
        if (!showFullLyrics) {
            val activeMainIdx = activeSet.mainIndices.lastOrNull() ?: -1
            val run = continuousStageRun(synced, activeMainIdx)
            val pos = if (isPlaying) lyricsPosition else position
            LyricStageEffectFadeLayer(
                run = run,
                positionMs = pos,
                modifier = Modifier.fillMaxSize().zIndex(6f)
            )
        }

        if (!showFullscreenVisualizer) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = hPad)
            ) {
            // Top bar
            Row(
                Modifier.fillMaxWidth().height(topBarH),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose, modifier = Modifier.offset(x = (-12).dp)) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Fechar", modifier = Modifier.size(32.dp))
                }
                Text(
                    "Tocando agora",
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Mais opções")
                    }
                    AppDropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        scrollState = nowPlayingMenuScrollState,
                        shape = RoundedCornerShape(16.dp),
                        lensEnabled = true,
                        modifier = Modifier.appMenuOutline(RoundedCornerShape(16.dp))
                            .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.70f).dp)
                    ) {
                        LensMenuItem(
                            text = {
                                Text("Visualizador em tela cheia", color = MaterialTheme.colorScheme.onSurface)
                            },
                            onClick = {
                                showMenu = false
                                when {
                                    !ProjectMNative.isAvailable -> Toast.makeText(
                                        context,
                                        "Visualizador indisponível nesta versão do app",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    milkPresets.isEmpty() -> Toast.makeText(
                                        context,
                                        "Importe presets .milk em Configurações › Visualizador",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    else -> {
                                        showVisualizer = true
                                        showFullscreenVisualizer = true
                                    }
                                }
                            }
                        )
                        // Capa animada agora é pública (não precisa mais desbloquear)
                        LensMenuItem(
                            text = { Text("Capa animada", color = MaterialTheme.colorScheme.onSurface) },
                            onClick = {
                                showMenu = false
                                showAnimatedCoverDialog = true
                            }
                        )
                        SecretFeatureRegistry.unlocked(context).forEach { feature ->
                            when (feature) {
                                SecretFeature.ANIMATED_COVER -> { /* já mostrado acima como item público */ }
                                SecretFeature.LRC_TO_ASS -> LensMenuItem(
                                    text = { Text(feature.menuLabel, color = MaterialTheme.colorScheme.onSurface) },
                                    onClick = {
                                        showMenu = false
                                        showSubtitleFormatDialog = true
                                    }
                                )
                            }
                        }
                        LensMenuItem(
                            text = { Text("Transmitir (Chromecast)", color = MaterialTheme.colorScheme.onSurface) },
                            onClick = {
                                showMenu = false
                                showCastDialog = true
                            }
                        )
                        LensMenuItem(
                            text = { Text("Compartilhar música", color = MaterialTheme.colorScheme.onSurface) },
                            onClick = {
                                showMenu = false
                                showShareAudioDialog = true
                            }
                        )
                        LensMenuItem(
                            text = {
                                Text("Adicionar a uma playlist", color = MaterialTheme.colorScheme.onSurface)
                            },
                            onClick = {
                                showMenu = false
                                onAddToPlaylist()
                            }
                        )
                        LensMenuItem(
                            text = {
                                Text("Editar tags", color = MaterialTheme.colorScheme.onSurface)
                            },
                            onClick = {
                                showMenu = false
                                onEditTags()
                            }
                        )
                        LensMenuItem(
                            text = {
                                Text("Colocar na blacklist", color = MaterialTheme.colorScheme.onSurface)
                            },
                            onClick = {
                                showMenu = false
                                onAddToBlacklist()
                            }
                        )
                        LensMenuItem(
                            text = {
                                Text("Buscar letra", color = MaterialTheme.colorScheme.onSurface)
                            },
                            onClick = {
                                showMenu = false
                                showLyricsSearch = true
                            }
                        )
                        LensMenuItem(
                            text = {
                                Text(
                                    if (lyricsPopupEnabled) "Desativar letras em popup" else "Ativar letras em popup",
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                showMenu = false
                                if (lyricsPopupEnabled) {
                                    onLyricsPopupEnabledChange(false)
                                } else {
                                    val hasOverlay = Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
                                        Settings.canDrawOverlays(context)
                                    if (hasOverlay) {
                                        onLyricsPopupEnabledChange(true)
                                    } else {
                                        val intent = Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                        overlayPermissionLauncher.launch(intent)
                                    }
                                }
                            }
                        )
                        LensMenuItem(
                            text = {
                                Text("Editar letra", color = MaterialTheme.colorScheme.onSurface)
                            },
                            onClick = {
                                showMenu = false
                                onEditLyrics()
                            }
                        )
                        LensMenuItem(
                            text = {
                                Text("Compartilhar letra completa (.lrc + .txt)", color = MaterialTheme.colorScheme.onSurface)
                            },
                            onClick = {
                                showMenu = false
                                scope.launch {
                                    val linesForShare = lyrics.takeIf { current ->
                                        current.any { it.text.isNotBlank() || it.words.any { word -> word.text.isNotBlank() } }
                                    } ?: try {
                                        loadLyrics().also { loaded -> if (loaded.isNotEmpty()) lyrics = loaded }
                                    } catch (_: Exception) {
                                        emptyList()
                                    }
                                    if (linesForShare.none { it.text.isNotBlank() || it.words.any { word -> word.text.isNotBlank() } }) {
                                        Toast.makeText(context, "Nenhuma letra disponível para compartilhar", Toast.LENGTH_SHORT).show()
                                        return@launch
                                    }
                                    val configuredName = context
                                        .getSharedPreferences("tolete", android.content.Context.MODE_PRIVATE)
                                        .getString(LyricsContributionShareHelper.SYNC_BY_PREFERENCE_KEY, "")
                                        .orEmpty()
                                        .trim()
                                    if (configuredName.isNotBlank()) {
                                        LyricsContributionShareHelper.share(context, track, linesForShare, configuredName)
                                    } else {
                                        lyricsSyncByDraft = ""
                                        pendingLyricsContribution = linesForShare
                                        showLyricsContributionDialog = true
                                    }
                                }
                            }
                        )
                        LensMenuItem(
                            text = { Text("Compartilhar letra completa em ZIP (.lrc + .txt)", color = MaterialTheme.colorScheme.onSurface) },
                            onClick = {
                                showMenu = false
                                scope.launch {
                                    val lines = lyrics.takeIf { current -> current.any { it.text.isNotBlank() || it.words.any { w -> w.text.isNotBlank() } } }
                                        ?: try { loadLyrics().also { if (it.isNotEmpty()) lyrics = it } } catch (_: Exception) { emptyList() }
                                    TrackShareHelper.shareLyricsZip(context, track, lines)
                                }
                            }
                        )
                        if (!lastFmUsername.isNullOrBlank()) {
                            LensMenuItem(
                                text = { Text("Informações de scrobbles", color = MaterialTheme.colorScheme.onSurface) },
                                onClick = {
                                    showMenu = false
                                    showLastFmTrackInfo = true
                                }
                            )
                        }
                        LensMenuItem(
                            text = {
                                Text(
                                    sleepMenuLabel(sleepState),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                showMenu = false
                                showSleepTimer = true
                            }
                        )
                        LensMenuItem(
                            text = {
                                Text(
                                    "Velocidade: ${(getPlaybackSpeed() * 100f).toInt()}%",
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                playbackSpeedDraft = getPlaybackSpeed().coerceIn(0.25f, 2f)
                                showMenu = false
                                showPlaybackSpeedDialog = true
                            }
                        )
                        LensMenuItem(
                            text = {
                                Text("Gerar foto do trecho", color = MaterialTheme.colorScheme.onSurface)
                            },
                            onClick = {
                                showMenu = false
                                // Linhas completas (não só o texto): a foto aplica o destaque {des}
                                val lyric = activeLine?.takeIf { it.text.isNotBlank() }
                                val linesToShare = if (lyric != null) {
                                    listOf(lyric)
                                } else {
                                    lyrics.filter { it.text.isNotBlank() }.take(15)
                                }
                                if (linesToShare.isEmpty()) {
                                    android.widget.Toast.makeText(
                                        context,
                                        "Nenhuma letra disponível para gerar foto",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    android.widget.Toast.makeText(
                                        context,
                                        "Gerando foto…",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                    LyricsShareHelper.shareSnippet(context, track, linesToShare)
                                }
                            }
                        )
                        LensMenuItem(
                            text = {
                                Text("Gerar vídeo", color = MaterialTheme.colorScheme.onSurface)
                            },
                            onClick = {
                                showMenu = false
                                when {
                                    LyricsVideoGenerator.isRunning() -> {
                                        videoProgressHidden = false
                                        android.widget.Toast.makeText(
                                            context,
                                            "Já existe um vídeo sendo gerado",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    // Também abre sem letra: o gerador faz vídeo só com capa/visualizador
                                    else -> showVideoDialog = true
                                }
                            }
                        )
                        LensMenuItem(
                            text = {
                                Text("Saída de áudio", color = MaterialTheme.colorScheme.onSurface)
                            },
                            onClick = {
                                showMenu = false
                                showOutputInfo = true
                            }
                        )
                        LensMenuItem(
                            text = {
                                Text("Excluir arquivo", color = MaterialTheme.colorScheme.error)
                            },
                            onClick = {
                                showMenu = false
                                pendingDeleteTrack = track
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            }
                        )
                    }
                }
            }


            // ── Blocos reutilizados pelo layout vertical e pelo horizontal ──
            val pillContent: @Composable () -> Unit = {
            val info = technicalInfo(track)
            val codecRes = codecDrawableRes(track.codec)
            val infoPillModifier = Modifier
                .padding(horizontal = 4.dp, vertical = 6.dp)
                .fillMaxWidth()
                .height(36.dp)
                .pointerInput(milkPresets.size, currentPresetPath, techPillShowsPreset, showVisualizer, pillInfoWhileVisualizer) {
                    var dragDistance = 0f
                    val threshold = 48.dp.toPx()
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            // Qualquer lado com deslocamento suficiente alterna entre
                            // informações técnicas e o menu de presets
                            if (kotlin.math.abs(dragDistance) >= threshold && milkPresets.isNotEmpty()) {
                                if (showVisualizer) pillInfoWhileVisualizer = !pillInfoWhileVisualizer
                                else techPillShowsPreset = !techPillShowsPreset
                            }
                            dragDistance = 0f
                        },
                        onHorizontalDrag = { change, amount ->
                            dragDistance += amount
                            change.consume()
                        }
                    )
                }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (info.isNotEmpty() || codecRes != null || milkPresets.isNotEmpty()) {
                    if (pillShowsPreset) {
                        PresetGlassBar(
                            presetPath = currentPresetPath,
                            isFavorite = currentPresetPath?.let {
                                java.io.File(it).name in milkPresetFavorites
                            } == true,
                            onFavorite = {
                                currentPresetPath?.let { path ->
                                    val name = java.io.File(path).name
                                    milkPresetFavorites = if (name in milkPresetFavorites) {
                                        milkPresetFavorites - name
                                    } else milkPresetFavorites + name
                                }
                            },
                            onOpenList = { showPresetPicker = true },
                            modifier = infoPillModifier
                        )
                    } else {
                        Row(
                            modifier = infoPillModifier
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.22f),
                                            Color.White.copy(alpha = 0.08f),
                                            Color.White.copy(alpha = 0.14f)
                                        )
                                    ),
                                    CircleShape
                                )
                                .border(1.dp, Color.White.copy(0.30f), CircleShape)
                                .clickable { showTechDetails = true }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (codecRes != null) {
                                Image(
                                    painter = painterResource(codecRes),
                                    contentDescription = track.codec,
                                    modifier = Modifier
                                        .height(18.dp)
                                        .padding(end = if (info.isNotEmpty()) 8.dp else 0.dp)
                                )
                            }
                            if (info.isNotEmpty()) {
                                Text(
                                    info.joinToString("  ·  "),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.92f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            }

            val coverBox: @Composable (androidx.compose.ui.unit.Dp, androidx.compose.ui.unit.Dp) -> Unit = { side, topPadding ->
                    Box(
                        Modifier
                            .padding(top = topPadding)
                            .size(side)
                            .pointerInput(track.id, milkPresets.size) {
                                detectTapGestures(
                                    onDoubleTap = { onToggleFavorite() },
                                    onTap = {
                                        when {
                                            showVisualizer -> showVisualizer = false
                                            !ProjectMNative.isAvailable -> Toast.makeText(
                                                context,
                                                "Visualizador indisponível nesta versão do app",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            milkPresets.isEmpty() -> Toast.makeText(
                                                context,
                                                "Importe presets .milk em Configurações › Visualizador",
                                                Toast.LENGTH_LONG
                                            ).show()
                                            else -> showVisualizer = true
                                        }
                                    }
                                )
                            }
                            .pointerInput(track.id, showVisualizer, milkPresets.size, currentPresetPath) {
                                var totalX = 0f
                                var totalY = 0f
                                detectDragGestures(
                                    onDragEnd = {
                                        when {
                                            // deslizar para cima → bloqueia preset
                                            totalY < -80f && kotlin.math.abs(totalY) > kotlin.math.abs(totalX) -> {
                                                if (showVisualizer) {
                                                    presetLocked = true
                                                    Toast.makeText(context, "Preset bloqueado", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                            // deslizar para baixo → desbloqueia preset
                                            totalY > 80f && kotlin.math.abs(totalY) > kotlin.math.abs(totalX) -> {
                                                if (showVisualizer && presetLocked) {
                                                    presetLocked = false
                                                    Toast.makeText(context, "Preset desbloqueado", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                            // com visualizer: esquerda/direita trocam preset ALEATORIAMENTE; sem: trocam faixa
                                            totalX < -80f && kotlin.math.abs(totalX) > kotlin.math.abs(totalY) -> {
                                                if (showVisualizer && milkPresets.isNotEmpty()) {
                                                    val candidates = milkPresets.filter { it != currentPresetPath }
                                                    val next = (candidates.ifEmpty { milkPresets }).random()
                                                    forcePresetPath = next
                                                    currentPresetPath = next
                                                } else {
                                                    artNavForward = true
                                                    onNext()
                                                }
                                            }
                                            totalX > 80f && kotlin.math.abs(totalX) > kotlin.math.abs(totalY) -> {
                                                if (showVisualizer && milkPresets.isNotEmpty()) {
                                                    val candidates = milkPresets.filter { it != currentPresetPath }
                                                    val prev = (candidates.ifEmpty { milkPresets }).random()
                                                    forcePresetPath = prev
                                                    currentPresetPath = prev
                                                } else {
                                                    artNavForward = false
                                                    onPrevious()
                                                }
                                            }
                                        }
                                        totalX = 0f
                                        totalY = 0f
                                    },
                                    onDragCancel = { totalX = 0f; totalY = 0f },
                                    onDrag = { _, amount ->
                                        totalX += amount.x
                                        totalY += amount.y
                                    }
                                )
                            }
                    ) {
                        // Próxima: capa rola da direita → esquerda; anterior: esquerda → direita
                        AnimatedContent(
                            targetState = track.id to track.artPath,
                            transitionSpec = {
                                val forward = artNavForward
                                (slideInHorizontally(
                                    initialOffsetX = { full -> if (forward) full else -full },
                                    animationSpec = tween(420, easing = FastOutSlowInEasing)
                                ) + fadeIn(tween(280))) togetherWith
                                    (slideOutHorizontally(
                                        targetOffsetX = { full -> if (forward) -full else full },
                                        animationSpec = tween(360, easing = FastOutSlowInEasing)
                                    ) + fadeOut(tween(240)))
                            },
                            label = "artCarousel",
                            modifier = Modifier.fillMaxSize()
                        ) { (_, path) ->
                            ArtImage(
                                path = path,
                                size = side,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.shadow(24.dp, RoundedCornerShape(20.dp))
                            )
                        }
                        effectiveCoverUriText?.let { uriText ->
                            AnimatedCoverMedia(
                                uri = Uri.parse(uriText),
                                isPlaying = isPlaying,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp))
                            )
                        }
                        // Visualizador .milk: ocupa exatamente a área da capa (mesmos cantos)
                        if (showVisualizer && !showFullscreenVisualizer) {
                            // Só pausa o GL em overlays Compose que “furam” a superfície.
                            // O picker de presets é um Dialog próprio — pausar o GL aqui
                            // deixava a capa preta e atrapalhava a seleção após a busca.
                            val overlayMenusOpen = showMenu || showArtistMenu || showQueue
                            MilkVisualizer(
                                presets = milkPresets,
                                intervalSeconds = milkIntervalSec,
                                cornerRadius = 20.dp,
                                locked = presetLocked,
                                isPlaying = isPlaying,
                                autoSwitchEnabled = milkSwitchMode == "TIME" && milkIntervalSec > 0,
                                onAutoSwitchDue = {
                                    chooseAutomaticPreset()?.let { if (it != currentPresetPath) forcePresetPath = it }
                                },
                                surfaceActive = !overlayMenusOpen,
                                forcePresetPath = forcePresetPath,
                                modifier = Modifier.fillMaxSize(),
                                onFailure = {
                                    showVisualizer = false
                                    Toast.makeText(context, "Não foi possível iniciar o visualizador", Toast.LENGTH_SHORT).show()
                                },
                                onCurrentPreset = { path ->
                                    // Atualiza sempre o nome exibido (auto e manual)
                                    if (path != null) currentPresetPath = path
                                }
                            )
                            // Limpa force após aplicar para não reaplicar
                            LaunchedEffect(forcePresetPath) {
                                if (forcePresetPath != null) {
                                    kotlinx.coroutines.delay(400)
                                    forcePresetPath = null
                                }
                            }
                            if (presetLocked) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Preset bloqueado",
                                    tint = Color.White.copy(0.9f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                        .size(22.dp)
                                        .background(Color.Black.copy(0.45f), CircleShape)
                                        .padding(3.dp)
                                )
                            }
                            }
                        if (track.isHiRes) {
                            HdBadge(Modifier.align(Alignment.BottomEnd).padding(12.dp))
                        }
                        // coração no canto inferior esquerdo: oco = não favorita, cheio = favorita
                        FavoriteHeart(
                            isFavorite = isFavorite,
                            onClick = onToggleFavorite,
                            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
                            overArt = true
                        )
                        // Coração gigante (favoritar) / partido (desfavoritar) sobre a capa
                        // Qualificado: evita ColumnScope.AnimatedVisibility (este Box está dentro de Column)
                        androidx.compose.animation.AnimatedVisibility(
                            visible = heartBurst != null,
                            enter = fadeIn(tween(120)),
                            exit = fadeOut(tween(300)),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            val fav = heartBurst == true
                            val ctx = LocalContext.current
                            val gifLoader = remember(ctx) {
                                ImageLoader.Builder(ctx)
                                    .components { add(GifDecoder.Factory()) }
                                    .build()
                            }
                            AsyncImage(
                                model = ImageRequest.Builder(ctx)
                                    .data(if (fav) R.raw.favoritar else R.raw.desfavoritar)
                                    .build(),
                                imageLoader = gifLoader,
                                contentDescription = null,
                                modifier = Modifier.size(140.dp)
                            )
                        }
                    }
            }

            val lineIdle by remember(lyrics, isPlaying) {
                androidx.compose.runtime.derivedStateOf {
                    com.tolete.player.lyricIdleAt(lyrics, if (isPlaying) lyricsPosition else position)
                }
            }
            val lyricsBox: @Composable (Modifier) -> Unit = { mod ->
                    Box(
                        mod
                            .fillMaxWidth()
                            .clickable(enabled = lyrics.isNotEmpty()) { showFullLyrics = true },
                        contentAlignment = Alignment.Center
                    ) {
                        // Crédito da fonte só quando chega na última linha da letra (o fim da música).
                        val lastMainLine = remember(synced) { synced.lastOrNull { !it.isBackground && !it.isTranslation } }
                        if (lastMainLine != null && activeLine === lastMainLine) {
                            LyricsCreditFooter(track.id, Modifier.align(Alignment.BottomCenter))
                        }
                        val waiting = lineIdle
                        if (synced.isNotEmpty() && waiting != null) {
                            LyricIdleLine(
                                idle = waiting,
                                position = { if (isPlaying) lyricsPosition else position },
                                color = Color(lyricsPrimaryColor),
                                fontSizeSp = lyricsFontSize.toFloat()
                            )
                        } else if (synced.isNotEmpty()) {
                            // Keep the fast karaoke ticker out of the screen-level composition.
                            // SyllableLine observes this state itself while playing.
                            val finePosState = if (isPlaying) lyricsPositionState else null
                            val finePos = if (isPlaying) 0L else position
                            Column(
                                Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                            run {
                                visibleMainLines.forEachIndexed { mi, ml ->
                                    val topPad = if (mi > 0) 6.dp else 0.dp
                                    if (ml.hasSyllableSync) {
                                        SyllableLine(
                                            line = ml,
                                            position = finePos,
                                            positionState = finePosState,
                                            fontSize = lyricsFontSize.sp,
                                            fontFamily = lyricsFont,
                                            primary = Color(lyricsPrimaryColor).copy(alpha = 0.95f),
                                            secondary = Color(lyricsSecondaryColor),
                                            borderColor = Color(lyricsBorderColor),
                                            borderWidth = lyricsBorderWidth,
                                            emphasisFont = lyricsEmphasisFont,
                                            isBackground = false,
                                            modifier = Modifier.fillMaxWidth().padding(top = topPad)
                                        )
                                    } else if (ml.text.isNotBlank()) {
                                        AutoSizeSingleLineLyric(
                                            text = ml.text,
                                            baseFontSize = lyricsFontSize.sp,
                                            fontFamily = lyricsFont,
                                            color = Color(lyricsPrimaryColor).copy(alpha = 0.95f),
                                            borderColor = Color(lyricsBorderColor),
                                            borderWidth = lyricsBorderWidth,
                                            modifier = Modifier.fillMaxWidth().padding(top = topPad)
                                        )
                                    }
                                }
                            }
                            // Tradução e backing simultâneos (primeiro plano = principal)
                            activeTrLine?.takeIf { it.text.isNotBlank() }?.let { trLine ->
                                if (trLine.hasSyllableSync) {
                                    SyllableLine(
                                        line = trLine,
                                        position = finePos,
                                        positionState = finePosState,
                                        fontSize = (lyricsFontSize - 3f).coerceAtLeast(12f).sp,
                                        fontFamily = lyricsTranslationFont ?: lyricsFont,
                                        primary = Color(lyricsTranslationColor).copy(alpha = 0.95f),
                                        secondary = Color(lyricsTranslationColor).copy(alpha = 0.55f),
                                        borderColor = Color(lyricsTranslationBorderColor),
                                        borderWidth = lyricsTranslationBorderWidth,
                                        emphasisFont = lyricsEmphasisFont,
                                        isTranslation = true,
                                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                                    )
                                } else {
                                    val trFill = Color(lyricsTranslationColor).copy(alpha = 0.9f)
                                    if (lyricsTranslationBorderWidth > 0f) {
                                        OutlinedLyricText(
                                            text = trLine.text,
                                            color = trFill,
                                            borderColor = Color(lyricsTranslationBorderColor),
                                            borderWidthDp = lyricsTranslationBorderWidth,
                                            fontSize = (lyricsFontSize - 3f).coerceAtLeast(12f).sp,
                                            fontFamily = lyricsTranslationFont ?: lyricsFont,
                                            fontWeight = FontWeight.Normal,
                                            italic = true,
                                            lineHeightMul = 1.2f,
                                            maxLines = 2,
                                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                                        )
                                    } else {
                                        Text(
                                            trLine.text,
                                            color = trFill,
                                            fontSize = (lyricsFontSize - 3f).coerceAtLeast(12f).sp,
                                            fontFamily = lyricsTranslationFont ?: lyricsFont,
                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                                        )
                                    }
                                }
                            }
                            activeBgLine?.takeIf { it.text.isNotBlank() }?.let { bgLine ->
                                if (bgLine.hasSyllableSync) {
                                    SyllableLine(
                                        line = bgLine,
                                        position = finePos,
                                        positionState = finePosState,
                                        fontSize = (lyricsFontSize - 4f).coerceAtLeast(11f).sp,
                                        fontFamily = lyricsBackingFont ?: lyricsFont,
                                        primary = Color(lyricsBackingColor).copy(alpha = 0.95f),
                                        secondary = Color(lyricsBackingSecondaryColor),
                                        borderColor = Color(lyricsBackingBorderColor),
                                        borderWidth = lyricsBackingBorderWidth,
                                        emphasisFont = lyricsEmphasisFont,
                                        isBackground = true,
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                    )
                                } else {
                                    val bgFill = Color(lyricsBackingColor).copy(alpha = 0.85f)
                                    if (lyricsBackingBorderWidth > 0f) {
                                        OutlinedLyricText(
                                            text = bgLine.text,
                                            color = bgFill,
                                            borderColor = Color(lyricsBackingBorderColor),
                                            borderWidthDp = lyricsBackingBorderWidth,
                                            fontSize = (lyricsFontSize - 4f).coerceAtLeast(11f).sp,
                                            fontFamily = lyricsBackingFont ?: lyricsFont,
                                            fontWeight = FontWeight.Normal,
                                            italic = true,
                                            lineHeightMul = 1.2f,
                                            maxLines = 2,
                                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                        )
                                    } else {
                                        Text(
                                            bgLine.text,
                                            color = bgFill,
                                            fontSize = (lyricsFontSize - 4f).coerceAtLeast(11f).sp,
                                            fontFamily = lyricsBackingFont ?: lyricsFont,
                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                        )
                                    }
                                }
                            }
                            } // Column
                        } else if (lyrics.isNotEmpty()) {
                            // Sem timestamps: trecho atual (até 2 linhas na tela)
                            val plain = lyrics.firstOrNull { it.text.isNotBlank() }?.text.orEmpty()
                            if (plain.isNotEmpty()) {
                                AutoSizeSingleLineLyric(
                                    text = plain,
                                    baseFontSize = lyricsFontSize.sp,
                                    fontFamily = lyricsFont,
                                    color = Color(lyricsPrimaryColor).copy(alpha = 0.95f),
                                    borderColor = Color(lyricsBorderColor),
                                    borderWidth = lyricsBorderWidth,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                                )
                            }
                        }
                    }
            }

            val titleBlock: @Composable () -> Unit = {
            // Título em uma linha; se for longo, rola (marquee)
            Text(
                track.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (isLandscape) 0.dp else if (layout.compact) 2.dp else 4.dp)
                    .clickable { onOpenContainingFolder() }
                    .basicMarquee(
                        iterations = Int.MAX_VALUE,
                        animationMode = MarqueeAnimationMode.Immediately,
                        initialDelayMillis = 1200,
                        velocity = 40.dp
                    ),
                fontSize = if (isLandscape) 24.sp else titleSp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                softWrap = false,
                color = Color.White
            )
            Spacer(Modifier.height(if (isLandscape) 6.dp else 10.dp))
            // Artista com ícone
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (artistNames.size > 1) showArtistMenu = true
                        else onOpenArtist(artistNames.firstOrNull() ?: track.artist)
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.Person,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = Color.White.copy(alpha = 0.75f)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    track.artist,
                    fontSize = if (isLandscape) 15.sp else 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AppDropdownMenu(
                    expanded = showArtistMenu,
                    onDismissRequest = { showArtistMenu = false },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.appMenuOutline(RoundedCornerShape(16.dp))
                ) {
                    artistNames.forEach { name ->
                        LensMenuItem(
                            text = { Text(name, color = MaterialTheme.colorScheme.onSurface) },
                            onClick = {
                                showArtistMenu = false
                                onOpenArtist(name)
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            // Álbum com ícone
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (isLandscape) 4.dp else if (layout.compact) 6.dp else 12.dp)
                    .clickable(onClick = onOpenAlbum),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.Album,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = Color.White.copy(alpha = 0.75f)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    track.album,
                    fontSize = if (isLandscape) 15.sp else 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            }

            val seekAndControls: @Composable () -> Unit = {
            SeekBar(
                fraction = fraction,
                accentColor = appColors.accent,
                style = seekBarStyle,
                isPlaying = isPlaying,
                peaks = effectivePeaks,
                peaksAreLive = liveWaveActive,
                peaksFailed = effectivePeaksFailed,
                waveformTheme = seekWaveformTheme,
                durationMs = duration,
                onRequestExactJump = { showExactJump = true },
                onDrag = {
                    isDraggingSeek = true
                    dragFraction = it
                },
                onDragEnd = { f ->
                    val target = (f * duration).toLong().coerceIn(0L, duration)
                    position = target
                    pendingSeekMs = target
                    dragFraction = null
                    isDraggingSeek = false
                    onSeek(target)
                },
                onDragCancel = {
                    dragFraction = null
                    isDraggingSeek = false
                }
            )
            if (showExactJump) {
                ExactJumpDialog(
                    durationMs = duration,
                    initialMs = position,
                    onDismiss = { showExactJump = false },
                    onConfirm = { ms ->
                        val target = ms.coerceIn(0L, duration)
                        showExactJump = false
                        position = target
                        pendingSeekMs = target
                        onSeek(target)
                    }
                )
            }

            // Tempos
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatDuration(shownPosition), fontSize = 12.sp, color = Color.White.copy(alpha = 0.75f))
                Text(formatDuration(duration), fontSize = 12.sp, color = Color.White.copy(alpha = 0.75f))
            }
            // Controles em uma única linha: shuffle, repeat, prev, play, next, eq, queue
            // play/pause, previous e next maiores que os outros quatro
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle, modifier = Modifier.size(iconSm)) {
                    Icon(
                        painter = painterResource(if (shuffle) R.drawable.ic_random_on else R.drawable.ic_random_off),
                        contentDescription = if (shuffle) "Aleatório ligado" else "Aleatório desligado",
                        tint = Color.Unspecified,
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(onClick = onCycleRepeat, modifier = Modifier.size(iconSm)) {
                    val repeatIcon = when (repeatMode) {
                        Player.REPEAT_MODE_ONE -> R.drawable.ic_repeat_once
                        Player.REPEAT_MODE_ALL -> R.drawable.ic_repeat_all
                        else -> R.drawable.ic_repeat_off
                    }
                    Icon(
                        painter = painterResource(repeatIcon),
                        contentDescription = when (repeatMode) {
                            Player.REPEAT_MODE_ONE -> "Repetir música atual"
                            Player.REPEAT_MODE_ALL -> "Repetir fila"
                            else -> "Repetição desligada"
                        },
                        tint = Color.Unspecified,
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(onClick = { artNavForward = false; onPrevious() }, modifier = Modifier.size(sideBtn)) {
                    Icon(
                        painter = painterResource(R.drawable.ic_previous),
                        contentDescription = "Anterior",
                        tint = Color.White,
                        modifier = Modifier.size(sideBtn * 0.65f)
                    )
                }
                Box(
                    Modifier
                        .size(playBtn)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = onToggle),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(if (playButtonIsPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                        contentDescription = if (playButtonIsPlaying) "Pausar" else "Tocar",
                        tint = Color.Unspecified,
                        modifier = Modifier.size(playBtn * 0.56f)
                    )
                }
                IconButton(onClick = { artNavForward = true; onNext() }, modifier = Modifier.size(sideBtn)) {
                    Icon(
                        painter = painterResource(R.drawable.ic_next),
                        contentDescription = "Próxima",
                        tint = Color.White,
                        modifier = Modifier.size(sideBtn * 0.65f)
                    )
                }
                IconButton(onClick = { showEqualizer = true }, modifier = Modifier.size(iconSm)) {
                    Icon(
                        painter = painterResource(R.drawable.ic_equalizer),
                        contentDescription = "Equalizador",
                        modifier = Modifier.size(24.dp),
                        tint = Color.White.copy(alpha = 0.9f)
                    )
                }
                IconButton(onClick = { showQueue = true }, modifier = Modifier.size(iconSm)) {
                    Icon(
                        painter = painterResource(R.drawable.ic_queue),
                        contentDescription = "Fila",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            }

            if (isLandscape) {
                // Horizontal: capa quadrada grande à esquerda; à direita pílula do codec, letra,
                // título/artista/álbum, barra de progresso e controles.
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(bottom = 6.dp)) {
                    val coverTop = 6.dp
                    val side = minOf(maxHeight - coverTop, maxWidth * 0.48f).coerceAtLeast(96.dp)
                    Row(Modifier.fillMaxSize()) {
                        Box(Modifier.width(side).fillMaxHeight()) { coverBox(side, coverTop) }
                        Spacer(Modifier.width(24.dp))
                        Column(Modifier.fillMaxHeight().weight(1f)) {
                            pillContent()
                            lyricsBox(Modifier.weight(1f))
                            titleBlock()
                            seekAndControls()
                        }
                    }
                }
            } else {
            pillContent()

            // Capa + letra. A capa usa quase toda a largura (como na versão antiga); a letra
            // fica no espaço reservado entre a capa e o título.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val topPadding = if (layout.compact) 4.dp else 8.dp
                val lyricsMinHeight = if (layout.compact) 48.dp else 72.dp
                val maxArt = (maxHeight - lyricsMinHeight - topPadding).coerceAtLeast(0.dp)
                val minArt = if (layout.compact) 96.dp else 120.dp
                val side = maxOf(minOf(maxWidth, maxArt), minArt)

                Layout(
                    modifier = Modifier.fillMaxSize(),
                    content = {
                        coverBox(side, topPadding)
                        lyricsBox(Modifier)
                    }
                ) { measurables, constraints ->
                    val width = constraints.maxWidth.coerceAtLeast(1)
                    val height = constraints.maxHeight.coerceAtLeast(1)
                    val reserved = lyricsMinHeight.roundToPx()
                    val firstHeight = (height - reserved).coerceAtLeast(1)
                    val secondHeight = (height - firstHeight).coerceAtLeast(0)
                    val first = measurables[0].measure(
                        androidx.compose.ui.unit.Constraints(maxWidth = width, maxHeight = firstHeight)
                    )
                    val second = measurables[1].measure(
                        androidx.compose.ui.unit.Constraints(
                            minWidth = width, maxWidth = width,
                            minHeight = secondHeight, maxHeight = secondHeight
                        )
                    )
                    layout(width, height) {
                        first.placeRelative(((width - first.width) / 2).coerceAtLeast(0), ((firstHeight - first.height) / 2).coerceAtLeast(0))
                        second.placeRelative(0, firstHeight)
                    }
                }
            }

            titleBlock()
            seekAndControls()
            }
        }

        }

        if (showFullscreenVisualizer) {
            Box(
                Modifier
                    .fillMaxSize()
                    .zIndex(5f)
                    .pointerInput(track.id) {
                        detectTapGestures(onDoubleTap = { showFullscreenVisualizer = false })
                    }
                    .pointerInput(track.id, milkPresets.size, currentPresetPath, presetLocked) {
                        var totalX = 0f
                        var totalY = 0f
                        detectDragGestures(
                            onDragEnd = {
                                when {
                                    totalY < -80f && abs(totalY) > abs(totalX) -> {
                                        presetLocked = true
                                        Toast.makeText(context, "Preset bloqueado", Toast.LENGTH_SHORT).show()
                                    }
                                    totalY > 80f && abs(totalY) > abs(totalX) -> {
                                        if (presetLocked) {
                                            presetLocked = false
                                            Toast.makeText(context, "Preset desbloqueado", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    totalX < -80f && abs(totalX) > abs(totalY) -> {
                                        val candidates = milkPresets.filter { it != currentPresetPath }.ifEmpty { milkPresets }
                                        if (candidates.isNotEmpty()) {
                                            val next = candidates.random()
                                            forcePresetPath = next
                                            currentPresetPath = next
                                        }
                                    }
                                    totalX > 80f && abs(totalX) > abs(totalY) -> {
                                        val candidates = milkPresets.filter { it != currentPresetPath }.ifEmpty { milkPresets }
                                        if (candidates.isNotEmpty()) {
                                            val previous = candidates.random()
                                            forcePresetPath = previous
                                            currentPresetPath = previous
                                        }
                                    }
                                }
                                totalX = 0f
                                totalY = 0f
                            },
                            onDragCancel = { totalX = 0f; totalY = 0f },
                            onDrag = { _, amount ->
                                totalX += amount.x
                                totalY += amount.y
                            }
                        )
                    }
            ) {
                MilkVisualizer(
                    presets = milkPresets,
                    intervalSeconds = milkIntervalSec,
                    cornerRadius = 0.dp,
                    locked = presetLocked,
                    isPlaying = isPlaying,
                    autoSwitchEnabled = milkSwitchMode == "TIME" && milkIntervalSec > 0,
                    onAutoSwitchDue = {
                        chooseAutomaticPreset()?.let { if (it != currentPresetPath) forcePresetPath = it }
                    },
                    surfaceActive = true,
                    forcePresetPath = forcePresetPath,
                    modifier = Modifier.fillMaxSize(),
                    onFailure = {
                        showFullscreenVisualizer = false
                        showVisualizer = false
                        Toast.makeText(context, "Não foi possível iniciar o visualizador", Toast.LENGTH_SHORT).show()
                    },
                    onCurrentPreset = { path -> if (path != null) currentPresetPath = path }
                )
                LaunchedEffect(forcePresetPath) {
                    if (forcePresetPath != null) {
                        delay(400)
                        forcePresetPath = null
                    }
                }
                if (presetLocked) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Preset bloqueado",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                            .size(24.dp)
                            .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                            .padding(3.dp)
                    )
                }
                IconButton(
                    onClick = { showFullscreenVisualizer = false },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(8.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fechar visualizador", tint = Color.White)
                }
            }
        }

        // ---- Vídeo com letra ----
        DisposableEffect(Unit) {
            LyricsVideoGenerator.attachUi()
            onDispose { LyricsVideoGenerator.detachUi() }
        }
        val videoState by LyricsVideoGenerator.state.collectAsState()
        LaunchedEffect(videoState) {
            when (val vs = videoState) {
                is LyricsVideoGenerator.State.Done -> {
                    ShareImageActions.offerSaveOrShare(
                        context = context,
                        cacheFile = vs.file,
                        subdir = "Lyrics Videos",
                        shareTitle = "Compartilhar vídeo",
                        shareText = vs.trackTitle + " — " + vs.artist,
                        mime = "video/mp4",
                        dialogTitle = "Vídeo gerado"
                    )
                    LyricsVideoGenerator.consume()
                }
                is LyricsVideoGenerator.State.Saved -> {
                    android.widget.Toast.makeText(
                        context, "Vídeo salvo em Lyron/Lyrics Videos", android.widget.Toast.LENGTH_LONG
                    ).show()
                    LyricsVideoGenerator.consume()
                }
                is LyricsVideoGenerator.State.Failed -> {
                    android.widget.Toast.makeText(context, vs.message, android.widget.Toast.LENGTH_LONG).show()
                    LyricsVideoGenerator.consume()
                }
                else -> Unit
            }
        }

        if (showVideoDialog) {
            LyricsVideoDialog(
                track = track,
                currentPositionMs = position,
                milkPresets = milkPresets,
                initialMilkPreset = currentPresetPath,
                hasExternalLrc = LyricsEmbedder.hasExternalLrc(track),
                onDismiss = { showVideoDialog = false },
                loadLyrics = { source ->
                    when (source) {
                        LyricsEmbedder.Target.LRC_FILE -> LyricsEmbedder.loadExternalLrc(track)
                        LyricsEmbedder.Target.EMBEDDED -> LyricsExtractor.loadEmbedded(context, track)
                    }
                },
                onGenerate = { startMs, endMs, shortSide, aspect, fps, milkPresetPath, lyricsSource, useLyrics ->
                    showVideoDialog = false
                    videoProgressHidden = false
                    scope.launch {
                        // Sem letra (escolhido pelo usuário ou fonte sem letra sincronizada): o vídeo sai
                        // só com capa/visualizador, título, artista e barra de progresso.
                        val sourceLines = if (!useLyrics) {
                            emptyList()
                        } else {
                            when (lyricsSource) {
                                LyricsEmbedder.Target.LRC_FILE ->
                                    LyricsEmbedder.loadExternalLrc(track)
                                LyricsEmbedder.Target.EMBEDDED ->
                                    LyricsExtractor.loadEmbedded(context, track)
                            }.filter { it.timeMs >= 0 }
                        }
                        if (useLyrics && sourceLines.isEmpty()) {
                            android.widget.Toast.makeText(
                                context,
                                "Sem letra sincronizada nesta fonte: gerando o vídeo sem letra",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                        LyricsVideoGenerator.start(
                            context = context,
                            track = track,
                            lyrics = sourceLines,
                            options = LyricsVideoGenerator.Options(
                                startMs = startMs,
                                endMs = endMs,
                                shortSide = shortSide,
                                aspect = aspect,
                                fps = fps,
                                milkPresetPath = milkPresetPath,
                                style = LyricsVideoStyle(
                                    fontPath = lyricsFontPath,
                                    translationFontPath = lyricsTranslationFontPath,
                                    primaryColor = lyricsPrimaryColor,
                                    secondaryColor = lyricsSecondaryColor,
                                    borderColor = lyricsBorderColor,
                                    borderWidth = lyricsBorderWidth,
                                    translationColor = lyricsTranslationColor,
                                    emphasisFontPath = lyricsEmphasisFontPath,
                                    fontSizeSp = lyricsFontSize
                                )
                            )
                        )
                    }
                }
            )
        }

        (videoState as? LyricsVideoGenerator.State.Running)?.let { running ->
            if (!videoProgressHidden) {
                LyricsVideoProgressDialog(
                    running = running,
                    onCancel = { LyricsVideoGenerator.cancel() },
                    onHide = { videoProgressHidden = true }
                )
            }
        }

        if (showEqualizer) {
            EqualizerSheet(onDismiss = { showEqualizer = false })
        }

        if (showSleepTimer) {
            SleepTimerDialog(
                state = sleepState,
                onDismiss = { showSleepTimer = false },
                onStartTime = { mins, finishLast, fade ->
                    com.tolete.player.SleepTimer.startTime(mins, finishLast, fade)
                    showSleepTimer = false
                },
                onStartSongs = { count, fade ->
                    com.tolete.player.SleepTimer.startSongs(count, fade)
                    showSleepTimer = false
                },
                onCancelTimer = {
                    com.tolete.player.SleepTimer.cancel()
                    showSleepTimer = false
                }
            )
        }

        if (showQueue) {
            QueueSheet(
                queue = queue,
                currentId = track.id,
                appColors = appColors,
                onDismiss = { showQueue = false },
                onSkipTo = onSkipToQueueItem,
                onMove = onMoveQueueItem,
                onRemoveFromQueue = onRemoveFromQueue,
                onToggleFavorite = onToggleFavoriteTrack,
                onDelete = { t -> pendingDeleteTrack = t },
                onPlayNext = onPlayNextFromQueue,
                isFavorite = isFavoriteCheck,
                pinnedIds = pinnedQueueIds,
                onTogglePin = onTogglePinQueue,
                stopAfterId = sleepState.stopAfterId,
                onStopAfter = { t -> com.tolete.player.SleepTimer.toggleStopAfter(t.id) },
                onAddToPlaylist = onAddTracksToPlaylist,
            )
        }

        if (showCastDialog) CastDialog(onDismiss = { showCastDialog = false })

        if (showShareAudioDialog) {
            AppAlertDialog(
                onDismissRequest = { showShareAudioDialog = false },
                title = { Text("Compartilhar música") },
                text = { Text("Escolha o formato de envio. O ZIP pode ajudar com aplicativos que recusam o envio direto de áudio, mas não reduz muito o tamanho de arquivos já comprimidos.") },
                confirmButton = {
                    TextButton(onClick = {
                        showShareAudioDialog = false
                        TrackShareHelper.shareAudio(context, track, zip = true)
                    }) { Text("Compactar em ZIP") }
                },
                dismissButton = {
                    Row {
                        TextButton(onClick = {
                            showShareAudioDialog = false
                            TrackShareHelper.shareAudio(context, track, zip = false)
                        }) { Text("Direto") }
                        TextButton(onClick = { showShareAudioDialog = false }) { Text("Cancelar") }
                    }
                }
            )
        }

        pendingDeleteTrack?.let { toDelete ->
            AppAlertDialog(
                onDismissRequest = { pendingDeleteTrack = null },
                title = { Text("Excluir permanentemente?") },
                text = {
                    Text(
                        "\"${toDelete.title}\" será apagado do armazenamento. Esta ação não pode ser desfeita."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDeleteTrack(toDelete)
                            pendingDeleteTrack = null
                        }
                    ) { Text("Excluir", color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteTrack = null }) {
                        Text("Cancelar")
                    }
                }
            )
        }

        if (showOutputInfo) {
            AudioOutputInfoDialog(
                mode = audioOutputMode,
                onDismiss = { showOutputInfo = false }
            )
        }

        if (showPlaybackSpeedDialog) {
            PlaybackSpeedDialog(
                value = playbackSpeedDraft,
                onValueChange = { playbackSpeedDraft = it },
                onDismiss = { showPlaybackSpeedDialog = false },
                onApply = {
                    onPlaybackSpeed(playbackSpeedDraft)
                    showPlaybackSpeedDialog = false
                }
            )
        }

        if (showTechDetails) {
            TechDetailsDialog(
                track = track,
                onDismiss = { showTechDetails = false },
                playCount = playCount,
                firstPlayedAt = firstPlayedAt,
                lastPlayedAt = lastPlayedAt,
                artistNames = artistNames,
                genreNames = genreNames,
                onOpenArtist = onOpenArtist,
                onOpenAlbum = onOpenAlbum,
                onOpenGenre = onOpenGenre,
                onOpenFolder = onOpenContainingFolder
            )
        }
        if (showLastFmTrackInfo) {
            lastFmUsername?.takeIf { it.isNotBlank() }?.let { user ->
                NowPlayingLastFmInfoSheet(
                    user = user,
                    track = track,
                    tracks = libraryTracks,
                    appColors = appColors,
                    firstPlayedAt = firstPlayedAt,
                    lastPlayedAt = lastPlayedAt,
                    onDismiss = { showLastFmTrackInfo = false }
                )
            }
        }

        if (showFullLyrics && lyrics.isNotEmpty()) {
            FullscreenLyrics(
                track = track,
                // Conserva linhas plain de arquivos mistos; o renderer usa timestamps apenas
                // para destaque/seek e deixa as linhas sem tempo visíveis na lista.
                lyrics = lyrics,
                position = lyricsPosition,
                lyricsFont = lyricsFont,
                translationFont = lyricsTranslationFont,
                backingFont = lyricsBackingFont,
                emphasisFont = lyricsEmphasisFont,
                fontSizeSp = lyricsFontSize,
                primaryColor = Color(lyricsPrimaryColor),
                secondaryColor = Color(lyricsSecondaryColor),
                translationColor = Color(lyricsTranslationColor),
                backingColor = Color(lyricsBackingColor),
                backingSecondaryColor = Color(lyricsBackingSecondaryColor),
                borderColor = Color(lyricsBorderColor),
                borderWidth = lyricsBorderWidth,
                backingBorderColor = Color(lyricsBackingBorderColor),
                backingBorderWidth = lyricsBackingBorderWidth,
                translationBorderColor = Color(lyricsTranslationBorderColor),
                translationBorderWidth = lyricsTranslationBorderWidth,
                onSeek = { ms ->
                    onSeek(ms)
                    position = ms
                    lyricsPosition = ms
                },
                onClose = { showFullLyrics = false }
            )
        }

        if (showSubtitleFormatDialog) {
            AppAlertDialog(
                onDismissRequest = { showSubtitleFormatDialog = false },
                title = { Text("Legenda de vídeo") },
                text = {
                    Text(
                        "SRT: legenda simples por linha, com a cor principal configurada quando o player aceitar marcação de cor.\n\n" +
                            "ASS: mantém o karaoke por palavra e aplica tamanho, cores e contorno da letra do app."
                    )
                },
                confirmButton = {
                    Column {
                        TextButton(onClick = { startSubtitleExport(asAss = false) }) { Text("Exportar SRT") }
                        TextButton(onClick = { startSubtitleExport(asAss = true, progressiveFill = false) }) {
                            Text("Exportar ASS com \\k (sílaba acende de uma vez)")
                        }
                        TextButton(onClick = { startSubtitleExport(asAss = true, progressiveFill = true) }) {
                            Text("Exportar ASS com \\kf (preenchimento gradual)")
                        }
                        TextButton(onClick = {
                            showSubtitleFormatDialog = false
                            assImportLauncher.launch(arrayOf("*/*"))
                        }) { Text("Importar ASS como letra") }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSubtitleFormatDialog = false }) { Text("Cancelar") }
                }
            )
        }

        if (showAnimatedCoverDialog) {
            fun pick(key: String, types: Array<String>) {
                showAnimatedCoverDialog = false
                pendingAnimatedCoverPrefKey = key
                animatedCoverPicker.launch(types)
            }
            fun openDownloader() {
                val outDir = animatedCoversDir()
                val artist = track.albumArtist.ifBlank { track.artist }
                val album = track.album
                val intent = Intent(ACTION_FETCH_ANIMATED_COVER).apply {
                    putExtra("artist", artist)
                    putExtra("album", album)
                    putExtra("title", track.title)
                    putExtra("output_dir", outDir.absolutePath)
                    putExtra("album_key", animatedCoverPrefKey)
                    // Sem NEW_TASK aqui: o launcher precisa receber o retorno
                    // (RESULT_OK + output_path) do app auxiliar.
                }
                try {
                    animatedCoverDownloaderLauncher.launch(intent)
                    showAnimatedCoverDialog = false
                } catch (_: Exception) {
                    // Fallback: tenta abrir qualquer app que declare a action via chooser
                    try {
                        context.startActivity(Intent.createChooser(intent, "Baixar capa animada"))
                        showAnimatedCoverDialog = false
                    } catch (e: Exception) {
                        Toast.makeText(
                            context,
                            "Nenhum baixador de capas instalado. Instale o app auxiliar ou importe um vídeo/GIF da pasta Lyron/Animated Covers.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
            fun useFromFolder() {
                val found = findAnimatedCoverInFolder(track)
                if (found == null) {
                    Toast.makeText(
                        context,
                        "Nada em Lyron/Animated Covers para este álbum. Use o baixador ou importe um arquivo.",
                        Toast.LENGTH_LONG
                    ).show()
                    return
                }
                secretPrefs.edit().putString(animatedCoverPrefKey, found.toURI().toString()).apply()
                animatedCoverUriText = found.toURI().toString()
                Toast.makeText(context, "Usando ${found.name}", Toast.LENGTH_SHORT).show()
                showAnimatedCoverDialog = false
            }
            // Ao abrir o diálogo, tenta achar capa já baixada na pasta
            LaunchedEffect(showAnimatedCoverDialog, track.id) {
                if (showAnimatedCoverDialog && animatedCoverUriText == null) {
                    findAnimatedCoverInFolder(track)?.let { f ->
                        val uri = f.toURI().toString()
                        secretPrefs.edit().putString(animatedCoverPrefKey, uri).apply()
                        animatedCoverUriText = uri
                    }
                }
            }
            AppAlertDialog(
                onDismissRequest = { showAnimatedCoverDialog = false },
                title = { Text("Capa animada") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        Text(
                            "Pasta: Lyron/Animated Covers",
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("Álbum (padrão das músicas)", fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = { pick(animatedCoverPrefKey, arrayOf("video/*", "image/gif")) }) {
                            Text(if (animatedCoverUriText == null) "Escolher vídeo ou GIF" else "Trocar vídeo ou GIF")
                        }
                        TextButton(onClick = { useFromFolder() }) {
                            Text("Usar arquivo da pasta Animated Covers")
                        }
                        TextButton(onClick = { openDownloader() }) {
                            Text("Abrir baixador de capas (app externo)")
                        }
                        if (animatedCoverUriText != null) {
                            TextButton(onClick = {
                                showAnimatedCoverDialog = false
                                val previous = animatedCoverUriText
                                secretPrefs.edit().remove(animatedCoverPrefKey).apply()
                                animatedCoverUriText = null
                                previous?.let {
                                    try { releaseAnimatedCoverPermissionIfUnused(context, Uri.parse(it)) } catch (_: Exception) { }
                                }
                            }) { Text("Remover a capa animada do álbum") }
                        }
                        Text(
                            "Só esta música: " + when (trackCoverChoice) {
                                null -> "segue o álbum"
                                TRACK_COVER_ORIGINAL -> "capa original, sem animação"
                                else -> "capa de single própria"
                            },
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                        TextButton(onClick = { pick(trackCoverPrefKey, arrayOf("image/*", "video/*")) }) {
                            Text("Escolher capa de single (imagem, GIF ou vídeo)")
                        }
                        if (trackCoverChoice != TRACK_COVER_ORIGINAL) {
                            TextButton(onClick = {
                                showAnimatedCoverDialog = false
                                setTrackCover(TRACK_COVER_ORIGINAL)
                            }) { Text("Usar a capa original desta música") }
                        }
                        if (trackCoverChoice != null) {
                            TextButton(onClick = {
                                showAnimatedCoverDialog = false
                                setTrackCover(null)
                            }) { Text("Voltar a seguir o álbum") }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = { TextButton(onClick = { showAnimatedCoverDialog = false }) { Text("Fechar") } }
            )
        }

        pendingAssImport?.let { (target, lines) ->
            AppAlertDialog(
                onDismissRequest = { pendingAssImport = null },
                title = { Text("Importar letra do ASS") },
                text = {
                    Text(
                        "${lines.size} linhas encontradas. Elas substituem a letra salva de " +
                            "\"${target.title}\"."
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        pendingAssImport = null
                        scope.launch {
                            val saved = withContext(Dispatchers.IO) {
                                // Mantém a marca d'água que a letra já tinha.
                                val credit = com.tolete.player.data.LyricsCredit.forEdit(context, target.id, null)
                                LyricsEmbedder.save(
                                    context, target, lines, LyricsEmbedder.Target.LRC_FILE, credit = credit
                                ) || LyricsEmbedder.save(
                                    context, target, lines, LyricsEmbedder.Target.EMBEDDED, credit = credit
                                )
                            }
                            Toast.makeText(
                                context,
                                if (saved) "Letra importada"
                                else "Não foi possível salvar: ${LyricsEmbedder.lastError ?: "erro desconhecido"}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }) { Text("Substituir") }
                },
                dismissButton = { TextButton(onClick = { pendingAssImport = null }) { Text("Cancelar") } }
            )
        }

        if (showLyricsSearch) {
            var pendingLyricResult by remember { mutableStateOf<LyricsSearchResult?>(null) }
            LyricsSearchDialog(
                initialTitle = track.title,
                initialArtist = track.artist,
                onDismiss = {
                    showLyricsSearch = false
                    pendingLyricResult = null
                },
                onSearch = { t, a -> searchLyrics(t, a) },
                onPick = { result ->
                    pendingLyricResult = result
                },
                trackDurationMs = track.duration
            )
            pendingLyricResult?.let { result ->
                val hasLyronTranslation = result.source == LyricsSource.LYRON_REPOSITORY &&
                    result.lines.any { it.isTranslation }
                var includeTranslations by remember(result.id) { mutableStateOf(true) }
                AppAlertDialog(
                    onDismissRequest = { pendingLyricResult = null },
                    title = { Text(result.variant?.let { "Salvar letra · ${it.label}" } ?: "Salvar letra") },
                    text = {
                        Column {
                            Text(
                                "Como deseja salvar a letra encontrada?\n\n" +
                                    "• Arquivo .lrc — ao lado do áudio (precisa de Acesso a todos os arquivos)\n" +
                                    "• Embutir no arquivo — grava nas tags do áudio"
                            )
                            if (hasLyronTranslation) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { includeTranslations = !includeTranslations },
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    androidx.compose.material3.Checkbox(
                                        checked = includeTranslations,
                                        onCheckedChange = { includeTranslations = it }
                                    )
                                    Text(
                                        "Incluir tradução",
                                        modifier = Modifier.align(androidx.compose.ui.Alignment.CenterVertically)
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Column {
                            TextButton(
                                onClick = {
                                    val r = result
                                    val includeTranslationChoice = includeTranslations
                                    pendingLyricResult = null
                                    scope.launch {
                                        val lines = embedLyricsResult(
                                            r,
                                            com.tolete.player.data.LyricsEmbedder.Target.LRC_FILE,
                                            includeTranslationChoice
                                        )
                                        if (lines.isNotEmpty()) lyrics = lines
                                        showLyricsSearch = false
                                        android.widget.Toast.makeText(
                                            context,
                                            if (lines.isNotEmpty()) "Letra salva em .lrc"
                                            else "Falha ao salvar .lrc (ative Acesso a todos os arquivos)",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            ) { Text("Salvar em .lrc") }
                            TextButton(
                                onClick = {
                                    val r = result
                                    val includeTranslationChoice = includeTranslations
                                    pendingLyricResult = null
                                    scope.launch {
                                        val lines = embedLyricsResult(
                                            r,
                                            com.tolete.player.data.LyricsEmbedder.Target.EMBEDDED,
                                            includeTranslationChoice
                                        )
                                        if (lines.isNotEmpty()) lyrics = lines
                                        showLyricsSearch = false
                                        android.widget.Toast.makeText(
                                            context,
                                            if (lines.isNotEmpty()) "Letra embutida no arquivo"
                                            else "Falha ao embutir letra",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            ) { Text("Embutir no arquivo") }
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingLyricResult = null }) {
                            Text("Cancelar")
                        }
                    }
                )
            }
        }
        if (showLyricsContributionDialog) {
            val dialogPalette = menuPalette(LocalAppColors.current)
            AppAlertDialog(
                onDismissRequest = {
                    showLyricsContributionDialog = false
                    pendingLyricsContribution = null
                },
                title = { Text("Preparar arquivos de letra", color = dialogPalette.content) },
                text = {
                    Column {
                        Text(
                            "Informe o nome que será colocado em sync_by no trecho para o index.json do GitHub.",
                            color = dialogPalette.muted
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = lyricsSyncByDraft,
                            onValueChange = { lyricsSyncByDraft = it },
                            label = { Text("Nome para sync_by", color = dialogPalette.muted) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = dialogPalette.content,
                                unfocusedTextColor = dialogPalette.content,
                                focusedBorderColor = dialogPalette.accent,
                                unfocusedBorderColor = dialogPalette.muted,
                                cursorColor = dialogPalette.accent,
                                focusedLabelColor = dialogPalette.accent,
                                unfocusedLabelColor = dialogPalette.muted
                            )
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "O nome pode ser salvo depois em Configurações → Avançado.",
                            fontSize = 12.sp,
                            color = dialogPalette.muted
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = lyricsSyncByDraft.isNotBlank(),
                        onClick = {
                            val author = lyricsSyncByDraft.trim()
                            showLyricsContributionDialog = false
                            pendingLyricsContribution?.let { lines ->
                                LyricsContributionShareHelper.share(context, track, lines, author)
                            }
                            pendingLyricsContribution = null
                        }
                    ) { Text("Gerar e compartilhar", color = dialogPalette.accent) }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showLyricsContributionDialog = false
                        pendingLyricsContribution = null
                    }) {
                        Text("Cancelar", color = dialogPalette.content)
                    }
                }
            )
        }
        if (showPresetPicker) {
            MilkPresetPickerDialog(
                presets = milkPresets,
                currentPath = currentPresetPath,
                onDismiss = { showPresetPicker = false },
                onSelect = { path ->
                    forcePresetPath = path
                    showPresetPicker = false
                    showVisualizer = true
                },
                onDelete = onDeletePreset,
                onFavoritesChanged = { milkPresetFavorites = it }
            )
        }
    }
    }
}

@Composable
internal fun TechDetailsDialog(
    track: Track,
    onDismiss: () -> Unit,
    playCount: Int = 0,
    firstPlayedAt: Long? = null,
    lastPlayedAt: Long = 0L,
    /** Quando informados, artista/álbum/gênero/arquivo viram links para suas telas. */
    artistNames: List<String> = emptyList(),
    genreNames: List<String> = emptyList(),
    onOpenArtist: ((String) -> Unit)? = null,
    onOpenAlbum: (() -> Unit)? = null,
    onOpenGenre: ((String) -> Unit)? = null,
    onOpenFolder: (() -> Unit)? = null
) {
    var showPlayHistory by remember(track.id) { mutableStateOf(false) }
    // Abrir uma tela fecha o diálogo antes de navegar.
    val artistLinks = (artistNames.ifEmpty { listOf(track.artist) }).filter { it.isNotBlank() }
    val genreLinks = (genreNames.ifEmpty { listOf(track.genre) }).filter { it.isNotBlank() }
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (showPlayHistory) "Histórico de reprodução" else "Informações técnicas") },
        text = {
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { showPlayHistory = false }) {
                        Text("Técnico", color = if (!showPlayHistory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { showPlayHistory = true }) {
                        Text("Reproduções", color = if (showPlayHistory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (showPlayHistory) {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        TechRow("Título", track.title)
                        TechLinksRow("Artista", track.artist, artistLinks, onOpenArtist?.let { open -> { name: String -> onDismiss(); open(name) } })
                        TechRow("Primeira vez tocada", firstPlayedAt?.takeIf { it > 0L }?.let {
                            java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date(it))
                        } ?: "—")
                        TechRow("Última reprodução", lastPlayedAt.takeIf { it > 0L }?.let {
                            java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date(it))
                        } ?: "—")
                        TechRow("Vezes reproduzida", if (playCount > 0) playCount.toString() else "—")
                    }
                } else {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        TechRow("Título", track.title)
                        TechLinksRow("Artista", track.artist, artistLinks, onOpenArtist?.let { open -> { name: String -> onDismiss(); open(name) } })
                        TechRow(
                            "Álbum", track.album,
                            onClick = if (onOpenAlbum != null && track.album.isNotBlank()) {
                                { onDismiss(); onOpenAlbum() }
                            } else null
                        )
                        TechLinksRow("Gênero", track.genre, genreLinks, onOpenGenre?.let { open -> { name: String -> onDismiss(); open(name) } })
                        track.year?.let { TechRow("Ano", it.toString()) }
                        TechRow("Codec", track.codec ?: "—")
                        TechRow("Bitrate", if (track.bitrate > 0) "${Math.round(track.bitrate / 1000.0)} kbps" else "—")
                        TechRow("Amostragem", formatSampleRate(track.sampleRate))
                        TechRow("Bit depth", if (track.bitDepth > 0) "${track.bitDepth}-bit" else "—")
                        TechRow("Canais", formatChannels(track.channels))
                        TechRow("Duração", formatDuration(track.duration))
                        TechRow("Tamanho", if (track.fileSize > 0) {
                            val mb = track.fileSize / (1024.0 * 1024.0)
                            if (mb >= 1.0) "%.2f MB".format(mb) else "%.0f KB".format(track.fileSize / 1024.0)
                        } else "—")
                        TechRow("Nº da faixa", track.trackNumber?.toString() ?: "—")
                        TechRow("Nº do disco", track.discNumber?.toString() ?: "—")
                        TechRow("Compositores", track.composer.ifBlank { "—" })
                        TechRow(
                            "Arquivo", track.path,
                            onClick = if (onOpenFolder != null && track.path.isNotBlank()) {
                                { onDismiss(); onOpenFolder() }
                            } else null
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        }
    )
}

@Composable
private fun TechRow(label: String, value: String, onClick: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, modifier = Modifier.width(100.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (onClick != null) {
            // Item clicável: cor de destaque + sublinhado
            Text(
                value,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.primary,
                textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(onClick = onClick)
            )
        } else {
            Text(value, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Linha com um ou mais itens clicáveis (artistas/gêneros separados pelo separador do app).
 * Sem [onOpen] ou sem nomes, mostra [fallback] como texto comum.
 */
@Composable
private fun TechLinksRow(label: String, fallback: String, names: List<String>, onOpen: ((String) -> Unit)?) {
    if (onOpen == null || names.isEmpty()) {
        TechRow(label, fallback)
        return
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, modifier = Modifier.width(100.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column {
            names.forEach { name ->
                Text(
                    name,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary,
                    textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { onOpen(name) }.padding(vertical = 1.dp)
                )
            }
        }
    }
}

/** Botão de favoritar: coração oco quando não favorita, cheio (vermelho) quando favorita. */
@Composable
private fun FavoriteHeart(
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    overArt: Boolean = false // true = fundo escuro translúcido para contrastar com a capa
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .then(if (overArt) Modifier.background(Color.Black.copy(alpha = 0.35f)) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(targetState = isFavorite, animationSpec = tween(180), label = "favoriteHeart") { fav ->
            Icon(
                imageVector = if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (fav) "Remover dos favoritos" else "Favoritar",
                tint = if (fav) Color(0xFFE53935) else Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
internal fun HdBadge(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.hi_res_audio),
        contentDescription = "Hi-Res Audio",
        modifier = modifier
            .size(width = 52.dp, height = 50.dp)
            .shadow(4.dp, RoundedCornerShape(6.dp)),
        contentScale = ContentScale.Fit
    )
}

// Medidas do gesto "deslizar para cima" da seekbar (coordenadas locais; y negativo = acima da barra).
private val SeekJumpArmDistance = 28.dp
private val SeekJumpBtnW = 132.dp
private val SeekJumpBtnH = 44.dp
private val SeekJumpBtnGap = 10.dp
private val SeekJumpBtnCenterY = (-84).dp
private val SeekBubbleW = 84.dp
private val SeekBubbleH = 34.dp

/** m:ss, ou h:mm:ss a partir de 1 hora. */
private fun formatExactTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val sec = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}

@Composable
private fun SeekTimeBubble(text: String, accent: Color, armed: Boolean) {
    Box(
        Modifier
            .size(SeekBubbleW, SeekBubbleH)
            .clip(RoundedCornerShape(17.dp))
            .background(Color.Black.copy(alpha = 0.80f))
            .border(1.dp, accent.copy(alpha = if (armed) 0.95f else 0.55f), RoundedCornerShape(17.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun SeekJumpButtons(hover: Int, accent: Color) {
    Row(
        Modifier.width(SeekJumpBtnW * 2 + SeekJumpBtnGap),
        horizontalArrangement = Arrangement.spacedBy(SeekJumpBtnGap)
    ) {
        SeekJumpPill("Ir para…", hover == 1, accent)
        SeekJumpPill("Cancelar", hover == 2, accent)
    }
}

@Composable
private fun SeekJumpPill(label: String, selected: Boolean, accent: Color) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "jumpPillScale"
    )
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier
            .size(SeekJumpBtnW, SeekJumpBtnH)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(if (selected) accent else Color.Black.copy(alpha = 0.80f))
            .border(1.dp, if (selected) accent else Color.White.copy(alpha = 0.28f), shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) Color.Black else Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/** Diálogo "Vamos para": o usuário digita hh:mm:ss exatos. */
@Composable
private fun ExactJumpDialog(
    durationMs: Long,
    initialMs: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val maxSec = (durationMs / 1000).coerceAtLeast(0)
    val hasHours = maxSec >= 3600
    val init = (initialMs / 1000).coerceIn(0, maxSec)
    var hh by remember { mutableStateOf((init / 3600).toString()) }
    var mm by remember { mutableStateOf(((init % 3600) / 60).toString()) }
    var ss by remember { mutableStateOf((init % 60).toString()) }
    val h = hh.toLongOrNull() ?: 0L
    val m = mm.toLongOrNull() ?: 0L
    val sec = ss.toLongOrNull() ?: 0L
    val target = h * 3600 + m * 60 + sec
    val valid = sec < 60 && (!hasHours || m < 60) && target <= maxSec
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    @Composable
    fun field(value: String, label: String, enabled: Boolean, mod: Modifier, onChange: (String) -> Unit) {
        OutlinedTextField(
            value = value,
            onValueChange = { v -> onChange(v.filter { it.isDigit() }.take(2)) },
            label = { Text(label, fontSize = 10.sp) },
            enabled = enabled,
            singleLine = true,
            isError = !valid && enabled,
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 20.sp, textAlign = TextAlign.Center),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                imeAction = androidx.compose.ui.text.input.ImeAction.Done
            ),
            modifier = mod.width(72.dp)
        )
    }

    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Vamos para") },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    field(hh, "hh", hasHours, Modifier) { hh = it }
                    Text(" : ", fontSize = 20.sp)
                    field(mm, "mm", true, Modifier.focusRequester(focus)) { mm = it }
                    Text(" : ", fontSize = 20.sp)
                    field(ss, "ss", true, Modifier) { ss = it }
                }
                if (!valid) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Tempo inválido (máximo ${formatExactTime(durationMs)})",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
        confirmButton = {
            TextButton(onClick = { onConfirm(target * 1000L) }, enabled = valid) { Text("OK") }
        }
    )
}

/** Estilos da barra de progresso (seekbar) do Now Playing. */
enum class SeekBarStyle {
    Normal,    // barra fina, thumb discreto
    Standard,  // padrão atual (gradiente + thumb circular)
    Wavy,      // onda senoidal no progresso
    Thick,     // trilha mais grossa, thumb maior
    Slim,      // trilha bem fina
    Liquid,    // bolha/elipse no ponto de progresso (efeito “líquido”)
    WavyLiquid, // onda que corre (Wavy) + thumb de vidro líquido (Liquid)
    Waveform,  // forma de onda real da música; o desenho é escolhido em Configurações
    Glass      // trilho translúcido, progresso com acento do tema e cursor de vidro
}

/**
 * Converte PCM estéreo intercalado (últimos [frames] frames) em amplitudes 0..1
 * para a waveform ao vivo da seekbar. Usa RMS por coluna com leve boost visual.
 * Mantido para compatibilidade; a versão ao vivo usa [pcmToLiveSpectrumAmpsSmoothed].
 */
private fun pcmToLiveAmps(pcm: FloatArray, frames: Int, cols: Int): FloatArray {
    val out = FloatArray(cols.coerceAtLeast(1))
    if (frames <= 0 || cols <= 0) {
        java.util.Arrays.fill(out, 0.08f)
        return out
    }
    val samplesPerCol = (frames / cols).coerceAtLeast(1)
    for (c in 0 until cols) {
        val start = c * samplesPerCol
        val end = minOf(frames, start + samplesPerCol)
        var sumSq = 0.0
        var n = 0
        for (f in start until end) {
            val i = f * 2
            if (i + 1 >= pcm.size) break
            val l = pcm[i]
            val r = pcm[i + 1]
            sumSq += (l * l + r * r).toDouble()
            n++
        }
        val rms = if (n > 0) kotlin.math.sqrt(sumSq / n).toFloat() else 0f
        // Escala para ficar visualmente parecida com a waveform estática
        out[c] = (rms * 2.8f).coerceIn(0.04f, 1f)
    }
    return out
}

/**
 * Barras presas a posições fixas, com altura calculada por bandas logarítmicas do áudio atual.
 * Goertzel mede 40 frequências do PCM real; o grave fica no centro e agudos nas extremidades.
 * Assim as barras pulsam verticalmente em resposta ao espectro, sem parecer uma janela de áudio
 * deslizando horizontalmente. O custo é limitado a 40 bandas x 1024 amostras por atualização.
 */
private const val LIVE_SPECTRUM_WINDOW_SIZE = 1024
private val LIVE_SPECTRUM_HANN = FloatArray(LIVE_SPECTRUM_WINDOW_SIZE) { n ->
    0.5f - 0.5f * kotlin.math.cos(
        (2.0 * Math.PI * n / (LIVE_SPECTRUM_WINDOW_SIZE - 1)).toFloat()
    )
}

internal fun pcmToLiveSpectrumAmpsSmoothed(
    pcm: FloatArray,
    frames: Int,
    sampleRate: Int,
    cols: Int,
    smoothed: FloatArray,
    attack: Float,
    release: Float
): FloatArray {
    val nCols = cols.coerceAtLeast(1).coerceAtMost(smoothed.size)
    val bands = 40
    val windowSize = LIVE_SPECTRUM_WINDOW_SIZE
    if (frames < windowSize || sampleRate <= 0) {
        for (c in 0 until nCols) smoothed[c] = (smoothed[c] * (1f - release)).coerceAtLeast(0.035f)
        return smoothed.copyOf(nCols)
    }
    val nyquistSafe = (sampleRate * 0.44f).coerceAtMost(12_000f)
    val minFreq = 65f.coerceAtMost(nyquistSafe * 0.25f)
    val logRange = kotlin.math.ln(nyquistSafe / minFreq)
    val frameStart = frames - windowSize
    val bandLevels = FloatArray(bands)
    for (b in 0 until bands) {
        val norm = b / (bands - 1f)
        val freq = minFreq * kotlin.math.exp(logRange * norm)
        val k = (0.5f + windowSize * freq / sampleRate).toInt().coerceIn(1, windowSize / 2 - 1)
        val omega = (2.0 * Math.PI * k / windowSize).toFloat()
        val coeff = 2f * kotlin.math.cos(omega)
        var s1 = 0f
        var s2 = 0f
        for (n in 0 until windowSize) {
            val frame = frameStart + n
            val pcmIndex = frame * 2
            if (pcmIndex + 1 >= pcm.size) break
            val mono = (pcm[pcmIndex] + pcm[pcmIndex + 1]) * 0.5f
            val x = mono * LIVE_SPECTRUM_HANN[n]
            val next = x + coeff * s1 - s2
            s2 = s1
            s1 = next
        }
        val power = (s1 * s1 + s2 * s2 - coeff * s1 * s2).coerceAtLeast(0f)
        val magnitude = kotlin.math.sqrt(power) / (windowSize * 0.25f)
        // Boost low-level PCM while preserving headroom; a small floor keeps silent bands visible.
        bandLevels[b] = (magnitude * 5.2f).coerceIn(0f, 1f).let { it.pow(0.72f) }.coerceIn(0.035f, 1f)
    }
    for (c in 0 until nCols) {
        val x = if (nCols <= 1) 0.5f else c / (nCols - 1f)
        val distanceFromCenter = kotlin.math.abs(x * 2f - 1f)
        val bandPos = distanceFromCenter.pow(0.82f) * (bands - 1)
        val lo = bandPos.toInt().coerceIn(0, bands - 1)
        val hi = (lo + 1).coerceAtMost(bands - 1)
        val target = bandLevels[lo] + (bandLevels[hi] - bandLevels[lo]) * (bandPos - lo)
        val prev = smoothed[c]
        val coeff = if (target > prev) attack else release
        smoothed[c] = (prev + (target - prev) * coeff).coerceIn(0.035f, 1f)
    }
    return smoothed.copyOf(nCols)
}

/**
 * Reduz os picos da faixa a [cols] colunas (mistura de pico e média, como no editor de trecho).
 * Sem picos (carregando ou falha) devolve uma linha baixa e uniforme.
 */
private fun buildSeekAmps(peaks: FloatArray?, cols: Int): FloatArray {
    val out = FloatArray(cols)
    val n = peaks?.size ?: 0
    if (peaks == null || n == 0) {
        java.util.Arrays.fill(out, 0.12f)
        return out
    }
    for (i in 0 until cols) {
        val b0 = ((i.toLong() * n) / cols).toInt().coerceIn(0, n - 1)
        val b1 = ((((i + 1).toLong() * n) / cols).toInt() - 1).coerceIn(b0, n - 1)
        var mx = 0f
        var sum = 0f
        for (b in b0..b1) {
            val v = peaks[b]
            if (v > mx) mx = v
            sum += v
        }
        out[i] = max(0.4f * mx + 0.6f * (sum / (b1 - b0 + 1)), 0.04f)
    }
    return out
}

@Composable
private fun SeekBar(
    fraction: Float,
    accentColor: Color = Color.White,
    style: SeekBarStyle = SeekBarStyle.Standard,
    isPlaying: Boolean = true,
    peaks: FloatArray? = null,
    peaksFailed: Boolean = false,
    waveformTheme: WaveformTheme = WaveformTheme.BARS,
    peaksAreLive: Boolean = false,
    durationMs: Long = 0L,
    onRequestExactJump: () -> Unit = {},
    onDrag: (Float) -> Unit,
    onDragEnd: (Float) -> Unit,
    onDragCancel: () -> Unit
) {
    var barWidth by remember { mutableFloatStateOf(1f) }
    var lastDragFraction by remember { mutableFloatStateOf(fraction) }
    var dragging by remember { mutableStateOf(false) }
    // Deslizar para cima durante o arrasto: mostra "Ir para…" / "Cancelar".
    var jumpArmed by remember { mutableStateOf(false) }
    var jumpHover by remember { mutableIntStateOf(0) } // 0 nenhum · 1 Ir para · 2 Cancelar
    val haptics = LocalHapticFeedback.current
    // O pointerInput(Unit) nunca reinicia: sempre chama a versão mais recente dos callbacks.
    val curOnDrag by rememberUpdatedState(onDrag)
    val curOnDragEnd by rememberUpdatedState(onDragEnd)
    val curOnDragCancel by rememberUpdatedState(onDragCancel)
    val curOnJump by rememberUpdatedState(onRequestExactJump)
    val density = LocalDensity.current.density
    val trackHeight = when (style) {
        SeekBarStyle.Thick -> 10.dp
        SeekBarStyle.Slim, SeekBarStyle.Normal -> 3.dp
        SeekBarStyle.Wavy -> 8.dp
        SeekBarStyle.WavyLiquid -> 8.dp
        SeekBarStyle.Waveform -> 38.dp
        SeekBarStyle.Glass -> 20.dp
        SeekBarStyle.Liquid -> 6.dp
        SeekBarStyle.Standard -> 5.dp
    }
    val thumbSize = when (style) {
        SeekBarStyle.Thick -> 18.dp
        SeekBarStyle.Slim, SeekBarStyle.Normal -> 10.dp
        SeekBarStyle.Liquid -> 16.dp
        SeekBarStyle.WavyLiquid -> 16.dp
        SeekBarStyle.Waveform -> 14.dp
        SeekBarStyle.Glass -> 28.dp
        SeekBarStyle.Wavy -> 12.dp
        SeekBarStyle.Standard -> 14.dp
    }
    val boxHeight = when (style) {
        SeekBarStyle.Thick, SeekBarStyle.Liquid, SeekBarStyle.Wavy, SeekBarStyle.WavyLiquid, SeekBarStyle.Glass -> 32.dp
        SeekBarStyle.Waveform -> 48.dp
        else -> 28.dp
    }

    // ── Animações ────────────────────────────────────────────────────────────
    // “Toque”: mola com leve overshoot → o thumb Liquid estica/encolhe como gota.
    val press by animateFloatAsState(
        targetValue = if (dragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "seekPress"
    )
    // Wavy: a onda achata ao arrastar (ou pausar) e volta a crescer ao soltar.
    val waveAmp by animateFloatAsState(
        targetValue = if (dragging || !isPlaying) 0f else 1f,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "waveAmp"
    )
    // Wavy: a fase da onda corre continuamente (a onda “flui” para a direita).
    val wavePhase: androidx.compose.runtime.State<Float>? =
        if (style == SeekBarStyle.Wavy || style == SeekBarStyle.WavyLiquid) {
            rememberInfiniteTransition(label = "wave").animateFloat(
                initialValue = 0f,
                targetValue = (2.0 * Math.PI).toFloat(),
                animationSpec = infiniteRepeatable(tween(durationMillis = 1400, easing = LinearEasing)),
                label = "wavePhase"
            )
        } else null

    // Waveform: amplitudes por coluna, recalculadas só quando os picos ou a largura mudam
    // (nada é refeito a cada quadro de reprodução).
    val isWaveform = style == SeekBarStyle.Waveform
    val waveColPx = with(LocalDensity.current) { 3.dp.toPx() }
    val waveCols = max(8, (barWidth / waveColPx).toInt())
    val waveAmps = remember(peaks, waveCols, isWaveform) {
        if (isWaveform) buildSeekAmps(peaks, waveCols) else FloatArray(0)
    }
    val waveContext = LocalContext.current
    val waveColor = if (isWaveform) WaveColors.get(waveContext, WaveColors.SEEK) else WaveColors.DEFAULT
    val waveMulti = waveColor == WaveColors.MULTI
    val waveCaps = remember { com.tolete.player.LedCaps() }
    // Quadros contínuos para o que se mexe sozinho: multicolor, líquido e as peças do equalizador.
    val waveTick: androidx.compose.runtime.State<Float>? =
        if (isWaveform && (waveMulti || waveformTheme == WaveformTheme.LIQUID ||
                waveformTheme == WaveformTheme.EQUALIZER)) {
            rememberInfiniteTransition(label = "seekWave").animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(durationMillis = 4000, easing = LinearEasing)),
                label = "seekWaveTick"
            )
        } else null

    // Enquanto os picos carregam, a parte "ainda não tocada" respira suavemente.
    val loadPulse: androidx.compose.runtime.State<Float>? =
        if (isWaveform && peaks == null && !peaksFailed) {
            rememberInfiniteTransition(label = "seekLoad").animateFloat(
                initialValue = 0.55f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    tween(durationMillis = 900, easing = FastOutSlowInEasing),
                    androidx.compose.animation.core.RepeatMode.Reverse
                ),
                label = "seekLoadPulse"
            )
        } else null

    Box(
        Modifier
            .fillMaxWidth()
            .height(boxHeight)
            .onSizeChanged { barWidth = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { o ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    barWidth = w
                    val f = (o.x / w).coerceIn(0f, 1f)
                    lastDragFraction = f
                    onDrag(f)
                    onDragEnd(f)
                }
            }
            .pointerInput(Unit) {
                val armY = -SeekJumpArmDistance.toPx()
                val disarmY = armY * 0.45f
                val btnW = SeekJumpBtnW.toPx()
                val btnH = SeekJumpBtnH.toPx()
                val gap = SeekJumpBtnGap.toPx()
                val cy = SeekJumpBtnCenterY.toPx()
                val tol = 14.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                        change.consume()
                    } ?: return@awaitEachGesture
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    barWidth = w
                    lastDragFraction = (down.position.x / w).coerceIn(0f, 1f)
                    dragging = true
                    curOnDrag(lastDragFraction)

                    var armed = false
                    var hover = 0
                    val left = androidx.compose.ui.geometry.Rect(
                        w / 2f - gap / 2f - btnW, cy - btnH / 2f - tol, w / 2f - gap / 2f, cy + btnH / 2f + tol
                    )
                    val right = androidx.compose.ui.geometry.Rect(
                        w / 2f + gap / 2f, cy - btnH / 2f - tol, w / 2f + gap / 2f + btnW, cy + btnH / 2f + tol
                    )
                    val completed = drag(slop.id) { change ->
                        change.consume()
                        val pos = change.position
                        if (!armed && pos.y < armY) {
                            armed = true
                            jumpArmed = true
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        } else if (armed && pos.y > disarmY) {
                            armed = false
                            hover = 0
                            jumpArmed = false
                            jumpHover = 0
                        }
                        if (armed) {
                            // Valor congelado: só escolhe entre os botões
                            val h = when {
                                left.contains(pos) -> 1
                                right.contains(pos) -> 2
                                else -> 0
                            }
                            if (h != hover) {
                                hover = h
                                jumpHover = h
                                if (h != 0) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        } else {
                            val f = (pos.x / w).coerceIn(0f, 1f)
                            lastDragFraction = f
                            curOnDrag(f)
                        }
                    }
                    val wasArmed = armed
                    val finalHover = hover
                    dragging = false
                    jumpArmed = false
                    jumpHover = 0
                    when {
                        !completed -> curOnDragCancel()
                        wasArmed -> {
                            // Soltou com os botões visíveis: nada é movido; só "Ir para" abre o diálogo.
                            curOnDragCancel()
                            if (finalHover == 1) curOnJump()
                        }
                        else -> curOnDragEnd(lastDragFraction)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (dragging && durationMs > 1L) {
            val dens = LocalDensity.current
            val bubbleW = with(dens) { SeekBubbleW.roundToPx() }
            val thumbX = lastDragFraction.coerceIn(0f, 1f) * barWidth
            val bx = (thumbX - bubbleW / 2f).coerceIn(0f, (barWidth - bubbleW).coerceAtLeast(0f)).toInt()
            val by = -with(dens) { (SeekBubbleH + 8.dp).roundToPx() }
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(bx, by),
                properties = PopupProperties(focusable = false, clippingEnabled = false)
            ) {
                SeekTimeBubble(
                    text = formatExactTime((lastDragFraction.coerceIn(0f, 1f) * durationMs).toLong()),
                    accent = accentColor,
                    armed = jumpArmed
                )
            }
            if (jumpArmed) {
                val rowW = with(dens) { (SeekJumpBtnW * 2 + SeekJumpBtnGap).roundToPx() }
                val rx = ((barWidth - rowW) / 2f).toInt()
                val ry = with(dens) { (SeekJumpBtnCenterY - SeekJumpBtnH / 2).roundToPx() }
                Popup(
                    alignment = Alignment.TopStart,
                    offset = IntOffset(rx, ry),
                    properties = PopupProperties(focusable = false, clippingEnabled = false)
                ) {
                    SeekJumpButtons(hover = jumpHover, accent = accentColor)
                }
            }
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .graphicsLayer { if (isWaveform) scaleY = 1f + 0.12f * press.coerceIn(0f, 1f) }
        ) {
            if (size.width > 1f) barWidth = size.width
            val h = size.height
            val frac = fraction.coerceIn(0f, 1f)
            val progW = size.width * frac

            when (style) {
                SeekBarStyle.Glass -> {
                    val thumbRadius = thumbSize.toPx() / 2f
                    val glassProgressW = thumbRadius + frac * (size.width - thumbRadius * 2f)
                    val border = 1.dp.toPx()
                    val innerHeight = (h - border * 2f).coerceAtLeast(1f)
                    val radius = CornerRadius(h / 2f, h / 2f)
                    val innerRadius = CornerRadius(innerHeight / 2f, innerHeight / 2f)
                    val top = (h - innerHeight) / 2f
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.07f))
                        ),
                        cornerRadius = radius
                    )
                    drawRoundRect(
                        color = accentColor.copy(alpha = 0.10f),
                        cornerRadius = radius
                    )
                    if (frac > 0f && glassProgressW > border) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(accentColor.copy(alpha = 0.30f), accentColor.copy(alpha = 0.68f))
                            ),
                            topLeft = androidx.compose.ui.geometry.Offset(0f, top),
                            size = Size(glassProgressW.coerceAtMost(size.width), innerHeight),
                            cornerRadius = innerRadius
                        )
                    }
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.14f),
                        topLeft = androidx.compose.ui.geometry.Offset(4.dp.toPx(), top + 1.5.dp.toPx()),
                        size = Size((size.width - 8.dp.toPx()).coerceAtLeast(0f), innerHeight * 0.30f),
                        cornerRadius = CornerRadius(innerHeight * 0.15f)
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.12f))
                        ),
                        cornerRadius = radius,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = border)
                    )
                }
                SeekBarStyle.Wavy -> {
                    val strokeW = 3.dp.toPx()
                    val amp = 2.5.dp.toPx() * waveAmp
                    val wavelength = 16.dp.toPx()
                    val k = (2.0 * Math.PI).toFloat() / wavelength
                    val phase = wavePhase?.value ?: 0f
                    val mid = h / 2f

                    // Trilha restante: linha reta e fina (como no vídeo)
                    drawLine(
                        color = Color.White.copy(0.22f),
                        start = androidx.compose.ui.geometry.Offset(progW, mid),
                        end = androidx.compose.ui.geometry.Offset(size.width, mid),
                        strokeWidth = strokeW,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                    // Progresso: onda que corre
                    if (progW > 1f) {
                        val path = androidx.compose.ui.graphics.Path()
                        path.moveTo(0f, mid + amp * kotlin.math.sin(-phase))
                        var x = 3f
                        while (x < progW) {
                            path.lineTo(x, mid + amp * kotlin.math.sin(k * x - phase))
                            x += 3f
                        }
                        path.lineTo(progW, mid + amp * kotlin.math.sin(k * progW - phase))
                        drawPath(
                            path = path,
                            color = accentColor,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(
                                width = strokeW,
                                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                join = androidx.compose.ui.graphics.StrokeJoin.Round
                            )
                        )
                    }
                }
                SeekBarStyle.Liquid -> {
                    val r = CornerRadius(h / 2f, h / 2f)
                    val restW = thumbSize.toPx() * 1.75f
                    val cx = restW / 2f + frac * (size.width - restW)
                    drawRoundRect(Color.White.copy(0.18f), cornerRadius = r)
                    if (cx > 0f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                listOf(accentColor.copy(0.55f), accentColor)
                            ),
                            size = Size(cx, h),
                            cornerRadius = r
                        )
                    }
                }
                SeekBarStyle.WavyLiquid -> {
                    val strokeW = 3.dp.toPx()
                    val amp = 2.6.dp.toPx() * waveAmp
                    val k = (2.0 * Math.PI).toFloat() / 16.dp.toPx()
                    val phase = wavePhase?.value ?: 0f
                    val mid = h / 2f
                    // mesma geometria do Liquid: o ponto de progresso é o centro da pílula
                    val restW = thumbSize.toPx() * 1.75f
                    val cx = restW / 2f + frac * (size.width - restW)
                    val taperLen = 18.dp.toPx()
                    // trilha restante: linha reta, fina e arredondada, saindo de baixo do thumb
                    drawLine(
                        color = Color.White.copy(0.20f),
                        start = androidx.compose.ui.geometry.Offset(cx, mid),
                        end = androidx.compose.ui.geometry.Offset(size.width, mid),
                        strokeWidth = strokeW,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                    if (cx > 1f) {
                        val path = androidx.compose.ui.graphics.Path()
                        var x = 0f
                        var first = true
                        while (x < cx) {
                            // a onda "assenta" suavemente ao chegar no thumb, como líquido escorrendo para a gota
                            val t = ((cx - x) / taperLen).coerceIn(0f, 1f)
                            val settle = t * t * (3f - 2f * t)
                            val y = mid + amp * settle * sin(k * x - phase)
                            if (first) { path.moveTo(x, y); first = false } else path.lineTo(x, y)
                            x += 3f
                        }
                        path.lineTo(cx, mid)
                        val round = androidx.compose.ui.graphics.StrokeCap.Round
                        // brilho suave por baixo
                        drawPath(
                            path = path,
                            color = accentColor.copy(alpha = 0.16f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeW * 2.8f, cap = round)
                        )
                        // linha principal, em degradê como o progresso do Liquid
                        drawPath(
                            path = path,
                            brush = Brush.horizontalGradient(
                                colors = listOf(accentColor.copy(0.55f), accentColor),
                                startX = 0f,
                                endX = max(cx, 1f)
                            ),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(
                                width = strokeW,
                                cap = round,
                                join = androidx.compose.ui.graphics.StrokeJoin.Round
                            )
                        )
                    }
                }
                SeekBarStyle.Waveform -> {
                    val barW = 2.dp.toPx()
                    val cols = waveAmps.size.coerceAtLeast(1)
                    // distribui as colunas por toda a largura: o fim da waveform coincide com o fim da barra
                    val gapPx = (size.width / cols - barW).coerceAtLeast(0.5f)
                    val pulse = loadPulse?.value ?: 1f
                    waveTick?.value // lido aqui para redesenhar a cada quadro
                    if (waveformTheme == WaveformTheme.EQUALIZER) {
                        val colW = barW + gapPx
                        waveCaps.step(waveAmps.size, android.os.SystemClock.uptimeMillis()) { i ->
                            // Faixa estática: a barra "sobe" quando a reprodução passa por ela.
                            if (peaksAreLive || i * colW + barW / 2f <= progW) waveAmps[i] else 0f
                        }
                    }
                    drawWaveAmps(
                        theme = waveformTheme,
                        amps = waveAmps,
                        selL = 0f,
                        selR = progW,
                        accent = WaveColors.solid(waveColor, accentColor),
                        multi = waveMulti,
                        caps = if (waveformTheme == WaveformTheme.EQUALIZER) waveCaps else null,
                        offColor = Color.White.copy(alpha = 0.28f * pulse),
                        barW = barW,
                        gap = gapPx,
                        minH = 2.dp.toPx()
                    )
                }
                else -> {
                    val r = CornerRadius(h / 2f, h / 2f)
                    drawRoundRect(Color.White.copy(0.22f), cornerRadius = r)
                    if (progW > 0f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                listOf(accentColor.copy(alpha = 0.7f), accentColor)
                            ),
                            size = Size(progW, h),
                            cornerRadius = r
                        )
                    }
                }
            }
        }

        when (style) {
            SeekBarStyle.Glass -> {
                Canvas(Modifier.fillMaxSize()) {
                    val diameter = thumbSize.toPx()
                    val radius = diameter / 2f
                    val cx = radius + fraction.coerceIn(0f, 1f) * (size.width - radius * 2f)
                    val cy = size.height / 2f
                    val center = androidx.compose.ui.geometry.Offset(cx, cy)
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.25f),
                        radius = radius + 1.dp.toPx(),
                        center = androidx.compose.ui.geometry.Offset(cx, cy + 1.5.dp.toPx())
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.95f),
                                Color.White.copy(alpha = 0.45f),
                                accentColor.copy(alpha = 0.40f)
                            ),
                            center = androidx.compose.ui.geometry.Offset(cx - radius * 0.3f, cy - radius * 0.35f),
                            radius = radius * 1.5f
                        ),
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.90f), Color.White.copy(alpha = 0.25f)),
                            startY = cy - radius,
                            endY = cy + radius
                        ),
                        radius = radius,
                        center = center,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(1.2.dp.toPx())
                    )
                    drawOval(
                        color = Color.White.copy(alpha = 0.55f),
                        topLeft = androidx.compose.ui.geometry.Offset(cx - radius * 0.55f, cy - radius * 0.82f),
                        size = Size(radius * 0.9f, radius * 0.42f)
                    )
                }
            }
            SeekBarStyle.Liquid, SeekBarStyle.WavyLiquid -> {
                // Thumb: pílula branca em repouso → “lente de vidro” maior ao arrastar.
                Canvas(Modifier.fillMaxSize()) {
                    val frac = fraction.coerceIn(0f, 1f)
                    val restH = thumbSize.toPx()
                    val restW = restH * 1.75f
                    val p = press
                    val w = (restW + (restW * 2.6f - restW) * p).coerceAtLeast(restH)
                    val hh = (restH + (restH * 1.7f - restH) * p).coerceAtLeast(restH * 0.6f)
                    val bw = size.width
                    val cxRest = restW / 2f + frac * (bw - restW)
                    val cx = cxRest.coerceIn(w / 2f, bw - w / 2f)
                    val cy = size.height / 2f
                    val topLeft = androidx.compose.ui.geometry.Offset(cx - w / 2f, cy - hh / 2f)
                    val sz = Size(w, hh)
                    val cr = CornerRadius(hh / 2f, hh / 2f)
                    val glass = p.coerceIn(0f, 1f)

                    // Preenchimento: branco sólido → quase transparente
                    drawRoundRect(
                        color = Color.White.copy(alpha = 1f - 0.88f * glass),
                        topLeft = topLeft, size = sz, cornerRadius = cr
                    )
                    if (glass > 0.01f) {
                        // Borda com franja laranja/azul (refração)
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFFFFB27A), Color(0xFF7FA6FF)),
                                start = topLeft,
                                end = androidx.compose.ui.geometry.Offset(topLeft.x + w, topLeft.y + hh)
                            ),
                            topLeft = topLeft, size = sz, cornerRadius = cr,
                            alpha = 0.75f * glass,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(1.2.dp.toPx())
                        )
                        // Brilho interno discreto
                        val inset = 2.dp.toPx()
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.28f * glass),
                            topLeft = androidx.compose.ui.geometry.Offset(topLeft.x + inset, topLeft.y + inset),
                            size = Size((w - inset * 2f).coerceAtLeast(1f), (hh - inset * 2f).coerceAtLeast(1f)),
                            cornerRadius = CornerRadius((hh - inset * 2f) / 2f, (hh - inset * 2f) / 2f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(0.8.dp.toPx())
                        )
                    }
                }
            }
            SeekBarStyle.Waveform -> {
                // Cursor: pílula branca fina com halo; cresce um pouco ao arrastar.
                Canvas(Modifier.fillMaxSize()) {
                    val frac = fraction.coerceIn(0f, 1f)
                    val p = press.coerceIn(0f, 1f)
                    val w = 3.dp.toPx() + 1.8.dp.toPx() * p
                    val hh = size.height * (0.88f + 0.12f * p)
                    val cx = (frac * size.width).coerceIn(w / 2f, size.width - w / 2f)
                    val cy = size.height / 2f
                    drawRoundRect(
                        color = accentColor.copy(alpha = 0.22f + 0.10f * p),
                        topLeft = androidx.compose.ui.geometry.Offset(cx - w * 1.8f, cy - hh / 2f),
                        size = Size(w * 3.6f, hh),
                        cornerRadius = CornerRadius(w * 1.8f, w * 1.8f)
                    )
                    drawRoundRect(
                        color = Color.White,
                        topLeft = androidx.compose.ui.geometry.Offset(cx - w / 2f, cy - hh / 2f),
                        size = Size(w, hh),
                        cornerRadius = CornerRadius(w / 2f, w / 2f)
                    )
                }
            }
            SeekBarStyle.Wavy -> {
                // Thumb em barra vertical; levemente maior ao arrastar.
                val thumbW = 4.dp
                val thumbH = 22.dp
                Box(
                    Modifier
                        // Box pai centraliza o thumb; deslocamos do centro até o ponto de progresso
                        .offset {
                            androidx.compose.ui.unit.IntOffset(
                                ((fraction.coerceIn(0f, 1f) - 0.5f) * barWidth).toInt(),
                                0
                            )
                        }
                        .graphicsLayer {
                            scaleY = 1f + 0.18f * press.coerceIn(0f, 1f)
                        }
                        .size(width = thumbW, height = thumbH)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
            else -> {
                val thumbPx = with(LocalDensity.current) { thumbSize.toPx() }
                Box(
                    Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(
                        Modifier
                            .offset(
                                x = ((fraction.coerceIn(0f, 1f) * (barWidth - thumbPx)) / density).dp
                            )
                            .size(thumbSize)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                }
            }
        }
    }
}

/**
 * Pílula de vidro vertical do lado direito de cada música da fila (no lugar das duas listras).
 * Fica mais larga e brilhante enquanto a música está sendo arrastada.
 */
@Composable
private fun QueueDragPill(active: Boolean, accent: Color, modifier: Modifier = Modifier) {
    val k by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.55f, stiffness = 450f),
        label = "queuePill"
    )
    val shape = RoundedCornerShape(50)
    // Área de toque generosa; a pílula em si é pequena.
    Box(modifier.width(44.dp).height(52.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .width((12f + 6f * k).dp)
                .height((30f + 12f * k).dp)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(0.30f + 0.12f * k),
                            accent.copy(0.10f + 0.10f * k),
                            Color.White.copy(0.08f + 0.06f * k)
                        )
                    )
                )
                .border(
                    1.dp,
                    Brush.verticalGradient(listOf(Color.White.copy(0.85f), Color.White.copy(0.20f))),
                    shape
                )
        ) {
            // Brilho especular no topo, como a lente dos menus.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 3.dp)
                    .width(4.dp)
                    .height(7.dp)
                    .clip(shape)
                    .background(Color.White.copy(0.55f))
            )
        }
    }
}

/** Linha arrastada: cápsula de vidro com brilho e borda luminosa, no estilo da lente dos menus de contexto. */
@Composable
private fun QueueGhostRow(
    track: Track,
    isCurrent: Boolean,
    appColors: AppColors,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    Box(modifier.padding(horizontal = 6.dp, vertical = 3.dp)) {
        Box(
            Modifier
                .fillMaxSize()
                .shadow(16.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(0.30f), Color.White.copy(0.12f), Color.White.copy(0.20f))
                    )
                )
                .background(appColors.gradientBottom.copy(alpha = 0.35f))
                .border(
                    1.5.dp,
                    Brush.verticalGradient(
                        listOf(Color.White.copy(0.95f), Color.White.copy(0.25f), Color.White.copy(0.60f))
                    ),
                    shape
                )
        )
        // Brilho especular na borda de cima.
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 3.dp)
                .fillMaxWidth(0.62f)
                .height(2.dp)
                .clip(shape)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.White.copy(0.85f), Color.Transparent)
                    )
                )
        )
        Row(
            Modifier.fillMaxSize().padding(start = 16.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtImage(path = track.artPath, size = 44.dp)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(
                    track.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isCurrent) appColors.accent else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    track.artist,
                    fontSize = 12.sp,
                    color = Color.White.copy(0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            QueueDragPill(active = true, accent = appColors.accent)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QueueSheet(
    queue: List<Track>,
    currentId: String?,
    appColors: AppColors = DefaultAppColors,
    onDismiss: () -> Unit,
    onSkipTo: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit = {},
    onToggleFavorite: (Track) -> Unit = {},
    onDelete: (Track) -> Unit = {},
    onPlayNext: (Track) -> Unit = {},
    isFavorite: (String) -> Boolean = { false },
    pinnedIds: Set<String> = emptySet(),
    onTogglePin: (Track) -> Unit = {},
    /** Música da fila depois da qual o player para (timer "parar após essa música"). */
    stopAfterId: String? = null,
    onStopAfter: (Track) -> Unit = {},
    onAddToPlaylist: (List<Track>) -> Unit = {},
) {
    val queueHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val order = remember { mutableStateListOf<Track>().apply { addAll(queue) } }
    LaunchedEffect(queue) {
        if (order.toList() != queue) {
            order.clear()
            order.addAll(queue)
        }
    }
    var draggingId by remember { mutableStateOf<String?>(null) }
    // Arrasto: a linha arrastada é desenhada numa camada ACIMA da lista ("fantasma"), então continua
    // acompanhando o dedo mesmo quando a lista rola e a linha original sai da tela.
    var fingerY by remember { mutableFloatStateOf(0f) }        // dedo, em coordenadas da lista (pode passar das bordas)
    var ghostTop by remember { mutableFloatStateOf(0f) }       // topo do fantasma (dedo - ponto de pegada)
    var dragSize by remember { mutableIntStateOf(0) }          // altura da linha arrastada (px)
    var dragOriginIndex by remember { mutableIntStateOf(0) }   // índice dela na lista ao começar
    var dragGrab by remember { mutableFloatStateOf(0f) }       // onde dentro da linha o dedo pegou
    var viewportH by remember { mutableIntStateOf(0) }
    var dropTargetId by remember { mutableStateOf<String?>(null) }   // linha sobre a qual o item vai ficar
    var dropAfter by remember { mutableStateOf(false) }              // true = indicador abaixo da linha alvo
    var menuForIndex by remember { mutableStateOf<Int?>(null) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val selectionMode = selectedIds.isNotEmpty()
    var showSelectionMenu by remember { mutableStateOf(false) }

    val currentTrack = order.firstOrNull { it.id == currentId } ?: order.firstOrNull()
    var queueSearch by remember { mutableStateOf("") }
    val filtered = remember(order, queueSearch) {
        if (queueSearch.isBlank()) order
        else order.filter {
            it.title.contains(queueSearch, true) || it.artist.contains(queueSearch, true)
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null
    ) {
        Box(Modifier.fillMaxWidth().fillMaxHeight(0.92f)) {
            // Fundo liquid glass: capa borrada
            if (currentTrack?.artPath != null) {
                AsyncImage(
                    model = currentTrack.artPath,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(40.dp)
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(appColors.gradientBottom.copy(alpha = 0.80f))
            )
            Column(Modifier.fillMaxSize()) {
        // Header: contagem + ações de seleção + fechar
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (selectionMode) "${selectedIds.size} selecionada(s)"
                else "${order.indexOfFirst { it.id == currentId }.coerceAtLeast(0) + 1} / ${order.size}",
                color = Color.White.copy(0.7f),
                fontSize = 13.sp,
                modifier = Modifier.weight(1f)
            )
            if (selectionMode) {
                TextButton(onClick = { showSelectionMenu = true }) {
                    Text("Ações", color = appColors.accent, fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = { selectedIds = emptySet() }) {
                    Text("Limpar", color = Color.White.copy(0.75f))
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = Color.White)
            }
        }
        // Busca na fila
        OutlinedTextField(
            value = queueSearch,
            onValueChange = { queueSearch = it },
            placeholder = { Text("Pesquise nesta fila...", color = Color.White.copy(0.4f)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color.White.copy(0.3f),
                unfocusedBorderColor = Color.White.copy(0.15f),
                cursorColor = appColors.accent
            )
        )
        val listState = rememberLazyListState()
        val dragScope = rememberCoroutineScope()
        val autoScrollJob = remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

        fun clampedGhostTop(): Float =
            ghostTop.coerceIn(0f, kotlin.math.max(0f, viewportH - dragSize.toFloat()))

        /** Recalcula o destino pelo CENTRO do fantasma (já limitado à área visível da lista). */
        fun updateDropTarget() {
            if (draggingId == null) return
            val infos = listState.layoutInfo.visibleItemsInfo
            if (infos.isEmpty()) return
            val center = clampedGhostTop() + dragSize / 2f
            val target = infos.firstOrNull { center >= it.offset && center < it.offset + it.size }
                ?: if (center < infos.first().offset) infos.first() else infos.last()
            val newTargetId = target.key as? String
            if (newTargetId != dropTargetId) {
                queueHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            dropTargetId = newTargetId
            // alvo abaixo da origem => item fica depois dele (indicador embaixo); acima => antes (indicador em cima)
            dropAfter = target.index > dragOriginIndex
        }

        fun stopDrag() {
            autoScrollJob.value?.cancel()
            autoScrollJob.value = null
            draggingId = null
            dropTargetId = null
        }

        fun finishDrag() {
            val id = draggingId
            val targetId = dropTargetId
            val after = dropAfter
            if (id != null && targetId != null && targetId != id) {
                val from = order.indexOfFirst { it.id == id }
                val targetIdx = order.indexOfFirst { it.id == targetId }
                if (from >= 0 && targetIdx >= 0) {
                    val to = if (after) {
                        if (targetIdx >= from) targetIdx else targetIdx + 1
                    } else {
                        if (targetIdx > from) targetIdx - 1 else targetIdx
                    }.coerceIn(0, order.lastIndex)
                    if (to != from) {
                        val item = order.removeAt(from)
                        order.add(to, item)
                        onMove(from, to)
                    }
                }
            }
            stopDrag()
        }

        /**
         * Rolagem automática: quanto mais o dedo se aproxima (ou ultrapassa) da borda de cima/baixo,
         * mais rápido a lista rola. Funciona mesmo com o dedo fora da área da lista.
         */
        fun startAutoScroll() {
            autoScrollJob.value?.cancel()
            autoScrollJob.value = dragScope.launch {
                while (draggingId != null) {
                    val zone = (viewportH * 0.18f).coerceAtLeast(120f)
                    val delta = when {
                        fingerY < zone -> -(((zone - fingerY) / zone).coerceIn(0f, 2.4f) * 34f)
                        fingerY > viewportH - zone -> (((fingerY - (viewportH - zone)) / zone).coerceIn(0f, 2.4f) * 34f)
                        else -> 0f
                    }
                    if (delta != 0f) {
                        listState.scrollBy(delta)
                        updateDropTarget()
                    }
                    kotlinx.coroutines.delay(16)
                }
            }
        }

        LaunchedEffect(currentId, order.size, queueSearch) {
            if (queueSearch.isNotBlank()) return@LaunchedEffect
            val idx = order.indexOfFirst { it.id == currentId }
            if (idx >= 0) {
                listState.scrollToItem(idx.coerceAtMost((order.size - 1).coerceAtLeast(0)))
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .onSizeChanged { viewportH = it.height }
                // Arrasto pela PÍLULA (faixa da direita): começa depois de um pequeno movimento vertical e
                // segue o dedo mesmo fora da lista. Tocar fora da pílula continua funcionando normal.
                .pointerInput(selectionMode, filtered.size) {
                    if (selectionMode) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val pillZone = size.width - 62.dp.toPx()
                        if (down.position.x < pillZone) return@awaitEachGesture
                        val info = listState.layoutInfo.visibleItemsInfo
                            .firstOrNull { down.position.y >= it.offset && down.position.y < it.offset + it.size }
                            ?: return@awaitEachGesture
                        val id = info.key as? String ?: return@awaitEachGesture
                        down.consume()
                        var started = false
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (started) finishDrag()
                                break
                            }
                            if (!started && kotlin.math.abs(change.position.y - down.position.y) > viewConfiguration.touchSlop) {
                                started = true
                                draggingId = id
                                dragSize = info.size
                                dragOriginIndex = info.index
                                dragGrab = down.position.y - info.offset
                                dropTargetId = null
                                queueHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                startAutoScroll()
                            }
                            if (started) {
                                change.consume()
                                fingerY = change.position.y
                                ghostTop = fingerY - dragGrab
                                updateDropTarget()
                            }
                        }
                        if (started && draggingId != null) stopDrag()   // gesto cancelado
                    }
                }
        ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 32.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(filtered, key = { _, t -> t.id }) { index, track ->
                val realIndex = order.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                val active = track.id == currentId
                val isDragging = draggingId == track.id
                val showLineAbove = dropTargetId == track.id && !dropAfter && !isDragging
                val showLineBelow = dropTargetId == track.id && dropAfter && !isDragging
                val selected = track.id in selectedIds
                Box {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            // A linha original fica esmaecida onde estava; quem acompanha o dedo é o "fantasma".
                            .graphicsLayer { alpha = if (isDragging) 0.25f else 1f }
                            .then(
                                when {
                                    selected -> Modifier
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                        .background(Color.White.copy(0.14f), RoundedCornerShape(12.dp))
                                    active -> Modifier
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                        .border(1.5.dp, Color(0xFF4ADE80).copy(0.85f), RoundedCornerShape(12.dp))
                                        .background(Color(0xFF4ADE80).copy(0.12f), RoundedCornerShape(12.dp))
                                    else -> Modifier
                                }
                            )
                            .pointerInput(realIndex, selectionMode, track.id) {
                                detectTapGestures(
                                    onTap = {
                                        if (selectionMode) {
                                            selectedIds = if (track.id in selectedIds)
                                                selectedIds - track.id else selectedIds + track.id
                                        } else {
                                            onSkipTo(realIndex)
                                        }
                                    },
                                    onLongPress = {
                                        if (selectionMode) {
                                            selectedIds = if (track.id in selectedIds)
                                                selectedIds - track.id else selectedIds + track.id
                                        } else {
                                            // inicia seleção + menu individual
                                            selectedIds = setOf(track.id)
                                            menuForIndex = realIndex
                                        }
                                    }
                                )
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectionMode) {
                            Box(
                                Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) appColors.accent else Color.White.copy(0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Text("✓", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                        }
                        ArtImage(path = track.artPath, size = 44.dp)
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(
                                track.title,
                                fontSize = 15.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (active) appColors.accent else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                track.artist,
                                fontSize = 12.sp,
                                color = Color.White.copy(0.6f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (track.id in pinnedIds) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = "Fixada",
                                tint = appColors.accent,
                                modifier = Modifier.padding(end = 6.dp).size(18.dp)
                            )
                        }
                        if (track.id == stopAfterId) {
                            Icon(
                                androidx.compose.material.icons.Icons.Rounded.Timer,
                                contentDescription = "Para após esta música",
                                tint = appColors.accent,
                                modifier = Modifier.padding(end = 6.dp).size(18.dp)
                            )
                        }
                        if (!selectionMode) {
                            // Pílula de vidro (a mesma linguagem dos menus de contexto): arrastar a pílula
                            // move SÓ esta música e a posição dela na fila.
                            QueueDragPill(active = isDragging, accent = appColors.accent)
                        }
                    }
                    // Indicador de onde a música vai ficar ao soltar
                    if (showLineAbove) {
                        Box(
                            Modifier
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 12.dp)
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(appColors.accent)
                        )
                    }
                    if (showLineBelow) {
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp)
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(appColors.accent)
                        )
                    }
                    AppDropdownMenu(
                        expanded = menuForIndex == realIndex && !showSelectionMenu,
                        onDismissRequest = { menuForIndex = null },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.appMenuOutline(RoundedCornerShape(16.dp))
                    ) {
                        val fav = isFavorite(track.id)
                        LensMenuItem(
                            text = { Text("Reproduzir a seguir", color = MaterialTheme.colorScheme.onSurface) },
                            onClick = {
                                menuForIndex = null
                                selectedIds = emptySet()
                                onPlayNext(track)
                            }
                        )
                        LensMenuItem(
                            text = { Text("Remover da fila", color = MaterialTheme.colorScheme.onSurface) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                            },
                            onClick = {
                                menuForIndex = null
                                selectedIds = emptySet()
                                onRemoveFromQueue(realIndex)
                            }
                        )
                        val stopsHere = track.id == stopAfterId
                        LensMenuItem(
                            text = {
                                Text(
                                    if (stopsHere) "Cancelar parada após essa música" else "Parar após essa música",
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    androidx.compose.material.icons.Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                menuForIndex = null
                                selectedIds = emptySet()
                                onStopAfter(track)
                            }
                        )
                        val pinned = track.id in pinnedIds
                        LensMenuItem(
                            text = { Text(if (pinned) "Desafixar" else "Fixar", color = MaterialTheme.colorScheme.onSurface) },
                            leadingIcon = {
                                Icon(Icons.Rounded.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                            },
                            onClick = {
                                menuForIndex = null
                                selectedIds = emptySet()
                                onTogglePin(track)
                            }
                        )
                        LensMenuItem(
                            text = {
                                Text(if (fav) "Desfavoritar" else "Favoritar", color = MaterialTheme.colorScheme.onSurface)
                            },
                            leadingIcon = {
                                Icon(
                                    if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (fav) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                menuForIndex = null
                                onToggleFavorite(track)
                            }
                        )
                        LensMenuItem(
                            text = { Text("Excluir permanentemente", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            },
                            onClick = {
                                menuForIndex = null
                                selectedIds = emptySet()
                                onDelete(track)
                            }
                        )
                    }
                }
            }
        }
        // Fantasma da música arrastada: pílula de vidro larga (como a lente dos menus), acima da lista.
        val ghostId = draggingId
        if (ghostId != null) {
            val ghostTrack = order.firstOrNull { it.id == ghostId }
            if (ghostTrack != null) {
                QueueGhostRow(
                    track = ghostTrack,
                    isCurrent = ghostTrack.id == currentId,
                    appColors = appColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(with(androidx.compose.ui.platform.LocalDensity.current) { dragSize.toDp() })
                        .graphicsLayer { translationY = clampedGhostTop() }
                )
            }
        }
        } // Box da lista

        if (showSelectionMenu && selectionMode) {
            val selectedTracks = order.filter { it.id in selectedIds }
            AppAlertDialog(
                onDismissRequest = { showSelectionMenu = false },
                title = {
                    Text(
                        if (selectedTracks.size == 1) "1 faixa na fila"
                        else "${selectedTracks.size} faixas na fila",
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                text = {
                    Column {
                        TextButton(
                            onClick = {
                                selectedTracks.forEach { onPlayNext(it) }
                                showSelectionMenu = false
                                selectedIds = emptySet()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Reproduzir a seguir", color = MaterialTheme.colorScheme.onSurface) }
                        TextButton(
                            onClick = {
                                showSelectionMenu = false
                                selectedIds = emptySet()
                                onAddToPlaylist(selectedTracks)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Adicionar a uma playlist", color = MaterialTheme.colorScheme.onSurface) }
                        TextButton(
                            onClick = {
                                order.mapIndexedNotNull { i, t -> if (t.id in selectedIds) i else null }
                                    .sortedDescending()
                                    .forEach { onRemoveFromQueue(it) }
                                showSelectionMenu = false
                                selectedIds = emptySet()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Remover da fila", color = MaterialTheme.colorScheme.onSurface) }
                        TextButton(
                            onClick = {
                                selectedTracks.forEach { onToggleFavorite(it) }
                                showSelectionMenu = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val allFav = selectedTracks.isNotEmpty() && selectedTracks.all { isFavorite(it.id) }
                            Text(if (allFav) "Desfavoritar" else "Favoritar", color = MaterialTheme.colorScheme.onSurface)
                        }
                        TextButton(
                            onClick = {
                                showSelectionMenu = false
                                selectedTracks.forEach { onDelete(it) }
                                selectedIds = emptySet()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Excluir permanentemente", color = MaterialTheme.colorScheme.error) }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSelectionMenu = false }) {
                        Text("Fechar", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            )
        }
            } // Column
        } // Box
    }
}



@Composable
internal fun LyricsSearchDialog(
    initialTitle: String,
    initialArtist: String,
    onDismiss: () -> Unit,
    onSearch: suspend (String, String) -> List<LyricsSearchResult>,
    onPick: (LyricsSearchResult) -> Unit,
    /** Duração do arquivo de música (ms), para mostrar a diferença de tempo de cada resultado. */
    trackDurationMs: Long = 0L
) {
    val installedLyronVersion = UpdateManager.installedVersion(androidx.compose.ui.platform.LocalContext.current)
    var title by remember { mutableStateOf(initialTitle) }
    var artist by remember { mutableStateOf(initialArtist) }
    var results by remember { mutableStateOf<List<LyricsSearchResult>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    val dialogDark = menuPalette(LocalAppColors.current).content
    val dialogMuted = menuPalette(LocalAppColors.current).muted
    val dialogAccent = menuPalette(LocalAppColors.current).accent
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buscar letra", color = dialogDark) },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título", color = dialogMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = dialogDark,
                        unfocusedTextColor = dialogDark,
                        focusedBorderColor = dialogAccent,
                        unfocusedBorderColor = dialogMuted,
                        cursorColor = dialogAccent,
                        focusedLabelColor = dialogAccent,
                        unfocusedLabelColor = dialogMuted
                    )
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text("Artista", color = dialogMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = dialogDark,
                        unfocusedTextColor = dialogDark,
                        focusedBorderColor = dialogAccent,
                        unfocusedBorderColor = dialogMuted,
                        cursorColor = dialogAccent,
                        focusedLabelColor = dialogAccent,
                        unfocusedLabelColor = dialogMuted
                    )
                )
                Spacer(Modifier.height(12.dp))
                if (loading) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                } else if (searched && results.isEmpty()) {
                    Text("Nenhum resultado encontrado.", fontSize = 14.sp, color = dialogMuted)
                    if (report.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        // Mostra por fonte se houve resposta (número) ou falha (HTTP 503, sem conexão…).
                        Text(report, fontSize = 11.sp, color = dialogMuted.copy(alpha = 0.8f))
                    }
                } else if (results.isNotEmpty()) {
                    var expandedId by remember { mutableStateOf<String?>(null) }
                    LazyColumn(Modifier.height(280.dp)) {
                        items(results, key = { it.id }) { r ->
                            val expanded = expandedId == r.id
                            val isLyronRepository = r.source == LyricsSource.LYRON_REPOSITORY
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            expanded -> Color(0xFF1B3A2A)
                                            isLyronRepository -> Color(0xFF2A203A)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .then(
                                        if (isLyronRepository) {
                                            Modifier.border(1.dp, Color(0xFFB985FF), RoundedCornerShape(10.dp))
                                        } else Modifier
                                    )
                                    .clickable {
                                        if (expanded) onPick(r)
                                        else expandedId = r.id
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    if (expanded) "Letra" else r.trackName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (expanded) Color(0xFFB8F5C8) else dialogDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!expanded) {
                                    Text(
                                        buildString {
                                            append(r.artistName)
                                            if (r.albumName.isNotBlank()) append(" · ${r.albumName}")
                                            r.durationLabel(trackDurationMs)?.let { append(" · $it") }
                                            r.syncedBy?.takeIf { it.isNotBlank() }?.let {
                                                append(" · sync: $it")
                                            }
                                        },
                                        fontSize = 12.sp,
                                        color = dialogMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        Modifier.padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        LyricsBadge(
                                            r.source.label,
                                            if (isLyronRepository) Color(0xFFE7D1FF) else Color(0xFFECEFF1),
                                            if (isLyronRepository) Color(0xFF45216B) else Color(0xFF263238)
                                        )
                                        r.variant?.let { variant ->
                                            LyricsBadge(
                                                variant.label,
                                                if (variant == com.tolete.player.data.LyricsVariant.ROMANIZED) Color(0xFFD9F2E6) else Color(0xFFFFE8C2),
                                                if (variant == com.tolete.player.data.LyricsVariant.ROMANIZED) Color(0xFF185C3A) else Color(0xFF704500)
                                            )
                                        }
                                        val (badgeBg, badgeFg) = when (r.type) {
                                            LyricsType.PLAIN -> Color(0xFFE0E0E0) to Color(0xFF424242)
                                            LyricsType.SYNCED -> Color(0xFFD6E4FF) to Color(0xFF1E4DB7)
                                            LyricsType.WORD -> Color(0xFFE6D8FF) to Color(0xFF5B2CA0)
                                        }
                                        LyricsBadge(r.type.label, badgeBg, badgeFg)
                                        if (r.hasElrcEffects) {
                                            LyricsBadge("ELRC+", Color(0xFFFFE0B2), Color(0xFF8A3B00))
                                        }
                                    }
                                    if (r.isFromNewerLyron(installedLyronVersion)) {
                                        Text(
                                            "⚠ " + r.newerLyronWarning(),
                                            fontSize = 11.sp,
                                            color = Color(0xFFFFB74D),
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                } else {
                                    // Preview estilo referência: faixa/artista + linhas sincronizadas
                                    Text("faixa", fontSize = 11.sp, color = Color(0xFF8BC9A0))
                                    Text(
                                        "${r.trackName}",
                                        fontSize = 13.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text("artista", fontSize = 11.sp, color = Color(0xFF8BC9A0))
                                    Text(
                                        r.artistName,
                                        fontSize = 13.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text("fonte", fontSize = 11.sp, color = Color(0xFF8BC9A0))
                                    Text(
                                        r.source.label,
                                        fontSize = 13.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    r.variant?.let { variant ->
                                        Text("variante", fontSize = 11.sp, color = Color(0xFF8BC9A0))
                                        Text(variant.label, fontSize = 13.sp, color = Color.White)
                                    }
                                    Text("tipo de letra", fontSize = 11.sp, color = Color(0xFF8BC9A0))
                                    Text(
                                        r.type.label,
                                        fontSize = 13.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    r.syncedBy?.takeIf { it.isNotBlank() }?.let { by ->
                                        Text("sincronizado por", fontSize = 11.sp, color = Color(0xFF8BC9A0))
                                        Text(
                                            by,
                                            fontSize = 13.sp,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    r.sourceUrl?.takeIf { it.isNotBlank() }?.let { url ->
                                        val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                                        Text("fonte", fontSize = 11.sp, color = Color(0xFF8BC9A0))
                                        Text(
                                            "${r.source.label} ↗",
                                            fontSize = 13.sp,
                                            color = Color(0xFFB8F5C8),
                                            textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                                            modifier = Modifier.clickable { runCatching { uriHandler.openUri(url) } }
                                        )
                                    }
                                    if (r.hasElrcEffects) {
                                        Row(Modifier.padding(top = 4.dp)) {
                                            LyricsBadge("ELRC+", Color(0xFFFFE0B2), Color(0xFF8A3B00))
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    val previewLines = remember(r.id) { r.lines.take(12) }
                                    if (previewLines.isEmpty()) {
                                        Text(
                                            "(sem prévia)",
                                            fontSize = 12.sp,
                                            color = Color(0xFFD0E8D8)
                                        )
                                    } else {
                                        previewLines.forEach { line ->
                                            val ts = if (line.timeMs >= 0) {
                                                val totalSec = line.timeMs / 1000
                                                val m = totalSec / 60
                                                val s = totalSec % 60
                                                val cs = ((line.timeMs % 1000) / 10)
                                                "[%02d:%02d.%02d]".format(m, s, cs)
                                            } else ""
                                            Text(
                                                "$ts${line.text}",
                                                fontSize = 12.sp,
                                                color = Color(0xFFD0E8D8),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (r.isFromNewerLyron(installedLyronVersion)) {
                                        Text(
                                            "⚠ " + r.newerLyronWarning(),
                                            fontSize = 11.sp,
                                            color = Color(0xFFFFB74D),
                                            modifier = Modifier.padding(bottom = 4.dp)
                                        )
                                    }
                                    Text(
                                        "Toque de novo para usar esta letra",
                                        fontSize = 11.sp,
                                        color = Color(0xFF8BC9A0),
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    scope.launch {
                        loading = true
                        searched = false
                        report = ""
                        results = try {
                            onSearch(title.trim(), artist.trim())
                        } catch (e: Exception) {
                            report = "erro inesperado: ${e.javaClass.simpleName}"
                            emptyList()
                        }
                        if (report.isEmpty()) report = com.tolete.player.data.LyricsSearch.lastReport
                        loading = false
                        searched = true
                    }
                }
            ) { Text("Pesquisar", color = dialogAccent) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Descartar", color = dialogMuted) }
        }
    )
}


@Composable
private fun LyricsBadge(text: String, background: Color, foreground: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(background)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = foreground,
            maxLines = 1
        )
    }
}


/**
 * Índice da tradução ({tr}) que pertence à linha principal em [mainIdx], ou -1.
 * Regra: a tradução logo DEPOIS da principal (pulando backing no meio); se não houver, a que vem
 * logo ANTES, desde que esteja praticamente no mesmo instante e não pertença a outra principal.
 */
internal fun pairedTranslationIndex(lines: List<LyricLine>, mainIdx: Int): Int {
    if (mainIdx !in lines.indices) return -1
    var j = mainIdx + 1
    while (j < lines.size && lines[j].isBackground && !lines[j].isTranslation) j++
    if (j < lines.size && lines[j].isTranslation) return j

    var k = mainIdx - 1
    while (k >= 0 && lines[k].isBackground && !lines[k].isTranslation) k--
    if (k >= 0 && lines[k].isTranslation &&
        kotlin.math.abs(lines[k].timeMs - lines[mainIdx].timeMs) <= 500L
    ) {
        var p = k - 1
        while (p >= 0 && lines[p].isBackground && !lines[p].isTranslation) p--
        val ownedByPrevious = p >= 0 && !lines[p].isTranslation &&
            kotlin.math.abs(lines[p].timeMs - lines[k].timeMs) <= 500L
        if (!ownedByPrevious) return k
    }
    return -1
}


@Composable
internal fun FullscreenLyrics(
    track: Track,
    lyrics: List<LyricLine>,
    position: Long,
    lyricsFont: FontFamily?,
    translationFont: FontFamily? = null,
    backingFont: FontFamily? = null,
    emphasisFont: FontFamily? = null,
    fontSizeSp: Float = 22f,
    primaryColor: Color = Color.White,
    secondaryColor: Color = Color.White.copy(alpha = 0.40f),
    lineEndGraceMs: Long = 120L,
    translationColor: Color = Color(0xFFB0BEC5),
    backingColor: Color = Color(0xFFCE93D8),
    backingSecondaryColor: Color = Color(0x99CE93D8),
    borderColor: Color = Color.Black,
    borderWidth: Float = 0f,
    backingBorderColor: Color = borderColor,
    backingBorderWidth: Float = borderWidth,
    translationBorderColor: Color = borderColor,
    translationBorderWidth: Float = borderWidth,
    onSeek: (Long) -> Unit,
    onClose: () -> Unit,
    /** true: espera em tela cheia (editor de letras); false: versão de uma linha. */
    fullScreenIdle: Boolean = false
) {
    KeepScreenOn()
    val context = LocalContext.current
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val hasTimestamps = remember(lyrics) { lyrics.any { it.timeMs >= 0 } }
    // Índices ativos: principal + backing + tradução.
    // A linha principal nunca é uma tradução; a tradução ativa é a que pertence (pela ordem)
    // à principal ativa.
    val (activeIndex, activeBgIndex, activeTrIndex) = remember(lyrics, position, hasTimestamps, lineEndGraceMs) {
        if (!hasTimestamps) Triple(-1, -1, -1)
        else {
            var bestMain = -1
            var latestStartedBg = -1
            var lastStartedMain = -1
            var lastStarted = -1
            for (i in lyrics.indices) {
                val line = lyrics[i]
                if (line.timeMs < 0) continue
                if (line.timeMs > position) break
                lastStarted = i
                if (!line.isTranslation && !line.isBackground) lastStartedMain = i
                if (line.isBackground && !line.isTranslation) latestStartedBg = i
                val stillActive = if (line.isBackground && !line.isTranslation) {
                    isBackingLineVisible(line, position)
                } else {
                    line.endMs < 0 || position <= line.endMs + lineEndGraceMs
                }
                if (!stillActive) continue
                when {
                    line.isTranslation -> Unit
                    line.isBackground -> Unit
                    else -> {
                        if (bestMain < 0 || line.timeMs >= lyrics[bestMain].timeMs) bestMain = i
                    }
                }
            }
            val main = when {
                bestMain >= 0 -> bestMain
                lastStartedMain >= 0 -> lastStartedMain
                lastStarted >= 0 && !lyrics[lastStarted].isTranslation -> lastStarted
                else -> -1
            }
            fun overlapsMain(idx: Int): Boolean {
                if (idx < 0 || main < 0) return idx >= 0
                val mainLine = lyrics[main]
                val other = lyrics[idx]
                val mainEnd = if (mainLine.endMs > 0) mainLine.endMs else Long.MAX_VALUE
                return other.timeMs <= mainEnd && (other.endMs < 0 || other.endMs >= mainLine.timeMs)
            }
            // Uma BG nova substitui a anterior mesmo que esta ainda esteja na janela de 1,5 s.
            val bg = latestStartedBg.takeIf {
                it >= 0 && isBackingLineVisible(lyrics[it], position) && overlapsMain(it)
            } ?: -1
            val tr = if (main >= 0) pairedTranslationIndex(lyrics, main) else -1
            val solo = com.tolete.player.backingSoloAt(lyrics, position)
            // Sozinho, o backing vira a linha em destaque (e a lista rola até ele).
            if (solo >= 0) Triple(solo, solo, -1) else Triple(main, bg, tr)
        }
    }
    val idlePainter = remember { com.tolete.player.LyricFxPainter() }
    var selectMode by remember { mutableStateOf(false) }
    var selectedLines by remember { mutableStateOf(setOf<Int>()) }

    LaunchedEffect(activeIndex) {
        if (hasTimestamps && !selectMode && activeIndex in lyrics.indices) {
            listState.animateScrollToItem(
                index = activeIndex,
                scrollOffset = -180
            )
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0B14))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Crossfade(
            targetState = track.artPath,
            animationSpec = tween(400),
            label = "fullLyricsBg",
            modifier = Modifier.fillMaxSize()
        ) { art ->
            if (art != null) {
                AsyncImage(
                    model = File(art),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(22.dp, BlurredEdgeTreatment.Unbounded)
                )
            } else {
                Box(Modifier.fillMaxSize().background(AppGradient))
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(0.45f), Color.Black.copy(0.60f), Color.Black.copy(0.80f))
                    )
                )
        )

        val idle = remember(lyrics, position) { com.tolete.player.lyricIdleAt(lyrics, position) }
        if (idle != null && fullScreenIdle) {
            val density = LocalDensity.current.density
            Canvas(Modifier.fillMaxSize()) {
                drawIntoCanvas { cv ->
                    idlePainter.drawIdleStage(cv.nativeCanvas, size.width, size.height, idle, position, primaryColor.toArgb(), density)
                }
            }
        }

        // Efeito de linha ({fwk} {fir} {trl} {spk} {mix}) da linha ativa, atrás da letra.
        // Mesmo efeito em linhas consecutivas continua sem reiniciar.
        continuousStageRun(lyrics, activeIndex)?.let { run ->
            LyricStageEffectOverlay(
                effect = run.effect,
                lineKey = run.key,
                startOffsetMs = (position - run.startTimeMs).coerceAtLeast(0L),
                stageDurationMs = run.durationMs,
                modifier = Modifier.fillMaxSize()
            )
        }

        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    if (selectMode) {
                        selectMode = false
                        selectedLines = emptySet()
                    } else onClose()
                }) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Fechar", modifier = Modifier.size(32.dp))
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (selectMode) "${selectedLines.size} linha(s)" else track.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (selectMode) "Selecione linhas → compartilhar = foto" else track.artist,
                        fontSize = 12.sp,
                        color = Color.White.copy(0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = {
                    if (selectMode) {
                        if (selectedLines.isNotEmpty()) {
                            val ordered = selectedLines.sorted().mapNotNull { lyrics.getOrNull(it) }.take(15)
                            android.widget.Toast.makeText(context, "Gerando foto…", android.widget.Toast.LENGTH_SHORT).show()
                            LyricsShareHelper.shareSnippet(context, track, ordered)
                            selectMode = false
                            selectedLines = emptySet()
                        } else {
                            android.widget.Toast.makeText(
                                context,
                                "Selecione até 15 linhas para gerar a foto",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    } else {
                        selectMode = true
                        android.widget.Toast.makeText(
                            context,
                            "Toque nas linhas (até 15) e depois no compartilhar para gerar a foto",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Gerar foto do trecho",
                        tint = if (selectMode && selectedLines.isNotEmpty()) Color(0xFF69F0AE) else Color.White
                    )
                }
            }

            if (idle != null && !fullScreenIdle) {
                LyricIdleLine(idle = idle, position = { position }, color = primaryColor, fontSizeSp = fontSizeSp)
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    // Na espera em tela cheia a letra recua para a animação aparecer.
                    .alpha(if (idle != null && fullScreenIdle) 0.12f else 1f)
                    .padding(horizontal = 28.dp),
                contentPadding = PaddingValues(vertical = 120.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                itemsIndexed(lyrics) { index, line ->
                    val isMainActive = index == activeIndex
                    val isBgActive = index == activeBgIndex
                    val isTrActive = index == activeTrIndex
                    val isActive = isMainActive || isBgActive || isTrActive
                    val isBg = line.isBackground
                    val isTr = line.isTranslation
                    val baseSize = when {
                        isMainActive -> (fontSizeSp + 6f).sp
                        isBgActive -> (fontSizeSp + 1f).sp
                        isTrActive -> (fontSizeSp - 1f).coerceAtLeast(12f).sp
                        isBg || isTr -> (fontSizeSp - 2f).coerceAtLeast(12f).sp
                        else -> fontSizeSp.sp
                    }
                    val scale by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = when {
                            isMainActive -> 1.07f
                            isBgActive || isTrActive -> 1.03f
                            else -> 1f
                        },
                        animationSpec = androidx.compose.animation.core.spring(
                            dampingRatio = 0.92f,
                            stiffness = 180f
                        ),
                        label = "lyricScale"
                    )
                    val alpha by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = when {
                            !hasTimestamps -> 0.85f
                            line.timeMs < 0 -> 0.78f
                            isMainActive -> 1f
                            isBgActive || isTrActive -> 0.92f
                            kotlin.math.abs(index - activeIndex) <= 1 -> 0.55f
                            kotlin.math.abs(index - activeIndex) <= 3 -> 0.34f
                            else -> 0.18f
                        },
                        animationSpec = androidx.compose.animation.core.spring(
                            dampingRatio = 0.94f,
                            stiffness = 150f
                        ),
                        label = "lyricAlpha"
                    )
                    val isSelected = index in selectedLines
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                this.alpha = if (selectMode) 1f else alpha
                            }
                            .then(
                                if (selectMode && isSelected)
                                    Modifier.background(Color(0xFF69F0AE).copy(0.2f), RoundedCornerShape(10.dp))
                                else Modifier
                            )
                            .clickable {
                                if (selectMode) {
                                    selectedLines = if (isSelected) {
                                        selectedLines - index
                                    } else if (selectedLines.size < 15) {
                                        selectedLines + index
                                    } else {
                                        android.widget.Toast.makeText(
                                            context,
                                            "Máximo de 15 linhas",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                        selectedLines
                                    }
                                } else if (line.timeMs >= 0) {
                                    onSeek(line.timeMs)
                                }
                            }
                            .padding(vertical = if (isBg) 6.dp else 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isActive && line.hasSyllableSync) {
                            SyllableLine(
                                line = line,
                                position = position,
                                fontSize = baseSize,
                                fontFamily = when {
                                    isTr -> translationFont ?: lyricsFont
                                    isBg -> backingFont ?: lyricsFont
                                    else -> lyricsFont
                                },
                                // Tradução usa a cor de tradução; letra usa primária/secundária
                                primary = when {
                                    isTr -> translationColor
                                    isBg -> backingColor
                                    else -> primaryColor
                                },
                                secondary = when {
                                    isTr -> translationColor.copy(alpha = 0.55f)
                                    isBg -> backingSecondaryColor
                                    else -> secondaryColor
                                },
                                borderColor = when { isTr -> translationBorderColor; isBg -> backingBorderColor; else -> borderColor },
                                borderWidth = when { isTr -> translationBorderWidth; isBg -> backingBorderWidth; else -> borderWidth },
                                emphasisFont = emphasisFont,
                                isTranslation = isTr,
                                isBackground = isBg,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            val lyColor = when {
                                isMainActive -> primaryColor
                                isBgActive -> backingColor.copy(alpha = 0.95f)
                                isTrActive -> translationColor.copy(alpha = 0.95f)
                                isBg -> backingSecondaryColor
                                isTr -> secondaryColor  // fora do timestamp: secundária
                                else -> secondaryColor
                            }
                            val lyFont = when {
                                isTr -> translationFont ?: lyricsFont
                                isBg -> backingFont ?: lyricsFont
                                else -> lyricsFont
                            }
                            val lyWeight = when {
                                isMainActive -> FontWeight.Bold
                                isBgActive -> FontWeight.SemiBold
                                else -> FontWeight.Normal
                            }
                            val lyItalic = if (isBg || isTr) androidx.compose.ui.text.font.FontStyle.Italic
                            else androidx.compose.ui.text.font.FontStyle.Normal
                            val lyBorderColor = when { isTr -> translationBorderColor; isBg -> backingBorderColor; else -> borderColor }
                            val lyBorderWidth = when { isTr -> translationBorderWidth; isBg -> backingBorderWidth; else -> borderWidth }
                            if (lyBorderWidth > 0f) {
                                OutlinedLyricText(
                                    text = line.text,
                                    color = lyColor,
                                    borderColor = lyBorderColor,
                                    borderWidthDp = lyBorderWidth,
                                    fontSize = baseSize,
                                    fontFamily = lyFont,
                                    fontWeight = lyWeight,
                                    italic = isBg || isTr,
                                    lineHeightMul = 1.32f,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Text(
                                    line.text,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center,
                                    fontSize = baseSize,
                                    lineHeight = (baseSize.value * 1.32f).sp,
                                    fontWeight = lyWeight,
                                    color = lyColor,
                                    fontFamily = lyFont,
                                    fontStyle = lyItalic
                                )
                            }
                        }
                    }
                }
                // Crédito da fonte da letra (lrc.red exige crédito com link)
                item { LyricsCreditFooter(track.id) }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Efeitos de palavra (karaokê). Compartilhado entre o Now Playing e a pré-visualização do editor.
// ---------------------------------------------------------------------------------------------

private const val FX_TYP_CHAR_MS = 55L
private const val FX_FLA_MS = 520f
private const val FX_SHD_MS = 2300f
private const val FX_ECO_RINGS = 4
private const val FX_ECO_STAGGER_MS = 220f
private const val FX_ECO_LIFE_MS = 900f

/** Onda triangular 0→1→0 (período 2 em x). */
private fun smoothEnv(x: Float): Float {
    val k = x.coerceIn(0f, 1f)
    return k * k * (3f - 2f * k)
}

private fun fxTri(x: Float): Float {
    val m = ((x % 2f) + 2f) % 2f
    return if (m <= 1f) m else 2f - m
}

/**
 * Tempo (ms) a partir do qual o efeito deixa de mudar visualmente; -1 = contínuo (nunca para).
 * Serve para "congelar" o parâmetro de tempo da palavra e o Compose poder PULAR a recomposição
 * das palavras que já terminaram o efeito (só a palavra ativa recompõe a cada quadro).
 */
internal fun lyricFxSettleMs(animation: LyricAnimation, textLen: Int): Long = when (animation) {
    LyricAnimation.FLA -> FX_FLA_MS.toLong() + 40L
    LyricAnimation.SHD -> FX_SHD_MS.toLong() + 40L
    LyricAnimation.ECO -> (FX_ECO_STAGGER_MS * (FX_ECO_RINGS - 1) + FX_ECO_LIFE_MS).toLong() + 40L
    LyricAnimation.TYP -> textLen * FX_TYP_CHAR_MS + 120L
    LyricAnimation.ZOU, LyricAnimation.ZIN -> 320L
    LyricAnimation.STT, LyricAnimation.SQH -> 300L
    LyricAnimation.SLI -> LyricSlideFx.SETTLE_MS
    LyricAnimation.BUG -> com.tolete.player.LyricFxPainter.GLITCH_MS + 40L
    LyricAnimation.WAT -> com.tolete.player.LyricFxPainter.WATER_MS + 40L
    LyricAnimation.VIB -> 460L
    LyricAnimation.DED -> 1300L
    LyricAnimation.BLE -> 1800L
    LyricAnimation.BUR -> 1600L
    LyricAnimation.BURST -> com.tolete.player.LyricFxPainter.BURST_MS.toLong()
    LyricAnimation.MELT -> com.tolete.player.LyricFxPainter.MELT_MS.toLong() + 40L
    LyricAnimation.BALLOON -> com.tolete.player.LyricFxPainter.BALLOON_MS.toLong() + 40L
    // {fal} {asc} {crc}: o tempo conta a partir do FIM da palavra e a palavra sai de cena.
    LyricAnimation.FAL, LyricAnimation.ASC, LyricAnimation.DIV, LyricAnimation.CRC -> LyricLeaveFx.settleMs(animation)
    // {frz}: a geada leva FREEZE_MS para assentar; depois o quadro fica parado (palavra congelada).
    LyricAnimation.FRZ -> com.tolete.player.LyricFxPainter.FREEZE_MS
    LyricAnimation.DES, LyricAnimation.NONE -> 0L
    else -> -1L // GLO, POP, WAV, RNB: contínuos
}

/** Uma palavra do karaokê. Parâmetros primitivos → o Compose pula palavras que não mudaram. */
@Composable
internal fun KaraokeWord(
    text: String,
    leadingSpace: String,
    animation: LyricAnimation,
    fullyActive: Boolean,
    isCurrent: Boolean,
    wordProgress: Float,
    effectStarted: Boolean,
    animElapsed: Long,
    isTranslation: Boolean,
    isBackground: Boolean,
    fontSize: androidx.compose.ui.unit.TextUnit,
    fontFamily: FontFamily?,
    emphasisFont: FontFamily?,
    primary: Color,
    secondary: Color,
    borderColor: Color,
    borderWidth: Float
) {
    val dp = LocalDensity.current.density
    val hasFx = animation != LyricAnimation.NONE
    val dimSecondary = secondary.copy(alpha = if (isBackground) 0.48f else 0.58f)
    val activePrimary = if (isBackground) primary.copy(alpha = 0.88f) else primary
    val elF = animElapsed.toFloat()

    val isDes = animation == LyricAnimation.DES && effectStarted
    val isPop = animation == LyricAnimation.POP && effectStarted
    val isVib = animation == LyricAnimation.VIB && effectStarted && animElapsed < 450L
    val isWav = animation == LyricAnimation.WAV && effectStarted
    val isEco = animation == LyricAnimation.ECO && effectStarted
    val isSli = animation == LyricAnimation.SLI && effectStarted
    val isZou = animation == LyricAnimation.ZOU && effectStarted
    val isZin = animation == LyricAnimation.ZIN && effectStarted
    val isShd = animation == LyricAnimation.SHD && effectStarted
    val isTyp = animation == LyricAnimation.TYP && effectStarted
    val isStt = animation == LyricAnimation.STT && effectStarted
    val isSqh = animation == LyricAnimation.SQH && effectStarted
    val isAlt = animation == LyricAnimation.ALT && effectStarted
    val isDed = animation == LyricAnimation.DED && effectStarted
    val isBle = animation == LyricAnimation.BLE && effectStarted
    val isBur = animation == LyricAnimation.BUR && effectStarted
    val isFrz = animation == LyricAnimation.FRZ && effectStarted
    val isBug = animation == LyricAnimation.BUG && effectStarted
    val isWat = animation == LyricAnimation.WAT && effectStarted
    val isLov = animation == LyricAnimation.LOV && effectStarted
    val isBurst = animation == LyricAnimation.BURST && effectStarted
    val isBalloon = animation == LyricAnimation.BALLOON && effectStarted
    val isMelt = animation == LyricAnimation.MELT && effectStarted
    // {fal} cai, {asc} sobe (ambos para fora da tela) e {crc} quebra no meio — sempre ao completar a palavra.
    val isFal = animation == LyricAnimation.FAL && effectStarted
    val isAsc = animation == LyricAnimation.ASC && effectStarted
    val isDiv = animation == LyricAnimation.DIV && effectStarted
    val isCrc = animation == LyricAnimation.CRC && effectStarted
    val isLeaveV = isFal || isAsc || isDiv
    val screenHeightPx = LocalConfiguration.current.screenHeightDp * dp

    // Flash: clarão com brilho (halo) que pisca duas vezes enquanto some. Antes era só uma mistura
    // de cor com branco por 220 ms — invisível com letra branca.
    val flash = if (animation == LyricAnimation.FLA && effectStarted && elF < FX_FLA_MS) {
        val decay = 1f - elF / FX_FLA_MS
        (decay * (0.72f + 0.28f * kotlin.math.cos(elF / 140f * 2f * Math.PI.toFloat()))).coerceIn(0f, 1f)
    } else 0f

    val baseColor = when {
        isTranslation && !hasFx -> activePrimary
        animation == LyricAnimation.RNB && effectStarted ->
            Color(android.graphics.Color.HSVToColor(floatArrayOf((elF / 12f) % 360f, 0.85f, 1f)))
        animation == LyricAnimation.GLO && effectStarted ->
            androidx.compose.ui.graphics.lerp(primary, secondary, fxTri(elF / 460f))
        flash > 0f ->
            androidx.compose.ui.graphics.lerp(activePrimary, Color(0xFFFFF1C2), (flash * 0.9f).coerceIn(0f, 1f))
        animation == LyricAnimation.FRZ && effectStarted -> activePrimary
        fullyActive -> activePrimary
        isCurrent -> androidx.compose.ui.graphics.lerp(dimSecondary, activePrimary, wordProgress)
        else -> dimSecondary
    }

    // {ble} tinge de vermelho-sangue e {bur} de brasa (e mantém a cor até o fim da linha).
    val color = when {
        isBle -> androidx.compose.ui.graphics.lerp(
            baseColor, Color(0xFFD32F2F),
            0.35f + 0.45f * (elF / 900f).coerceIn(0f, 1f)
        )
        isBur -> androidx.compose.ui.graphics.lerp(
            baseColor,
            if (elF > 1600f) Color(0xFFFFB066)
            else androidx.compose.ui.graphics.lerp(Color(0xFFFF8A1F), Color(0xFFFFD34D), 0.5f + 0.5f * sin(elF / 70f)),
            0.45f + 0.35f * (elF / 400f).coerceIn(0f, 1f)
        )
        // {wat}: a palavra ganha um tom azul-água enquanto escorre.
        isWat -> androidx.compose.ui.graphics.lerp(
            baseColor, Color(0xFF6FCBFF),
            0.30f * smoothEnv(elF / 400f) * (1f - smoothEnv((elF - 3000f) / 600f))
        )
        // {frz}: a palavra esfria até um azul de gelo.
        isFrz -> androidx.compose.ui.graphics.lerp(
            baseColor, Color(0xFF9FE2FF),
            0.40f + 0.45f * (elF / 900f).coerceIn(0f, 1f)
        )
        isDiv -> androidx.compose.ui.graphics.lerp(
            baseColor, Color(0xFFFFE08A),
            0.25f + 0.35f * (elF / 500f).coerceIn(0f, 1f)
        )
        else -> baseColor
    }

    val dedAlpha = if (isDed) {
        when {
            animElapsed < 1000L -> 1f
            animElapsed < 1200L -> 1f - ((animElapsed - 1000L).toFloat() / 200f)
            else -> 0f
        }
    } else 1f

    val zoomScale = when {
        isZou -> {
            val k = (elF / 300f).coerceIn(0f, 1f)
            1.55f - 0.55f * (1f - (1f - k) * (1f - k))
        }
        isZin -> {
            val k = (elF / 300f).coerceIn(0f, 1f)
            0.55f + 0.45f * (1f - (1f - k) * (1f - k))
        }
        else -> 1f
    } * (1f + 0.10f * flash)
    val stretchK = if (isStt || isSqh) {
        val k = (elF / 280f).coerceIn(0f, 1f)
        1f - (1f - k) * (1f - k)
    } else 0f
    // {alt}: alterna continuamente entre {stt} (estreito/alto) e {sqh} (largo/baixo).
    val altW = if (isAlt) sin(elF / 180f) * (elF / 160f).coerceIn(0f, 1f) else 0f
    val scaleXEff = when {
        isStt -> 1f + (0.62f - 1f) * stretchK
        isSqh -> 1f + (1.42f - 1f) * stretchK
        isAlt -> 1f + 0.42f * altW
        else -> zoomScale
    }
    val scaleYEff = when {
        isStt -> 1f + (1.42f - 1f) * stretchK
        isSqh -> 1f + (0.62f - 1f) * stretchK
        isAlt -> 1f - 0.42f * altW
        else -> zoomScale
    }
    val desFontMul = if (isDes) 1.24f else 1f
    // {sli}: a palavra cai de fora do topo da tela; a posição dela na janela dá a distância da queda.
    val wordPos = remember { floatArrayOf(0f, 0f) }
    val fxSeedBug = text.hashCode()
    val bugShiftPx = if (isBug) {
        val painter = remember { com.tolete.player.LyricFxPainter() }
        painter.glitchShift(elF, fxSeedBug, dp)
    } else 0f
    val shakeT = fxTri(elF / 110f)

    val leaveAlpha = if (isLeaveV) LyricLeaveFx.leaveAlpha(animation, elF) else 1f
    val wordLayer = Modifier.graphicsLayer {
        // {sli}: a palavra fica invisível até começar a cair do topo.
        alpha = if (animation == LyricAnimation.SLI && (!effectStarted || wordPos[1] <= 0f)) 0f else dedAlpha * leaveAlpha
        scaleX = scaleXEff
        scaleY = scaleYEff
        var ty = 0f
        if (isSli) ty += LyricSlideFx.dy(elF, wordPos[0] + wordPos[1], fontSize.toPx())
        if (isWav) ty += (sin((elF / 160f) * 2f * Math.PI.toFloat()) * 2.8f).dp.toPx()
        if (isPop) {
            val phase = shakeT * 2f * Math.PI.toFloat()
            translationX = (sin(phase) * 2.4f).dp.toPx()
            ty += (sin(phase * 2f) * 1.1f).dp.toPx()
        } else if (isVib) {
            val phase = shakeT * 2f * Math.PI.toFloat()
            translationX = (sin(phase) * 1.1f).dp.toPx()
            ty += (sin(phase * 1.7f) * 0.7f).dp.toPx()
        } else {
            translationX = bugShiftPx
        }
        if (isLeaveV) {
            ty += LyricLeaveFx.leaveDy(animation, elF, screenHeightPx)
            rotationZ = LyricLeaveFx.leaveRot(animation, elF)
        }
        translationY = ty
    }
    val wordWeight = when {
        animation == LyricAnimation.FRZ && effectStarted ->
            if (isBackground) FontWeight.SemiBold else FontWeight.Bold
        fullyActive || (isCurrent && wordProgress > 0.15f) ->
            if (isBackground) FontWeight.SemiBold else FontWeight.Bold
        else -> FontWeight.Normal
    }
    val wordFamily = if (isDes) emphasisFont ?: fontFamily else fontFamily
    val italic = isBackground || isTranslation
    val fontStyle = if (italic) androidx.compose.ui.text.font.FontStyle.Italic
    else androidx.compose.ui.text.font.FontStyle.Normal

    // Sombra: extrusão diagonal longa que surge de supetão, assenta e some. Antes era uma sombra
    // da própria cor do texto (invisível) com poucos pixels.
    var extrudePx = 0f
    var extrudeColor = Color.Transparent
    var shadow: androidx.compose.ui.graphics.Shadow? = null
    if (isShd && elF < FX_SHD_MS) {
        val surge = (elF / 120f).coerceIn(0f, 1f)
        val settle = (elF / 450f).coerceIn(0f, 1f)
        val out = if (elF > 1900f) ((elF - 1900f) / 400f).coerceIn(0f, 1f) else 0f
        val k = surge * (1f - out)
        extrudePx = (15f - 7f * settle) * k * dp
        extrudeColor = androidx.compose.ui.graphics.lerp(primary, Color.Black, 0.55f).copy(alpha = 0.9f * k)
        shadow = androidx.compose.ui.graphics.Shadow(
            color = Color.Black.copy(alpha = 0.6f * k),
            offset = androidx.compose.ui.geometry.Offset(extrudePx * 0.6f, extrudePx * 0.8f),
            blurRadius = 7f * dp * k
        )
    } else if (flash > 0.02f) {
        shadow = androidx.compose.ui.graphics.Shadow(
            color = Color(0xFFFFD36B).copy(alpha = flash),
            offset = androidx.compose.ui.geometry.Offset.Zero,
            blurRadius = (6f + 22f * flash) * dp
        )
    } else if (isFrz) {
        // brilho frio ao redor da palavra congelada
        shadow = androidx.compose.ui.graphics.Shadow(
            color = Color(0xFF6FD3FF).copy(alpha = 0.75f * (elF / 500f).coerceIn(0f, 1f)),
            offset = androidx.compose.ui.geometry.Offset.Zero,
            blurRadius = 10f * dp
        )
    }
    // Sangrar / queimar: desenhado por cima da palavra pelo motor compartilhado (LyricFxPainter), sem
    // mudar o layout (nada de Canvas com fillMaxWidth, que alargava a palavra e quebrava a linha).
    val fxPainter = if (isBle || isBur || isFrz || isDiv || isBug || isWat || isLov || isBurst || isMelt || isBalloon) remember { com.tolete.player.LyricFxPainter() } else null
    val fxSeed = text.hashCode()
    val fxModifier = if (fxPainter != null) {
        Modifier.drawWithContent {
            if (isMelt) {
                drawIntoCanvas { cv ->
                    fxPainter.drawMelted(cv.nativeCanvas, 0f, 0f, size.width, size.height, elF, fxSeed, dedAlpha,
                        { primary.toArgb() }) { this@drawWithContent.drawContent() }
                }
            } else if (isBalloon) {
                drawIntoCanvas { cv ->
                    fxPainter.drawBalloon(cv.nativeCanvas, 0f, 0f, size.width, size.height, elF, fxSeed, dedAlpha,
                        { primary.toArgb() }) { this@drawWithContent.drawContent() }
                }
            } else drawContent()
            drawIntoCanvas { cv ->
                when {
                    isBle -> fxPainter.drawBleed(cv.nativeCanvas, 0f, 0f, size.width, size.height, elF, fxSeed, dp, dedAlpha)
                    isBur -> fxPainter.drawBurn(cv.nativeCanvas, 0f, 0f, size.width, size.height, elF, fxSeed, dp, dedAlpha)
                    isFrz -> fxPainter.drawFreeze(cv.nativeCanvas, 0f, 0f, size.width, size.height, elF, fxSeed, dp, dedAlpha)
                    isBug -> fxPainter.drawWordGlitch(cv.nativeCanvas, 0f, 0f, size.width, size.height, elF, fxSeed, dp, dedAlpha)
                    isWat -> fxPainter.drawWater(cv.nativeCanvas, 0f, 0f, size.width, size.height, elF, fxSeed, dp, dedAlpha)
                    isLov -> fxPainter.drawFloatingHearts(cv.nativeCanvas, 0f, 0f, size.width, size.height, elF, fxSeed, dp, dedAlpha)
                    isBurst -> fxPainter.drawWordBurst(cv.nativeCanvas, 0f, 0f, size.width, size.height, elF, fxSeed, dp, dedAlpha)
                    isDiv -> fxPainter.drawDivine(
                        cv.nativeCanvas, 0f, 0f, size.width, size.height, elF, fxSeed, dp, dedAlpha
                    )
                }
            }
        }
    } else Modifier
    val revealChars = if (isTyp && text.isNotEmpty()) {
        leadingSpace.length + ((elF / FX_TYP_CHAR_MS).toInt() + 1).coerceIn(1, text.length)
    } else -1
    val needsPaint = borderWidth > 0f || shadow != null || revealChars >= 0 || extrudePx > 0f ||
        isShd || animation == LyricAnimation.FLA || animation == LyricAnimation.TYP

    // A camada de transformação envolve texto e FX juntos; se o drawWithContent ficar no Box
    // externo enquanto a palavra se move no filho, auréola e asas permanecem para trás.
    Box(
        modifier = Modifier
            .then(
                if (animation == LyricAnimation.SLI) Modifier.onGloballyPositioned {
                    wordPos[0] = it.positionInWindow().y
                    wordPos[1] = it.size.height.toFloat()
                } else Modifier
            )
            .then(if (isCrc) Modifier else wordLayer)
            .then(fxModifier)
    ) {
        // Eco: anéis fantasmas que se expandem e somem, um após o outro (sem ocupar espaço no layout).
        if (isEco) {
            for (e in 0 until FX_ECO_RINGS) {
                val k = (elF - e * FX_ECO_STAGGER_MS) / FX_ECO_LIFE_MS
                if (k < 0f || k > 1f) continue
                val fade = (1f - k)
                val ringAlpha = 0.55f * fade * fade
                val ringScale = 1f + 0.5f * k
                Text(
                    text = leadingSpace + text,
                    modifier = Modifier.graphicsLayer {
                        alpha = ringAlpha * dedAlpha
                        scaleX = ringScale * scaleXEff
                        scaleY = ringScale * scaleYEff
                    },
                    color = activePrimary,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    fontStyle = fontStyle,
                    lineHeight = (fontSize.value * 1.32f).sp,
                    textAlign = TextAlign.Center
                )
            }
        }
        val renderWord: @Composable (Modifier) -> Unit = { m ->
            if (needsPaint) {
                OutlinedWordText(
                    text = leadingSpace + text,
                    color = color,
                    borderColor = borderColor,
                    borderWidthDp = borderWidth,
                    fontSize = fontSize * desFontMul,
                    fontFamily = wordFamily,
                    fontWeight = wordWeight,
                    italic = italic,
                    lineHeightMul = 1.32f,
                    shadow = shadow,
                    modifier = m,
                    extrudePx = extrudePx,
                    extrudeColor = extrudeColor,
                    revealChars = revealChars
                )
            } else {
                Text(
                    text = leadingSpace + text,
                    modifier = m,
                    color = color,
                    fontSize = fontSize * desFontMul,
                    fontWeight = wordWeight,
                    fontFamily = wordFamily,
                    fontStyle = fontStyle,
                    lineHeight = (fontSize.value * 1.32f * desFontMul).sp,
                    textAlign = TextAlign.Center
                )
            }
        }
        if (isCrc) {
            // {crc}: a palavra é desenhada duas vezes, cada metade recortada pela rachadura em zigue-zague;
            // as metades se separam (formando um "Λ"), caem e somem.
            val crackPainter = remember { com.tolete.player.LyricFxPainter() }
            val crackPath = remember { android.graphics.Path() }
            val poseL = remember { FloatArray(5) }
            val poseR = remember { FloatArray(5) }
            val padPx = 10f * dp
            fun half(leftHalf: Boolean, pose: FloatArray): Modifier = Modifier
                .graphicsLayer {
                    LyricLeaveFx.crackPose(elF, leftHalf, size.width, size.height, pose)
                    translationX = pose[0]
                    translationY = pose[1]
                    rotationZ = pose[2]
                    alpha = pose[3]
                    transformOrigin = TransformOrigin(if (leftHalf) 0f else 1f, 1f)
                }
                .drawWithContent {
                    drawIntoCanvas { cv ->
                        val nc = cv.nativeCanvas
                        nc.save()
                        LyricLeaveFx.crackHalfPath(
                            crackPath, -padPx, size.width + padPx, 0f, size.height, size.width / 2f,
                            leftHalf, LyricLeaveFx.crackAmp(size.height), padPx
                        )
                        nc.clipPath(crackPath)
                    }
                    drawContent()
                    drawIntoCanvas { cv -> cv.nativeCanvas.restore() }
                }
            val crackLine = Modifier.drawWithContent {
                drawContent()
                val a = (1f - elF / LyricLeaveFx.CRACK_LINE_MS).coerceIn(0f, 1f)
                if (a > 0f) drawIntoCanvas { cv ->
                    crackPainter.drawCrackLine(
                        cv.nativeCanvas, size.width / 2f, 0f, size.height,
                        LyricLeaveFx.crackAmp(size.height), a * dedAlpha, 2f * dp
                    )
                }
            }
            Box(modifier = wordLayer.then(crackLine)) {
                renderWord(half(true, poseL))
                renderWord(half(false, poseR))
            }
        } else {
            renderWord(Modifier)
        }
    }
}

/**
 * Pré-visualização de um efeito em loop (usada no editor de letras). Simula o karaokê da palavra:
 * pequena pausa, a palavra começa a ser cantada (preenchimento) e o efeito dispara.
 */
@Composable
internal fun LyricFxPreview(
    animation: LyricAnimation,
    sampleText: String,
    primary: Color,
    secondary: Color,
    borderColor: Color = Color.Black,
    borderWidth: Float = 0f,
    fontSize: androidx.compose.ui.unit.TextUnit = 30.sp,
    modifier: Modifier = Modifier
) {
    val text = sampleText.ifBlank { "Exemplo" }.take(28)
    val settle = lyricFxSettleMs(animation, text.length)
    // {fal} {asc} {crc} só disparam quando a palavra completa (o preenchimento leva ~600 ms).
    val onComplete = LyricLeaveFx.isLeave(animation)
    val fillMs = 600L
    val cycleMs = (if (settle < 0L) 2600L else maxOf(settle + 900L + (if (onComplete) fillMs else 0L), 2000L)).coerceAtMost(5000L)
    val preRoll = 350L
    var t by remember(animation, text) { mutableLongStateOf(0L) }
    LaunchedEffect(animation, text) {
        val start = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            t = ((now - start) / 1_000_000L) % cycleMs
        }
    }
    val started = t >= preRoll
    val raw = (t - preRoll).coerceAtLeast(0L)
    val effectOn = if (onComplete) started && raw >= fillMs else started && animation != LyricAnimation.NONE
    val elapsed = when {
        !started -> 0L
        onComplete -> if (raw < fillMs) 0L else minOf(raw - fillMs, settle)
        settle < 0L -> raw
        else -> minOf(raw, settle)
    }
    val fill = ((raw) / 600f).coerceIn(0f, 1f)
    Box(modifier.fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
        KaraokeWord(
            text = text,
            leadingSpace = "",
            animation = animation,
            fullyActive = false,
            isCurrent = true,
            wordProgress = if (started) fill * fill * (3f - 2f * fill) else 0f,
            effectStarted = effectOn,
            animElapsed = elapsed,
            isTranslation = false,
            isBackground = false,
            fontSize = fontSize,
            fontFamily = null,
            emphasisFont = null,
            primary = primary,
            secondary = secondary,
            borderColor = borderColor,
            borderWidth = borderWidth
        )
    }
}

/**
 * Efeito de linha em tela cheia ({fwk} {fir} {trl} {spk} {mix}). Procedural (sem texturas) e
 * desenhado pelo mesmo motor ([LyricFxPainter]) do popup e das Letras Expressivas.
 * [startOffsetMs] = quanto da linha já passou quando o efeito entra (ex.: ao buscar no meio da linha).
 */
@Composable
internal fun LyricStageEffectOverlay(
    effect: LyricStageEffect,
    lineKey: String,
    modifier: Modifier = Modifier,
    startOffsetMs: Long = 0L,
    stageDurationMs: Long = 0L
) {
    val painter = remember { com.tolete.player.LyricFxPainter() }
    val seed = remember(lineKey) { lineKey.hashCode() }
    var tMs by remember(lineKey, effect) { mutableLongStateOf(startOffsetMs) }
    LaunchedEffect(lineKey, effect) {
        val start = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            tMs = startOffsetMs + (now - start) / 1_000_000L
        }
    }
    val density = LocalDensity.current.density
    Canvas(modifier = modifier) {
        val t = tMs
        drawIntoCanvas { cv ->
            painter.drawStage(cv.nativeCanvas, effect, size.width, size.height, t, seed, density, 1f, stageDurationMs)
        }
    }
}

/** Animação de espera da altura de uma linha. [position] é lido só no desenho. */
@Composable
internal fun LyricIdleLine(
    idle: com.tolete.player.LyricIdle,
    position: () -> Long,
    color: Color,
    fontSizeSp: Float,
    modifier: Modifier = Modifier
) {
    val painter = remember { com.tolete.player.LyricFxPainter() }
    val unit = with(LocalDensity.current) { fontSizeSp.sp.toPx() }
    Canvas(modifier.fillMaxWidth().height((fontSizeSp * 2.2f).dp)) {
        drawIntoCanvas { cv ->
            painter.drawIdleLine(cv.nativeCanvas, size.width / 2f, size.height / 2f, unit, idle, position(), color.toArgb())
        }
    }
}

/** Per-line timing index, built once and reused for every playback-position update. */
private class SyllableTiming(words: List<com.tolete.player.data.LyricWord>, lineEndMs: Long) {
    private val timedWordIndices = IntArray(words.count { it.timeMs >= 0L })
    private val timestampsOrdered: Boolean
    val wordEndTimes = LongArray(words.size) { index ->
        LyricLeaveFx.wordEndMs(words, index, lineEndMs)
    }

    init {
        var nextIndex = 0
        var previousTime = -1L
        var ordered = true
        for (index in words.indices) {
            val time = words[index].timeMs
            if (time >= 0L) {
                timedWordIndices[nextIndex++] = index
                if (time < previousTime) ordered = false
                previousTime = time
            }
        }
        timestampsOrdered = ordered
    }

    fun activeWordIndex(words: List<com.tolete.player.data.LyricWord>, position: Long): Int {
        if (!timestampsOrdered) {
            var active = -1
            for (index in words.indices) {
                val time = words[index].timeMs
                if (time >= 0L) {
                    if (position >= time) active = index else break
                }
            }
            return active
        }

        var low = 0
        var high = timedWordIndices.size
        while (low < high) {
            val middle = (low + high) ushr 1
            if (words[timedWordIndices[middle]].timeMs <= position) low = middle + 1
            else high = middle
        }
        return if (low == 0) -1 else timedWordIndices[low - 1]
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SyllableLine(
    line: LyricLine,
    position: Long,
    positionState: State<Long>? = null,
    fontSize: androidx.compose.ui.unit.TextUnit,
    fontFamily: FontFamily?,
    primary: Color,
    secondary: Color,
    borderColor: Color,
    borderWidth: Float,
    emphasisFont: FontFamily? = null,
    isTranslation: Boolean = false,
    isBackground: Boolean = false,
    modifier: Modifier = Modifier
) {
    val words = line.words
    val currentPosition = positionState?.value ?: position
    val timing = remember(words, line.endMs) { SyllableTiming(words, line.endMs) }
    val activeWordIdx = timing.activeWordIndex(words, currentPosition)
    val wordProgress = if (activeWordIdx < 0) {
        0f
    } else {
        val current = words[activeWordIdx]
        val end = timing.wordEndTimes[activeWordIdx]
        val span = (end - current.timeMs).coerceAtLeast(1L).toFloat()
        val linear = ((currentPosition - current.timeMs) / span).coerceIn(0f, 1f)
        // Smoothstep: desacelera ao entrar/sair da palavra.
        linear * linear * (3f - 2f * linear)
    }

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        words.forEachIndexed { index, word ->
            val hasFx = word.animation != LyricAnimation.NONE
            // Tradução: sem karaokê palavra-a-palavra — só palavras com efeito animam no tempo delas
            val fullyActive = if (isTranslation) false else index < activeWordIdx
            val isCurrent = if (isTranslation) {
                hasFx && (word.timeMs < 0L || currentPosition >= word.timeMs) &&
                    (index == activeWordIdx || word.timeMs < 0L)
            } else index == activeWordIdx
            // A animação começa no tempo da palavra (ou da linha se não houver timestamp)
            // {fal} {asc} {crc} disparam quando a palavra COMPLETA (fim do preenchimento do karaokê).
            val isLeaveFx = LyricLeaveFx.isLeave(word.animation)
            val leaveEnd = if (isLeaveFx) timing.wordEndTimes[index] else -1L
            val effectStarted = if (isLeaveFx) leaveEnd >= 0L && currentPosition >= leaveEnd
            else hasFx && (word.timeMs < 0L || currentPosition >= word.timeMs)
            val animStartMs = when {
                isLeaveFx -> leaveEnd
                word.timeMs >= 0L -> word.timeMs
                line.timeMs >= 0L -> line.timeMs
                else -> -1L
            }
            val rawElapsed = if (animStartMs >= 0L) (currentPosition - animStartMs).coerceAtLeast(0L) else 0L
            // Congela o tempo quando o efeito já terminou: parâmetros iguais → Compose pula a palavra.
            val settle = lyricFxSettleMs(word.animation, word.text.length)
            val animElapsed = when {
                !effectStarted -> 0L
                settle < 0L -> rawElapsed
                else -> minOf(rawElapsed, settle)
            }
            val leadingSpace = if (index > 0 && !word.isSyllable) {
                val previous = words[index - 1].text
                if (previous.isNotEmpty() && word.text.isNotEmpty() &&
                    !previous.last().isWhitespace() && !word.text.first().isWhitespace() &&
                    !",.;:!?)]}".contains(word.text.first())
                ) " " else ""
            } else ""

            KaraokeWord(
                text = word.text,
                leadingSpace = leadingSpace,
                animation = word.animation,
                fullyActive = fullyActive,
                isCurrent = isCurrent,
                wordProgress = if (isCurrent) wordProgress else 0f,
                effectStarted = effectStarted,
                animElapsed = animElapsed,
                isTranslation = isTranslation,
                isBackground = isBackground,
                fontSize = fontSize,
                fontFamily = fontFamily,
                emphasisFont = emphasisFont,
                primary = primary,
                secondary = secondary,
                borderColor = borderColor,
                borderWidth = borderWidth
            )
        }
    }
}


@Composable
private fun PresetGlassBar(
    presetPath: String?,
    isFavorite: Boolean,
    onFavorite: () -> Unit,
    onOpenList: () -> Unit,
    modifier: Modifier = Modifier
) {
    val name = presetPath?.let { java.io.File(it).nameWithoutExtension } ?: "Preset"
    Row(
        modifier
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.22f),
                        Color.White.copy(alpha = 0.08f),
                        Color.White.copy(alpha = 0.14f)
                    )
                ),
                CircleShape
            )
            .border(1.dp, Color.White.copy(0.30f), CircleShape)
            .clickable(onClick = onOpenList)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            name,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.width(8.dp))
        Icon(
            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = "Favoritar preset",
            tint = if (isFavorite) Color(0xFFE53935) else Color.White.copy(0.85f),
            modifier = Modifier
                .size(18.dp)
                .clickable(onClick = onFavorite)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MilkPresetPickerDialog(
    presets: List<String>,
    currentPath: String?,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    onDelete: ((String) -> Unit)? = null,
    manageMode: Boolean = false,
    onFavoritesChanged: (Set<String>) -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("tolete", Context.MODE_PRIVATE)
    }
    var favorites by remember {
        mutableStateOf(prefs.getStringSet("milk_preset_favs", emptySet())?.toSet() ?: emptySet())
    }
    var query by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<String?>(null) }
    var showClearFavoritesConfirmation by remember { mutableStateOf(false) }

    fun toggleFav(path: String) {
        val name = java.io.File(path).name
        val next = favorites.toMutableSet()
        if (name in next) next.remove(name) else next.add(name)
        favorites = next
        prefs.edit().putStringSet("milk_preset_favs", next).apply()
        onFavoritesChanged(next)
    }
    val sorted = remember(presets, favorites, query) {
        val fav = presets.filter { java.io.File(it).name in favorites }
        val rest = presets.filter { java.io.File(it).name !in favorites }
        val base = fav + rest
        if (query.isBlank()) base
        else {
            val q = query.trim().lowercase()
            base.filter {
                java.io.File(it).name.removeSuffix(".milk").removeSuffix(".MILK").lowercase().contains(q)
            }
        }
    }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val currentIndex = remember(sorted, currentPath) {
        if (currentPath == null) 0
        else sorted.indexOfFirst {
            it == currentPath || java.io.File(it).name == java.io.File(currentPath).name
        }.coerceAtLeast(0)
    }
    LaunchedEffect(currentIndex, sorted.size, query) {
        if (sorted.isNotEmpty() && query.isBlank()) listState.scrollToItem(currentIndex)
    }
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (manageMode) "Gerenciar presets" else "Visualizer — presets",
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showSearch = !showSearch }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = "Buscar",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                if (manageMode) {
                    IconButton(
                        onClick = { showClearFavoritesConfirmation = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Filled.HeartBroken,
                            contentDescription = "Limpar todos os favoritos",
                            tint = Color(0xFFE57373)
                        )
                    }
                }
            }
        },
        text = {
            Column(
                Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.13f), Color(0xFF171923).copy(alpha = 0.60f))
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(22.dp))
                    .padding(10.dp)
            ) {
                if (showSearch) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Buscar preset…") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )
                }
                if (sorted.isEmpty()) {
                    Text(
                        if (query.isNotBlank()) "Nenhum preset encontrado." else "Nenhum preset disponível.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                } else {
                    LazyColumn(state = listState, modifier = Modifier.height(320.dp)) {
                        items(sorted.size) { i ->
                            val path = sorted[i]
                            val name = java.io.File(path).name.removeSuffix(".milk").removeSuffix(".MILK")
                            val isFav = java.io.File(path).name in favorites
                            val isCurrent = currentPath != null && (
                                path == currentPath || java.io.File(path).name == java.io.File(currentPath).name
                            )
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(
                                        if (isCurrent) MaterialTheme.colorScheme.primary.copy(0.19f)
                                        else Color.White.copy(alpha = 0.055f)
                                    )
                                    .border(
                                        1.dp,
                                        if (isCurrent) MaterialTheme.colorScheme.primary.copy(0.42f)
                                        else Color.White.copy(alpha = 0.10f),
                                        RoundedCornerShape(50.dp)
                                    )
                                    .combinedClickable(
                                        onClick = {
                                            if (!manageMode) {
                                                // Fecha o IME antes de aplicar — evita toque “comido” pela busca
                                                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE)
                                                    as? android.view.inputmethod.InputMethodManager
                                                imm?.hideSoftInputFromWindow(
                                                    (context as? android.app.Activity)?.currentFocus?.windowToken,
                                                    0
                                                )
                                                onSelect(path)
                                            }
                                        },
                                        onLongClick = {
                                            if (onDelete != null) pendingDelete = path
                                        }
                                    )
                                    .padding(vertical = 8.dp, horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    name,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.sp,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { toggleFav(path) }, modifier = Modifier.size(36.dp)) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Favoritar",
                                        tint = if (isFav) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                if (manageMode && onDelete != null) {
                                    IconButton(
                                        onClick = { pendingDelete = path },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Excluir",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                } else if (isCurrent) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Atual",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row {
                if (manageMode) {
                    TextButton(onClick = {
                        val favPaths = presets.filter { java.io.File(it).name in favorites }
                        if (favPaths.isEmpty()) {
                            android.widget.Toast.makeText(
                                context,
                                "Nenhum preset favorito para exportar",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            try {
                                val dir = java.io.File(context.cacheDir, "updates").apply { mkdirs() }
                                val out = java.io.File(dir, "milk_favorites_${System.currentTimeMillis()}.zip")
                                java.util.zip.ZipOutputStream(java.io.FileOutputStream(out)).use { zos ->
                                    for (p in favPaths) {
                                        val f = java.io.File(p)
                                        if (!f.isFile) continue
                                        zos.putNextEntry(java.util.zip.ZipEntry(f.name))
                                        f.inputStream().use { it.copyTo(zos) }
                                        zos.closeEntry()
                                    }
                                }
                                val uri = androidx.core.content.FileProvider.getUriForFile(
                                    context,
                                    context.packageName + ".updates",
                                    out
                                )
                                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "application/zip"
                                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                ShareTempFiles.launchChooser(
                                    context,
                                    intent,
                                    "Exportar presets favoritos",
                                    listOf(out)
                                )
                            } catch (e: Exception) {
                                android.widget.Toast.makeText(
                                    context,
                                    "Falha ao exportar: ${e.message}",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }) {
                        Text("Exportar favoritos (.zip)", color = MaterialTheme.colorScheme.primary)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Fechar") }
            }
        }
    )

    pendingDelete?.let { path ->
        val name = java.io.File(path).name.removeSuffix(".milk").removeSuffix(".MILK")
        AppAlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Excluir preset?") },
            text = {
                Text("Remover \"$name\"? Esta ação não pode ser desfeita.")
            },
            confirmButton = {
                TextButton(onClick = {
                    onDelete?.invoke(path)
                    pendingDelete = null
                }) { Text("Excluir", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") }
            }
        )
    }
    if (showClearFavoritesConfirmation) {
        AppAlertDialog(
            onDismissRequest = { showClearFavoritesConfirmation = false },
            title = { Text("Limpar favoritos?") },
            text = {
                Text("Remover todos os presets da lista de favoritos? Os arquivos não serão excluídos.")
            },
            confirmButton = {
                TextButton(onClick = {
                    favorites = emptySet()
                    prefs.edit().putStringSet("milk_preset_favs", mutableSetOf()).apply()
                    onFavoritesChanged(emptySet())
                    showClearFavoritesConfirmation = false
                }) {
                    Text("Limpar favoritos", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearFavoritesConfirmation = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}



@Composable
private fun PlaybackSpeedDialog(
    value: Float,
    onValueChange: (Float) -> Unit,
    onDismiss: () -> Unit,
    onApply: () -> Unit
) {
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Velocidade de reprodução") },
        text = {
            Column(
                Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.14f), Color(0xFF171923).copy(alpha = 0.62f))
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(22.dp))
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "${(value * 100f).toInt()}%",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold
                )
                GlassSlider(
                    value = value.coerceIn(0.25f, 2f),
                    onValueChange = { onValueChange(it.coerceIn(0.25f, 2f)) },
                    valueRange = 0.25f..2f,
                    steps = 0,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("25%", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    Text("200%", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = onDismiss) { Text("Cancelar") }
                TextButton(onClick = onApply) { Text("Aplicar") }
            }
        }
    )
}

/** Texto do item "Temporizador" do menu, com o que está ativo. */
private fun sleepMenuLabel(s: com.tolete.player.SleepTimer.State): String {
    if (!s.active) return "Temporizador"
    val parts = mutableListOf<String>()
    if (s.waitingLast) parts += "fim da música"
    else if (s.timeEndsAt > 0L) {
        val ms = (s.timeEndsAt - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        val min = ((ms + 59_999L) / 60_000L).toInt()
        parts += if (min >= 60) "${min / 60}h${(min % 60).toString().padStart(2, '0')}" else "$min min"
    }
    if (s.songsLeft > 0) parts += if (s.songsLeft == 1) "esta música" else "${s.songsLeft} músicas"
    if (s.stopAfterId != null) parts += "música da fila"
    return "Temporizador (${parts.joinToString(" · ")})"
}

/**
 * Temporizador: o usuário escolhe parar depois de um TEMPO (escrito no teclado, hh:mm) ou depois de uma
 * quantidade de MÚSICAS. Opções: terminar a última música e/ou baixar o volume aos poucos.
 */
@Composable
private fun SleepTimerDialog(
    state: com.tolete.player.SleepTimer.State,
    onDismiss: () -> Unit,
    onStartTime: (minutes: Int, finishLast: Boolean, fadeOut: Boolean) -> Unit,
    onStartSongs: (count: Int, fadeOut: Boolean) -> Unit,
    onCancelTimer: () -> Unit
) {
    val pal = menuPalette(LocalAppColors.current)
    var byTime by remember { mutableStateOf(true) }
    var hours by remember { mutableStateOf("") }
    var minutes by remember { mutableStateOf("") }
    var songs by remember { mutableStateOf("") }
    var finishLast by remember { mutableStateOf(true) }
    var fadeOut by remember { mutableStateOf(false) }
    val minutesFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val songsFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(byTime) {
        kotlinx.coroutines.delay(150)
        try { if (byTime) minutesFocus.requestFocus() else songsFocus.requestFocus() } catch (_: Throwable) { }
    }

    val totalMinutes = (hours.toIntOrNull() ?: 0) * 60 + (minutes.toIntOrNull() ?: 0)
    val songCount = songs.toIntOrNull() ?: 0
    val valid = if (byTime) totalMinutes > 0 else songCount > 0

    @Composable
    fun NumberBox(
        value: String,
        onChange: (String) -> Unit,
        hint: String,
        maxLen: Int,
        modifier: Modifier = Modifier,
        done: Boolean = false
    ) {
        var focused by remember { mutableStateOf(false) }
        val shape = RoundedCornerShape(16.dp)
        androidx.compose.foundation.text.BasicTextField(
            value = value,
            onValueChange = { v -> onChange(v.filter { it.isDigit() }.take(maxLen)) },
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
                color = pal.content,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            ),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(pal.accent),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                imeAction = androidx.compose.ui.text.input.ImeAction.Done
            ),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = {
                if (done && valid) {
                    if (byTime) onStartTime(totalMinutes, finishLast, fadeOut) else onStartSongs(songCount, fadeOut)
                }
            }),
            modifier = modifier
                .height(64.dp)
                .onFocusChanged { focused = it.isFocused },
            decorationBox = { inner ->
                // Caixa de vidro: véu claro translúcido + borda que acende no foco.
                Box(
                    Modifier
                        .fillMaxSize()
                        .clip(shape)
                        .background(
                            Brush.verticalGradient(
                                listOf(pal.content.copy(0.12f), pal.content.copy(0.04f))
                            )
                        )
                        .border(
                            if (focused) 2.dp else 1.dp,
                            if (focused) pal.accent else pal.content.copy(0.28f),
                            shape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (value.isEmpty()) {
                        Text(hint, color = pal.muted.copy(0.7f), fontSize = 22.sp, textAlign = TextAlign.Center)
                    }
                    inner()
                }
            }
        )
    }

    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (byTime) "Pare após o tempo hh:mm" else "Pare após quantas músicas",
                color = pal.content
            )
        },
        text = {
            Column {
                // Tempo | Músicas
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(pal.content.copy(0.08f))
                        .padding(3.dp)
                ) {
                    listOf(true to "Tempo", false to "Músicas").forEach { (mode, label) ->
                        val sel = byTime == mode
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .background(if (sel) pal.accent.copy(0.30f) else Color.Transparent)
                                .clickable { byTime = mode }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                color = if (sel) pal.content else pal.muted,
                                fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (byTime) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NumberBox(hours, { hours = it }, "hh", 2, Modifier.width(84.dp))
                        Text(
                            ":",
                            color = pal.content,
                            fontSize = 26.sp,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        NumberBox(
                            minutes, { minutes = it }, "mm", 2,
                            Modifier.width(84.dp).focusRequester(minutesFocus), done = true
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    SleepCheckRow("Reproduzir a última música até o final", finishLast, pal) { finishLast = it }
                } else {
                    NumberBox(
                        songs, { songs = it }, "0", 3,
                        Modifier.width(120.dp).focusRequester(songsFocus), done = true
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "A música que está tocando conta como a primeira.",
                        color = pal.muted,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(10.dp))
                }
                SleepCheckRow("Diminuir gradualmente o volume da última música", fadeOut, pal) { fadeOut = it }
                if (state.active) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        sleepMenuLabel(state).replace("Temporizador", "Ativo"),
                        color = pal.muted,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    if (byTime) onStartTime(totalMinutes, finishLast, fadeOut)
                    else onStartSongs(songCount, fadeOut)
                }
            ) { Text("Definir temporizador", color = if (valid) pal.accent else pal.muted) }
        },
        dismissButton = {
            Row {
                if (state.active) {
                    TextButton(onClick = onCancelTimer) { Text("Desligar", color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = onDismiss) { Text("Voltar", color = pal.accent) }
            }
        }
    )
}

@Composable
private fun SleepCheckRow(
    label: String,
    checked: Boolean,
    pal: MenuPalette,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.material3.Checkbox(
            checked = checked,
            onCheckedChange = onChange,
            colors = androidx.compose.material3.CheckboxDefaults.colors(
                checkedColor = pal.accent,
                uncheckedColor = pal.content.copy(0.5f),
                checkmarkColor = readableOn(pal.accent)
            )
        )
        Spacer(Modifier.width(6.dp))
        Text(label, color = pal.content, fontSize = 14.sp, modifier = Modifier.weight(1f))
    }
}
