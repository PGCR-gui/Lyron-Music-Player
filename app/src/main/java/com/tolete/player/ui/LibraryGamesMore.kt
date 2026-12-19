package com.tolete.player.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tolete.player.data.Track
import java.io.File
import java.text.Normalizer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ======================================================================================
// Helpers compartilhados
// ======================================================================================

/** Primeiro artista da tag (corta em ";" e "/"). */
internal fun gameArtistOf(t: Track): String =
    t.artist.ifBlank { t.albumArtist }.split(';', '/').firstOrNull()?.trim().orEmpty()

/** Artista exibido para o álbum. */
internal fun gameAlbumArtistOf(t: Track): String =
    t.albumArtist.ifBlank { t.artist }.trim()

/** Mesma chave de agrupamento de álbuns usada pelo jogo das capas. */
internal fun gameAlbumKey(t: Track): String {
    val id = t.albumKey.trim()
    return if (id.isNotEmpty()) "id:$id"
    else "meta:${gameAlbumArtistOf(t).lowercase()}|${t.album.trim().lowercase()}"
}

@Composable
internal fun GameCardColumn(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content
        )
    }
}

@Composable
internal fun GameCoverImage(path: String?, modifier: Modifier = Modifier) {
    val bitmap by produceState<ImageBitmap?>(null, path) {
        value = if (path.isNullOrBlank()) null
        else withContext(Dispatchers.IO) { decodeGameCover(path, 400) }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Gray.copy(alpha = 0.25f))
    ) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

internal fun decodeGameCover(path: String, target: Int): ImageBitmap? = try {
    val file = File(path)
    if (!file.isFile) {
        null
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= target && bounds.outHeight / (sample * 2) >= target) {
            sample *= 2
        }
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
            ?.asImageBitmap()
    }
} catch (_: Throwable) {
    null
}

@Composable
internal fun GameResultLine(score: Int, best: Int, newBest: Boolean, unit: String) {
    Text(
        text = if (newBest) "🏆 Novo recorde: $score $unit!" else "Resultado: $score $unit · Recorde: $best",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )
}

// ======================================================================================
// CAPA CERTA — vê o título, escolhe a capa certa entre 4
// ======================================================================================

private const val COVER_QUIZ_ROUNDS = 10
private const val COVER_QUIZ_POINTS = 10

internal data class CoverAlbum(val key: String, val title: String, val artist: String, val artPath: String)

private class CoverQuestion(val answer: CoverAlbum, val options: List<CoverAlbum>)

internal fun buildCoverAlbums(tracks: List<Track>): List<CoverAlbum> =
    tracks.filter { it.album.isNotBlank() }
        .groupBy { gameAlbumKey(it) }
        .mapNotNull { (key, group) ->
            val art = group.firstNotNullOfOrNull { t ->
                t.artPath?.takeIf { it.isNotBlank() && File(it).isFile }
            } ?: return@mapNotNull null
            CoverAlbum(key, group.first().album.trim(), gameAlbumArtistOf(group.first()), art)
        }
        .distinctBy { it.artPath }

private fun buildCoverQuestions(albums: List<CoverAlbum>): List<CoverQuestion> =
    albums.shuffled().take(COVER_QUIZ_ROUNDS).map { answer ->
        val wrong = albums.shuffled()
            .filter { it.key != answer.key && it.artPath != answer.artPath }
            .take(3)
        CoverQuestion(answer, (wrong + answer).shuffled())
    }

@Composable
internal fun CoverQuizGame(tracks: List<Track>, best: Int, onResult: (Int, Boolean) -> Boolean) {
    val albums = remember(tracks) { buildCoverAlbums(tracks) }
    if (albums.size < 4) {
        EmptyGameCard(
            "Poucos álbuns com capa",
            "Para jogar é preciso ter pelo menos 4 álbuns diferentes com capa na biblioteca."
        )
        return
    }
    var matchId by remember { mutableStateOf(0) }
    val questions = remember(albums, matchId) { buildCoverQuestions(albums) }
    var index by remember(matchId) { mutableStateOf(0) }
    var correct by remember(matchId) { mutableStateOf(0) }
    var picked by remember(matchId) { mutableStateOf<Int?>(null) }
    var newBest by remember(matchId) { mutableStateOf(false) }
    var reported by remember(matchId) { mutableStateOf(false) }

    if (index >= questions.size) {
        val score = correct * COVER_QUIZ_POINTS
        LaunchedEffect(matchId) {
            if (!reported) {
                reported = true
                newBest = onResult(score, correct >= questions.size / 2)
            }
        }
        GameCardColumn {
            Text("Fim de jogo!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Você acertou $correct de ${questions.size} capas.")
            GameResultLine(score, maxOf(best, score), newBest, "pontos")
            Button(onClick = { matchId++ }, modifier = Modifier.fillMaxWidth()) { Text("Jogar de novo") }
        }
        return
    }

    val q = questions[index]
    GameCardColumn {
        Text(
            "Capa ${index + 1} de ${questions.size} · Acertos: $correct · Recorde: $best",
            style = MaterialTheme.typography.labelLarge
        )
        Text("Qual é a capa deste álbum?", style = MaterialTheme.typography.bodyMedium)
        Text(
            q.answer.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        if (q.answer.artist.isNotBlank()) {
            Text(q.answer.artist, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        for (rowStart in 0 until 4 step 2) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (i in rowStart until rowStart + 2) {
                    val option = q.options[i]
                    val chosen = picked
                    val borderColor = when {
                        chosen == null -> Color.Transparent
                        option.key == q.answer.key -> Color(0xFF2E7D32)
                        chosen == i -> MaterialTheme.colorScheme.error
                        else -> Color.Transparent
                    }
                    GameCoverImage(
                        path = option.artPath,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .border(4.dp, borderColor, RoundedCornerShape(12.dp))
                            .clickable(enabled = chosen == null) {
                                picked = i
                                if (option.key == q.answer.key) correct++
                            }
                    )
                }
            }
        }
        if (picked != null) {
            val ok = q.options[picked!!].key == q.answer.key
            Text(
                if (ok) "Certo! +$COVER_QUIZ_POINTS" else "Errou — a capa certa está em verde.",
                fontWeight = FontWeight.Bold
            )
            Button(
                onClick = { index++; picked = null },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (index == questions.size - 1) "Ver resultado" else "Próxima") }
        }
    }
}

