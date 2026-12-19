package com.tolete.player.ui

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Region
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.tolete.player.data.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Path as AndroidPath
import androidx.compose.ui.graphics.Path as ComposePath

// ---------------------------------------------------------------------------------------------
// Geometria das peças (encaixes clássicos de quebra-cabeça)
// ---------------------------------------------------------------------------------------------

/** Quanto a peça se estende além da sua célula (em células): comporta o encaixe que sai da borda. */
private const val PUZ_PAD = 0.30f
/** Tamanho do encaixe (curva de Bézier): a "cabeça" do pino chega a ~0,27 célula de altura. */
private const val PUZ_TAB = 0.10f
/** Espaçamento das peças soltas na bandeja (em células): menor que 1 = leve sobreposição. */
private const val PUZ_TRAY_SPACING = 0.90f
/** Distância (em células) até o lugar certo para a peça encaixar e ficar presa. */
private const val PUZ_SNAP = 0.45f

/**
 * Sorteia, para cada aresta interna, se o pino sai de um lado ou do outro e pequenas variações de
 * forma. Os dois lados de uma aresta compartilham o mesmo sorteio, então as peças vizinhas se encaixam.
 */
private class PuzzleEdges(val n: Int, seed: Long) {
    /** hSign[r][c] = +1: pino da peça (r,c) desce para (r+1,c); -1: o pino é da peça de baixo. */
    val hSign = Array(n) { IntArray(n) }
    /** vSign[r][c] = +1: pino da peça (r,c) vai para (r,c+1); -1: o pino é da peça da direita. */
    val vSign = Array(n) { IntArray(n) }
    val hJit = Array(n) { Array(n) { FloatArray(5) } }
    val vJit = Array(n) { Array(n) { FloatArray(5) } }

    init {
        val rnd = Random(seed)
        fun fill(j: FloatArray) {
            j[0] = (rnd.nextFloat() - 0.5f) * 0.06f
            j[1] = (rnd.nextFloat() - 0.5f) * 0.05f
            j[2] = (rnd.nextFloat() - 0.5f) * 0.05f
            j[3] = (rnd.nextFloat() - 0.5f) * 0.05f
            j[4] = (rnd.nextFloat() - 0.5f) * 0.06f
        }
        for (r in 0 until n) {
            for (c in 0 until n) {
                if (r < n - 1) {
                    hSign[r][c] = if (rnd.nextBoolean()) 1 else -1
                    fill(hJit[r][c])
                }
                if (c < n - 1) {
                    vSign[r][c] = if (rnd.nextBoolean()) 1 else -1
                    fill(vJit[r][c])
                }
            }
        }
    }
}

/**
 * 10 pontos de controle (x,y em células) de uma aresta com pino/vazado: 3 curvas de Bézier
 * (p0..p3, p3..p6, p6..p9). [sign] > 0 leva o pino para o lado da normal (nx,ny).
 */
private fun puzzleEdgePoints(
    sx: Float, sy: Float, ex: Float, ey: Float,
    nx: Float, ny: Float,
    sign: Int, j: FloatArray
): FloatArray {
    val a = j[0]; val b = j[1]; val c = j[2]; val d = j[3]; val e = j[4]
    val t = PUZ_TAB
    val ls = floatArrayOf(0f, 0.2f, 0.5f + b + d, 0.5f - t + b, 0.5f - 2 * t + b - d, 0.5f + 2 * t + b - d, 0.5f + t + b, 0.5f + b + d, 0.8f, 1f)
    val ws = floatArrayOf(0f, a, -t + c, t + c, 3 * t + c, 3 * t + c, t + c, -t + c, e, 0f)
    val out = FloatArray(20)
    for (i in 0 until 10) {
        val w = ws[i] * sign
        out[2 * i] = sx + (ex - sx) * ls[i] + nx * w
        out[2 * i + 1] = sy + (ey - sy) * ls[i] + ny * w
    }
    return out
}

/**
 * Contorno da peça (linha [r], coluna [c]) em pixels. A célula da peça começa em ([tx],[ty]) na saída;
 * bordas externas são retas e as internas têm pino ou vazado.
 */
