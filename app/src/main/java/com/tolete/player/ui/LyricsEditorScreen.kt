package com.tolete.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tolete.player.data.LyricLine
import com.tolete.player.data.LyricAnimation
import com.tolete.player.data.LyricStageEffect
import com.tolete.player.data.LyricWord
import com.tolete.player.data.LyricsEmbedder
import com.tolete.player.data.LyricsExtractor
import com.tolete.player.data.LyricsFormat
import com.tolete.player.data.Track
import java.io.File
import kotlin.math.roundToLong
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.common.util.UnstableApi

/**
 * Editor de sincronização de letras (tags embutidas):
 * - Modo simples: uma única caixa de texto grande (linhas separadas por Enter)
 * - Modo sincronizado: cada linha em caixa liquid glass + botão de relógio
 * - Ao mudar de simples → sincronizado, cada linha do texto vira uma caixa
 * - Miniplayer com -10s / play / +10s
 */
@OptIn(UnstableApi::class, ExperimentalFoundationApi::class)
@Composable
fun LyricsEditorScreen(
    track: Track,
    initialLines: List<LyricLine>,
    /** O 3º argumento é o nome da marca d'água "Letra sincronizada por {nome} no Lyron." (null = sem marca). */
    onSave: (List<LyricLine>, LyricsEmbedder.Target, String?) -> Unit,
    onClose: () -> Unit,
    appColors: AppColors,
    /** Target fixo desta sessão: LRC_FILE ou EMBEDDED — o save vai direto para esse destino. */
    initialTarget: LyricsEmbedder.Target = LyricsEmbedder.Target.EMBEDDED,
    sourceWasTtml: Boolean = false
) {
    val editorContext = LocalContext.current
    val pmEnabled = LocalSettingsPmEnabled.current
    val pm = LocalPm.current

    // Ao salvar, pergunta se quer a marca d'água extra no final da letra (como nas fontes online).
    var pendingSave by remember { mutableStateOf<List<LyricLine>?>(null) }
    pendingSave?.let { toSave ->
        val appPrefs = remember { editorContext.getSharedPreferences("tolete", android.content.Context.MODE_PRIVATE) }
        var wmEnabled by remember { mutableStateOf(appPrefs.getBoolean("lyrics_watermark_enabled", false)) }
        var wmName by remember {
            // Nome do sync_by (se configurado); senão o último nome usado na marca d'água.
            mutableStateOf(
                appPrefs.getString(LyricsContributionShareHelper.SYNC_BY_PREFERENCE_KEY, "").orEmpty().trim()
                    .ifBlank { appPrefs.getString("lyrics_watermark_name", "").orEmpty() }
            )
        }
        val hasCredit = remember(track.id) {
            com.tolete.player.data.LyricsCredit.raw(editorContext, track.id) != null
        }
        // Usa o diálogo padrão do app (Colorido / Simples / Vidro configurável).
        AppAlertDialog(
            onDismissRequest = { pendingSave = null },
            title = { Text("Marca d'água na letra") },
            text = {
                Column {
                    Text(
                        if (hasCredit) "Esta letra já tem marca d'água e ela será mantida. Acrescentar " +
                            "\"Editado por ${wmName.trim().ifBlank { "{nome}" }}\"?"
                        else "Mostrar \"Letra sincronizada por ${wmName.trim().ifBlank { "{nome}" }} no Lyron.\" no final da letra, " +
                            "como nas letras das fontes online?",
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (hasCredit) "Adicionar \"Editado por\"" else "Adicionar marca d'água", modifier = Modifier.weight(1f))
                        androidx.compose.material3.Switch(checked = wmEnabled, onCheckedChange = { wmEnabled = it })
                    }
                    if (wmEnabled) {
                        Spacer(Modifier.height(8.dp))
                        androidx.compose.material3.OutlinedTextField(
                            value = wmName,
                            onValueChange = { wmName = it },
                            label = { Text("Nome") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !wmEnabled || wmName.isNotBlank(),
                    onClick = {
                        val name = wmName.trim()
                        val edit = appPrefs.edit().putBoolean("lyrics_watermark_enabled", wmEnabled)
                        if (name.isNotBlank()) edit.putString("lyrics_watermark_name", name)
                        edit.apply()
                        pendingSave = null
                        onSave(toSave, initialTarget, if (wmEnabled) name else null)
                    }
                ) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { pendingSave = null }) { Text("Cancelar") } }
        )
    }

    val editorPlayer = remember(track.id) {
        createEditorPreviewPlayer(editorContext, track).also {
            // O player padrão pode buscar no sync point mais próximo, deslocando os timestamps.
            it.setSeekParameters(SeekParameters.EXACT)
        }
    }
    var previewIsPlaying by remember(track.id) { mutableStateOf(editorPlayer.isPlaying) }
    val editorScope = rememberCoroutineScope()
    val linePreviewJob = remember(editorPlayer) { arrayOfNulls<Job>(1) }
    var linePreviewIndex by remember(track.id) { mutableStateOf<Int?>(null) }
    var linePreviewGeneration by remember(track.id) { mutableStateOf(0) }
    DisposableEffect(editorPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                previewIsPlaying = isPlaying
            }
        }
        editorPlayer.addListener(listener)
        onDispose {
            linePreviewJob[0]?.cancel()
            editorPlayer.removeListener(listener)
            editorPlayer.release()
        }
    }
    val normalizedInitialLines = remember(track.id, initialLines) {
        LyricsFormat.normalizeBackgroundLines(initialLines)
    }
    val lines = remember(track.id, normalizedInitialLines) {
        mutableStateListOf<EditableLine>().apply {
            if (normalizedInitialLines.isEmpty()) {
                add(EditableLine(timeMs = -1L, text = ""))
            } else {
                // Agrupa traduções: linhas isTranslation ficam como translationText da linha principal anterior
                val ordered = placeTranslationsAfterTheirLines(normalizedInitialLines)
                var i = 0
                while (i < ordered.size) {
                    val src = ordered[i]
                    if (src.isTranslation) {
                        // Tradução solta — trata como linha normal marcada
                        val words = src.words.map {
                            EditableWord(timeMs = it.timeMs, text = it.text, isSyllable = it.isSyllable, animation = it.animation, endMs = it.endMs)
                        }
                        add(EditableLine(
                            timeMs = src.timeMs,
                            text = src.text,
                            words = words,
                            endMs = src.endMs,
                            agent = src.agent,
                            isTranslation = true,
                            isBackground = src.isBackground,
                            stageEffect = src.stageEffect
                        ))
                        i++
                        continue
                    }
                    val words = src.words.map {
                        EditableWord(timeMs = it.timeMs, text = it.text, isSyllable = it.isSyllable, animation = it.animation, endMs = it.endMs)
                    }
                    var trText = ""
                    var trWords = emptyList<EditableWord>()
                    if (i + 1 < ordered.size && ordered[i + 1].isTranslation) {
                        trText = ordered[i + 1].text
                        trWords = ordered[i + 1].words.map {
                            EditableWord(timeMs = it.timeMs, text = it.text, isSyllable = it.isSyllable, animation = it.animation, endMs = it.endMs)
                        }
                        i++ // consome a tradução
                    }
                    add(EditableLine(
                        timeMs = src.timeMs,
                        text = src.text,
                        words = words,
                        endMs = src.endMs,
                        agent = src.agent,
                        isBackground = src.isBackground,
                        translationText = trText,
                        translationWords = trWords,
                        stageEffect = src.stageEffect
                    ))
                    i++
                }
            }
        }
    }
    var position by remember(track.id) { mutableLongStateOf(editorPlayer.currentPosition) }
    // Editor manual de tempo (long-press nos controles de linha/palavra/fim da palavra)
    var manualTimeTarget by remember { mutableStateOf<ManualTimeTarget?>(null) }
    var manualTimeMs by remember { mutableLongStateOf(0L) }
    var animationTarget by remember { mutableStateOf<AnimationTarget?>(null) }
    /** Pré-visualização em tela cheia ao segurar um efeito (5 s em fundo preto). */
    var fxHoldPreview by remember { mutableStateOf<Pair<LyricAnimation, String>?>(null) }
    /** Índice da linha para escolher efeito de tela cheia ({fwk}/{fir}/…). */
    var stageEffectLineIndex by remember { mutableStateOf<Int?>(null) }
    /** Passo 1 do FX em Linhas/Tradução: escolher a palavra antes do efeito. */
    var fxWordPicker by remember { mutableStateOf<FxWordPicker?>(null) }
    /** Passo extra na tradução: sincronizar tempo com palavra animada da letra. */
    var fxSyncPicker by remember { mutableStateOf<FxSyncPicker?>(null) }
    var simpleTextLayoutForGesture by remember { mutableStateOf<TextLayoutResult?>(null) }
    val wordListState = rememberLazyListState()
    val lineListState = rememberLazyListState()

    // ---- Auto scroll ao sincronizar (linha ou palavra) ----
    // Comportamento: se o item sincronizado está no fim da tela (o próximo item já não cabe
    // inteiro), a lista rola suavemente e leva o item sincronizado para perto do topo, revelando
    // os próximos. Sincronizar itens que estão no topo/meio não move a lista.
    val autoScrollScope = rememberCoroutineScope()
    val autoScrollJob = remember { arrayOfNulls<Job>(1) }
    val wordListCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val autoScrollGapPx = with(LocalDensity.current) { 12.dp.toPx() }
    fun autoScrollIfAtBottom(
        state: LazyListState,
        itemTop: Float,
        itemHeight: Float,
        viewportTop: Float,
        viewportBottom: Float
    ) {
        val viewportH = viewportBottom - viewportTop
        if (viewportH <= 0f) return
        // O próximo item (altura parecida) ainda cabe inteiro na tela? Então não rola.
        if (itemTop + itemHeight * 2f + autoScrollGapPx <= viewportBottom) return
        val targetTop = viewportTop + viewportH * 0.22f
        val delta = itemTop - targetTop
        if (delta <= 1f) return
        autoScrollJob[0]?.cancel()
        autoScrollJob[0] = autoScrollScope.launch {
            state.animateScrollBy(delta, tween(durationMillis = 380))
        }
    }
    // Modo Palavras: usa as coordenadas reais do elemento clicado (linhas viram itens altos).
    fun autoScrollWordList(target: LayoutCoordinates?) {
        val list = wordListCoords[0]
        if (target == null || list == null || !target.isAttached || !list.isAttached) return
        val top = list.localPositionOf(target, Offset.Zero).y
        autoScrollIfAtBottom(
            wordListState,
            top,
            target.size.height.toFloat() + autoScrollGapPx,
            0f,
            list.size.height.toFloat()
        )
    }
    var editorMode by remember(track.id, initialLines) {
        mutableStateOf(
            when {
                initialLines.any { it.hasSyllableSync } -> EditorMode.WORD
                initialLines.isNotEmpty() && initialLines.any { it.timeMs >= 0 } -> EditorMode.LINE
                else -> EditorMode.SIMPLE
            }
        )
    }
    var simpleText by remember(track.id, initialLines) {
        mutableStateOf(
            if (normalizedInitialLines.isEmpty()) ""
            else normalizedInitialLines.joinToString("\n") {
                (if (it.isBackground) "{bg}" else "") + (if (it.isTranslation) "{tr}" else "") + wordsWithMarkers(
                    it.words.map { w -> EditableWord(w.timeMs, w.text, w.isSyllable, w.animation, w.endMs) },
                    it.text
                )
            }
        )
    }
    fun simpleTextFromLines(): String {
        val prefs = editorContext.getSharedPreferences("tolete", android.content.Context.MODE_PRIVATE)
        val showTs = prefs.getBoolean("lyrics_editor_simple_show_timestamps", false)
        val showFx = prefs.getBoolean("lyrics_editor_simple_show_effects", true)
        fun formatTimeTag(ms: Long): String {
            if (ms < 0L) return ""
            val totalCs = ms / 10L
            val m = totalCs / 6000L
            val s = (totalCs % 6000L) / 100L
            val cs = totalCs % 100L
            return "%02d:%02d.%02d".format(m, s, cs)
        }
        fun wordsToSimple(words: List<EditableWord>, fallback: String): String {
            if (words.isEmpty()) return fallback
            val hasExtra = words.any { it.isSyllable || (showFx && it.animation != LyricAnimation.NONE) || (showTs && it.timeMs >= 0L) }
            if (!hasExtra && !showTs) return fallback
            return buildString {
                words.forEachIndexed { index, word ->
                    if (index > 0 && !word.isSyllable) append(' ')
                    if (showTs && word.timeMs >= 0L) append('<').append(formatTimeTag(word.timeMs)).append('>')
                    if (word.isSyllable) append("{sil}")
                    append(word.text)
                    if (showFx) append(animationMarker(word.animation))
                }
            }
        }
        return lines.flatMap { line ->
            buildList {
                val prefix = buildString {
                    if (showTs && line.timeMs >= 0L) append('[').append(formatTimeTag(line.timeMs)).append(']')
                    if (line.isBackground) append("{bg}")
                    if (line.isTranslation) append("{tr}")
                    if (showFx) when (line.stageEffect) {
                        LyricStageEffect.FIREWORKS -> append("{fwk}")
                        LyricStageEffect.FIRE -> append("{fir}")
                        LyricStageEffect.TRAILS -> append("{trl}")
                        LyricStageEffect.SPARKS -> append("{spk}")
                        LyricStageEffect.MIX -> append("{mix}")
                        LyricStageEffect.RAIN -> append("{rai}")
                        LyricStageEffect.SNOW -> append("{sno}")
                        LyricStageEffect.PETALS -> append("{pet}")
                        LyricStageEffect.CRACKED -> append("{brk}")
                        LyricStageEffect.CELESTIAL -> append("{ceu}")
                        LyricStageEffect.GLITCH -> append("{glc}")
                        LyricStageEffect.BROKEN_GLITCH -> append("{bkg}")
                        LyricStageEffect.DANDELION -> append("{dnd}")
                        LyricStageEffect.NONE -> Unit
                    }
                }
                add(prefix + wordsToSimple(line.words, line.text))
                if (line.translationText.isNotBlank()) {
                    add("{tr}" + wordsToSimple(line.translationWords, line.translationText))
                }
            }
        }.joinToString("\n")
    }
    // ---- Histórico: desfazer / refazer ----
    // Observa `lines` + texto simples e guarda cada estado (as linhas são imutáveis, então o
    // snapshot é barato). Edições de texto seguidas (< 900 ms) na mesma linha viram UM passo;
    // sincronizar tempos, efeitos, apagar etc. são passos separados. Não lê `position`: o relógio
    // do editor continua exatamente como era. O histórico reinicia ao trocar de modo (Texto /
    // Linhas / Palavras / Tradução), porque cada modo reorganiza as linhas.
    val history = remember(track.id, initialLines) { ArrayList<EditorSnapshot>() }
    var historyPtr by remember(track.id, initialLines) { mutableIntStateOf(-1) }
    var historySize by remember(track.id, initialLines) { mutableIntStateOf(0) }
    // [0] = instante do último registro (ms), [1] = tipo da última edição (para fundir digitação)
    val historyMeta = remember(track.id, initialLines) { longArrayOf(0L, -1L) }
    LaunchedEffect(track.id, initialLines) {
        snapshotFlow { EditorSnapshot(lines.toList(), simpleText) }.collect { snap ->
            val cur = history.getOrNull(historyPtr)
            if (cur != null && cur == snap) return@collect
            val now = android.os.SystemClock.uptimeMillis()
            val kind = if (cur == null) -1L else editorEditKind(cur, snap)
            if (cur != null && kind != -1L && kind == historyMeta[1] && now - historyMeta[0] < 900L &&
                historyPtr == history.lastIndex
            ) {
                history[historyPtr] = snap
            } else {
                while (history.size > historyPtr + 1) history.removeAt(history.lastIndex)
                history.add(snap)
                if (history.size > 200) history.removeAt(0)
                historyPtr = history.lastIndex
            }
            historyMeta[0] = now
            historyMeta[1] = kind
            historySize = history.size
        }
    }
    fun restoreHistory(target: Int) {
        val snap = history.getOrNull(target) ?: return
        historyPtr = target
        historyMeta[1] = -1L // a próxima edição não funde com a anterior
        Snapshot.withMutableSnapshot {
            lines.clear()
            lines.addAll(snap.lines)
            simpleText = snap.simple
        }
    }
    fun undoEdit() { if (historyPtr > 0) restoreHistory(historyPtr - 1) }
    fun redoEdit() { if (historyPtr in 0 until history.lastIndex) restoreHistory(historyPtr + 1) }
    fun resetHistory() {
        history.clear()
        historyPtr = -1
        historySize = 0
        historyMeta[1] = -1L
    }
    val duration = track.duration.coerceAtLeast(1L)
    var playbackSpeed by remember(track.id) { mutableStateOf(1f) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showTimingReview by remember { mutableStateOf(false) }
    var speedDraft by remember { mutableStateOf(playbackSpeed) }

    // Âncora monotônica: interpola a posição entre atualizações do ExoPlayer, de modo que
    // dois toques rápidos não reutilizem o mesmo currentPosition em cache.
    val playbackPositionSample = remember(editorPlayer) {
        longArrayOf(
            editorPlayer.currentPosition.coerceAtLeast(0L),
            android.os.SystemClock.elapsedRealtimeNanos()
        )
    }
    fun reanchorEditorPosition(targetMs: Long) {
        val target = targetMs.coerceIn(0L, duration)
        playbackPositionSample[0] = target
        playbackPositionSample[1] = android.os.SystemClock.elapsedRealtimeNanos()
        position = target
    }
    fun estimateEditorPosition(nowNs: Long, playerPositionMs: Long): Long {
        val playerPosition = playerPositionMs.coerceIn(0L, duration)
        if (!editorPlayer.isPlaying) return playerPosition
        val elapsedNs = (nowNs - playbackPositionSample[1]).coerceIn(0L, 250_000_000L)
        val extrapolated = playbackPositionSample[0] +
            (elapsedNs / 1_000_000.0 * editorPlayer.playbackParameters.speed.toDouble()).roundToLong()
        // O relógio monotônico suaviza atualizações espaçadas do ExoPlayer, mas não deve
        // adiantar a letra centenas de ms enquanto um seek ainda está sendo processado.
        val smoothed = extrapolated.coerceIn(playerPosition, (playerPosition + 40L).coerceAtMost(duration))
        return maxOf(playerPosition, smoothed)
    }
    fun captureEditorPositionMs(): Long {
        val nowNs = android.os.SystemClock.elapsedRealtimeNanos()
        val captured = estimateEditorPosition(nowNs, editorPlayer.currentPosition)
        playbackPositionSample[0] = captured
        playbackPositionSample[1] = nowNs
        position = captured
        return captured
    }
    /**
     * Posição do player MENOS o adiantamento configurado (0–300 ms) em Configurações → Editor de
     * letras: marca o tempo um pouco antes, compensando o tempo de reação ao tocar em sincronizar.
     */
    fun captureSyncPositionMs(): Long {
        val lead = editorContext
            .getSharedPreferences("tolete", android.content.Context.MODE_PRIVATE)
            .getLong("lyrics_editor_sync_lead_ms", 0L)
            .coerceIn(0L, 300L)
        return (captureEditorPositionMs() - lead).coerceAtLeast(0L)
    }

    fun cancelLinePreview(pause: Boolean = false) {
        linePreviewGeneration++
        linePreviewJob[0]?.cancel()
        linePreviewJob[0] = null
        linePreviewIndex = null
        if (pause) editorPlayer.pause()
    }

    /** Segurar Play faz uma pré-escuta isolada da linha até seu fim conhecido ou a próxima linha. */
    fun previewLine(index: Int) {
        val line = lines.getOrNull(index) ?: return
        val startMs = if (line.timeMs >= 0L) line.timeMs
        else line.words.firstOrNull { it.timeMs >= 0L }?.timeMs ?: return
        val start = startMs.coerceIn(0L, duration)
        if (start >= duration) return
        val wordEnd = line.words.mapNotNull { it.endMs.takeIf { end -> end > start } }.maxOrNull()
        val nextLineStart = lines.drop(index + 1).mapNotNull { next ->
            next.timeMs.takeIf { it > start }
                ?: next.words.firstOrNull { it.timeMs > start }?.timeMs
        }.minOrNull()
        val explicitEnd = listOfNotNull(
            line.endMs.takeIf { it > start },
            wordEnd,
            nextLineStart
        ).minOrNull()
        val end = (explicitEnd ?: (start + 5_000L)).coerceAtMost(duration).coerceAtLeast(start + 1L)
        linePreviewJob[0]?.cancel()
        linePreviewGeneration++
        val generation = linePreviewGeneration
        linePreviewIndex = index
        editorPlayer.seekTo(start)
        reanchorEditorPosition(start)
        editorPlayer.play()
        linePreviewJob[0] = editorScope.launch {
            try {
                var playbackStarted = false
                val startDeadlineMs = android.os.SystemClock.elapsedRealtime() + 5_000L
                while (kotlinx.coroutines.currentCoroutineContext().isActive) {
                    if (!editorPlayer.playWhenReady && !editorPlayer.isPlaying) break
                    if (editorPlayer.isPlaying) {
                        playbackStarted = true
                        if (editorPlayer.currentPosition >= end) {
                            editorPlayer.pause()
                            break
                        }
                    }
                    if (editorPlayer.playbackState == Player.STATE_ENDED ||
                        (!playbackStarted && android.os.SystemClock.elapsedRealtime() >= startDeadlineMs)
                    ) {
                        editorPlayer.pause()
                        break
                    }
                    kotlinx.coroutines.delay(8L)
                }
            } finally {
                if (linePreviewGeneration == generation) {
                    linePreviewIndex = null
                    linePreviewJob[0] = null
                }
            }
        }
    }

    LaunchedEffect(editorPlayer, previewIsPlaying, playbackSpeed) {
        val initialPosition = editorPlayer.currentPosition.coerceIn(0L, duration)
        playbackPositionSample[0] = initialPosition
        playbackPositionSample[1] = android.os.SystemClock.elapsedRealtimeNanos()
        position = initialPosition
        while (previewIsPlaying) {
            androidx.compose.runtime.withFrameNanos { }
            val nowNs = android.os.SystemClock.elapsedRealtimeNanos()
            val current = estimateEditorPosition(nowNs, editorPlayer.currentPosition)
            position = current
            playbackPositionSample[0] = current
            playbackPositionSample[1] = nowNs
        }
    }

        fun parseTimeToMs(raw: String): Long? {
        val t = raw.trim()
        if (t.isEmpty()) return null
        // Aceita m:ss, mm:ss, m:ss.mmm, mm:ss.mmm e ss.mmm.
        val re = Regex("""^(?:(\d+):)?(\d{1,2})(?:[.:](\d{1,3}))?$""")
        val m = re.matchEntire(t) ?: return null
        val mins = m.groupValues[1].toLongOrNull() ?: 0L
        val secs = m.groupValues[2].toLongOrNull() ?: return null
        val frac = m.groupValues[3]
        val msPart = when {
            frac.isEmpty() -> 0L
            frac.length == 1 -> frac.toLong() * 100
            frac.length == 2 -> frac.toLong() * 10
            else -> frac.take(3).toLong()
        }
        return mins * 60_000L + secs * 1000L + msPart
    }

    fun formatTime(ms: Long): String {
        if (ms < 0) return "—:——.———"
        val totalSec = ms / 1000
        val m = totalSec / 60
        val s = totalSec % 60
        val frac = ms % 1000
        return "%d:%02d.%03d".format(m, s, frac)
    }

    fun decodeTaggedText(text: String): Pair<String, List<EditableWord>> {
        val parsed = LyricsExtractor.parseLyricsContent(text).firstOrNull() ?: return text to emptyList()
        val taggedWords = parsed.words.filter {
            it.isSyllable || it.animation != LyricAnimation.NONE
        }
        if (taggedWords.isEmpty()) return text to emptyList()
        return parsed.text to parsed.words.map {
            EditableWord(it.timeMs, it.text, it.isSyllable, it.animation, it.endMs)
        }
    }

    fun mergeWordAnnotations(
        parsedWords: List<EditableWord>,
        previousWords: List<EditableWord>
    ): List<EditableWord> = parsedWords.mapIndexed { index, parsedWord ->
        val previous = previousWords.getOrNull(index)
        parsedWord.copy(
            timeMs = previous?.timeMs?.takeIf { it >= 0 } ?: parsedWord.timeMs,
            endMs = previous?.endMs?.takeIf { it >= 0 } ?: parsedWord.endMs,
            animation = parsedWord.animation,
            isSyllable = parsedWord.isSyllable
        )
    }

    fun applyAnimation(target: AnimationTarget, animation: LyricAnimation, syncTimeMs: Long? = null) {
        if (target.simpleStart != null && target.simpleEnd != null) {
            if (target.isTranslation && target.lineIndex != null) {
                val li = target.lineIndex
                if (li !in lines.indices) return
                val line = lines[li]
                // Texto exibido (com marcadores) para respeitar o offset do long-press
                val displayed = wordsWithMarkers(line.translationWords, line.translationText)
                val marked = addAnimationMarker(displayed, target.simpleStart, target.simpleEnd, animation)
                val (cleanText, taggedWords) = decodeTaggedText(marked)
                val baseWords = line.translationWords.ifEmpty {
                    line.translationText.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                        .map { EditableWord(text = it) }
                }
                val merged = if (taggedWords.isNotEmpty()) {
                    mergeWordAnnotations(taggedWords, baseWords)
                } else {
                    // Remover animação: limpa efeitos mas preserva timestamps/sílabas
                    baseWords.map { it.copy(animation = LyricAnimation.NONE) }
                }
                lines[li] = line.copy(
                    translationText = cleanText.ifBlank { rebuildTextFromWords(merged) },
                    translationWords = merged
                )
                return
            }
            simpleText = addAnimationMarker(simpleText, target.simpleStart, target.simpleEnd, animation)
            return
        }
        val lineIndex = target.lineIndex ?: return
        if (lineIndex !in lines.indices) return
        val wordIndex = target.wordIndex ?: return
        if (target.isTranslation) {
            val line = lines[lineIndex]
            val words = line.translationWords.ifEmpty {
                line.translationText.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                    .map { EditableWord(text = it) }
            }.toMutableList()
            if (wordIndex !in words.indices) return
            val syncedTime = syncTimeMs?.takeIf { it >= 0L } ?: words[wordIndex].timeMs
            words[wordIndex] = words[wordIndex].copy(animation = animation, timeMs = syncedTime)
            lines[lineIndex] = line.copy(
                translationWords = words,
                translationText = rebuildTextFromWords(words)
            )
        } else {
            // Sempre parte da linha com palavras garantidas, para o efeito persistir no SnapshotStateList.
            val base = lines[lineIndex].ensureWords()
            val words = base.words.toMutableList()
            if (wordIndex !in words.indices) return
            words[wordIndex] = words[wordIndex].copy(animation = animation)
            lines[lineIndex] = base.copy(words = words).rebuildTextFromWords()
        }
    }

    fun openWordAnimationFromText(lineIndex: Int, text: String, offset: Int, isTranslation: Boolean = false) {
        val range = wordRangeAt(text, offset) ?: return
        if (editorMode == EditorMode.SIMPLE) {
            animationTarget = AnimationTarget(simpleStart = range.first, simpleEnd = range.second)
            return
        }
        // Tradução: mesmo fluxo do texto simples — insere marcador no texto ({glo}/{pop}/{des}/{ded})
        if (isTranslation) {
            if (lineIndex !in lines.indices) return
            animationTarget = AnimationTarget(
                lineIndex = lineIndex,
                isTranslation = true,
                simpleStart = range.first,
                simpleEnd = range.second
            )
            return
        }
        if (lineIndex !in lines.indices) return
        val line = lines[lineIndex]
        val words = expandEditableWords(line.ensureWords().words)
        lines[lineIndex] = line.copy(words = words)
        val index = editableWordIndexAt(words, offset)
        if (index >= 0) {
            animationTarget = AnimationTarget(
                lineIndex = lineIndex,
                wordIndex = index,
                isTranslation = false
            )
        }
    }

    /** Aplica o texto simples em `lines` preservando timestamps quando o texto da linha não muda. */
    fun applySimpleTextToLines(text: String) {
        val old = lines.toList()
        val parts = text
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .lines()
            .map { it.trimEnd() }
            .filter { it.isNotBlank() }
        // Selecionar/substituir texto pode produzir um valor vazio intermediário.
        // Não o trate como uma instrução para apagar todas as letras existentes.
        if (parts.isEmpty()) {
            if (old.none { it.text.isNotBlank() || it.words.any { word -> word.text.isNotBlank() } || it.translationText.isNotBlank() }) {
                lines.clear()
                lines.add(EditableLine(timeMs = -1L, text = ""))
            }
            return
        }
        val oldMain = old.filterNot { it.isTranslation }
        val rebuilt = mutableListOf<EditableLine>()
        var mainIndex = 0
        // Alinha as linhas antigas com as novas EM ORDEM (diff por texto). Antes, uma linha nova ou movida
        // procurava "a primeira linha antiga com o mesmo texto" e todas as repetidas (refrão) ficavam com
        // o mesmo timestamp depois de adicionar uma linha numa letra já sincronizada.
        val newMainTexts = ArrayList<String>()
        run {
            val lm = Regex("^\\{(tr|bg|fwk|fir|trl|spk|mix|rai|sno|pet|brk|ceu|glc|bkg|dnd)\\}", RegexOption.IGNORE_CASE)
            parts.forEach { raw ->
                var sp = raw.trimStart()
                var isTr = false
                while (true) {
                    val m = lm.find(sp) ?: break
                    if (m.groupValues[1].equals("tr", ignoreCase = true)) isTr = true
                    sp = sp.substring(m.range.last + 1).trimStart()
                }
                if (!isTr) newMainTexts.add(decodeTaggedText(sp).first)
            }
        }
        val aligned = alignLinesByText(oldMain.map { it.text.trim() }, newMainTexts.map { it.trim() })
        val usedOld = aligned.filter { it >= 0 }.toMutableSet()
        val translated = HashSet<Long>()
        parts.forEach { rawPart ->
            var sourcePart = rawPart.trimStart()
            var startsWithTranslation = false
            var startsWithBackground = false
            var stageEffect = LyricStageEffect.NONE
            val lineMarker = Regex("^\\{(tr|bg|fwk|fir|trl|spk|mix|rai|sno|pet|brk|ceu|glc|bkg|dnd)\\}", RegexOption.IGNORE_CASE)
            while (true) {
                val marker = lineMarker.find(sourcePart) ?: break
                when (marker.groupValues[1].lowercase()) {
                    "tr" -> startsWithTranslation = true
                    "bg" -> startsWithBackground = true
                    "fwk" -> stageEffect = LyricStageEffect.FIREWORKS
                    "fir" -> stageEffect = LyricStageEffect.FIRE
                    "trl" -> stageEffect = LyricStageEffect.TRAILS
                    "spk" -> stageEffect = LyricStageEffect.SPARKS
                    "mix" -> stageEffect = LyricStageEffect.MIX
                    "rai" -> stageEffect = LyricStageEffect.RAIN
                    "sno" -> stageEffect = LyricStageEffect.SNOW
                    "pet" -> stageEffect = LyricStageEffect.PETALS
                    "brk" -> stageEffect = LyricStageEffect.CRACKED
                    "ceu" -> stageEffect = LyricStageEffect.CELESTIAL
                    "glc" -> stageEffect = LyricStageEffect.GLITCH
                    "bkg" -> stageEffect = LyricStageEffect.BROKEN_GLITCH
                    "dnd" -> stageEffect = LyricStageEffect.DANDELION
                }
                sourcePart = sourcePart.substring(marker.range.last + 1).trimStart()
            }
            val (part, parsedWords) = decodeTaggedText(sourcePart)
            if (startsWithTranslation) {
                val previous = rebuilt.lastOrNull()
                if (previous != null && !previous.isTranslation && translated.add(previous.id)) {
                    val words = if (parsedWords.isNotEmpty()) mergeWordAnnotations(parsedWords, previous.translationWords)
                    else previous.translationWords.map { it.copy(animation = LyricAnimation.NONE) }
                    rebuilt[rebuilt.lastIndex] = previous.copy(
                        translationText = part.trim(),
                        translationWords = words
                    )
                } else {
                    // Segunda tradução (ex.: romaji) ou tradução solta: herda o tempo da linha dela.
                    val owner = rebuilt.lastOrNull { !it.isTranslation }
                    rebuilt.add(
                        EditableLine(
                            timeMs = owner?.startMs() ?: -1L,
                            text = part.trim(),
                            words = parsedWords,
                            isTranslation = true,
                            isBackground = startsWithBackground
                        )
                    )
                }
                return@forEach
            }

            val prev = aligned.getOrNull(mainIndex)?.takeIf { it >= 0 }?.let { oldMain.getOrNull(it) }
            val next = when {
                prev != null && prev.text == part -> prev.copy(
                    words = when {
                        parsedWords.isNotEmpty() -> mergeWordAnnotations(parsedWords, prev.words)
                        prev.words.any { it.animation != LyricAnimation.NONE } -> prev.words.map { it.copy(animation = LyricAnimation.NONE) }
                        else -> prev.words
                    }
                )
                prev != null -> prev.copy(text = part)
                else -> {
                    // Linha movida/colada: reaproveita o tempo de uma linha antiga de mesmo texto que ainda
                    // NÃO foi usada por outra linha. Se não houver, é uma linha nova (sem timestamp).
                    val fi = oldMain.indices.firstOrNull { it !in usedOld && oldMain[it].text.trim() == part.trim() }
                    if (fi != null) {
                        usedOld.add(fi)
                        val found = oldMain[fi].copy(id = System.nanoTime())
                        found.copy(words = if (parsedWords.isNotEmpty()) mergeWordAnnotations(parsedWords, found.words) else found.words)
                    } else EditableLine(timeMs = -1L, text = part, words = parsedWords)
                }
            }
            rebuilt.add(next.copy(isTranslation = false, isBackground = startsWithBackground, stageEffect = stageEffect))
            mainIndex++
        }
        lines.clear()
        if (rebuilt.isEmpty()) {
            lines.add(EditableLine(timeMs = -1L, text = ""))
        } else {
            lines.addAll(rebuilt)
        }
    }

    /** Quebra Enter/colagens em entradas independentes sem deixar newline dentro do texto. */
    fun splitLineInput(index: Int, rawInput: String) {
        val original = lines.getOrNull(index) ?: return
        val normalized = rawInput.replace("\r\n", "\n").replace('\r', '\n')
        val chunks = normalized.split('\n', ignoreCase = false, limit = Int.MAX_VALUE)
        if (chunks.size <= 1) return
        val oldWords = original.words
        val consumed = BooleanArray(oldWords.size)
        val replacements = chunks.mapIndexed { chunkIndex, rawChunk ->
            val parsed = LyricsExtractor.parseLyricsContent(rawChunk).firstOrNull()
            val cleanText = parsed?.text ?: rawChunk
            val parsedWords = parsed?.words.orEmpty()
            val wordSources = if (parsedWords.isNotEmpty()) parsedWords.map { it.text } else cleanText.trim()
                .split(Regex("\\s+" )).filter { it.isNotEmpty() }
            val editableWords = wordSources.map { wordText ->
                val matchIndex = oldWords.indices.firstOrNull { wi ->
                    !consumed[wi] && oldWords[wi].text.trim() == wordText.trim()
                }
                if (matchIndex != null) {
                    consumed[matchIndex] = true
                    val prior = oldWords[matchIndex]
                    val fromParsed = parsedWords.firstOrNull { it.text.trim() == wordText.trim() }
                    EditableWord(
                        timeMs = fromParsed?.timeMs?.takeIf { it >= 0 } ?: prior.timeMs,
                        text = wordText,
                        isSyllable = fromParsed?.isSyllable ?: prior.isSyllable,
                        animation = fromParsed?.animation?.takeIf { it != LyricAnimation.NONE } ?: prior.animation,
                        endMs = fromParsed?.endMs?.takeIf { it >= 0 } ?: prior.endMs
                    )
                } else {
                    val fromParsed = parsedWords.firstOrNull { it.text.trim() == wordText.trim() }
                    EditableWord(
                        timeMs = fromParsed?.timeMs ?: -1L,
                        text = wordText,
                        isSyllable = fromParsed?.isSyllable ?: false,
                        animation = fromParsed?.animation ?: LyricAnimation.NONE,
                        endMs = fromParsed?.endMs ?: -1L
                    )
                }
            }
            val explicitBg = rawChunk.trimStart().startsWith("{bg}", ignoreCase = true) || parsed?.isBackground == true
            val explicitTranslation = rawChunk.trimStart().startsWith("{tr}", ignoreCase = true) || parsed?.isTranslation == true
            original.copy(
                timeMs = if (chunkIndex == 0) original.timeMs else -1L,
                text = cleanText.replace(Regex("[\\r\\n]+"), " ").trim(),
                words = editableWords,
                isBackground = if (chunkIndex == 0) original.isBackground else (explicitBg || original.isBackground),
                isTranslation = if (chunkIndex == 0) original.isTranslation else (explicitTranslation || original.isTranslation),
                translationText = if (chunkIndex == 0) original.translationText else "",
                translationWords = if (chunkIndex == 0) original.translationWords else emptyList(),
                id = if (chunkIndex == 0) original.id else System.nanoTime() + chunkIndex
            )
        }
        lines.removeAt(index)
        lines.addAll(index, replacements)
    }

    fun switchToMode(target: EditorMode) {
        if (target == editorMode) return
        when (editorMode) {
            EditorMode.SIMPLE -> {
                // Texto → estrutura: mescla com timestamps existentes
                applySimpleTextToLines(simpleText)
            }
            EditorMode.LINE, EditorMode.WORD, EditorMode.TRANSLATION -> {
                // Garante que o texto simples reflita as linhas atuais
                simpleText = simpleTextFromLines()
            }
        }
        if (target == EditorMode.WORD) {
            for (i in lines.indices) {
                lines[i] = lines[i].ensureWords()
            }
        }
        if (target == EditorMode.LINE || target == EditorMode.SIMPLE) {
            // Atualiza text a partir das palavras se houver timestamps de palavra
            for (i in lines.indices) {
                if (lines[i].words.isNotEmpty()) {
                    lines[i] = lines[i].rebuildTextFromWords()
                }
            }
            if (target == EditorMode.SIMPLE) {
                simpleText = simpleTextFromLines()
            }
        }
        editorMode = target
        resetHistory()
    }


    fun seekBy(deltaMs: Long) {
        val next = (captureEditorPositionMs() + deltaMs).coerceIn(0L, duration)
        editorPlayer.seekTo(next)
        reanchorEditorPosition(next)
    }

    fun applySpeed(next: Float) {
        val clamped = next.coerceIn(0.25f, 1f)
        playbackSpeed = clamped
        // A velocidade desta pré-escuta fica isolada do player principal.
        editorPlayer.playbackParameters = PlaybackParameters(clamped, 1f)
    }

    if (showTimingReview) {
        val issues = lines.indices.mapNotNull { idx ->
            val prior = lines.take(idx).lastOrNull { !it.isBackground && !it.isTranslation }
            val type = editorTimingWarning(lines[idx], prior)
            if (type != 0) idx to type else null
        }
        AlertDialog(
            onDismissRequest = { showTimingReview = false },
            title = { Text("Revisar timestamps") },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    if (issues.isEmpty()) Text("Nenhum estouro encontrado.")
                    issues.forEach { (idx, type) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Linha ${idx + 1}: ${if (type == 1) "sobreposição" else "distância da primeira palavra"}",
                                Modifier.weight(1f), color = warningTint(type, settingsAccentColor(appColors.accent)), fontSize = 13.sp)
                            TextButton(onClick = {
                                showTimingReview = false
                                manualTimeTarget = ManualTimeTarget(lineIndex = idx)
                                manualTimeMs = lines[idx].timeMs.coerceAtLeast(0L)
                            }) { Text("Revisar") }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    normalizeEditableTiming(lines)
                    showTimingReview = false
                }, enabled = issues.isNotEmpty()) { Text("Corrigir automaticamente") }
            },
            dismissButton = { TextButton(onClick = { showTimingReview = false }) { Text("Fechar") } }
        )
    }

    Box(Modifier.fillMaxSize()) {
        val art = track.artPath
        if (!art.isNullOrBlank()) {
            AsyncImage(
                model = File(art),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(28.dp, BlurredEdgeTreatment.Unbounded)
            )
        } else {
            Box(
                Modifier.fillMaxSize().then(
                    if (pmEnabled) Modifier.background(pm.bg) else Modifier.background(appColors.gradient)
                )
            )
        }
        Box(Modifier.fillMaxSize().background(if (pmEnabled) pm.bg.copy(alpha = 0.98f) else Color.Black.copy(alpha = 0.55f)))

        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(settingsSurfaceColor(0.14f))
                        .border(1.dp, settingsDividerColor(0.25f), CircleShape)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = settingsTextColor())
                }
                Spacer(Modifier.width(12.dp))
                Row(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(settingsSurfaceColor(0.12f))
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(Color.White.copy(0.45f), Color.White.copy(0.12f))
                            ),
                            RoundedCornerShape(14.dp)
                        )
                ) {
                    ModeTab(
                        label = "Texto",
                        selected = editorMode == EditorMode.SIMPLE,
                        onClick = { switchToMode(EditorMode.SIMPLE) },
                        modifier = Modifier.weight(1f),
                        accent = settingsAccentColor(appColors.accent)
                    )
                    ModeTab(
                        label = "Linhas",
                        selected = editorMode == EditorMode.LINE,
                        onClick = { switchToMode(EditorMode.LINE) },
                        modifier = Modifier.weight(1f),
                        accent = settingsAccentColor(appColors.accent)
                    )
                    ModeTab(
                        label = "Palavras",
                        selected = editorMode == EditorMode.WORD,
                        onClick = { switchToMode(EditorMode.WORD) },
                        modifier = Modifier.weight(1f),
                        accent = settingsAccentColor(appColors.accent)
                    )
                    ModeTab(
                        label = "Tradução",
                        selected = editorMode == EditorMode.TRANSLATION,
                        onClick = { switchToMode(EditorMode.TRANSLATION) },
                        modifier = Modifier.weight(1f),
                        accent = settingsAccentColor(appColors.accent)
                    )
                }
                Spacer(Modifier.width(12.dp))
                IconButton(onClick = { showTimingReview = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.AccessTime, contentDescription = "Revisar timestamps", tint = settingsTextColor(0.8f))
                }
                IconButton(
                    onClick = {
                        // Sempre sincroniza o estado a partir do modo atual antes de salvar
                        if (editorMode == EditorMode.SIMPLE) {
                            applySimpleTextToLines(simpleText)
                        }
                        val out = mutableListOf<LyricLine>()
                        for (el in lines) {
                            val hasContent = el.text.isNotBlank() || el.words.any { w -> w.text.isNotBlank() }
                            if (!hasContent && el.translationText.isBlank()) continue
                            // Auto-ajusta tempo da linha no modo palavras
                            val adjusted = if (editorMode == EditorMode.WORD) el.autoAdjustLineTime() else el
                            val words = adjusted.words
                                .filter { it.text.isNotBlank() }
                                .map {
                                    LyricWord(
                                        timeMs = it.timeMs,
                                        text = it.text,
                                        endMs = it.endMs,
                                        isSyllable = it.isSyllable,
                                        animation = it.animation
                                    )
                                }
                            val text = adjusted.text.trim().ifBlank {
                                words.joinToString("") { w -> if (w.isSyllable) w.text else " " + w.text }.trim()
                            }
                            // Tradução solta sem tempo herda o da linha anterior.
                            val lineTime = if (adjusted.isTranslation && adjusted.timeMs < 0L) {
                                out.lastOrNull { !it.isTranslation }?.let { main ->
                                    if (main.timeMs >= 0L) main.timeMs
                                    else main.words.firstOrNull { it.timeMs >= 0L }?.timeMs
                                } ?: -1L
                            } else adjusted.timeMs
                            out += LyricLine(
                                timeMs = lineTime,
                                text = text,
                                words = words,
                                endMs = adjusted.endMs,
                                agent = adjusted.agent,
                                isTranslation = adjusted.isTranslation,
                                isBackground = adjusted.isBackground,
                                stageEffect = adjusted.stageEffect
                            )
                            // Linha de tradução associada
                            if (adjusted.translationText.isNotBlank() || adjusted.translationWords.any { it.text.isNotBlank() }) {
                                val translationWords = adjusted.translationWords
                                    .filter { it.text.isNotBlank() }
                                    .map {
                                        LyricWord(
                                            timeMs = it.timeMs,
                                            text = it.text,
                                            endMs = it.endMs,
                                            isSyllable = it.isSyllable,
                                            animation = it.animation
                                        )
                                    }
                                // Texto limpo (sem marcadores); efeitos ficam só em words
                                val trText = if (translationWords.isNotEmpty()) {
                                    rebuildTextFromWords(adjusted.translationWords)
                                } else {
                                    adjusted.translationText
                                        .replace(Regex("\\{(?:sil|nt|glo|pop|des|ded|eco|zou|zin|sli|typ|fla|vib|rnb|frz|shd|wav|stt|sqh|ble|bur|alt|fal|asc|crc|div|bug|wat)\\}", RegexOption.IGNORE_CASE), "")
                                        .trim()
                                }
                                out += LyricLine(
                                    // Linha com tempo só nas palavras também passa o início à tradução.
                                    timeMs = adjusted.startMs(),
                                    text = trText,
                                    words = translationWords,
                                    isTranslation = true
                                )
                            }
                        }
                        if (out.isEmpty() && initialLines.any {
                                it.text.isNotBlank() || it.words.any { word -> word.text.isNotBlank() }
                            }
                        ) {
                            android.widget.Toast.makeText(
                                editorContext,
                                "A letra original foi preservada porque não há linhas para salvar.",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                            return@IconButton
                        }
                        // End individual inferido para palavras sem fim manual válido: fecha 50 ms
                        // antes da próxima palavra sincronizada na letra (inclusive noutra linha).
                        val normalized = LyricsFormat.normalizeBackgroundLines(out)
                        val timedWordStarts = normalized.asSequence()
                            .flatMap { it.words.asSequence() }
                            .mapNotNull { it.timeMs.takeIf { time -> time >= 0L } }
                            .distinct()
                            .sorted()
                            .toList()
                        val nextWordStartByTime = timedWordStarts.zipWithNext().toMap()
                        val withInferredWordEnds = normalized.map { line ->
                            line.copy(words = line.words.map { word ->
                                if (word.timeMs < 0L || word.endMs > word.timeMs) {
                                    word
                                } else {
                                    val nextStart = nextWordStartByTime[word.timeMs]
                                    val inferredEnd = nextStart?.let { (it - 50L).coerceAtLeast(word.timeMs + 1L) }
                                    if (inferredEnd != null) word.copy(endMs = inferredEnd) else word
                                }
                            })
                        }
                        // Corrige sobreposições antes de persistir. Mantém linhas de background
                        // fora da cadeia principal e deixa ao menos 20 ms de duração por linha.
                        val safeLines = normalizeEditorLineTiming(withInferredWordEnds)
                        pendingSave = com.tolete.player.data.LyricsExtractor.finalizeLyricsTimings(safeLines)
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(settingsAccentColor(appColors.accent))
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = "Salvar", tint = Color.Black)
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        track.title,
                        color = settingsTextColor(0.9f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                    Text(
                        track.artist,
                        color = settingsTextColor(0.55f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 20.dp, end = 8.dp, bottom = 4.dp)
                    )
                }
                val canUndo = historyPtr > 0
                val canRedo = historyPtr in 0 until historySize - 1
                IconButton(
                    onClick = { undoEdit() },
                    enabled = canUndo,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(settingsSurfaceColor(1f).copy(if (canUndo) 0.14f else 0.06f))
                        .border(1.dp, settingsDividerColor(1f).copy(if (canUndo) 0.25f else 0.10f), CircleShape)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Desfazer",
                        tint = settingsTextColor().copy(if (canUndo) 1f else 0.3f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = { redoEdit() },
                    enabled = canRedo,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(settingsSurfaceColor(1f).copy(if (canRedo) 0.14f else 0.06f))
                        .border(1.dp, settingsDividerColor(1f).copy(if (canRedo) 0.25f else 0.10f), CircleShape)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Refazer",
                        tint = settingsTextColor().copy(if (canRedo) 1f else 0.3f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (sourceWasTtml) {
                Text(
                    "Fonte TTML aberta para conversão. O original não será alterado; somente Salvar grava um .lrc.",
                    color = settingsAccentColor(appColors.accent),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 5.dp)
                )
            }

            // Offset global (modos Linhas e Palavras)
            if (editorMode != EditorMode.SIMPLE) {
                var offsetMs by remember { mutableStateOf("0") }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Offset (ms)", color = settingsTextColor(0.7f), fontSize = 13.sp)
                    BasicTextField(
                        value = offsetMs,
                        onValueChange = { v ->
                            if (v.isEmpty() || v == "-" || v.toLongOrNull() != null) offsetMs = v
                        },
                        modifier = Modifier
                            .width(72.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(settingsSurfaceColor(0.12f))
                            .border(1.dp, settingsDividerColor(0.25f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        textStyle = TextStyle(color = settingsTextColor(), fontSize = 14.sp),
                        singleLine = true,
                        cursorBrush = SolidColor(settingsAccentColor(appColors.accent))
                    )
                    IconButton(
                        onClick = {
                            val delta = offsetMs.toLongOrNull() ?: 0L
                            if (delta == 0L) return@IconButton
                            // Desloca começos E fins (linhas, palavras e traduções); -1 = sem tempo.
                            fun shift(time: Long) = if (time >= 0L) (time + delta).coerceAtLeast(0L) else time
                            fun shiftWords(words: List<EditableWord>) =
                                words.map { it.copy(timeMs = shift(it.timeMs), endMs = shift(it.endMs)) }
                            for (i in lines.indices) {
                                val el = lines[i]
                                lines[i] = el.copy(
                                    timeMs = shift(el.timeMs),
                                    endMs = shift(el.endMs),
                                    words = shiftWords(el.words),
                                    translationWords = shiftWords(el.translationWords)
                                )
                            }
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(settingsAccentColor(appColors.accent).copy(alpha = 0.85f))
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = "Aplicar offset", tint = Color.Black, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        if (editorMode == EditorMode.WORD)
                            "Aplica a linhas e palavras"
                        else
                            "Aplica a todas as linhas sincronizadas",
                        color = settingsTextColor(0.4f),
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            when (editorMode) {
                EditorMode.SIMPLE -> {
                // imePadding no Column + Column scrollável com padding generoso no fim
                // para conseguir ver e editar as últimas linhas com o teclado aberto.
                val simpleScroll = rememberScrollState()
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(0.20f), Color.White.copy(0.08f))
                            )
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(Color.White.copy(0.50f), Color.White.copy(0.12f))
                            ),
                            RoundedCornerShape(16.dp)
                        )
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(simpleScroll)
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                            .padding(bottom = 280.dp)
                    ) {
                        BasicTextField(
                            value = simpleText,
                            onValueChange = { simpleText = it },
                            modifier = Modifier.fillMaxWidth(),
                            onTextLayout = { simpleTextLayoutForGesture = it },
                            textStyle = TextStyle(color = settingsTextColor(), fontSize = 16.sp, lineHeight = 24.sp),
                            cursorBrush = SolidColor(settingsAccentColor(appColors.accent)),
                            decorationBox = { inner ->
                                Box(Modifier.fillMaxWidth()) {
                                    if (simpleText.isEmpty()) {
                                        Text(
                                            "Cole ou escreva a letra aqui…\nCada linha (Enter) vira uma caixa nas abas Linhas/Palavras.\nTimestamps são preservados ao trocar de aba.",
                                            color = settingsTextColor(0.35f),
                                            fontSize = 15.sp,
                                            lineHeight = 22.sp
                                        )
                                    }
                                    inner()
                                }
                            }
                        )
                    }
                }
                }

                EditorMode.LINE -> {
                LazyColumn(
                    state = lineListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(lines, key = { _, line -> line.id }) { index, line ->
                        LineBox(
                            line = line,
                            formatTime = ::formatTime,
                            timingWarning = editorTimingWarning(line, lines.take(index).lastOrNull { !it.isBackground && !it.isTranslation }),
                            onTextChange = { newText ->
                                if (newText.contains('\n') || newText.contains('\r')) {
                                    splitLineInput(index, newText)
                                    return@LineBox
                                }
                                val (cleanText, taggedWords) = decodeTaggedText(newText)
                                if (taggedWords.isNotEmpty()) {
                                    lines[index] = line.copy(
                                        text = cleanText,
                                        words = mergeWordAnnotations(taggedWords, line.words)
                                    )
                                } else {
                                    // Ao editar texto da linha, invalida palavras se o texto mudou bastante.
                                    val updated = line.copy(text = cleanText)
                                    val newParts = cleanText.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                                    lines[index] = when {
                                        line.words.isEmpty() -> updated
                                        // Comparação com as sílabas coladas (antes usava espaço e zerava as palavras
                                        // de qualquer linha com sílabas ao menor toque no texto).
                                        rebuildTextFromWords(line.words) == cleanText.trim() -> updated
                                        // Mesma quantidade de palavras (ex.: corrigir uma letra): mantém os tempos.
                                        line.words.none { it.isSyllable } && newParts.size == line.words.size ->
                                            updated.copy(words = line.words.mapIndexed { i, w -> w.copy(text = newParts[i]) })
                                        else -> updated.copy(words = emptyList())
                                    }
                                }
                            },
                            onLongPressWord = { charOffset ->
                                openWordAnimationFromText(index, line.text, charOffset)
                            },
                            onOpenStageEffect = {
                                stageEffectLineIndex = index
                            },
                            onOpenFx = {
                                val ensured = line.ensureWords()
                                lines[index] = ensured
                                val words = ensured.words
                                    .mapIndexed { i, w -> i to w.text }
                                    .filter { it.second.isNotBlank() }
                                if (words.isNotEmpty()) {
                                    fxWordPicker = FxWordPicker(
                                        lineIndex = index,
                                        isTranslation = false,
                                        words = words
                                    )
                                }
                            },
                            onPlayLine = {
                                if (line.timeMs >= 0) {
                                    cancelLinePreview()
                                    editorPlayer.seekTo(line.timeMs)
                                    reanchorEditorPosition(line.timeMs)
                                    if (!previewIsPlaying) editorPlayer.play()
                                }
                            },
                            onLongPlayLine = { previewLine(index) },
                            onSync = {
                                val t = captureSyncPositionMs()
                                lines[index] = line.copy(timeMs = t)
                                val info = lineListState.layoutInfo
                                info.visibleItemsInfo.firstOrNull { it.index == index }?.let { item ->
                                    autoScrollIfAtBottom(
                                        lineListState,
                                        item.offset.toFloat(),
                                        item.size.toFloat() + autoScrollGapPx,
                                        info.viewportStartOffset.toFloat(),
                                        info.viewportEndOffset.toFloat()
                                    )
                                }
                            },
                            onLongSync = {
                                manualTimeTarget = ManualTimeTarget(lineIndex = index)
                                manualTimeMs = if (line.timeMs >= 0) line.timeMs else captureSyncPositionMs()
                            },
                            onToggleBackground = {
                                lines[index] = line.copy(isBackground = !line.isBackground)
                            },
                            onDelete = {
                                if (lines.size > 1) lines.removeAt(index)
                                else lines[index] = line.copy(
                                    timeMs = -1L,
                                    text = "",
                                    words = emptyList(),
                                    isTranslation = false,
                                    isBackground = false,
                                    translationText = "",
                                    translationWords = emptyList()
                                )
                            },
                            accent = settingsAccentColor(appColors.accent)
                        )
                    }
                    item {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.White.copy(0.18f), Color.White.copy(0.08f))
                                    )
                                )
                                .border(
                                    1.dp,
                                    Brush.verticalGradient(
                                        listOf(Color.White.copy(0.45f), Color.White.copy(0.12f))
                                    ),
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    lines.add(EditableLine(timeMs = -1L, text = ""))
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = settingsTextColor(0.75f))
                            Spacer(Modifier.width(8.dp))
                            Text("Adicionar linha", color = settingsTextColor(0.75f), fontSize = 14.sp)
                        }
                    }
                }
                } // EditorMode.LINE

                EditorMode.WORD -> {
                LazyColumn(
                    state = wordListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onGloballyPositioned { wordListCoords[0] = it },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(lines, key = { _, line -> "w-${line.id}" }) { index, line ->
                        val displayLine = if (line.words.isEmpty() && line.text.isNotBlank()) {
                            line.ensureWords()
                        } else line
                        // Materializa palavras na primeira composição da aba
                        LaunchedEffect(line.id) {
                            if (lines[index].words.isEmpty() && lines[index].text.isNotBlank()) {
                                lines[index] = lines[index].ensureWords()
                            }
                        }
                        WordLineBox(
                            line = displayLine,
                            formatTime = ::formatTime,
                            timingWarning = editorTimingWarning(displayLine, lines.take(index).lastOrNull { !it.isBackground && !it.isTranslation }),
                            onPlayLine = {
                                val time = lines[index].timeMs
                                if (time >= 0) {
                                    cancelLinePreview()
                                    editorPlayer.seekTo(time)
                                    reanchorEditorPosition(time)
                                    editorPlayer.play()
                                }
                            },
                            onLongPlayLine = { previewLine(index) },
                            onLineSync = { coords ->
                                val t = captureSyncPositionMs()
                                lines[index] = lines[index].copy(timeMs = t)
                                autoScrollWordList(coords)
                            },
                            onLongLineSync = {
                                manualTimeTarget = ManualTimeTarget(lineIndex = index)
                                manualTimeMs = if (lines[index].timeMs >= 0) lines[index].timeMs else captureSyncPositionMs()
                            },
                            onWordSync = { wordIndex, coords ->
                                val t = captureSyncPositionMs()
                                val el = lines[index].ensureWords()
                                val newWords = el.words.toMutableList()
                                if (wordIndex in newWords.indices) {
                                    newWords[wordIndex] = newWords[wordIndex].copy(timeMs = t)
                                    val adjusted = el.copy(words = newWords).rebuildTextFromWords().autoAdjustLineTime()
                                    val firstWordShouldSetLine = wordIndex == 0 &&
                                        (el.timeMs < 0L || el.timeMs > t)
                                    lines[index] = if (firstWordShouldSetLine) adjusted.copy(timeMs = t) else adjusted
                                    // Auto-scroll quando a palavra sincronizada está no fim da tela
                                    autoScrollWordList(coords)
                                }
                            },
                            onLongWordSync = { wordIndex ->
                                val el = lines[index].ensureWords()
                                val t = el.words.getOrNull(wordIndex)?.timeMs ?: -1L
                                manualTimeTarget = ManualTimeTarget(lineIndex = index, wordIndex = wordIndex)
                                manualTimeMs = if (t >= 0) t else captureSyncPositionMs()
                            },
                            onWordEndSync = { wordIndex ->
                                val t = captureSyncPositionMs()
                                val el = lines[index].ensureWords()
                                val newWords = el.words.toMutableList()
                                if (wordIndex in newWords.indices) {
                                    val word = newWords[wordIndex]
                                    val minStart = word.timeMs.takeIf { it >= 0L }
                                        ?: el.timeMs.takeIf { it >= 0L }
                                    val end = if (minStart != null) t.coerceAtLeast(minStart + 1L)
                                    else t.coerceAtLeast(1L)
                                    newWords[wordIndex] = word.copy(endMs = end)
                                    lines[index] = el.copy(words = newWords)
                                }
                            },
                            onLongWordEndSync = { wordIndex ->
                                val el = lines[index].ensureWords()
                                val end = el.words.getOrNull(wordIndex)?.endMs ?: -1L
                                manualTimeTarget = ManualTimeTarget(
                                    lineIndex = index,
                                    wordIndex = wordIndex,
                                    isEnd = true
                                )
                                manualTimeMs = if (end >= 0L) end else captureSyncPositionMs()
                            },
                            onOpenAnimationMenu = { wordIndex ->
                                animationTarget = AnimationTarget(lineIndex = index, wordIndex = wordIndex)
                            },
                            onOpenStageEffect = {
                                stageEffectLineIndex = index
                            },
                            onWordTextChange = { wordIndex, newText ->
                                val el = lines[index].ensureWords()
                                val newWords = el.words.toMutableList()
                                if (wordIndex in newWords.indices) {
                                    val parts = if (newText.contains(' ') || newText.contains('\n')) {
                                        newText.split(Regex("\\s+")).filter { it.isNotEmpty() }
                                    } else emptyList()
                                    if (parts.size >= 2) {
                                        val base = newWords[wordIndex]
                                        newWords[wordIndex] = base.copy(text = parts[0])
                                        val extras = parts.drop(1).map {
                                            EditableWord(timeMs = -1L, text = it, isSyllable = true)
                                        }
                                        newWords.addAll(wordIndex + 1, extras)
                                    } else {
                                        newWords[wordIndex] = newWords[wordIndex].copy(text = newText)
                                    }
                                    lines[index] = el.copy(words = newWords).rebuildTextFromWords()
                                }
                            },
                            onToggleSyllable = { wordIndex ->
                                val el = lines[index].ensureWords()
                                val newWords = el.words.toMutableList()
                                if (wordIndex in newWords.indices && wordIndex > 0) {
                                    val w = newWords[wordIndex]
                                    newWords[wordIndex] = w.copy(isSyllable = !w.isSyllable)
                                    lines[index] = el.copy(words = newWords).rebuildTextFromWords()
                                }
                            },
                            onToggleBackground = {
                                lines[index] = lines[index].copy(isBackground = !lines[index].isBackground)
                            },
                            onAddWord = {
                                val el = lines[index].ensureWords()
                                lines[index] = el.copy(
                                    words = el.words + EditableWord(text = "")
                                ).rebuildTextFromWords()
                            },
                            onDeleteWord = { wordIndex ->
                                val el = lines[index].ensureWords()
                                if (el.words.size <= 1) {
                                    if (lines.size > 1) lines.removeAt(index)
                                    else lines[index] = EditableLine(timeMs = -1L, text = "")
                                } else {
                                    val newWords = el.words.toMutableList().also { it.removeAt(wordIndex) }
                                    lines[index] = el.copy(words = newWords).rebuildTextFromWords()
                                }
                            },
                            onDeleteLine = {
                                if (lines.size > 1) lines.removeAt(index)
                                else lines[index] = EditableLine(timeMs = -1L, text = "")
                            },
                            accent = settingsAccentColor(appColors.accent)
                        )
                    }
                    item {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.White.copy(0.18f), Color.White.copy(0.08f))
                                    )
                                )
                                .border(
                                    1.dp,
                                    Brush.verticalGradient(
                                        listOf(Color.White.copy(0.45f), Color.White.copy(0.12f))
                                    ),
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    lines.add(EditableLine(timeMs = -1L, text = "nova linha").ensureWords())
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = settingsTextColor(0.75f))
                            Spacer(Modifier.width(8.dp))
                            Text("Adicionar linha", color = settingsTextColor(0.75f), fontSize = 14.sp)
                        }
                    }
                }
                } // EditorMode.WORD

                EditorMode.TRANSLATION -> {
                    // Cada linha principal com caixa de tradução abaixo
                    LazyColumn(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(lines, key = { _, l -> l.id }) { index, line ->
                            var translationLayout by remember(line.id) { mutableStateOf<TextLayoutResult?>(null) }
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.White.copy(0.22f), Color.White.copy(0.08f))
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        Brush.verticalGradient(
                                            listOf(Color.White.copy(0.55f), Color.White.copy(0.12f))
                                        ),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .padding(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        line.text.ifBlank { "(linha vazia)" },
                                        color = settingsTextColor(0.9f),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            if (line.timeMs >= 0) {
                                                editorPlayer.seekTo(line.timeMs)
                                                reanchorEditorPosition(line.timeMs)
                                                if (!previewIsPlaying) editorPlayer.play()
                                            }
                                        },
                                        enabled = line.timeMs >= 0,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.PlayArrow,
                                            contentDescription = "Reproduzir a partir desta linha",
                                            tint = if (line.timeMs >= 0) settingsAccentColor(appColors.accent) else settingsTextColor(0.25f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "Tradução",
                                        color = settingsAccentColor(appColors.accent).copy(0.85f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val hasTrFx = line.translationWords.any { it.animation != LyricAnimation.NONE }
                                    Text(
                                        if (hasTrFx) "FX·" else "FX",
                                        color = if (hasTrFx) Color.Black else settingsAccentColor(appColors.accent),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (hasTrFx) settingsAccentColor(appColors.accent) else settingsAccentColor(appColors.accent).copy(0.18f)
                                            )
                                            .clickable {
                                                val baseWords = line.translationWords.ifEmpty {
                                                    line.translationText.trim().split(Regex("\\s+"))
                                                        .filter { it.isNotEmpty() }
                                                        .map { EditableWord(text = it) }
                                                }
                                                if (baseWords.isNotEmpty()) {
                                                    lines[index] = line.copy(translationWords = baseWords)
                                                    fxWordPicker = FxWordPicker(
                                                        lineIndex = index,
                                                        isTranslation = true,
                                                        words = baseWords.mapIndexed { i, w -> i to w.text }
                                                            .filter { it.second.isNotBlank() }
                                                    )
                                                }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                BasicTextField(
                                    value = wordsWithMarkers(line.translationWords, line.translationText),
                                    onValueChange = { tr ->
                                        val (cleanText, taggedWords) = decodeTaggedText(tr)
                                        lines[index] = if (taggedWords.isNotEmpty()) {
                                            // Texto limpo + efeitos nas palavras (marcadores só na exibição)
                                            line.copy(
                                                translationText = cleanText,
                                                translationWords = mergeWordAnnotations(taggedWords, line.translationWords)
                                            )
                                        } else line.copy(translationText = tr, translationWords = emptyList())
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(settingsSurfaceColor(0.08f))
                                        .border(1.dp, settingsDividerColor(0.15f), RoundedCornerShape(12.dp))
                                        .padding(10.dp),
                                    onTextLayout = { translationLayout = it },
                                    textStyle = TextStyle(color = settingsTextColor(0.92f), fontSize = 14.sp),
                                    cursorBrush = SolidColor(settingsAccentColor(appColors.accent)),
                                    decorationBox = { inner ->
                                        if (line.translationText.isEmpty()) {
                                            Text(
                                                "Escreva a tradução… (use FX para efeitos)",
                                                color = settingsTextColor(0.35f),
                                                fontSize = 14.sp
                                            )
                                        }
                                        inner()
                                    }
                                )
                            }
                        }
                    }
                } // EditorMode.TRANSLATION
            } // when

            if (showSpeedDialog) {
                AppAlertDialog(
                    onDismissRequest = { showSpeedDialog = false },
                    title = { Text("Velocidade de reprodução") },
                    text = {
                        Column {
                            Text(
                                "${(speedDraft * 100f).toInt()}%",
                                color = settingsAccentColor(appColors.accent),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            GlassSlider(
                                value = speedDraft,
                                onValueChange = { speedDraft = it.coerceIn(0.25f, 1f) },
                                valueRange = 0.25f..1f,
                                steps = 14,
                                thumbColor = settingsAccentColor(appColors.accent),
                                activeTrackColor = settingsAccentColor(appColors.accent)
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            applySpeed(speedDraft)
                            showSpeedDialog = false
                        }) { Text("Aplicar") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showSpeedDialog = false }) { Text("Cancelar") }
                    }
                )
            }

            // Diálogo de tempo manual (long-press no relógio)
            if (manualTimeTarget != null) {
                val target = manualTimeTarget!!
                val lineIdx = target.lineIndex
                val wordIdx = target.wordIndex
                AppAlertDialog(
                    onDismissRequest = { manualTimeTarget = null },
                    title = {
                        Text(
                            when {
                                wordIdx == null -> "Tempo da linha"
                                target.isEnd -> "Fim da palavra"
                                else -> "Tempo da palavra"
                            },
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    text = {
                        // Entrada textual mm:ss.mmm.
                        // Importante: NÃO usar manualTimeMs como chave do remember — isso recria o
                        // estado a cada parse parcial e faz os dígitos "reaparecerem"/serem substituídos.
                        var timeText by remember(manualTimeTarget) {
                            mutableStateOf(formatTime(manualTimeMs))
                        }
                        Column {
                            Text(
                                "Formato: mm:ss.mmm  (ex. 0:09.630)",
                                color = MaterialTheme.colorScheme.onSurface.copy(0.55f),
                                fontSize = 12.sp,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            BasicTextField(
                                value = timeText,
                                onValueChange = { input ->
                                    // Só números, dois-pontos e ponto (teclado numérico + filtro)
                                    val filtered = input.filter { it.isDigit() || it == ':' || it == '.' }
                                    timeText = filtered
                                    parseTimeToMs(filtered)?.let { manualTimeMs = it }
                                },
                                singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                                ),
                                textStyle = TextStyle(
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.onSurface.copy(0.08f))
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(0.5f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    manualTimeMs = captureEditorPositionMs()
                                    timeText = formatTime(manualTimeMs)
                                }) {
                                    Text("Agora", color = MaterialTheme.colorScheme.primary)
                                }
                                TextButton(onClick = {
                                    manualTimeMs = (manualTimeMs - 100).coerceAtLeast(0L)
                                    timeText = formatTime(manualTimeMs)
                                }) {
                                    Text("-0.1s", color = MaterialTheme.colorScheme.onSurface)
                                }
                                TextButton(onClick = {
                                    manualTimeMs += 100
                                    timeText = formatTime(manualTimeMs)
                                }) {
                                    Text("+0.1s", color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val el = lines[lineIdx]
                            if (wordIdx == null) {
                                lines[lineIdx] = el.copy(timeMs = manualTimeMs)
                            } else {
                                val ensured = el.ensureWords()
                                val nw = ensured.words.toMutableList()
                                if (wordIdx in nw.indices) {
                                    if (target.isEnd) {
                                        val word = nw[wordIdx]
                                        val minStart = word.timeMs.takeIf { it >= 0L }
                                            ?: ensured.timeMs.takeIf { it >= 0L }
                                        val end = if (minStart != null) manualTimeMs.coerceAtLeast(minStart + 1L)
                                        else manualTimeMs.coerceAtLeast(0L)
                                        nw[wordIdx] = word.copy(endMs = end)
                                        lines[lineIdx] = ensured.copy(words = nw)
                                    } else {
                                        nw[wordIdx] = nw[wordIdx].copy(timeMs = manualTimeMs)
                                        val adjusted = ensured.copy(words = nw).rebuildTextFromWords().autoAdjustLineTime()
                                        val shouldSetLine = wordIdx == 0 &&
                                            (el.timeMs < 0L || el.timeMs > manualTimeMs)
                                        lines[lineIdx] = if (shouldSetLine) adjusted.copy(timeMs = manualTimeMs) else adjusted
                                    }
                                }
                            }
                            manualTimeTarget = null
                        }) { Text("Aplicar", color = MaterialTheme.colorScheme.primary) }
                    },
                    dismissButton = {
                        TextButton(onClick = { manualTimeTarget = null }) {
                            Text("Cancelar", color = MaterialTheme.colorScheme.onSurface.copy(0.7f))
                        }
                    })
            }

            // Miniplayer: -10s / play / +10s
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(0.16f), Color.Black.copy(0.55f))
                        )
                    )
                    .border(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(Color.White.copy(0.35f), Color.White.copy(0.06f))
                        ),
                        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // `position` é lido DENTRO destes composables (via lambda): o quadro a quadro do timer só
                // recompõe o slider e o relógio, não a tela inteira do editor.
                EditorSeekSlider(
                    positionProvider = { position },
                    duration = duration,
                    accent = settingsAccentColor(appColors.accent),
                    onSeek = { target ->
                        editorPlayer.seekTo(target)
                        reanchorEditorPosition(target)
                    }
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LiveEditorClock(editorPlayer, previewIsPlaying) { position }
                    Text(formatTime(duration), fontSize = 11.sp, color = settingsTextColor(0.6f))
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (editorMode != EditorMode.SIMPLE) {
                        TextButton(
                            onClick = {
                                speedDraft = playbackSpeed
                                showSpeedDialog = true
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (playbackSpeed != 1f) settingsAccentColor(appColors.accent).copy(0.18f) else settingsSurfaceColor(0.10f))
                                .border(1.dp, settingsDividerColor(0.22f), RoundedCornerShape(50))
                        ) {
                            Text(
                                "${(playbackSpeed * 100f).toInt()}%",
                                color = if (playbackSpeed != 1f) settingsAccentColor(appColors.accent) else settingsTextColor(),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    IconButton(onClick = { seekBy(-10_000L) }) {
                        Icon(
                            Icons.Rounded.Replay10,
                            contentDescription = "-10 segundos",
                            tint = settingsTextColor(),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            if (previewIsPlaying) editorPlayer.pause() else {
                                if (editorPlayer.playbackState == Player.STATE_ENDED) {
                                    editorPlayer.seekTo(0L)
                                    reanchorEditorPosition(0L)
                                }
                                editorPlayer.play()
                            }
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(settingsAccentColor(appColors.accent))
                    ) {
                        Icon(
                            if (previewIsPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    IconButton(onClick = { seekBy(10_000L) }) {
                        Icon(
                            Icons.Rounded.Forward10,
                            contentDescription = "+10 segundos",
                            tint = settingsTextColor(),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    if (editorMode != EditorMode.SIMPLE) {
                        Spacer(Modifier.width(6.dp))
                        TextButton(
                            onClick = { applySpeed(1f) },
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(settingsSurfaceColor(0.10f))
                                .border(1.dp, settingsDividerColor(0.22f), RoundedCornerShape(50))
                        ) {
                            Text(
                                "1x",
                                color = if (playbackSpeed != 1f) settingsAccentColor(appColors.accent) else settingsTextColor(0.6f),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        // Passo 1: escolher palavra (Linhas / Tradução via botão FX)
        if (fxWordPicker != null) {
            val picker = fxWordPicker!!
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { fxWordPicker = null }
            ) {
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF2A2A32), Color(0xFF16161C))
                            )
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(Color.White.copy(0.28f), Color.White.copy(0.06f))
                            ),
                            RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { /* consome */ }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .padding(bottom = 10.dp)
                ) {
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(settingsSurfaceColor(0.28f))
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (picker.isTranslation) "Palavra da tradução" else "Palavra da linha",
                        color = settingsTextColor(),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Escolha em qual palavra aplicar o efeito",
                        color = settingsTextColor(0.45f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                    )
                    picker.words.chunked(3).forEach { row ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { (wordIndex, wordText) ->
                                Text(
                                    wordText,
                                    color = settingsTextColor(),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(settingsAccentColor(appColors.accent).copy(0.16f))
                                        .border(1.dp, settingsAccentColor(appColors.accent).copy(0.4f), RoundedCornerShape(12.dp))
                                        .clickable {
                                            animationTarget = AnimationTarget(
                                                lineIndex = picker.lineIndex,
                                                wordIndex = wordIndex,
                                                isTranslation = picker.isTranslation
                                            )
                                            fxWordPicker = null
                                        }
                                        .padding(horizontal = 10.dp, vertical = 12.dp)
                                )
                            }
                            repeat(3 - row.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    TextButton(
                        onClick = { fxWordPicker = null },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Cancelar", color = settingsTextColor(0.65f))
                    }
                }
            }
        }

        // Passo 2b (tradução): sincronizar com palavra animada da letra (des1, des2…)
        if (fxSyncPicker != null) {
            val sync = fxSyncPicker!!
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { fxSyncPicker = null }
            ) {
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF2A2A32), Color(0xFF16161C))
                            )
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(Color.White.copy(0.28f), Color.White.copy(0.06f))
                            ),
                            RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .padding(bottom = 10.dp)
                ) {
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(settingsSurfaceColor(0.28f))
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Sincronizar com a letra",
                        color = settingsTextColor(),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "A animação da tradução dispara no mesmo tempo da palavra escolhida",
                        color = settingsTextColor(0.45f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                    )
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        sync.anchors.forEach { anchor ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(settingsAccentColor(appColors.accent).copy(0.14f))
                                    .border(1.dp, settingsAccentColor(appColors.accent).copy(0.4f), RoundedCornerShape(12.dp))
                                    .clickable {
                                        applyAnimation(sync.target, sync.animation, syncTimeMs = anchor.timeMs)
                                        fxSyncPicker = null
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    anchor.label,
                                    color = settingsAccentColor(appColors.accent),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(settingsAccentColor(appColors.accent).copy(0.2f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    anchor.wordText,
                                    color = settingsTextColor(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    if (anchor.timeMs >= 0L) formatTime(anchor.timeMs) else "—",
                                    color = settingsTextColor(0.45f),
                                    fontSize = 12.sp
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        // Opção sem sync
                        Text(
                            "Sem sincronizar",
                            color = settingsTextColor(0.7f),
                            fontSize = 13.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(settingsSurfaceColor(0.06f))
                                .clickable {
                                    applyAnimation(sync.target, sync.animation)
                                    fxSyncPicker = null
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                    TextButton(
                        onClick = { fxSyncPicker = null },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Cancelar", color = settingsTextColor(0.65f))
                    }
                }
            }
        }

        // Passo 2: escolher efeito
        // Painel inferior com chips grandes — mais fácil de tocar do que AlertDialog.
        if (animationTarget != null) {
            val target = animationTarget!!
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { animationTarget = null }
            ) {
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF2A2A32), Color(0xFF16161C))
                            )
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(Color.White.copy(0.28f), Color.White.copy(0.06f))
                            ),
                            RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { /* consome clique para não fechar */ }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .padding(bottom = 10.dp)
                ) {
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(settingsSurfaceColor(0.28f))
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Efeito da palavra",
                        color = settingsTextColor(),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "O marcador é colocado sempre após a palavra/sílaba. Segure um efeito para pré-visualizar.",
                        color = settingsTextColor(0.45f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                    )
                    val fxPreviewText = remember(animationTarget) {
                        val li = target.lineIndex
                        val wi = target.wordIndex
                        val raw: String? = when {
                            li != null && wi != null -> {
                                val ln = lines.getOrNull(li)
                                (if (target.isTranslation) ln?.translationWords else ln?.words)?.getOrNull(wi)?.text
                            }
                            target.simpleStart != null && target.simpleEnd != null -> {
                                val a = target.simpleStart.coerceIn(0, simpleText.length)
                                val b = target.simpleEnd.coerceIn(a, simpleText.length)
                                simpleText.substring(a, b)
                            }
                            else -> null
                        }
                        raw?.replace(Regex("\\{[^}]*\\}"), "")?.trim()?.takeIf { it.isNotEmpty() } ?: "Exemplo"
                    }
                    val options = listOf(
                        Triple(LyricAnimation.GLO, "Piscar", "{glo}"),
                        Triple(LyricAnimation.POP, "Agitar", "{pop}"),
                        Triple(LyricAnimation.DES, "Destacar", "{des}"),
                        Triple(LyricAnimation.DED, "Sumir", "{ded}"),
                        Triple(LyricAnimation.ECO, "Eco", "{eco}"),
                        Triple(LyricAnimation.ZOU, "Zoom out", "{zou}"),
                        Triple(LyricAnimation.ZIN, "Zoom in", "{zin}"),
                        Triple(LyricAnimation.SLI, "Deslizar", "{sli}"),
                        Triple(LyricAnimation.TYP, "Digitar", "{typ}"),
                        Triple(LyricAnimation.FLA, "Flash", "{fla}"),
                        Triple(LyricAnimation.VIB, "Tremor", "{vib}"),
                        Triple(LyricAnimation.RNB, "Arco-íris", "{rnb}"),
                        Triple(LyricAnimation.FRZ, "Congelar", "{frz}"),
                        Triple(LyricAnimation.SHD, "Sombra", "{shd}"),
                        Triple(LyricAnimation.WAV, "Onda", "{wav}"),
                        Triple(LyricAnimation.STT, "Esticar vertical", "{stt}"),
                        Triple(LyricAnimation.SQH, "Esticar horizontal", "{sqh}"),
                        Triple(LyricAnimation.ALT, "Alternar esticar", "{alt}"),
                        Triple(LyricAnimation.BLE, "Sangrar", "{ble}"),
                        Triple(LyricAnimation.BUR, "Queimar", "{bur}"),
                        Triple(LyricAnimation.FAL, "Queda", "{fal}"),
                        Triple(LyricAnimation.ASC, "Ascensão", "{asc}"),
                        Triple(LyricAnimation.CRC, "Quebrar", "{crc}"),
                        Triple(LyricAnimation.DIV, "Ascensão divina", "{div}"),
                        Triple(LyricAnimation.BUG, "Glitch", "{bug}"),
                        Triple(LyricAnimation.WAT, "Água", "{wat}"),
                        Triple(LyricAnimation.LOV, "Corações flutuantes", "{lov}"),
                        Triple(LyricAnimation.BURST, "Explosão", "{bst}"),
                        Triple(LyricAnimation.MELT, "Derreter", "{mlt}"),
                        Triple(LyricAnimation.BALLOON, "Balão", "{bal}"),
                        Triple(LyricAnimation.NONE, "Remover", "—")
                    )
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        options.chunked(2).forEach { row ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { (anim, title, tag) ->
                                    Row(
                                        Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (anim == LyricAnimation.NONE) settingsSurfaceColor(0.06f)
                                                else settingsAccentColor(appColors.accent).copy(0.16f)
                                            )
                                            .border(
                                                1.dp,
                                                if (anim == LyricAnimation.NONE) settingsDividerColor(0.12f)
                                                else settingsAccentColor(appColors.accent).copy(0.45f),
                                                RoundedCornerShape(14.dp)
                                            )
                                            .combinedClickable(
                                                onClick = {
                                                    // Tradução: se a letra tem palavras com efeito, pede sincronização de tempo
                                                    if (target.isTranslation && target.lineIndex != null) {
                                                        val li = target.lineIndex
                                                        val mainLine = lines.getOrNull(li)
                                                        val anchors = mainLine?.let { mainAnimatedAnchors(it) }.orEmpty()
                                                        if (anchors.isNotEmpty()) {
                                                            fxSyncPicker = FxSyncPicker(
                                                                target = target,
                                                                animation = anim,
                                                                anchors = anchors
                                                            )
                                                            animationTarget = null
                                                            return@combinedClickable
                                                        }
                                                    }
                                                    applyAnimation(target, anim)
                                                    animationTarget = null
                                                },
                                                onLongClick = {
                                                    if (anim != LyricAnimation.NONE) {
                                                        fxHoldPreview = anim to fxPreviewText
                                                    }
                                                }
                                            )
                                            .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                title,
                                                color = settingsTextColor(),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                tag,
                                                color = if (anim == LyricAnimation.NONE) settingsTextColor(0.35f)
                                                else settingsAccentColor(appColors.accent),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        }
                                    }
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                    TextButton(
                        onClick = { animationTarget = null },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Cancelar", color = settingsTextColor(0.65f))
                    }
                }
            }
        }

        // Escolher efeito de linha (tela cheia)
        val stageIdx = stageEffectLineIndex
        if (stageIdx != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { stageEffectLineIndex = null }
            ) {
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF2A2A32), Color(0xFF16161C)))
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { /* consome */ }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .padding(bottom = 10.dp)
                ) {
                    Text(
                        "Efeito de linha (tela cheia)",
                        color = settingsTextColor(),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Substitui o texto da linha no Now Playing / letras expressivas.",
                        color = settingsTextColor(0.45f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                    )
                    val stageOptions = listOf(
                        Triple(LyricStageEffect.FIREWORKS, "Fogos", "{fwk}"),
                        Triple(LyricStageEffect.FIRE, "Fogo", "{fir}"),
                        Triple(LyricStageEffect.TRAILS, "Rastros de luz", "{trl}"),
                        Triple(LyricStageEffect.SPARKS, "Faíscas", "{spk}"),
                        Triple(LyricStageEffect.RAIN, "Chuva", "{rai}"),
                        Triple(LyricStageEffect.SNOW, "Neve", "{sno}"),
                        Triple(LyricStageEffect.PETALS, "Pétalas ao vento", "{pet}"),
                        Triple(LyricStageEffect.CRACKED, "Tela quebrada", "{brk}"),
                        Triple(LyricStageEffect.CELESTIAL, "Celestial", "{ceu}"),
                        Triple(LyricStageEffect.GLITCH, "Glitch", "{glc}"),
                        Triple(LyricStageEffect.BROKEN_GLITCH, "Tela quebrada + glitch", "{bkg}"),
                        Triple(LyricStageEffect.DANDELION, "Dentes-de-leão", "{dnd}"),
                        Triple(LyricStageEffect.MIX, "Mix aleatório", "{mix}"),
                        Triple(LyricStageEffect.NONE, "Remover", "—")
                    )
                    stageOptions.chunked(2).forEach { row ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { (fx, title, tag) ->
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (fx == LyricStageEffect.NONE) settingsSurfaceColor(0.06f)
                                            else settingsAccentColor(appColors.accent).copy(0.16f)
                                        )
                                        .border(
                                            1.dp,
                                            if (fx == LyricStageEffect.NONE) settingsDividerColor(0.12f)
                                            else settingsAccentColor(appColors.accent).copy(0.45f),
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            if (stageIdx in lines.indices) {
                                                lines[stageIdx] = lines[stageIdx].copy(stageEffect = fx)
                                            }
                                            stageEffectLineIndex = null
                                        }
                                        .padding(12.dp)
                                ) {
                                    Text(title, color = settingsTextColor(), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text(
                                        tag,
                                        color = if (fx == LyricStageEffect.NONE) settingsTextColor(0.35f) else settingsAccentColor(appColors.accent),
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    TextButton(
                        onClick = { stageEffectLineIndex = null },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Cancelar", color = settingsTextColor(0.65f))
                    }
                }
            }
        }

        // Pré-visualização em tela cheia ao segurar um efeito (duração configurável)
        val hold = fxHoldPreview
        if (hold != null) {
            val (holdAnim, holdText) = hold
            val previewMs = editorContext
                .getSharedPreferences("tolete", android.content.Context.MODE_PRIVATE)
                .getLong("lyrics_editor_fx_preview_ms", 5_000L)
                .coerceIn(1_000L, 15_000L)
            LaunchedEffect(holdAnim, holdText, previewMs) {
                kotlinx.coroutines.delay(previewMs)
                fxHoldPreview = null
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { fxHoldPreview = null },
                contentAlignment = Alignment.Center
            ) {
                LyricFxPreview(
                    animation = holdAnim,
                    sampleText = holdText,
                    primary = settingsTextColor(),
                    secondary = settingsTextColor(alpha = 0.55f),
                    fontSize = 36.sp
                )
            }
        }

        if (linePreviewIndex != null) {
            val lineSnapshot = lines.toList()
            val previewLyrics = remember(lineSnapshot) {
                lineSnapshot.flatMapIndexed { editableIndex, editable ->
                    val previewLineTime = if (editableIndex == linePreviewIndex && editable.timeMs < 0L) {
                        editable.words.firstOrNull { it.timeMs >= 0L }?.timeMs ?: editable.timeMs
                    } else editable.timeMs
                    val words = editable.words.filter { it.text.isNotBlank() }.map { word ->
                        LyricWord(
                            timeMs = word.timeMs,
                            text = word.text,
                            endMs = word.endMs,
                            isSyllable = word.isSyllable,
                            animation = word.animation
                        )
                    }
                    val mainLine = LyricLine(
                        timeMs = previewLineTime,
                        text = editable.text,
                        words = words,
                        endMs = editable.endMs,
                        agent = editable.agent,
                        isBackground = editable.isBackground,
                        isTranslation = editable.isTranslation,
                        stageEffect = editable.stageEffect
                    )
                    buildList {
                        add(mainLine)
                        if (!editable.isTranslation &&
                            (editable.translationText.isNotBlank() || editable.translationWords.any { it.text.isNotBlank() })
                        ) {
                            add(
                                LyricLine(
                                    timeMs = previewLineTime,
                                    text = editable.translationText,
                                    words = editable.translationWords.filter { it.text.isNotBlank() }.map { word ->
                                        LyricWord(
                                            timeMs = word.timeMs,
                                            text = word.text,
                                            endMs = word.endMs,
                                            isSyllable = word.isSyllable,
                                            animation = word.animation
                                        )
                                    },
                                    endMs = editable.endMs,
                                    isTranslation = true
                                )
                            )
                        }
                    }
                }.sortedBy { it.timeMs.takeIf { time -> time >= 0L } ?: Long.MAX_VALUE }
            }
            FullscreenLyrics(
                track = track,
                lyrics = previewLyrics,
                position = position,
                lyricsFont = null,
                fontSizeSp = 22f,
                primaryColor = settingsTextColor(),
                secondaryColor = settingsTextColor(alpha = 0.40f),
                lineEndGraceMs = 0L,
                onSeek = { target ->
                    editorPlayer.seekTo(target)
                    reanchorEditorPosition(target)
                },
                onClose = { cancelLinePreview(pause = true) },
                fullScreenIdle = true
            )
        }

    }

}

@Composable
private fun ModeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = Color(0xFF4ADE80)
) {
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (selected) Modifier
                    .background(Color.Transparent)
                    .border(1.5.dp, accent, RoundedCornerShape(12.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) accent else settingsTextColor(0.45f),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 12.sp
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LineBox(
    line: EditableLine,
    formatTime: (Long) -> String,
    onTextChange: (String) -> Unit,
    onLongPressWord: (Int) -> Unit,
    onOpenFx: () -> Unit,
    /** Efeito de linha inteira ({fwk} {fir} {trl} {spk} {mix}). */
    onOpenStageEffect: () -> Unit = {},
    onPlayLine: () -> Unit,
    onLongPlayLine: () -> Unit = {},
    onSync: () -> Unit,
    onLongSync: () -> Unit = {},
    onToggleBackground: () -> Unit,
    onDelete: () -> Unit,
    accent: Color,
    timingWarning: Int = 0
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color.White.copy(0.22f), Color.White.copy(0.08f))
                )
            )
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(Color.White.copy(0.55f), Color.White.copy(0.12f))
                ),
                RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        var textLayout by remember(line.id) { mutableStateOf<TextLayoutResult?>(null) }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(timestampGlassTint(accent, timingWarning))
                .combinedClickable(onClick = onSync, onLongClick = onLongSync)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Icon(
                Icons.Rounded.AccessTime,
                contentDescription = "Sincronizar com o player",
                tint = warningTint(timingWarning, accent).takeIf { timingWarning != 0 } ?: if (line.timeMs >= 0) accent else settingsTextColor(0.55f),
                modifier = Modifier.size(20.dp)
            )
            TimestampLabel(
                formatTime(line.timeMs) + if (timingWarning != 0) "  ⚠" else "",
                fontSize = 11.sp,
                color = if (timingWarning != 0) timestampLabelColor(accent, timingWarning) else settingsTextColor(0.92f)
            )
        }
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .combinedClickable(
                    enabled = line.timeMs >= 0,
                    onClick = onPlayLine,
                    onLongClick = onLongPlayLine
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.PlayArrow,
                contentDescription = "Tocar: clique; segure para pré-escutar esta linha",
                tint = if (line.timeMs >= 0) accent else settingsTextColor(0.25f),
                modifier = Modifier.size(20.dp)
            )
        }
        Box(
            Modifier
                .padding(horizontal = 8.dp)
                .width(1.dp)
                .height(28.dp)
                .background(settingsSurfaceColor(0.2f))
        )
        BasicTextField(
            value = line.text,
            onValueChange = onTextChange,
            modifier = Modifier.weight(1f),
            onTextLayout = { textLayout = it },
            textStyle = TextStyle(color = settingsTextColor(), fontSize = 15.sp),
            cursorBrush = SolidColor(accent),
            singleLine = false,
            decorationBox = { inner ->
                if (line.text.isEmpty()) {
                    Text("Linha de letra…", color = settingsTextColor(0.35f), fontSize = 15.sp)
                }
                inner()
            }
        )
        Text(
            text = "BG",
            color = if (line.isBackground) Color.Black else settingsTextColor(0.65f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (line.isBackground) accent else settingsSurfaceColor(0.10f))
                .clickable(onClick = onToggleBackground)
                .padding(horizontal = 7.dp, vertical = 6.dp)
        )
        val hasWordFx = line.words.any { it.animation != LyricAnimation.NONE }
        Text(
            if (hasWordFx) "FX·" else "FX",
            color = if (hasWordFx) Color.Black else accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (hasWordFx) accent else accent.copy(0.18f))
                .clickable(onClick = onOpenFx)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        )
        // Efeito de linha inteira: mostra o efeito atual (fwk/fir/trl/spk/mix) ou "FX*" quando não há.
        Text(
            text = when (line.stageEffect) {
                LyricStageEffect.FIREWORKS -> "fwk"
                LyricStageEffect.FIRE -> "fir"
                LyricStageEffect.TRAILS -> "trl"
                LyricStageEffect.SPARKS -> "spk"
                LyricStageEffect.MIX -> "mix"
                LyricStageEffect.RAIN -> "rai"
                LyricStageEffect.SNOW -> "sno"
                LyricStageEffect.PETALS -> "pet"
                LyricStageEffect.CRACKED -> "brk"
                LyricStageEffect.CELESTIAL -> "ceu"
                LyricStageEffect.GLITCH -> "glc"
                LyricStageEffect.BROKEN_GLITCH -> "bkg"
                LyricStageEffect.DANDELION -> "dnd"
                LyricStageEffect.NONE -> "FX*"
            },
            color = if (line.stageEffect != LyricStageEffect.NONE) Color.Black else settingsTextColor(0.65f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .padding(start = 4.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (line.stageEffect != LyricStageEffect.NONE) accent
                    else settingsSurfaceColor(0.10f)
                )
                .clickable(onClick = onOpenStageEffect)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        )
        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
            Icon(
                Icons.Rounded.Delete,
                contentDescription = "Remover linha",
                tint = settingsTextColor(0.45f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WordLineBox(
    line: EditableLine,
    formatTime: (Long) -> String,
    onPlayLine: () -> Unit,
    onLongPlayLine: () -> Unit = {},
    onLineSync: (LayoutCoordinates?) -> Unit,
    onLongLineSync: () -> Unit = {},
    onWordSync: (Int, LayoutCoordinates?) -> Unit,
    onLongWordSync: (Int) -> Unit = {},
    /** Marca o endMs da palavra indicada com o tempo atual do player. */
    onWordEndSync: (Int) -> Unit = {},
    /** Abre o editor manual do endMs da palavra indicada. */
    onLongWordEndSync: (Int) -> Unit = {},
    onWordTextChange: (Int, String) -> Unit,
    onToggleSyllable: (Int) -> Unit = {},
    onToggleBackground: () -> Unit,
    onOpenAnimationMenu: (Int) -> Unit,
    onOpenStageEffect: () -> Unit = {},
    onAddWord: () -> Unit,
    onDeleteWord: (Int) -> Unit,
    onDeleteLine: () -> Unit,
    accent: Color,
    timingWarning: Int = 0
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color.White.copy(0.22f), Color.White.copy(0.08f))
                )
            )
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(Color.White.copy(0.55f), Color.White.copy(0.12f))
                ),
                RoundedCornerShape(16.dp)
            )
            .padding(10.dp)
    ) {
        // Cabeçalho da linha: tempo da linha + texto resumo + delete
        val headerCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.onGloballyPositioned { headerCoords[0] = it }
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(timestampGlassTint(accent, timingWarning))
                    .combinedClickable(
                        onClick = { onLineSync(headerCoords[0]) },
                        onLongClick = onLongLineSync
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Icon(
                    Icons.Rounded.AccessTime,
                    contentDescription = "Sincronizar linha",
                    tint = if (timingWarning != 0) warningTint(timingWarning, accent) else if (line.timeMs >= 0) accent else settingsTextColor(0.55f),
                    modifier = Modifier.size(18.dp)
                )
                TimestampLabel(
                    formatTime(line.timeMs) + if (timingWarning != 0) "  ⚠" else "",
                    fontSize = 10.sp,
                    color = if (timingWarning != 0) timestampLabelColor(accent, timingWarning) else settingsTextColor(0.92f)
                )
            }
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        enabled = line.timeMs >= 0,
                        onClick = onPlayLine,
                        onLongClick = onLongPlayLine
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = "Tocar: clique; segure para pré-escutar esta linha",
                    tint = if (line.timeMs >= 0) accent else settingsTextColor(0.25f),
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                line.text.ifBlank { "Linha" },
                color = settingsTextColor(0.75f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "BG",
                color = if (line.isBackground) Color.Black else settingsTextColor(0.65f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (line.isBackground) accent else settingsSurfaceColor(0.10f))
                    .clickable(onClick = onToggleBackground)
                    .padding(horizontal = 7.dp, vertical = 6.dp)
            )
            Text(
                text = when (line.stageEffect) {
                    LyricStageEffect.FIREWORKS -> "fwk"
                    LyricStageEffect.FIRE -> "fir"
                    LyricStageEffect.TRAILS -> "trl"
                    LyricStageEffect.SPARKS -> "spk"
                    LyricStageEffect.MIX -> "mix"
                    LyricStageEffect.RAIN -> "rai"
                    LyricStageEffect.SNOW -> "sno"
                    LyricStageEffect.PETALS -> "pet"
                    LyricStageEffect.CRACKED -> "brk"
                    LyricStageEffect.CELESTIAL -> "ceu"
                    LyricStageEffect.GLITCH -> "glc"
                    LyricStageEffect.BROKEN_GLITCH -> "bkg"
                    LyricStageEffect.DANDELION -> "dnd"
                LyricStageEffect.BROKEN_GLITCH -> "bkg"
                LyricStageEffect.DANDELION -> "dnd"
                    LyricStageEffect.NONE -> "FX*"
                },
                color = if (line.stageEffect != LyricStageEffect.NONE) Color.Black else settingsTextColor(0.65f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(
                        if (line.stageEffect != LyricStageEffect.NONE) accent
                        else settingsSurfaceColor(0.10f)
                    )
                    .clickable(onClick = onOpenStageEffect)
                    .padding(horizontal = 7.dp, vertical = 6.dp)
            )
            IconButton(onClick = onDeleteLine, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = "Remover linha",
                    tint = settingsTextColor(0.4f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        // Palavras
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            line.words.forEachIndexed { wi, word ->
                val rowCoords = remember(word.id) { arrayOfNulls<LayoutCoordinates>(1) }
                Row(
                    Modifier
                        .onGloballyPositioned { rowCoords[0] = it }
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(settingsSurfaceColor(0.08f))
                        .border(1.dp, settingsDividerColor(0.15f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(timestampGlassTint(accent, 0))
                            .combinedClickable(
                                onClick = { onWordSync(wi, rowCoords[0]) },
                                onLongClick = { onLongWordSync(wi) }
                            )
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AccessTime,
                            contentDescription = "Sincronizar palavra",
                            tint = if (word.timeMs >= 0) settingsTextColor(0.9f) else settingsTextColor(0.65f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            formatTime(word.timeMs),
                            fontSize = 9.sp,
                            color = settingsTextColor(if (word.timeMs >= 0) 0.92f else 0.72f)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = word.text,
                        onValueChange = { onWordTextChange(wi, it) },
                        modifier = Modifier
                            .weight(1f)
                            .pointerInput(word.id) {
                                detectTapGestures(onLongPress = { onOpenAnimationMenu(wi) })
                            },
                        textStyle = TextStyle(
                            color = if (word.isSyllable) accent.copy(alpha = 0.95f) else settingsTextColor(),
                            fontSize = 14.sp,
                            fontWeight = if (word.isSyllable) FontWeight.Bold else FontWeight.Normal
                        ),
                        cursorBrush = SolidColor(accent),
                        singleLine = true,
                        decorationBox = { inner ->
                            if (word.text.isEmpty()) {
                                Text("palavra…", color = settingsTextColor(0.3f), fontSize = 14.sp)
                            }
                            inner()
                        }
                    )
                    Text(
                        when (word.animation) {
                            LyricAnimation.GLO -> "glo"
                            LyricAnimation.POP -> "pop"
                            LyricAnimation.DES -> "des"
                            LyricAnimation.DED -> "ded"
                            LyricAnimation.ECO -> "eco"
                            LyricAnimation.ZOU -> "zou"
                            LyricAnimation.ZIN -> "zin"
                            LyricAnimation.SLI -> "sli"
                            LyricAnimation.TYP -> "typ"
                            LyricAnimation.FLA -> "fla"
                            LyricAnimation.VIB -> "vib"
                            LyricAnimation.RNB -> "rnb"
                            LyricAnimation.FRZ -> "frz"
                            LyricAnimation.SHD -> "shd"
                            LyricAnimation.WAV -> "wav"
                            LyricAnimation.STT -> "stt"
                            LyricAnimation.SQH -> "sqh"
                            LyricAnimation.ALT -> "alt"
                            LyricAnimation.BLE -> "ble"
                            LyricAnimation.BUR -> "bur"
                            LyricAnimation.FAL -> "fal"
                            LyricAnimation.ASC -> "asc"
                            LyricAnimation.CRC -> "crc"
                            LyricAnimation.DIV -> "div"
                            LyricAnimation.BUG -> "bug"
                            LyricAnimation.WAT -> "wat"
                            LyricAnimation.LOV -> "lov"
                            LyricAnimation.BURST -> "bst"
                            LyricAnimation.MELT -> "mlt"
                            LyricAnimation.BALLOON -> "bal"
                            LyricAnimation.NONE -> "FX"
                        },
                        color = if (word.animation == LyricAnimation.NONE) settingsTextColor(0.45f) else accent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (LocalSettingsPmEnabled.current) settingsSurfaceColor()
                                else Color.White.copy(if (word.animation == LyricAnimation.NONE) 0.08f else 0.16f)
                            )
                            .clickable { onOpenAnimationMenu(wi) }
                            .padding(horizontal = 6.dp, vertical = 5.dp)
                    )
                    // Toggle sílaba ({sil})
                    Text(
                        if (word.isSyllable) "síl" else "pal",
                        color = if (word.isSyllable) accent else settingsTextColor(0.45f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (word.isSyllable) accent.copy(0.2f) else settingsSurfaceColor(0.08f)
                            )
                            .clickable { onToggleSyllable(wi) }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                    val wordStartForEnd = word.timeMs.takeIf { it >= 0L } ?: line.timeMs
                    val hasWordEnd = word.endMs >= 0L && (wordStartForEnd < 0L || word.endMs > wordStartForEnd)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(timestampGlassTint(accent, 0))
                            .combinedClickable(
                                onClick = { onWordEndSync(wi) },
                                onLongClick = { onLongWordEndSync(wi) }
                            )
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "fim",
                            color = settingsTextColor(if (hasWordEnd) 0.92f else 0.72f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            formatTime(word.endMs),
                            fontSize = 9.sp,
                            color = settingsTextColor(if (hasWordEnd) 0.92f else 0.72f)
                        )
                    }
                    IconButton(onClick = { onDeleteWord(wi) }, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Remover palavra",
                            tint = settingsTextColor(0.35f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "+ palavra",
                    color = accent.copy(alpha = 0.9f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable(onClick = onAddWord).padding(vertical = 5.dp)
                )
            }
        }
    }
}

private data class ManualTimeTarget(
    val lineIndex: Int,
    val wordIndex: Int? = null,
    val isEnd: Boolean = false
)

private enum class EditorMode { SIMPLE, LINE, WORD, TRANSLATION }

private data class AnimationTarget(
    val lineIndex: Int? = null,
    val wordIndex: Int? = null,
    val isTranslation: Boolean = false,
    val simpleStart: Int? = null,
    val simpleEnd: Int? = null
)

/** Passo 1 do botão FX em Linhas/Tradução. */
private data class FxWordPicker(
    val lineIndex: Int,
    val isTranslation: Boolean,
    val words: List<Pair<Int, String>>
)

/** Sincronizar tempo da palavra da tradução com âncora da letra (des1, des2…). */
private data class FxSyncPicker(
    val target: AnimationTarget,
    val animation: LyricAnimation,
    val anchors: List<FxSyncAnchor>
)

private data class FxSyncAnchor(
    val label: String,
    val timeMs: Long,
    val wordText: String
)

/** Lista âncoras da letra principal: des1, des2, glo1… com o texto da palavra. */
private fun mainAnimatedAnchors(line: EditableLine): List<FxSyncAnchor> {
    val counts = mutableMapOf<LyricAnimation, Int>()
    val out = mutableListOf<FxSyncAnchor>()
    line.words.forEach { w ->
        if (w.animation == LyricAnimation.NONE || w.text.isBlank()) return@forEach
        val n = (counts[w.animation] ?: 0) + 1
        counts[w.animation] = n
        val tag = animationMarker(w.animation).removePrefix("{").removeSuffix("}").ifBlank { "fx" }
        val time = if (w.timeMs >= 0L) w.timeMs else line.timeMs
        out += FxSyncAnchor(
            label = "$tag$n",
            timeMs = time,
            wordText = w.text
        )
    }
    return out
}

private fun animationMarker(animation: LyricAnimation): String = when (animation) {
    LyricAnimation.GLO -> "{glo}"
    LyricAnimation.POP -> "{pop}"
    LyricAnimation.DES -> "{des}"
    LyricAnimation.DED -> "{ded}"
    LyricAnimation.ECO -> "{eco}"
    LyricAnimation.ZOU -> "{zou}"
    LyricAnimation.ZIN -> "{zin}"
    LyricAnimation.SLI -> "{sli}"
    LyricAnimation.TYP -> "{typ}"
    LyricAnimation.FLA -> "{fla}"
    LyricAnimation.VIB -> "{vib}"
    LyricAnimation.RNB -> "{rnb}"
    LyricAnimation.FRZ -> "{frz}"
    LyricAnimation.SHD -> "{shd}"
    LyricAnimation.WAV -> "{wav}"
    LyricAnimation.STT -> "{stt}"
    LyricAnimation.SQH -> "{sqh}"
    LyricAnimation.ALT -> "{alt}"
    LyricAnimation.BLE -> "{ble}"
    LyricAnimation.BUR -> "{bur}"
    LyricAnimation.FAL -> "{fal}"
    LyricAnimation.ASC -> "{asc}"
    LyricAnimation.CRC -> "{crc}"
    LyricAnimation.DIV -> "{div}"
    LyricAnimation.BUG -> "{bug}"
    LyricAnimation.WAT -> "{wat}"
    LyricAnimation.LOV -> "{lov}"
    LyricAnimation.BURST -> "{bst}"
    LyricAnimation.MELT -> "{mlt}"
    LyricAnimation.BALLOON -> "{bal}"
    LyricAnimation.NONE -> ""
}

/**
 * Alinha duas listas de textos em ordem (prefixo/sufixo iguais + LCS no meio). Retorna, para cada item
 * novo, o índice do item antigo correspondente ou -1 se o item é novo.
 */
private fun alignLinesByText(old: List<String>, new: List<String>): IntArray {
    val res = IntArray(new.size) { -1 }
    var pre = 0
    while (pre < old.size && pre < new.size && old[pre] == new[pre]) { res[pre] = pre; pre++ }
    var suf = 0
    while (suf < old.size - pre && suf < new.size - pre &&
        old[old.size - 1 - suf] == new[new.size - 1 - suf]
    ) {
        res[new.size - 1 - suf] = old.size - 1 - suf
        suf++
    }
    val on = old.size - pre - suf
    val nn = new.size - pre - suf
    if (on <= 0 || nn <= 0) return res
    // LCS clássico no miolo
    val dp = Array(on + 1) { IntArray(nn + 1) }
    for (i in on - 1 downTo 0) for (j in nn - 1 downTo 0) {
        dp[i][j] = if (old[pre + i] == new[pre + j]) dp[i + 1][j + 1] + 1 else maxOf(dp[i + 1][j], dp[i][j + 1])
    }
    var i = 0
    var j = 0
    while (i < on && j < nn) {
        when {
            old[pre + i] == new[pre + j] -> { res[pre + j] = pre + i; i++; j++ }
            dp[i + 1][j] >= dp[i][j + 1] -> i++
            else -> j++
        }
    }
    return res
}

private fun wordsWithMarkers(words: List<EditableWord>, fallback: String): String {
    if (words.none { it.isSyllable || it.animation != LyricAnimation.NONE }) return fallback
    return buildString {
        words.forEachIndexed { index, word ->
            if (index > 0 && !word.isSyllable) append(' ')
            if (word.isSyllable) append("{sil}")
            append(word.text)
            append(animationMarker(word.animation))
        }
    }
}

private fun rebuildTextFromWords(words: List<EditableWord>): String = buildString {
    words.forEachIndexed { index, word ->
        if (index > 0 && !word.isSyllable) append(' ')
        append(word.text)
    }
}

private fun wordRangeAt(text: String, offset: Int): Pair<Int, Int>? {
    if (text.isEmpty()) return null
    var index = offset.coerceIn(0, text.lastIndex)
    fun isDelimiter(c: Char) = c.isWhitespace() || c == '{' || c == '}'
    if (isDelimiter(text[index])) return null
    var start = index
    while (start > 0 && !isDelimiter(text[start - 1])) start--
    var end = index + 1
    while (end < text.length && !isDelimiter(text[end])) end++
    // Ignore tag bodies like {glo}; only actual lyric characters open the chooser.
    if (start > 0 && text[start - 1] == '{') return null
    return start to end
}

private fun editableWordIndexAt(words: List<EditableWord>, offset: Int): Int {
    var cursor = 0
    words.forEachIndexed { index, word ->
        if (index > 0 && !word.isSyllable) cursor++
        val end = cursor + word.text.length
        if (offset >= cursor && offset < end) return index
        cursor = end
    }
    return -1
}

private fun expandEditableWords(words: List<EditableWord>): List<EditableWord> = words.flatMap { word ->
    val parts = word.text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (parts.size <= 1) listOf(word)
    else parts.mapIndexed { index, text ->
        word.copy(
            timeMs = if (index == 0) word.timeMs else -1L,
            text = text,
            isSyllable = word.isSyllable && index == 0,
            animation = if (index == parts.lastIndex) word.animation else LyricAnimation.NONE,
            id = if (index == 0) word.id else System.nanoTime() + index
        )
    }
}

private fun addAnimationMarker(text: String, startOffset: Int, endOffset: Int, animation: LyricAnimation): String {
    val start = startOffset.coerceIn(0, text.length)
    val end = endOffset.coerceIn(start, text.length)
    val markerRegex = Regex("\\{(?:glo|pop|des|ded|eco|zou|zin|sli|typ|fla|vib|rnb|frz|shd|wav|stt|sqh|ble|bur|alt|fal|asc|crc|div|bug|wat)\\}", RegexOption.IGNORE_CASE)
    var suffixEnd = end
    while (true) {
        val existing = markerRegex.find(text, suffixEnd)?.takeIf { it.range.first == suffixEnd } ?: break
        suffixEnd = existing.range.last + 1
    }
    return text.substring(0, start) + text.substring(start, end) + animationMarker(animation) + text.substring(suffixEnd)
}

/**
 * Até quando a linha é cantada. Com palavras sincronizadas, só elas valem: o [EditableLine.endMs]
 * pode ter sobrado de uma sincronização antiga e apontar minutos à frente.
 */
private fun sungEndMs(line: EditableLine): Long {
    val fromWords = line.words.filter { it.timeMs >= 0L }.maxOfOrNull { maxOf(it.endMs, it.timeMs) }
    if (fromWords != null) return fromWords
    if (line.timeMs < 0L) return -1L
    return if (line.endMs > line.timeMs) line.endMs else line.timeMs
}

private fun editorTimingWarning(line: EditableLine, previous: EditableLine?): Int {
    if (line.isBackground || line.isTranslation || line.timeMs < 0L) return 0
    val previousEnd = previous?.let { sungEndMs(it) } ?: -1L
    if (previousEnd >= 0L && line.timeMs < previousEnd) return 1
    val firstWord = line.words.firstOrNull { it.timeMs >= 0L }?.timeMs
    if (firstWord != null && (line.timeMs > firstWord || firstWord - line.timeMs > 50L)) return 2
    return 0
}

private fun warningTint(type: Int, accent: Color): Color = when (type) {
    1 -> Color(0xFFEF4444)
    2 -> Color(0xFFFFA726)
    else -> accent
}

@Composable
private fun TimestampLabel(text: String, fontSize: androidx.compose.ui.unit.TextUnit, color: Color) {
    Text(text, fontSize = fontSize, color = color, fontWeight = FontWeight.SemiBold)
}

/** Fundo translúcido complementar ao accent; alertas preservam as cores vermelho/laranja. */
private fun timestampGlassTint(accent: Color, warning: Int): Color {
    if (warning == 1) return Color(0xFFEF4444).copy(alpha = 0.22f)
    if (warning == 2) return Color(0xFFFFA726).copy(alpha = 0.24f)
    val r = accent.red
    val g = accent.green
    val b = accent.blue
    val hi = maxOf(r, g, b)
    val lo = minOf(r, g, b)
    val delta = hi - lo
    var hue = when {
        delta <= 0.0001f -> 0f
        hi == r -> 60f * (((g - b) / delta) % 6f)
        hi == g -> 60f * ((b - r) / delta + 2f)
        else -> 60f * ((r - g) / delta + 4f)
    }
    if (hue < 0f) hue += 360f
    val saturation = if (hi <= 0.0001f) 0.30f else ((delta / hi) * 0.45f).coerceIn(0.18f, 0.42f)
    return Color.hsv((hue + 180f) % 360f, saturation, 0.34f, 0.48f)
}

private fun timestampLabelColor(accent: Color, warning: Int): Color = when (warning) {
    1 -> Color(0xFFFF7777)
    2 -> Color(0xFFFFC266)
    else -> {
        val lum = 0.2126f * accent.red + 0.7152f * accent.green + 0.0722f * accent.blue
        if (lum > 0.52f) Color(0xFF202027) else Color(0xFFF4F3FA)
    }
}

/** A linha fica 20 ms antes da primeira palavra quando está depois dela ou longe demais. */
private fun lineStartFor(current: Long, firstWord: Long?): Long = when {
    firstWord == null -> current
    current > firstWord || firstWord - current > 50L -> (firstWord - 20L).coerceAtLeast(0L)
    else -> current
}

/**
 * Corrige sem mover palavras e sem empurrar linhas para a frente: o início encosta na primeira
 * palavra e, numa sobreposição, quem encurta é o final da linha anterior.
 */
private fun normalizeEditableTiming(lines: MutableList<EditableLine>) {
    val mains = lines.indices.filter { !lines[it].isBackground && !lines[it].isTranslation && lines[it].timeMs >= 0L }
    for (idx in mains) {
        val line = lines[idx]
        val firstWord = line.words.firstOrNull { it.timeMs >= 0L }?.timeMs
        lines[idx] = line.copy(timeMs = lineStartFor(line.timeMs, firstWord))
    }
    for (order in mains.indices) {
        val idx = mains[order]
        var line = lines[idx]
        val nextStart = mains.getOrNull(order + 1)?.let { lines[it].timeMs }
        // Linha seguinte fora de ordem não serve de limite.
        val limit = nextStart?.takeIf { it > line.timeMs }?.minus(20L)
        if (limit != null) {
            line = line.copy(words = line.words.map { w ->
                if (w.endMs > limit && w.timeMs in 0L..limit) w.copy(endMs = limit) else w
            })
        }
        val wordsEnd = line.words.filter { it.timeMs >= 0L }.maxOfOrNull { maxOf(it.endMs, it.timeMs) }
        var end = line.endMs
        if (end >= 0L) {
            // Um final antigo, anterior às próprias palavras, é refeito a partir delas.
            if (wordsEnd != null && end < wordsEnd) end = wordsEnd
            if (limit != null && end > limit) end = maxOf(limit, wordsEnd ?: limit)
            end = maxOf(end, line.timeMs + 20L)
        }
        lines[idx] = line.copy(endMs = end)
    }
}

/** A mesma regra, aplicada às linhas prontas para salvar. */
private fun normalizeEditorLineTiming(input: List<LyricLine>): List<LyricLine> {
    val result = input.toMutableList()
    val mains = result.indices.filter { !result[it].isBackground && !result[it].isTranslation && result[it].timeMs >= 0L }
    for (index in mains) {
        val line = result[index]
        val start = lineStartFor(line.timeMs, line.words.firstOrNull { it.timeMs >= 0L }?.timeMs)
        if (start == line.timeMs) continue
        result[index] = line.copy(timeMs = start)
        // As traduções logo abaixo acompanham a linha.
        var t = index + 1
        while (t < result.size && result[t].isTranslation) {
            if (result[t].timeMs == line.timeMs) result[t] = result[t].copy(timeMs = start)
            t++
        }
    }
    for (order in mains.indices) {
        val index = mains[order]
        var line = result[index]
        val nextStart = mains.getOrNull(order + 1)?.let { result[it].timeMs }
        val limit = nextStart?.takeIf { it > line.timeMs }?.minus(20L)
        if (limit != null) {
            line = line.copy(words = line.words.map { w ->
                if (w.endMs > limit && w.timeMs in 0L..limit) w.copy(endMs = limit) else w
            })
        }
        val wordsEnd = line.words.filter { it.timeMs >= 0L }.maxOfOrNull { maxOf(it.endMs, it.timeMs) }
        var end = if (line.endMs >= 0L) line.endMs else wordsEnd ?: limit ?: (line.timeMs + 20L)
        if (wordsEnd != null && end < wordsEnd) end = wordsEnd
        if (limit != null && end > limit) end = maxOf(limit, wordsEnd ?: limit)
        result[index] = line.copy(endMs = maxOf(end, line.timeMs + 20L))
    }
    return result
}

private data class EditableWord(
    val timeMs: Long = -1L,
    val text: String,
    val isSyllable: Boolean = false,
    val animation: LyricAnimation = LyricAnimation.NONE,
    /** Fim explícito desta palavra (ms). -1 = desconhecido. */
    val endMs: Long = -1L,
    val id: Long = System.nanoTime()
)

private data class EditableLine(
    val timeMs: Long,
    val text: String,
    val words: List<EditableWord> = emptyList(),
    val endMs: Long = -1L,
    val agent: String? = null,
    val isTranslation: Boolean = false,
    val isBackground: Boolean = false,
    val translationText: String = "",
    val translationWords: List<EditableWord> = emptyList(),
    val stageEffect: LyricStageEffect = LyricStageEffect.NONE,
    val id: Long = System.nanoTime()
) {
    fun ensureWords(): EditableLine {
        if (words.isNotEmpty()) return this
        val parts = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (parts.isEmpty()) return this
        return copy(words = parts.map { EditableWord(timeMs = -1L, text = it) })
    }

    fun rebuildTextFromWords(): EditableLine {
        if (words.isEmpty()) return this
        // Sílabas colam na palavra anterior sem espaço extra
        val sb = StringBuilder()
        words.forEachIndexed { i, w ->
            if (i > 0 && !w.isSyllable) sb.append(' ')
            sb.append(w.text)
        }
        return copy(text = sb.toString())
    }

    /**
     * Só puxa o tempo da linha para o da 1ª palavra quando a linha está
     * *depois* da 1ª palavra (timeMs da linha > timeMs da palavra).
     * Assim o usuário pode manter um início de linha anterior ao da 1ª palavra
     * (ex.: intro instrumental) sem ser sobrescrito ao sincronizar a palavra.
     */
    /** Início da linha: o próprio tempo ou, sem ele, o da primeira palavra sincronizada. */
    fun startMs(): Long = if (timeMs >= 0L) timeMs else words.firstOrNull { it.timeMs >= 0L }?.timeMs ?: -1L

    fun autoAdjustLineTime(): EditableLine {
        val firstWordTime = words.firstOrNull { it.timeMs >= 0 }?.timeMs ?: return this
        if (timeMs > firstWordTime) {
            return copy(timeMs = firstWordTime)
        }
        return this
    }
}

/**
 * Arquivos com duas linhas no mesmo tempo (dueto, ou todas as originais antes das traduções) deixam a
 * tradução longe da linha dela. Aqui cada uma vai para logo depois da linha de mesmo tempo ainda sem par.
 */
private fun placeTranslationsAfterTheirLines(lines: List<LyricLine>): List<LyricLine> {
    val paired = HashMap<Int, Int>()
    val used = HashSet<Int>()
    lines.indices.filter { lines[it].isTranslation && lines[it].timeMs >= 0L }.forEach { t ->
        val owner = lines.indices.filter {
            !lines[it].isTranslation && it !in paired && lines[it].timeMs == lines[t].timeMs
        }.minByOrNull { if (lines[it].isBackground == lines[t].isBackground) 0 else 1 }
        if (owner != null) {
            paired[owner] = t
            used.add(t)
        }
    }
    val result = ArrayList<LyricLine>(lines.size)
    lines.indices.filter { it !in used }.forEach { i ->
        result.add(lines[i])
        paired[i]?.let { result.add(lines[it]) }
    }
    return result
}

/** Converte linhas em texto LRC / eLRC (com tags de palavra quando houver). */
fun lyricLinesToTagText(lines: List<LyricLine>): String {
    if (lines.isEmpty()) return ""
    // Mesmo serializador do salvamento direto (atalho do menu), para os dois caminhos
    // gerarem exatamente o mesmo texto ({tr}, sem <00:00.00> espúrio, {sil} na ordem certa).
    return LyricsEmbedder.linesToLrcText(lines).trimEnd()
}


/** Slider de posição. Lê `position` aqui dentro (lambda) para o timer não recompor a tela toda. */
@Composable
private fun EditorSeekSlider(
    positionProvider: () -> Long,
    duration: Long,
    accent: Color,
    onSeek: (Long) -> Unit
) {
    GlassSlider(
        value = (positionProvider().toFloat() / duration).coerceIn(0f, 1f),
        onValueChange = { onSeek((it * duration).toLong()) },
        thumbColor = accent,
        activeTrackColor = accent
    )
}

/**
 * Contador ao vivo do editor (m:ss.mmm). Tem estado próprio e lê o player a cada quadro,
 * então só este Text recompõe (e não a tela inteira do editor).
 *
 * Enquanto toca, pede ao sistema a taxa de atualização máxima da tela: aparelhos com tela
 * variável (LTPO) baixam para 10–30 Hz quando só um texto pequeno muda e não há toque, e era
 * isso que fazia o contador voltar a atualizar devagar depois de alguns segundos.
 */
@Composable
private fun LiveEditorClock(
    player: androidx.media3.exoplayer.ExoPlayer,
    playing: Boolean,
    fallbackProvider: () -> Long
) {
    var ms by remember(player) { mutableLongStateOf(player.currentPosition) }
    // Parado (seek, toque numa linha...): acompanha a posição que a tela já calculou.
    // Tocando, `position` NÃO é lido aqui (o relógio usa o player direto, a cada quadro).
    val fallbackKey = if (playing) 0L else fallbackProvider()
    LaunchedEffect(player, playing, fallbackKey) {
        ms = player.currentPosition
        while (playing) {
            androidx.compose.runtime.withFrameMillis { }
            ms = player.currentPosition
        }
    }
    val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(view, playing) {
        val window = (view.context as? android.app.Activity)?.window
        if (playing) {
            if (android.os.Build.VERSION.SDK_INT >= 35) {
                view.requestedFrameRate = android.view.View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
            } else if (window != null) {
                val maxHz = try {
                    view.display?.supportedModes?.maxOfOrNull { it.refreshRate } ?: 0f
                } catch (_: Exception) { 0f }
                if (maxHz > 0f) {
                    val lp = window.attributes
                    lp.preferredRefreshRate = maxHz
                    window.attributes = lp
                }
            }
        }
        onDispose {
            if (android.os.Build.VERSION.SDK_INT >= 35) {
                view.requestedFrameRate = android.view.View.REQUESTED_FRAME_RATE_CATEGORY_NO_PREFERENCE
            } else if (window != null) {
                val lp = window.attributes
                if (lp.preferredRefreshRate != 0f) {
                    lp.preferredRefreshRate = 0f
                    window.attributes = lp
                }
            }
        }
    }
    val t = ms.coerceAtLeast(0L)
    Text(
        "%d:%02d.%03d".format(t / 60_000, (t / 1000) % 60, t % 1000),
        fontSize = 11.sp,
        color = settingsTextColor(0.85f)
    )
}


/** Estado do editor para desfazer/refazer: linhas (imutáveis) + texto do modo Texto. */
private data class EditorSnapshot(val lines: List<EditableLine>, val simple: String)

/**
 * Classifica a mudança entre dois estados para fundir digitação seguida num passo só:
 * -3 = só o texto simples; índice (>= 0) = só o texto de UMA linha; -1 = qualquer outra coisa.
 */
private fun editorEditKind(prev: EditorSnapshot, next: EditorSnapshot): Long {
    if (prev.lines == next.lines) return if (prev.simple != next.simple) -3L else -1L
    if (prev.lines.size != next.lines.size) return -1L
    var changed = -1
    for (i in prev.lines.indices) {
        val a = prev.lines[i]
        val b = next.lines[i]
        if (a === b || a == b) continue
        if (changed >= 0) return -1L
        changed = i
    }
    if (changed < 0) return -1L
    val a = prev.lines[changed]
    val b = next.lines[changed]
    return if (a.copy(text = b.text, translationText = b.translationText) == b) changed.toLong() else -1L
}