// ======================================================================================
// LINHA DO TEMPO — ordenar álbuns por ano de lançamento
// ======================================================================================

private const val TIMELINE_POINTS_PER_HIT = 20
private const val TIMELINE_PERFECT_BONUS = 25

private data class TimelineAlbum(
    val key: String,
    val title: String,
    val artist: String,
    val artPath: String?,
    val year: Int
)

private fun buildTimelineAlbums(tracks: List<Track>): List<TimelineAlbum> =
    tracks.filter { it.album.isNotBlank() }
        .groupBy { gameAlbumKey(it) }
        .mapNotNull { (key, group) ->
            val year = group.mapNotNull { it.year }
                .filter { it in 1900..2100 }
                .groupingBy { it }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key
                ?: return@mapNotNull null
            TimelineAlbum(
                key = key,
                title = group.first().album.trim(),
                artist = gameAlbumArtistOf(group.first()),
                artPath = group.firstOrNull { !it.artPath.isNullOrBlank() }?.artPath,
                year = year
            )
        }

/** Até 5 álbuns de anos diferentes, embaralhados. */
private fun pickTimelineSet(albums: List<TimelineAlbum>): List<TimelineAlbum> =
    albums.shuffled().distinctBy { it.year }.take(5).shuffled()

@Composable
internal fun TimelineGame(tracks: List<Track>, best: Int, onResult: (Int, Boolean) -> Boolean) {
    val albums = remember(tracks) { buildTimelineAlbums(tracks) }
    if (albums.map { it.year }.distinct().size < 3) {
        EmptyGameCard(
            "Poucos álbuns com ano",
            "Para jogar é preciso ter pelo menos 3 álbuns com anos de lançamento diferentes nas tags."
        )
    } else {
        TimelineContent(albums, best, onResult)
    }
}