private fun buildPiecePath(e: PuzzleEdges, r: Int, c: Int, cell: Float, tx: Float, ty: Float): AndroidPath {
    val n = e.n
    val offX = tx - c * cell
    val offY = ty - r * cell
    fun mx(x: Float) = x * cell + offX
    fun my(y: Float) = y * cell + offY
    val p = AndroidPath()
    fun forward(pts: FloatArray) {
        var i = 0
        while (i < 9) {
            p.cubicTo(
                mx(pts[2 * (i + 1)]), my(pts[2 * (i + 1) + 1]),
                mx(pts[2 * (i + 2)]), my(pts[2 * (i + 2) + 1]),
                mx(pts[2 * (i + 3)]), my(pts[2 * (i + 3) + 1])
            )
            i += 3
        }
    }
    fun backward(pts: FloatArray) {
        var i = 9
        while (i > 0) {
            p.cubicTo(
                mx(pts[2 * (i - 1)]), my(pts[2 * (i - 1) + 1]),
                mx(pts[2 * (i - 2)]), my(pts[2 * (i - 2) + 1]),
                mx(pts[2 * (i - 3)]), my(pts[2 * (i - 3) + 1])
            )
            i -= 3
        }
    }
    val x0 = c.toFloat(); val y0 = r.toFloat(); val x1 = c + 1f; val y1 = r + 1f
    p.moveTo(mx(x0), my(y0))
    // Topo: aresta horizontal de cima (compartilhada com a peça de cima), da esquerda para a direita.
    if (r == 0) p.lineTo(mx(x1), my(y0))
    else forward(puzzleEdgePoints(x0, y0, x1, y0, 0f, 1f, e.hSign[r - 1][c], e.hJit[r - 1][c]))
    // Direita: aresta vertical, de cima para baixo.
    if (c == n - 1) p.lineTo(mx(x1), my(y1))
    else forward(puzzleEdgePoints(x1, y0, x1, y1, 1f, 0f, e.vSign[r][c], e.vJit[r][c]))
    // Base: a mesma aresta da peça de baixo, percorrida de trás para frente.
    if (r == n - 1) p.lineTo(mx(x0), my(y1))
    else backward(puzzleEdgePoints(x0, y1, x1, y1, 0f, 1f, e.hSign[r][c], e.hJit[r][c]))
    // Esquerda: aresta da peça da esquerda, de baixo para cima.
    if (c == 0) p.lineTo(mx(x0), my(y0))
    else backward(puzzleEdgePoints(x0, y0, x0, y1, 1f, 0f, e.vSign[r][c - 1], e.vJit[r][c - 1]))
    p.close()
    return p
}

private class PuzzlePiece(val loose: ImageBitmap, val locked: ImageBitmap, val region: Region)

private class PuzzleAssets(
    /** Lado (px) do quadrado que contém a peça com seus encaixes. */
    val box: Int,
    val pieces: List<PuzzlePiece>,
    /** Contornos de cada peça no tabuleiro (guias do lugar certo). */
    val guides: List<ComposePath>
)

/** Recorta a capa no formato de cada peça (borda suave) e prepara a máscara de toque. */
private fun renderPuzzleAssets(image: ImageBitmap, n: Int, cell: Float, edges: PuzzleEdges): PuzzleAssets {
    val src = image.asAndroidBitmap()
    val box = ceil((1f + 2f * PUZ_PAD) * cell).toInt().coerceAtLeast(2)
    val pad = PUZ_PAD * cell
    val cropSize = min(src.width, src.height)
    val cropLeft = (src.width - cropSize) / 2f
    val cropTop = (src.height - cropSize) / 2f
    val cs = cropSize.toFloat() / n
    val k = cell / cs

    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = android.graphics.Color.WHITE }
    val srcIn = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
    }
    fun line(width: Float, argb: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        color = argb
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    val darkLine = line(max(1.6f, cell * 0.022f), android.graphics.Color.argb(165, 0, 0, 0))
    val lightLine = line(max(1f, cell * 0.010f), android.graphics.Color.argb(120, 255, 255, 255))
    val lockedLine = line(max(1f, cell * 0.012f), android.graphics.Color.argb(80, 0, 0, 0))

    val pieces = ArrayList<PuzzlePiece>(n * n)
    val guides = ArrayList<ComposePath>(n * n)
    for (id in 0 until n * n) {
        val r = id / n
        val c = id % n
        val path = buildPiecePath(edges, r, c, cell, pad, pad)

        val idealL = cropLeft + (c - PUZ_PAD) * cs
        val idealT = cropTop + (r - PUZ_PAD) * cs
        val idealR = idealL + (1f + 2f * PUZ_PAD) * cs
        val idealB = idealT + (1f + 2f * PUZ_PAD) * cs
        val srcRect = Rect(
            floor(max(0f, idealL)).toInt(),
            floor(max(0f, idealT)).toInt(),
            ceil(min(src.width.toFloat(), idealR)).toInt(),
            ceil(min(src.height.toFloat(), idealB)).toInt()
        )
        val dstRect = RectF(
            (srcRect.left - idealL) * k,
            (srcRect.top - idealT) * k,
            (srcRect.right - idealL) * k,
            (srcRect.bottom - idealT) * k
        )

        fun render(withLines: (AndroidCanvas) -> Unit): ImageBitmap {
            val bmp = Bitmap.createBitmap(box, box, Bitmap.Config.ARGB_8888)
            val cv = AndroidCanvas(bmp)
            cv.drawPath(path, fill)
            cv.drawBitmap(src, srcRect, dstRect, srcIn)
            withLines(cv)
            return bmp.asImageBitmap()
        }
        val loose = render { cv ->
            cv.drawPath(path, darkLine)
            cv.drawPath(path, lightLine)
        }
        val locked = render { cv -> cv.drawPath(path, lockedLine) }
        val region = Region().also { it.setPath(path, Region(0, 0, box, box)) }
        pieces.add(PuzzlePiece(loose, locked, region))
        guides.add(buildPiecePath(edges, r, c, cell, c * cell, r * cell).asComposePath())
    }
    return PuzzleAssets(box, pieces, guides)
}

// ---------------------------------------------------------------------------------------------
// Minigame
// ---------------------------------------------------------------------------------------------

/**
 * Quebra-cabeça por arraste com peças de verdade (pinos e vazados que se encaixam).
 * As peças ficam soltas numa bandeja, podem ser arrastadas para qualquer lugar e encaixam
 * (e ficam presas) quando soltas perto do lugar correto.
 */