@Composable
private fun TimelineContent(
    albums: List<TimelineAlbum>,
    best: Int,
    onResult: (Int, Boolean) -> Boolean
) {
    var round by remember { mutableStateOf(0) }
    val items = remember(albums, round) { pickTimelineSet(albums) }
    val order = remember(round) { mutableStateListOf<Int>() }
    var revealed by remember(round) { mutableStateOf(false) }
    var newBest by remember(round) { mutableStateOf(false) }
    var score by remember(round) { mutableStateOf(0) }
    // rank[p] = índice do item que deve ficar na posição p (do mais antigo ao mais novo)
    val rank = remember(items) { items.indices.sortedBy { items[it].year } }

    GameCardColumn {
        Text("Recorde: $best", style = MaterialTheme.typography.labelLarge)
        Text(
            if (revealed) "Veja como ficou:"
            else "Toque nos álbuns do MAIS ANTIGO para o MAIS NOVO, na ordem em que foram lançados.",
            textAlign = TextAlign.Center
        )
        items.forEachIndexed { i, album ->
            val position = order.indexOf(i)
            val hit = revealed && position >= 0 && rank[position] == i
            val border = when {
                !revealed -> if (position >= 0) MaterialTheme.colorScheme.primary else Color.Transparent
                hit -> Color(0xFF2E7D32)
                else -> MaterialTheme.colorScheme.error
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(3.dp, border, RoundedCornerShape(12.dp))
                    .clickable(enabled = !revealed) {
                        if (position >= 0) order.removeAt(position) else order.add(i)
                    }
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (position >= 0) "${position + 1}º" else "–",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.size(36.dp),
                    textAlign = TextAlign.Center
                )
                GameCoverImage(album.artPath, Modifier.size(56.dp))
                Column(Modifier.weight(1f)) {
                    Text(album.title, fontWeight = FontWeight.SemiBold, maxLines = 2)
                    if (album.artist.isNotBlank()) {
                        Text(
                            album.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    if (revealed) {
                        Text("${album.year}", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (!revealed) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { order.clear() },
                    enabled = order.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) { Text("Limpar") }
                Button(
                    onClick = {
                        val hits = order.indices.count { p -> rank[p] == order[p] }
                        val perfect = hits == items.size
                        score = hits * TIMELINE_POINTS_PER_HIT + if (perfect) TIMELINE_PERFECT_BONUS else 0
                        newBest = onResult(score, perfect)
                        revealed = true
                    },
                    enabled = order.size == items.size,
                    modifier = Modifier.weight(1f)
                ) { Text("Confirmar") }
            }
        } else {
            Text(
                "Ordem certa: " + rank.joinToString(" → ") { "${items[it].title} (${items[it].year})" },
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
            GameResultLine(score, maxOf(best, score), newBest, "pontos")
            Button(onClick = { round++ }, modifier = Modifier.fillMaxWidth()) { Text("Nova rodada") }
        }
    }
}

// ======================================================================================
// QUAL A MAIS OUVIDA? — duelo de duas opções, sequência de acertos
// ======================================================================================

private enum class PlayKind(val label: String, val description: String) {
    TRACKS("Músicas", "Qual música você ouviu mais?"),
    ARTISTS("Artistas", "Qual artista você ouviu mais?"),
    ALBUMS("Álbuns", "Qual álbum você ouviu mais?")
}

private data class PlayEntity(
    val key: String,
    val title: String,
    val subtitle: String,
    val artPath: String?,
    val count: Int
)

private fun buildPlayEntities(
    tracks: List<Track>,
    kind: PlayKind,
    playCountOf: (String) -> Int,
    artistNamesOf: (Track) -> List<String>
): List<PlayEntity> {
    val counts = HashMap<String, Int>(tracks.size)
    for (t in tracks) counts[t.id] = playCountOf(t.id)
    return when (kind) {
        PlayKind.TRACKS -> tracks
            .filter { (counts[it.id] ?: 0) > 0 }
            .map { PlayEntity(it.id, it.title, it.artist, it.artPath, counts[it.id] ?: 0) }
        PlayKind.ARTISTS -> {
            // Usa o separador de artistas do app: uma faixa "A; B" conta para A e para B.
            val byArtist = HashMap<String, MutableList<Track>>()
            for (t in tracks) {
                val names = artistNamesOf(t).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                for (name in names) byArtist.getOrPut(name) { ArrayList() }.add(t)
            }
            byArtist.map { (name, group) ->
                PlayEntity(
                    name, name, "",
                    group.firstOrNull { !it.artPath.isNullOrBlank() }?.artPath,
                    group.sumOf { counts[it.id] ?: 0 }
                )
            }.filter { it.count > 0 }
        }
        PlayKind.ALBUMS -> tracks
            .filter { it.album.isNotBlank() }
            .groupBy { gameAlbumKey(it) }
            .map { (key, group) ->
                PlayEntity(
                    key,
                    group.first().album.trim(),
                    gameAlbumArtistOf(group.first()),
                    group.firstOrNull { !it.artPath.isNullOrBlank() }?.artPath,
                    group.sumOf { counts[it.id] ?: 0 }
                )
            }
            .filter { it.count > 0 }
    }
}

/** Sorteia um duelo; quanto maior a sequência, mais próximas as contagens dos dois lados. */
private fun pickPlayPair(entities: List<PlayEntity>, streak: Int): Pair<PlayEntity, PlayEntity>? {
    if (entities.size < 2) return null
    repeat(20) {
        val a = entities.random()
        val others = entities
            .filter { it.key != a.key && it.count != a.count }
            .sortedBy { abs(it.count - a.count) }
        if (others.isNotEmpty()) {
            val window = (others.size - streak * 3).coerceAtLeast(minOf(4, others.size))
            val b = others.take(window).random()
            return if (Random.nextBoolean()) a to b else b to a
        }
    }
    return null
}

@Composable
internal fun MostPlayedGame(
    tracks: List<Track>,
    playCountOf: (String) -> Int,
    artistNamesOf: (Track) -> List<String>,
    best: Int,
    onResult: (Int, Boolean) -> Boolean
) {
    var kind by remember { mutableStateOf<PlayKind?>(null) }
    val current = kind
    if (current == null) {
        GameCardColumn {
            Text("O que você quer comparar?", style = MaterialTheme.typography.titleMedium)
            PlayKind.values().forEach { k ->
                Button(onClick = { kind = k }, modifier = Modifier.fillMaxWidth()) { Text(k.label) }
            }
            Text("Recorde: $best acertos seguidos", style = MaterialTheme.typography.labelLarge)
        }
        return
    }

    val entities = remember(tracks, current) { buildPlayEntities(tracks, current, playCountOf, artistNamesOf) }
    var streak by remember(current) { mutableStateOf(0) }
    var pair by remember(entities) { mutableStateOf(pickPlayPair(entities, 0)) }
    var picked by remember(entities) { mutableStateOf<Int?>(null) }
    var over by remember(entities) { mutableStateOf(false) }
    var newBest by remember(entities) { mutableStateOf(false) }

    val duel = pair
    if (duel == null) {
        EmptyGameCard(
            "Histórico insuficiente",
            "Para jogar é preciso ter plays de pelo menos 2 itens com contagens diferentes. Ouça mais músicas!"
        )
        OutlinedButton(onClick = { kind = null }, modifier = Modifier.fillMaxWidth()) { Text("Trocar modo") }
        return
    }

    GameCardColumn {
        Text(
            "${current.description}\nSequência: $streak · Recorde: $best",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(duel.first, duel.second).forEachIndexed { i, entity ->
                val chosen = picked
                val other = if (i == 0) duel.second else duel.first
                val isWinner = entity.count > other.count
                val border = when {
                    chosen == null -> Color.Transparent
                    isWinner -> Color(0xFF2E7D32)
                    chosen == i -> MaterialTheme.colorScheme.error
                    else -> Color.Transparent
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .border(4.dp, border, RoundedCornerShape(14.dp))
                        .clickable(enabled = chosen == null && !over) {
                            picked = i
                            if (isWinner) {
                                streak++
                            } else {
                                over = true
                                newBest = onResult(streak, streak > 0)
                            }
                        }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GameCoverImage(entity.artPath, Modifier.fillMaxWidth().aspectRatio(1f))
                    Text(
                        entity.title,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                    if (entity.subtitle.isNotBlank()) {
                        Text(
                            entity.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                    if (chosen != null) {
                        Text(
                            if (entity.count == 1) "1 play" else "${entity.count} plays",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        if (over) {
            Text("Errou! Sequência final: $streak", fontWeight = FontWeight.Bold)
            GameResultLine(streak, maxOf(best, streak), newBest, "acertos seguidos")
            Button(
                onClick = {
                    streak = 0
                    over = false
                    picked = null
                    newBest = false
                    pair = pickPlayPair(entities, 0)
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Jogar de novo") }
        } else if (picked != null) {
            Text("Certo!", fontWeight = FontWeight.Bold)
            Button(
                onClick = {
                    picked = null
                    pair = pickPlayPair(entities, streak)
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Próxima") }
        }
        OutlinedButton(
            onClick = { kind = null },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Trocar modo") }
    }
}

// ======================================================================================
// FORCA — títulos de músicas, álbuns ou artistas (a única dica é a categoria)
// ======================================================================================

private const val HANG_MAX_ERRORS = 6

private enum class HangCategory(val label: String) {
    SONG("música"), ALBUM("álbum"), ARTIST("artista")
}

private enum class HangMode(val label: String, val category: HangCategory?) {
    SONG("Músicas", HangCategory.SONG),
    ALBUM("Álbuns", HangCategory.ALBUM),
    ARTIST("Artistas", HangCategory.ARTIST),
    ANY("Tudo misturado", null)
}

private class HangRound(val category: HangCategory, val text: String)

/** Letra/dígito sem acento (minúsculo), ou null se o caractere não é "chutável". */
private fun hangChar(c: Char): Char? =
    Normalizer.normalize(c.toString(), Normalizer.Form.NFD)
        .firstOrNull { it.isLetterOrDigit() }
        ?.lowercaseChar()

/** Só entram títulos cujas letras/dígitos cabem no teclado A–Z / 0–9, e de tamanho razoável. */
private fun isHangable(text: String): Boolean {
    val chars = text.mapNotNull { hangChar(it) }
    return chars.size in 3..28 && chars.all { it in 'a'..'z' || it in '0'..'9' }
}

private fun buildHangPools(
    tracks: List<Track>,
    artistNamesOf: (Track) -> List<String>
): Map<HangCategory, List<String>> {
    fun pool(values: Sequence<String>): List<String> =
        values.map { it.trim() }
            .filter { it.isNotEmpty() && isHangable(it) }
            .distinctBy { it.lowercase() }
            .toList()
    return mapOf(
        HangCategory.SONG to pool(tracks.asSequence().map { it.title }),
        HangCategory.ALBUM to pool(tracks.asSequence().map { it.album }),
        // separador de artistas do app: "A; B" vira dois nomes
        HangCategory.ARTIST to pool(tracks.asSequence().flatMap { artistNamesOf(it).asSequence() })
    )
}

private fun pickHangRound(
    pools: Map<HangCategory, List<String>>,
    mode: HangMode,
    previous: String?
): HangRound? {
    val categories = (mode.category?.let { listOf(it) } ?: HangCategory.values().toList())
        .filter { !pools[it].isNullOrEmpty() }
    if (categories.isEmpty()) return null
    val category = categories.random()
    val pool = pools.getValue(category)
    val text = pool.filter { it != previous }.ifEmpty { pool }.random()
    return HangRound(category, text)
}

@Composable
internal fun HangmanGame(
    tracks: List<Track>,
    artistNamesOf: (Track) -> List<String>,
    best: Int,
    onResult: (Int, Boolean) -> Boolean
) {
    val pools = remember(tracks) { buildHangPools(tracks, artistNamesOf) }
    var mode by remember { mutableStateOf<HangMode?>(null) }
    var round by remember { mutableStateOf<HangRound?>(null) }
    var guessed by remember { mutableStateOf(setOf<Char>()) }
    var reported by remember { mutableStateOf(false) }
    var newBest by remember { mutableStateOf(false) }

    fun startRound(m: HangMode) {
        round = pickHangRound(pools, m, round?.text)
        guessed = emptySet()
        reported = false
        newBest = false
    }

    val currentMode = mode
    if (currentMode == null) {
        GameCardColumn {
            Text("Escolha o que adivinhar", style = MaterialTheme.typography.titleMedium)
            HangMode.values().forEach { m ->
                Button(
                    onClick = { mode = m; startRound(m) },
                    enabled = m.category?.let { !pools[it].isNullOrEmpty() } ?: pools.values.any { it.isNotEmpty() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(m.label) }
            }
            Text("Recorde: $best pontos", style = MaterialTheme.typography.labelLarge)
        }
        return
    }

    val current = round
    if (current == null) {
        EmptyGameCard("Nada para sortear", "Não há títulos adequados para a forca nessa categoria.")
        OutlinedButton(onClick = { mode = null }, modifier = Modifier.fillMaxWidth()) { Text("Trocar categoria") }
        return
    }

    val needed = remember(current) { current.text.mapNotNull { hangChar(it) }.toSet() }
    val wrongs = guessed.count { it !in needed }
    val won = needed.all { it in guessed }
    val lost = wrongs >= HANG_MAX_ERRORS
    val finished = won || lost

    val finalScore = if (won) 100 + (HANG_MAX_ERRORS - wrongs) * 20 else 0
    LaunchedEffect(current, finished) {
        if (finished && !reported) {
            reported = true
            newBest = onResult(finalScore, won)
        }
    }

    val ink = MaterialTheme.colorScheme.onSurface
    GameCardColumn {
        Text(
            "Categoria: ${current.category.label}  ·  Erros: $wrongs/$HANG_MAX_ERRORS  ·  Recorde: $best",
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center
        )
        Canvas(Modifier.size(width = 150.dp, height = 170.dp)) {
            val w = size.width
            val h = size.height
            val stroke = 6f
            drawLine(ink, Offset(10f, h - 8f), Offset(w - 10f, h - 8f), stroke, StrokeCap.Round)
            drawLine(ink, Offset(w * 0.25f, h - 8f), Offset(w * 0.25f, 10f), stroke, StrokeCap.Round)
            drawLine(ink, Offset(w * 0.25f, 10f), Offset(w * 0.7f, 10f), stroke, StrokeCap.Round)
            drawLine(ink, Offset(w * 0.7f, 10f), Offset(w * 0.7f, 34f), stroke, StrokeCap.Round)
            val cx = w * 0.7f
            if (wrongs >= 1) drawCircle(ink, 16f, Offset(cx, 50f), style = Stroke(stroke))
            if (wrongs >= 2) drawLine(ink, Offset(cx, 66f), Offset(cx, 112f), stroke, StrokeCap.Round)
            if (wrongs >= 3) drawLine(ink, Offset(cx, 76f), Offset(cx - 22f, 98f), stroke, StrokeCap.Round)
            if (wrongs >= 4) drawLine(ink, Offset(cx, 76f), Offset(cx + 22f, 98f), stroke, StrokeCap.Round)
            if (wrongs >= 5) drawLine(ink, Offset(cx, 112f), Offset(cx - 20f, 146f), stroke, StrokeCap.Round)
            if (wrongs >= 6) drawLine(ink, Offset(cx, 112f), Offset(cx + 20f, 146f), stroke, StrokeCap.Round)
        }
        Text(
            text = current.text.map { ch ->
                val base = hangChar(ch)
                if (base == null) ch else if (finished || base in guessed) ch else '_'
            }.joinToString(" "),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = if (lost) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
        if (!finished) {
            val keys = ('a'..'z').toList() + if (needed.any { it in '0'..'9' }) ('0'..'9').toList() else emptyList()
            keys.chunked(7).forEach { rowKeys ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    rowKeys.forEach { key ->
                        val used = key in guessed
                        val hit = used && key in needed
                        OutlinedButton(
                            onClick = { guessed = guessed + key },
                            enabled = !used,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Text(
                                key.uppercaseChar().toString(),
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    hit -> Color(0xFF2E7D32)
                                    used -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                    if (rowKeys.size < 7) Spacer(Modifier.weight((7 - rowKeys.size).toFloat()))
                }
            }
        } else {
            Text(
                if (won) "Acertou!" else "Perdeu! Era: ${current.text}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            GameResultLine(finalScore, maxOf(best, finalScore), newBest, "pontos")
            Button(onClick = { startRound(currentMode) }, modifier = Modifier.fillMaxWidth()) { Text("Próxima palavra") }
        }
        OutlinedButton(onClick = { mode = null }, modifier = Modifier.fillMaxWidth()) { Text("Trocar categoria") }
    }
}

// ======================================================================================
// CAÇA-PALAVRAS — por álbum ou artista escolhido, sem dicas
// ======================================================================================

private const val WS_SIZE = 12
private const val WS_MAX_WORDS = 8
private const val WS_MIN_WORDS = 3

private class WsSource(val label: String, val words: List<String>)
private class WsPlaced(val word: String, val cells: List<Pair<Int, Int>>)
private class WsPuzzle(val grid: Array<CharArray>, val placed: List<WsPlaced>)

private fun wsWordsOf(title: String): List<String> =
    normalizeGameAnswer(title)
        .split(' ')
        .filter { w -> w.length in 4 until WS_SIZE && w.all { it in 'a'..'z' } }
        .map { it.uppercase() }

private fun buildWsSources(
    tracks: List<Track>,
    byArtist: Boolean,
    artistNamesOf: (Track) -> List<String>
): List<WsSource> {
    val groups: Map<String, List<Track>> = if (byArtist) {
        // separador de artistas do app: uma faixa "A; B" entra no grupo de A e no de B
        val map = HashMap<String, MutableList<Track>>()
        for (t in tracks) {
            val names = artistNamesOf(t).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            for (name in names) map.getOrPut(name) { ArrayList() }.add(t)
        }
        map
    } else {
        tracks.filter { it.album.isNotBlank() }.groupBy { gameAlbumKey(it) }
    }
    return groups.entries.mapNotNull { (key, group) ->
        val words = group.flatMap { wsWordsOf(it.title) }.distinct()
        if (words.size < WS_MIN_WORDS) return@mapNotNull null
        val first = group.first()
        val label = if (byArtist) key
        else first.album.trim() + gameAlbumArtistOf(first).let { if (it.isBlank()) "" else " — $it" }
        WsSource(label, words)
    }.sortedBy { it.label.lowercase() }
}

private fun generateWordSearch(words: List<String>): WsPuzzle {
    val n = WS_SIZE
    val chosen = words.shuffled().take(WS_MAX_WORDS).sortedByDescending { it.length }
    val grid = Array(n) { CharArray(n) { ' ' } }
    val placed = ArrayList<WsPlaced>()
    val dirs = listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1, 0 to -1, -1 to 0, -1 to -1, -1 to 1)
    for (w in chosen) {
        var ok = false
        var tries = 0
        while (!ok && tries < 300) {
            tries++
            val (dr, dc) = dirs.random()
            val r0 = Random.nextInt(n)
            val c0 = Random.nextInt(n)
            val r1 = r0 + dr * (w.length - 1)
            val c1 = c0 + dc * (w.length - 1)
            if (r1 !in 0 until n || c1 !in 0 until n) continue
            var fits = true
            for (i in w.indices) {
                val existing = grid[r0 + dr * i][c0 + dc * i]
                if (existing != ' ' && existing != w[i]) {
                    fits = false
                    break
                }
            }
            if (!fits) continue
            val cells = ArrayList<Pair<Int, Int>>()
            for (i in w.indices) {
                grid[r0 + dr * i][c0 + dc * i] = w[i]
                cells += (r0 + dr * i) to (c0 + dc * i)
            }
            placed += WsPlaced(w, cells)
            ok = true
        }
    }
    // Letras de preenchimento: 60% vêm das próprias palavras, para não "entregar" onde elas estão.
    val alphabet = ('A'..'Z').toList()
    val own = placed.flatMap { it.word.toList() }.ifEmpty { alphabet }
    for (r in 0 until n) {
        for (c in 0 until n) {
            if (grid[r][c] == ' ') {
                grid[r][c] = if (Random.nextInt(100) < 60) own.random() else alphabet.random()
            }
        }
    }
    return WsPuzzle(grid, placed)
}

/** Células na reta (8 direções) do início até onde o dedo está. */
private fun wsSnapLine(start: Pair<Int, Int>, pos: Offset, cellPx: Float): List<Pair<Int, Int>> {
    val cx = (start.second + 0.5f) * cellPx
    val cy = (start.first + 0.5f) * cellPx
    val dx = pos.x - cx
    val dy = pos.y - cy
    if (hypot(dx, dy) < cellPx * 0.5f) return listOf(start)
    val step = (atan2(dy, dx) / (PI / 4)).roundToInt()
    val dc = cos(step * PI / 4).roundToInt()
    val dr = sin(step * PI / 4).roundToInt()
    val len = ((dx * dc + dy * dr) / (cellPx * (dc * dc + dr * dr))).roundToInt().coerceAtLeast(0)
    val cells = ArrayList<Pair<Int, Int>>()
    for (i in 0..len) {
        val r = start.first + dr * i
        val c = start.second + dc * i
        if (r !in 0 until WS_SIZE || c !in 0 until WS_SIZE) break
        cells += r to c
    }
    return cells
}

private fun wsTime(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)

@Composable
internal fun WordSearchGame(
    tracks: List<Track>,
    artistNamesOf: (Track) -> List<String>,
    best: Int,
    onResult: (Int, Boolean) -> Boolean
) {
    var byArtist by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var hideList by remember { mutableStateOf(false) }
    var source by remember { mutableStateOf<WsSource?>(null) }
    var puzzle by remember { mutableStateOf<WsPuzzle?>(null) }
    var found by remember { mutableStateOf(setOf<String>()) }
    var foundCells by remember { mutableStateOf(setOf<Pair<Int, Int>>()) }
    var errors by remember { mutableStateOf(0) }
    var elapsed by remember { mutableStateOf(0) }
    var done by remember { mutableStateOf(false) }
    var gaveUp by remember { mutableStateOf(false) }
    var finalScore by remember { mutableStateOf(0) }
    var newBest by remember { mutableStateOf(false) }
    var dragStart by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var dragCells by remember { mutableStateOf(listOf<Pair<Int, Int>>()) }

    fun startPuzzle(src: WsSource) {
        source = src
        puzzle = generateWordSearch(src.words)
        found = emptySet()
        foundCells = emptySet()
        errors = 0
        elapsed = 0
        done = false
        gaveUp = false
        finalScore = 0
        newBest = false
        dragStart = null
        dragCells = emptyList()
    }

    fun finish(won: Boolean) {
        val p = puzzle ?: return
        val bonus = if (won) maxOf(0, p.placed.size * 30 - elapsed) else 0
        finalScore = (found.size * 100 + bonus - errors * 20).coerceAtLeast(0)
        newBest = onResult(finalScore, won)
        gaveUp = !won
        done = true
    }

    fun evaluate(cells: List<Pair<Int, Int>>) {
        val p = puzzle ?: return
        if (done || cells.size < 2) return
        val text = cells.map { p.grid[it.first][it.second] }.joinToString("")
        val match = p.placed.firstOrNull { it.word == text || it.word.reversed() == text }
        when {
            match == null -> errors++
            match.word in found -> Unit
            else -> {
                found = found + match.word
                foundCells = foundCells + cells
                if (found.size == p.placed.size) finish(won = true)
            }
        }
    }

    LaunchedEffect(puzzle, done) {
        while (puzzle != null && !done) {
            delay(1000)
            elapsed++
        }
    }

    val p = puzzle
    if (p == null) {
        // ---------- escolha da fonte ----------
        val sources = remember(tracks, byArtist) { buildWsSources(tracks, byArtist, artistNamesOf) }
        val shown = remember(sources, query) {
            val q = query.trim().lowercase()
            (if (q.isEmpty()) sources else sources.filter { it.label.lowercase().contains(q) }).take(40)
        }
        GameCardColumn {
            Text("Escolha de onde vêm as palavras", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!byArtist) {
                    Button(onClick = { byArtist = false }, modifier = Modifier.weight(1f)) { Text("Álbum") }
                    OutlinedButton(onClick = { byArtist = true; query = "" }, modifier = Modifier.weight(1f)) { Text("Artista") }
                } else {
                    OutlinedButton(onClick = { byArtist = false; query = "" }, modifier = Modifier.weight(1f)) { Text("Álbum") }
                    Button(onClick = { byArtist = true }, modifier = Modifier.weight(1f)) { Text("Artista") }
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                label = { Text(if (byArtist) "Buscar artista" else "Buscar álbum") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                Modifier.fillMaxWidth().clickable { hideList = !hideList },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = hideList, onCheckedChange = { hideList = it })
                Text("Modo extremo: esconder a lista de palavras")
            }
            Text(
                "As palavras vêm dos títulos das músicas (4+ letras). Sem dicas. Recorde: $best",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
            if (shown.isEmpty()) {
                Text("Nenhum resultado com 3+ palavras aproveitáveis.")
            }
            shown.forEach { src ->
                OutlinedButton(onClick = { startPuzzle(src) }, modifier = Modifier.fillMaxWidth()) {
                    Text("${src.label}  (${src.words.size})", maxLines = 1)
                }
            }
        }
        return
    }

    // ---------- partida ----------
    val dragSet = dragCells.toSet()
    val revealCells = if (gaveUp) {
        p.placed.filter { it.word !in found }.flatMap { it.cells }.toSet()
    } else {
        emptySet()
    }
    GameCardColumn {
        Text(
            "${source?.label.orEmpty()}\n⏱ ${wsTime(elapsed)}  ·  Achadas ${found.size}/${p.placed.size}  ·  Erros $errors",
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center
        )
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val boardDp: Dp = if (maxWidth < 440.dp) maxWidth else 440.dp
            val cellDp: Dp = boardDp / WS_SIZE
            val cellPx = with(LocalDensity.current) { cellDp.toPx() }
            Column(
                modifier = Modifier
                    .size(boardDp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .pointerInput(cellPx, p, done) {
                        if (done) return@pointerInput
                        detectDragGestures(
                            onDragStart = { offset ->
                                val c = (offset.x / cellPx).toInt()
                                val r = (offset.y / cellPx).toInt()
                                dragStart = if (r in 0 until WS_SIZE && c in 0 until WS_SIZE) r to c else null
                                dragCells = listOfNotNull(dragStart)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val s = dragStart
                                if (s != null) dragCells = wsSnapLine(s, change.position, cellPx)
                            },
                            onDragEnd = {
                                evaluate(dragCells)
                                dragCells = emptyList()
                                dragStart = null
                            },
                            onDragCancel = {
                                dragCells = emptyList()
                                dragStart = null
                            }
                        )
                    }
            ) {
                for (r in 0 until WS_SIZE) {
                    Row {
                        for (c in 0 until WS_SIZE) {
                            val cell = r to c
                            val bg = when {
                                cell in dragSet -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                cell in foundCells -> MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                                cell in revealCells -> MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                                else -> Color.Transparent
                            }
                            Box(
                                modifier = Modifier.size(cellDp).background(bg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    p.grid[r][c].toString(),
                                    fontSize = (cellDp.value * 0.5f).sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
        if (hideList) {
            Text(
                "Modo extremo: ${p.placed.size} palavras escondidas, sem lista.",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
        } else {
            p.placed.map { it.word }.sorted().chunked(3).forEach { rowWords ->
                Row(Modifier.fillMaxWidth()) {
                    rowWords.forEach { w ->
                        Text(
                            w,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium,
                            textDecoration = if (w in found) TextDecoration.LineThrough else TextDecoration.None
                        )
                    }
                    repeat(3 - rowWords.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        if (done) {
            Text(
                if (gaveUp) "Você desistiu — as palavras restantes estão em vermelho." else "Todas as palavras encontradas!",
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            GameResultLine(finalScore, maxOf(best, finalScore), newBest, "pontos")
            source?.let { src ->
                Button(onClick = { startPuzzle(src) }, modifier = Modifier.fillMaxWidth()) { Text("Novo caça-palavras (mesma fonte)") }
            }
        } else {
            OutlinedButton(onClick = { finish(won = false) }, modifier = Modifier.fillMaxWidth()) { Text("Desistir") }
        }
        OutlinedButton(
            onClick = { puzzle = null; source = null; done = false },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Trocar álbum/artista") }
    }
}

// ======================================================================================
// PONTUAÇÃO E RECORDES
// ======================================================================================

@Composable
internal fun RecordsPanel(version: Int, onReset: () -> Unit) {
    val context = LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }
    // 'version' muda quando uma partida é registrada, forçando a releitura.
    val records = remember(version) { GameId.values().map { it to GameScores.get(context, it) } }
    GameCardColumn {
        Text("Pontuação e recordes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        records.forEach { (id, rec) ->
            Column(Modifier.fillMaxWidth()) {
                Text(id.title, fontWeight = FontWeight.SemiBold)
                Text(
                    if (rec.played == 0) "Ainda não jogado"
                    else "Recorde: ${rec.best} ${id.unit} · Partidas: ${rec.played} · Vitórias: ${rec.wins}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        OutlinedButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Zerar recordes")
        }
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Zerar recordes?") },
            text = { Text("Apaga a pontuação e as partidas de todos os minijogos. Não dá para desfazer.") },
            confirmButton = {
                TextButton(onClick = {
                    GameScores.resetAll(context)
                    confirmReset = false
                    onReset()
                }) { Text("Zerar") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancelar") } }
        )
    }
}


// ======================================================================================
// JOGO DA MEMÓRIA — pares de capas com animação de virar
// ======================================================================================

private data class MemoryGameCardData(val id: Int, val album: CoverAlbum)

@Composable
internal fun MemoryGame(
    tracks: List<Track>,
    best: Int,
    onResult: (Int, Boolean) -> Boolean
) {
    val albums = remember(tracks) { buildCoverAlbums(tracks) }
    if (albums.size < 2) {
        EmptyGameCard(
            "Poucas capas diferentes",
            "Para jogar, adicione pelo menos dois álbuns com capas diferentes à biblioteca."
        )
        return
    }

    var round by remember { mutableStateOf(0) }
    val cards = remember(albums, round) {
        albums.shuffled().take(6)
            .flatMap { album -> listOf(album, album) }
            .shuffled()
            .mapIndexed { index, album -> MemoryGameCardData(index, album) }
    }
    val totalPairs = cards.size / 2
    var opened by remember(round) { mutableStateOf(emptyList<Int>()) }
    var matched by remember(round) { mutableStateOf(emptySet<Int>()) }
    var moves by remember(round) { mutableStateOf(0) }
    var complete by remember(round) { mutableStateOf(false) }
    var newBest by remember(round) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun reveal(cardId: Int) {
        if (complete || cardId in matched || cardId in opened || opened.size >= 2) return
        val next = opened + cardId
        if (next.size == 1) {
            opened = next
            return
        }
        moves++
        val isMatch = cards[next[0]].album.key == cards[next[1]].album.key
        if (isMatch) {
            matched = matched + next
            opened = emptyList()
            if (matched.size == cards.size) {
                val score = (totalPairs * 1_000 - moves * 30).coerceAtLeast(0)
                complete = true
                newBest = onResult(score, true)
            }
        } else {
            opened = next
            scope.launch {
                delay(850)
                opened = emptyList()
            }
        }
    }

    GameCardColumn {
        Text("Encontre todos os pares de capas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Jogadas: $moves · Pares: ${matched.size / 2}/$totalPairs · Recorde: $best", style = MaterialTheme.typography.labelLarge)
        cards.chunked(4).forEach { rowCards ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowCards.forEach { card ->
                    val isFaceUp = card.id in opened || card.id in matched
                    MemoryGameCard(
                        album = card.album,
                        faceUp = isFaceUp,
                        matched = card.id in matched,
                        onClick = { reveal(card.id) },
                        modifier = Modifier.weight(1f).aspectRatio(1f)
                    )
                }
                repeat(4 - rowCards.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (complete) {
            val score = (totalPairs * 1_000 - moves * 30).coerceAtLeast(0)
            Text("Todos os pares encontrados!", fontWeight = FontWeight.Bold)
            GameResultLine(score, maxOf(best, score), newBest, "pontos")
            Button(onClick = { round++ }, modifier = Modifier.fillMaxWidth()) { Text("Jogar de novo") }
        }
    }
}

@Composable
private fun MemoryGameCard(
    album: CoverAlbum,
    faceUp: Boolean,
    matched: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(
        targetValue = if (faceUp) 180f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "memory-card-flip"
    )
    val density = LocalDensity.current
    Box(
        modifier = modifier
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density.density
            }
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = if (matched) 3.dp else 1.dp,
                color = if (matched) Color(0xFF2E7D32) else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(enabled = !faceUp, onClick = onClick)
    ) {
        if (rotation < 90f) {
            MemoryCardBack(Modifier.fillMaxSize())
        } else {
            GameCoverImage(
                path = album.artPath,
                modifier = Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }
            )
        }
    }
}

/**
 * O usuário pode adicionar a imagem manualmente como res/drawable/memory_card.png.
 * A resolução dinâmica mantém o app compilável mesmo antes desse recurso ser adicionado.
 */
@Composable
private fun MemoryCardBack(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val backResourceId = remember(context) {
        context.resources.getIdentifier("memory_card", "drawable", context.packageName)
    }
    if (backResourceId != 0) {
        Image(
            painter = painterResource(backResourceId),
            contentDescription = "Verso da carta",
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(Color(0xFF24305E)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("♫", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                Text("LYRON", color = Color.White.copy(alpha = 0.85f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ======================================================================================
// QUEBRA-CABEÇA — reorganize os recortes da capa (4×4, 6×6 ou 7×7)
// ======================================================================================

@Composable
private fun LegacyCoverPuzzleGame(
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
    if (gridSize == 0) {
        GameCardColumn {
            Text("Escolha a dificuldade", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Monte a capa trocando duas peças por vez.", textAlign = TextAlign.Center)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(4 to "Fácil\n16 peças", 6 to "Médio\n36 peças", 7 to "Difícil\n49 peças").forEach { (size, label) ->
                    Button(onClick = { gridSize = size }, modifier = Modifier.weight(1f)) {
                        Text(label, textAlign = TextAlign.Center)
                    }
                }
            }
            Text("Recorde: $best pontos", style = MaterialTheme.typography.labelLarge)
        }
        return
    }

    val album = remember(albums, round, gridSize) { albums.random() }
    val image by produceState<ImageBitmap?>(null, album.artPath) {
        value = withContext(Dispatchers.IO) { decodeGameCover(album.artPath, 1_400) }
    }
    val tileCount = gridSize * gridSize
    var tiles by remember(round, gridSize, album.key) { mutableStateOf(shuffledPuzzleTiles(tileCount)) }
    var selected by remember(round, gridSize, album.key) { mutableStateOf<Int?>(null) }
    var moves by remember(round, gridSize, album.key) { mutableStateOf(0) }
    var complete by remember(round, gridSize, album.key) { mutableStateOf(false) }
    var newBest by remember(round, gridSize, album.key) { mutableStateOf(false) }

    fun selectTile(index: Int) {
        if (complete) return
        val first = selected
        if (first == null) {
            selected = index
        } else if (first == index) {
            selected = null
        } else {
            val rearranged = tiles.toMutableList()
            val temp = rearranged[first]
            rearranged[first] = rearranged[index]
            rearranged[index] = temp
            tiles = rearranged
            selected = null
            moves++
            if (rearranged.indices.all { rearranged[it] == it }) {
                complete = true
                val score = (1_000 - moves * 12 - (gridSize - 4) * 60).coerceAtLeast(100)
                newBest = onResult(score, true)
            }
        }
    }

    GameCardColumn {
        Text("${album.title} · ${gridSize * gridSize} peças", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text("Toque em duas peças para trocar · Movimentos: $moves · Recorde: $best", style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        if (image == null) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                Text("Carregando capa…")
            }
        } else {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                for (row in 0 until gridSize) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        for (column in 0 until gridSize) {
                            val position = row * gridSize + column
                            val tile = tiles[position]
                            PuzzleTile(
                                image = image!!,
                                sourceTile = tile,
                                gridSize = gridSize,
                                highlighted = selected == position,
                                correctlyPlaced = tile == position,
                                onClick = { selectTile(position) },
                                modifier = Modifier.weight(1f).aspectRatio(1f)
                            )
                        }
                    }
                }
            }
        }
        if (complete) {
            val score = (1_000 - moves * 12 - (gridSize - 4) * 60).coerceAtLeast(100)
            Text("Capa montada!", fontWeight = FontWeight.Bold)
            GameResultLine(score, maxOf(best, score), newBest, "pontos")
            Button(onClick = { round++ }, modifier = Modifier.fillMaxWidth()) { Text("Nova capa") }
        }
        OutlinedButton(onClick = { gridSize = 0 }, modifier = Modifier.fillMaxWidth()) { Text("Trocar dificuldade") }
    }
}

private fun shuffledPuzzleTiles(count: Int): List<Int> {
    var shuffled: List<Int>
    do {
        shuffled = (0 until count).shuffled()
    } while (shuffled.indices.all { shuffled[it] == it })
    return shuffled
}

@Composable
private fun PuzzleTile(
    image: ImageBitmap,
    sourceTile: Int,
    gridSize: Int,
    highlighted: Boolean,
    correctlyPlaced: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .background(Color.Black)
            .clickable(onClick = onClick)
            .border(
                1.dp,
                when {
                    highlighted -> MaterialTheme.colorScheme.primary
                    correctlyPlaced -> Color(0x884CAF50)
                    else -> Color(0xAAFFFFFF)
                }
            )
    ) {
        val cropSize = minOf(image.width, image.height)
        val cropLeft = (image.width - cropSize) / 2
        val cropTop = (image.height - cropSize) / 2
        val sourceColumn = sourceTile % gridSize
        val sourceRow = sourceTile / gridSize
        val left = cropSize * sourceColumn / gridSize
        val top = cropSize * sourceRow / gridSize
        val right = cropSize * (sourceColumn + 1) / gridSize
        val bottom = cropSize * (sourceRow + 1) / gridSize
        drawImage(
            image = image,
            srcOffset = IntOffset(cropLeft + left, cropTop + top),
            srcSize = IntSize(right - left, bottom - top),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
            filterQuality = FilterQuality.Medium
        )
    }
}