@Composable
internal fun CoverPuzzleGame(
    tracks: List<Track>,
    best: Int,
    onResult: (Int, Boolean) -> Boolean
) {
    val albums = remember(tracks) { buildCoverAlbums(tracks) }
    if (albums.isEmpty()) {
        EmptyGameCard(
            "Nenhuma capa encontrada",
            "Adicione à biblioteca pelo menos uma faixa com uma capa de álbum local."
        )
        return
    }

    var gridSize by remember { mutableStateOf(0) }
    var round by remember { mutableStateOf(0) }
    var selectedAlbumKey by remember(albums) { mutableStateOf<String?>(null) }
    var showAlbumPicker by remember { mutableStateOf(false) }
    val selectedAlbum = selectedAlbumKey?.let { key -> albums.firstOrNull { it.key == key } }

    if (showAlbumPicker) {
        AlertDialog(
            onDismissRequest = { showAlbumPicker = false },
            title = { Text("Escolha uma capa") },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    item {
                        TextButton(
                            onClick = {
                                selectedAlbumKey = null
                                showAlbumPicker = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Aleatória — sortear uma capa a cada nova rodada", textAlign = TextAlign.Start)
                        }
                    }
                    items(albums, key = { it.key }) { choice ->
                        TextButton(
                            onClick = {
                                selectedAlbumKey = choice.key
                                showAlbumPicker = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(choice.title, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Start)
                                if (choice.artist.isNotBlank()) {
                                    Text(choice.artist, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Start)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAlbumPicker = false }) { Text("Fechar") }
            }
        )
    }

    if (gridSize == 0) {
        GameCardColumn {
            Text("Escolha a dificuldade", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Arraste cada peça até o lugar dela: os pinos e vazados se encaixam com as vizinhas. Peças no lugar certo ficam presas.",
                textAlign = TextAlign.Center
            )
            OutlinedButton(onClick = { showAlbumPicker = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Capa: ${selectedAlbum?.title ?: "Aleatória"}", textAlign = TextAlign.Center)
            }
            val difficulties = listOf(
                4 to "Fácil\n16 peças",
                6 to "Médio\n36 peças",
                7 to "Difícil\n49 peças",
                15 to "Ridículo\n225 peças"
            )
            difficulties.chunked(2).forEach { rowOptions ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowOptions.forEach { (size, label) ->
                        Button(onClick = { gridSize = size }, modifier = Modifier.weight(1f)) {
                            Text(label, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
            Text("Recorde: $best pontos", style = MaterialTheme.typography.labelLarge)
        }
        return
    }

    val album = remember(albums, round, gridSize, selectedAlbumKey) { selectedAlbum ?: albums.random() }
    val image by produceState<ImageBitmap?>(null, album.artPath) {
        value = withContext(Dispatchers.IO) { decodeGameCover(album.artPath, 1_400) }
    }
    val pieceCount = gridSize * gridSize
    val gameKey = "$round-$gridSize-${album.key}"
    val trayOrder = remember(gameKey) { (0 until pieceCount).shuffled() }
    val locked = remember(gameKey) { mutableStateListOf<Boolean>().apply { repeat(pieceCount) { add(false) } } }
    var activePiece by remember(gameKey) { mutableStateOf<Int?>(null) }
    var points by remember(gameKey) { mutableStateOf(0) }
    var complete by remember(gameKey) { mutableStateOf(false) }
    var newBest by remember(gameKey) { mutableStateOf(false) }
    var feedback by remember(gameKey) { mutableStateOf<String?>(null) }
    var feedbackToken by remember(gameKey) { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    fun showFeedback(message: String) {
        feedbackToken += 1
        val token = feedbackToken
        feedback = message
        scope.launch {
            delay(950)
            if (feedbackToken == token) feedback = null
        }
    }

    fun finishIfAllLocked(finalPoints: Int) {
        if (locked.all { it } && !complete) {
            complete = true
            newBest = onResult(finalPoints, true)
        }
    }

    GameCardColumn {
        Text("${album.title} · $pieceCount peças", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        OutlinedButton(onClick = { showAlbumPicker = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Trocar capa · ${selectedAlbum?.title ?: "Aleatória"}", textAlign = TextAlign.Center)
        }
        Text("Pontos: $points · Encaixadas: ${locked.count { it }}/$pieceCount · Recorde: $best", style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)

        val img = image
        if (img == null) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                Text("Carregando capa…")
            }
        } else {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val boardPx = constraints.maxWidth
                val cell = boardPx.toFloat() / gridSize
                val pad = PUZ_PAD * cell
                val gapPx = with(density) { 30.dp.toPx() }
                val trayTop = boardPx + gapPx
                val trayH = cell * (PUZ_TRAY_SPACING * (gridSize - 1) + 1f + PUZ_PAD)
                val totalH = trayTop + trayH

                val edges = remember(gameKey) { PuzzleEdges(gridSize, gameKey.hashCode().toLong()) }
                val assets by produceState<PuzzleAssets?>(null, img, boardPx, gameKey) {
                    value = null
                    value = withContext(Dispatchers.Default) { renderPuzzleAssets(img, gridSize, cell, edges) }
                }

                // Posição (canto da caixa da peça, em px dentro da área de jogo) de cada peça solta.
                val positions = remember(gameKey, boardPx) {
                    val list = mutableStateListOf<Offset>()
                    repeat(pieceCount) { list.add(Offset.Zero) }
                    val rowWidth = (PUZ_TRAY_SPACING * (gridSize - 1) + 1f) * cell
                    val x0 = (boardPx - rowWidth) / 2f
                    trayOrder.forEachIndexed { slot, pieceId ->
                        val row = slot / gridSize
                        val col = slot % gridSize
                        list[pieceId] = Offset(
                            x0 + col * PUZ_TRAY_SPACING * cell - pad,
                            trayTop + PUZ_PAD * 0.5f * cell + row * PUZ_TRAY_SPACING * cell - pad
                        )
                    }
                    list
                }
                // Ordem de desenho das peças soltas: a última é a que está por cima.
                val order = remember(gameKey, boardPx) {
                    mutableStateListOf<Int>().apply { addAll(trayOrder.filter { !locked[it] }) }
                }

                fun settle(id: Int) {
                    val p = positions[id]
                    val origin = Offset(p.x + pad, p.y + pad)
                    val target = Offset((id % gridSize) * cell, (id / gridSize) * cell)
                    if ((origin - target).getDistance() <= cell * PUZ_SNAP) {
                        locked[id] = true
                        order.remove(id)
                        val next = points + 15
                        points = next
                        showFeedback("+15 pontos!")
                        finishIfAllLocked(next)
                    } else {
                        // Mantém a peça sempre inteira dentro da área de jogo.
                        positions[id] = Offset(
                            origin.x.coerceIn(0f, boardPx - cell) - pad,
                            origin.y.coerceIn(0f, totalH - cell) - pad
                        )
                    }
                }

                val a = assets
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(with(density) { totalH.toDp() })
                        .pointerInput(gameKey, a, complete, boardPx) {
                            if (a == null) return@pointerInput
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (complete) return@awaitEachGesture
                                // Peça de cima cujo formato (não só a caixa) contém o toque.
                                var hit = -1
                                for (k in order.indices.reversed()) {
                                    val id = order[k]
                                    val p = positions[id]
                                    val lx = (down.position.x - p.x).toInt()
                                    val ly = (down.position.y - p.y).toInt()
                                    if (lx in 0 until a.box && ly in 0 until a.box && a.pieces[id].region.contains(lx, ly)) {
                                        hit = id
                                        break
                                    }
                                }
                                if (hit < 0) return@awaitEachGesture
                                down.consume()
                                order.remove(hit)
                                order.add(hit)
                                activePiece = hit
                                drag(down.id) { change ->
                                    positions[hit] = positions[hit] + change.positionChange()
                                    change.consume()
                                }
                                activePiece = null
                                settle(hit)
                            }
                        }
                ) {
                    if (a == null) {
                        Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                            Text("Preparando as peças…")
                        }
                    } else {
                        Canvas(Modifier.fillMaxSize()) {
                            val boardSide = boardPx.toFloat()
                            // Tabuleiro
                            drawRoundRect(
                                color = Color(0xFF252A30),
                                size = Size(boardSide, boardSide),
                                cornerRadius = CornerRadius(12.dp.toPx())
                            )
                            drawRoundRect(
                                color = Color(0xFF87909A),
                                size = Size(boardSide, boardSide),
                                cornerRadius = CornerRadius(12.dp.toPx()),
                                style = Stroke(width = 1.dp.toPx())
                            )
                            // Guias: contorno do lugar de cada peça que ainda falta.
                            val guideStroke = Stroke(width = 1.dp.toPx())
                            for (id in 0 until pieceCount) {
                                if (!locked[id]) drawPath(a.guides[id], Color.White.copy(alpha = 0.13f), style = guideStroke)
                            }
                            // Bandeja
                            drawRoundRect(
                                color = Color(0x33242B34),
                                topLeft = Offset(0f, trayTop),
                                size = Size(boardSide, trayH),
                                cornerRadius = CornerRadius(12.dp.toPx())
                            )
                            // Peças já encaixadas
                            for (id in 0 until pieceCount) {
                                if (locked[id]) {
                                    drawImage(
                                        a.pieces[id].locked,
                                        topLeft = Offset((id % gridSize) * cell - pad, (id / gridSize) * cell - pad)
                                    )
                                }
                            }
                            // Peças soltas (a última da lista fica por cima; a arrastada ganha sombra)
                            for (id in order) {
                                val p = positions[id]
                                if (activePiece == id) {
                                    drawImage(
                                        a.pieces[id].loose,
                                        topLeft = p + Offset(4.dp.toPx(), 8.dp.toPx()),
                                        alpha = 0.38f,
                                        colorFilter = ColorFilter.tint(Color.Black)
                                    )
                                }
                                drawImage(a.pieces[id].loose, topLeft = p)
                            }
                        }
                        Text(
                            "Peças soltas",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.offset { IntOffset(6, boardPx + 4) }
                        )
                        if (feedback?.startsWith("+15") == true) {
                            Text(
                                feedback!!,
                                color = Color(0xFFB9F6CA),
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                                    .clip(RoundedCornerShape(18.dp)).background(Color(0xDD174D2B)).padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        if (complete) {
            val score = points
            Text("Capa montada!", fontWeight = FontWeight.Bold, color = Color(0xFF81C784))
            Text("Pontuação final: $score pontos", fontWeight = FontWeight.SemiBold)
            GameResultLine(score, maxOf(best, score), newBest, "pontos")
            Button(onClick = { round++ }, modifier = Modifier.fillMaxWidth()) { Text("Nova capa") }
        }
        OutlinedButton(onClick = { gridSize = 0 }, modifier = Modifier.fillMaxWidth()) { Text("Trocar dificuldade") }
    }
}
