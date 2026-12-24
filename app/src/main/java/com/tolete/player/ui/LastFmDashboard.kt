package com.tolete.player.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.tolete.player.data.ArtistImageResolver
import com.tolete.player.data.ArtistMetaStore
import com.tolete.player.data.LastFmClient
import com.tolete.player.data.LastFmHistoryStore
import com.tolete.player.data.LastFmClient.ChartItem
import com.tolete.player.data.LastFmClient.ChartKind
import com.tolete.player.data.LastFmClient.ScrobbleItem
import com.tolete.player.data.LastFmScrobbler
import com.tolete.player.data.ScrobbleEdits
import com.tolete.player.data.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class LfTab { SCROBBLES, LOVED, DATA, PROFILE }

private enum class LfRange(val label: String) {
    WEEK("Semanal"), MONTH("Mensal"), YEAR("Anual"), ALL("Tempo todo")
}

private val ptBr = Locale("pt", "BR")

private val lfTabs = listOf(
    GlassTab(LfTab.SCROBBLES, Icons.Rounded.History, "Scrobbles"),
    GlassTab(LfTab.LOVED, Icons.Rounded.Favorite, "Favoritos"),
    GlassTab(LfTab.DATA, Icons.Rounded.BarChart, "Dados"),
    GlassTab(LfTab.PROFILE, Icons.Rounded.Person, "Perfil")
)

// ---------------------------------------------------------------------------------------------
// Nomes originais (caminho inverso das edições de scrobble)
// ---------------------------------------------------------------------------------------------

/**
 * O Last.fm guarda os nomes DEPOIS das edições (manuais salvas + regras automáticas). Aqui o
 * caminho é invertido: aplicamos as mesmas regras a cada faixa da biblioteca e indexamos o
 * resultado; assim, o nome que está no Last.fm leva de volta à faixa local, e mostramos as
 * tags originais (título/artista/álbum do arquivo).
 */
internal class OriginalResolver(tracks: List<Track>) {
    private val trackByKey = HashMap<String, Track>(tracks.size * 2)
    private val artistByKey = HashMap<String, String>()
    private val albumByKey = HashMap<String, Pair<String, String>>()
    private val sentTrackByOriginalKey = HashMap<String, Pair<String, String>>()
    private val sentArtistByOriginalKey = HashMap<String, String>()
    private val sentAlbumByOriginalKey = HashMap<String, Pair<String, String>>()
    private val albumArtByKey = HashMap<String, String>()
    private val artistCoverByKey = HashMap<String, String>()

    init {
        // 1) como o Last.fm recebeu (edições + regras automáticas)
        for (t in tracks) {
            val m = LastFmScrobbler.metaFor(t)
            val localArtist = ScrobbleEdits.firstArtist(t.artist)
            sentTrackByOriginalKey.putIfAbsent(ScrobbleEdits.key(localArtist, t.title), m.artist to m.track)
            sentArtistByOriginalKey.putIfAbsent(ScrobbleEdits.key(localArtist, ""), m.artist)
            if (t.album.isNotBlank() && m.album.isNotBlank()) {
                val localAlbumArtist = ScrobbleEdits.firstArtist(t.albumArtist.ifBlank { t.artist })
                val sentAlbumArtist = m.albumArtist.ifBlank { m.artist }
                sentAlbumByOriginalKey.putIfAbsent(ScrobbleEdits.key(localAlbumArtist, t.album), sentAlbumArtist to m.album)
                sentAlbumByOriginalKey.putIfAbsent(ScrobbleEdits.key(localArtist, t.album), sentAlbumArtist to m.album)
            }
            trackByKey.putIfAbsent(ScrobbleEdits.key(m.artist, m.track), t)
            artistByKey.putIfAbsent(ScrobbleEdits.key(m.artist, ""), t.artist)
            t.artPath?.takeIf { it.isNotBlank() }?.let { p ->
                artistCoverByKey.putIfAbsent(ScrobbleEdits.key(m.artist, ""), p)
                if (m.album.isNotBlank()) {
                    albumArtByKey.putIfAbsent(ScrobbleEdits.key(m.artist, m.album), p)
                    if (m.albumArtist.isNotBlank()) albumArtByKey.putIfAbsent(ScrobbleEdits.key(m.albumArtist, m.album), p)
                }
            }
            if (m.album.isNotBlank()) {
                val shown = t.albumArtist.ifBlank { t.artist } to t.album
                albumByKey.putIfAbsent(ScrobbleEdits.key(m.artist, m.album), shown)
                if (m.albumArtist.isNotBlank()) {
                    albumByKey.putIfAbsent(ScrobbleEdits.key(m.albumArtist, m.album), shown)
                }
            }
        }
        // 2) tags cruas (scrobbles antigos, feitos antes de qualquer edição)
        for (t in tracks) {
            trackByKey.putIfAbsent(ScrobbleEdits.key(t.artist, t.title), t)
            artistByKey.putIfAbsent(ScrobbleEdits.key(t.artist, ""), t.artist)
            t.artPath?.takeIf { it.isNotBlank() }?.let { p ->
                artistCoverByKey.putIfAbsent(ScrobbleEdits.key(t.artist, ""), p)
                if (t.album.isNotBlank()) albumArtByKey.putIfAbsent(ScrobbleEdits.key(t.artist, t.album), p)
            }
            if (t.album.isNotBlank()) {
                albumByKey.putIfAbsent(
                    ScrobbleEdits.key(t.artist, t.album),
                    t.albumArtist.ifBlank { t.artist } to t.album
                )
            }
        }
    }

    /** (artista, título) originais. */
    fun track(artist: String, title: String): Pair<String, String> {
        trackByKey[ScrobbleEdits.key(artist, title)]?.let { return ScrobbleEdits.firstArtist(it.artist) to it.title }
        ScrobbleEdits.reverseManual(artist, title)?.let { return it.artist to it.track }
        return ScrobbleEdits.firstArtist(artist) to title
    }

    /** Faixa local que originou um nome Last.fm/original, para pesquisar também metadados antigos. */
    fun trackRef(artist: String, title: String): Track? =
        trackByKey[ScrobbleEdits.key(artist, title)]

    /** Sempre um único artista: o primeiro, pelos separadores da Biblioteca. */
    fun artist(name: String): String =
        ScrobbleEdits.firstArtist(artistByKey[ScrobbleEdits.key(name, "")] ?: name)

    // ----- capas locais (arquivos do app) -----

    /** Capa local da faixa (aceita o nome do Last.fm ou o original). */
    fun trackArt(artist: String, title: String): String? =
        trackByKey[ScrobbleEdits.key(artist, title)]?.artPath?.takeIf { it.isNotBlank() }

    fun albumArt(artist: String, album: String): String? =
        albumArtByKey[ScrobbleEdits.key(artist, album)]

    /** Foto salva do artista; se não houver, a capa de uma faixa dele. */
    fun artistArt(name: String): String? =
        ArtistMetaStore.cachedPhotoPath(artist(name)) ?: artistCoverByKey[ScrobbleEdits.key(name, "")]

    /** (artista, álbum) originais. */
    fun album(artist: String, album: String): Pair<String, String> =
        (albumByKey[ScrobbleEdits.key(artist, album)] ?: (artist to album))
            .let { (a, al) -> ScrobbleEdits.firstArtist(a) to al }

    /** Identificadores para consultar no Last.fm, sem aplicar a reversão usada nos rótulos. */
    fun scrobbleTrack(artist: String, title: String): Pair<String, String> =
        sentTrackByOriginalKey[ScrobbleEdits.key(artist, title)]
            ?: ScrobbleEdits.apply(ScrobbleEdits.Meta(title, artist, "", "")).let { it.artist to it.track }

    fun scrobbleArtist(artist: String): String =
        sentArtistByOriginalKey[ScrobbleEdits.key(artist, "")] ?: artist

    fun scrobbleAlbum(artist: String, album: String): Pair<String, String> =
        sentAlbumByOriginalKey[ScrobbleEdits.key(artist, album)] ?: (artist to album)
}

private fun mergeTracks(items: List<ChartItem>, r: OriginalResolver?): List<ChartItem> {
    if (r == null) return items
    val map = LinkedHashMap<String, ChartItem>()
    for (i in items) {
        val (a, t) = r.track(i.artist, i.name)
        val k = ScrobbleEdits.key(a, t)
        val cur = map[k]
        map[k] = if (cur == null) ChartItem(t, a, i.plays) else cur.copy(plays = cur.plays + i.plays)
    }
    return map.values.sortedByDescending { it.plays }
}

private fun mergeArtists(items: List<ChartItem>, r: OriginalResolver?): List<ChartItem> {
    if (r == null) return items
    val map = LinkedHashMap<String, ChartItem>()
    for (i in items) {
        val a = r.artist(i.name)
        val k = ScrobbleEdits.key(a, "")
        val cur = map[k]
        map[k] = if (cur == null) ChartItem(a, "", i.plays) else cur.copy(plays = cur.plays + i.plays)
    }
    return map.values.sortedByDescending { it.plays }
}

private fun mergeAlbums(items: List<ChartItem>, r: OriginalResolver?): List<ChartItem> {
    if (r == null) return items
    val map = LinkedHashMap<String, ChartItem>()
    for (i in items) {
        val (a, al) = r.album(i.artist, i.name)
        val k = ScrobbleEdits.key(a, al)
        val cur = map[k]
        map[k] = if (cur == null) ChartItem(al, a, i.plays) else cur.copy(plays = cur.plays + i.plays)
    }
    return map.values.sortedByDescending { it.plays }
}

// ---------------------------------------------------------------------------------------------
// Períodos e buckets do gráfico
// ---------------------------------------------------------------------------------------------

private data class BucketSpec(val label: String, val fromSec: Long, val toSec: Long, val current: Boolean)

private data class RangeSpec(val title: String, val buckets: List<BucketSpec>) {
    val fromSec: Long get() = buckets.first().fromSec
    val toSec: Long get() = buckets.last().toSec
}

private data class PeriodIndexOption(val range: LfRange, val offset: Int, val title: String)

private fun buildPeriodIndexOptions(range: LfRange, nowMs: Long): List<PeriodIndexOption> {
    // "Tempo todo" já agrega por ano; o índice permite abrir um desses anos em detalhe mensal.
    val indexedRange = if (range == LfRange.ALL) LfRange.YEAR else range
    val oldest = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, 2002)
        set(Calendar.MONTH, Calendar.JANUARY)
        set(Calendar.DAY_OF_MONTH, 1)
        startOfDay(this)
    }.timeInMillis
    val options = ArrayList<PeriodIndexOption>()
    var offset = 0
    while (options.size < 2_000) {
        val period = buildRange(indexedRange, offset, nowMs)
        val firstBucketStart = period.buckets.firstOrNull()?.fromSec?.times(1000L) ?: break
        if (firstBucketStart < oldest) break
        val title = if (indexedRange == LfRange.WEEK && offset < -1) {
            val start = java.util.Date(period.buckets.first().fromSec * 1000L)
            val end = java.util.Date((period.buckets.last().toSec - 1L) * 1000L)
            val dateFormat = SimpleDateFormat("dd/MM/yy", ptBr)
            "${dateFormat.format(start)} – ${dateFormat.format(end)}"
        } else period.title
        options += PeriodIndexOption(indexedRange, offset, title)
        offset--
    }
    return options
}

private data class RawData(
    val counts: List<Int>,
    val tracks: List<ChartItem>,
    val artists: List<ChartItem>,
    val albums: List<ChartItem>
)

private data class DetailTarget(
    val artist: String,
    val title: String,
    val album: String? = null,
    val mode: String = "track",
    /** Nomes EXATOS da linha no CSV (a lista mostra os nomes originais da biblioteca, que podem diferir). */
    val rawArtist: String? = null,
    val rawTitle: String? = null
)

private val weekdayNames = arrayOf("Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb")
private val monthNames = arrayOf("Jan", "Fev", "Mar", "Abr", "Mai", "Jun", "Jul", "Ago", "Set", "Out", "Nov", "Dez")

private fun startOfDay(c: Calendar) {
    c.set(Calendar.HOUR_OF_DAY, 0)
    c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0)
    c.set(Calendar.MILLISECOND, 0)
}

private fun buildRange(range: LfRange, offset: Int, nowMs: Long): RangeSpec {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
    startOfDay(cal)
    fun sec(c: Calendar) = c.timeInMillis / 1000L
    fun isNow(fromSec: Long, toSec: Long) = nowMs / 1000L in fromSec until toSec

    return when (range) {
        // Plays por dia da semana (domingo → sábado)
        LfRange.WEEK -> {
            val dow = cal.get(Calendar.DAY_OF_WEEK) // 1=Dom … 7=Sáb
            val daysFromSunday = dow - Calendar.SUNDAY
            cal.add(Calendar.DAY_OF_YEAR, -daysFromSunday)
            cal.add(Calendar.WEEK_OF_YEAR, offset)
            val fmt = SimpleDateFormat("dd/MM", ptBr)
            val startLabel = fmt.format(cal.time)
            val buckets = ArrayList<BucketSpec>(7)
            val labels = arrayOf("Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb")
            repeat(7) { i ->
                val from = sec(cal)
                cal.add(Calendar.DAY_OF_YEAR, 1)
                val to = sec(cal)
                buckets.add(BucketSpec(labels[i], from, to, isNow(from, to)))
            }
            val endLabel = fmt.format(java.util.Date((buckets.last().toSec - 1) * 1000L))
            val title = when (offset) {
                0 -> "Esta semana ($startLabel – $endLabel)"
                -1 -> "Semana passada ($startLabel – $endLabel)"
                else -> "$startLabel – $endLabel"
            }
            RangeSpec(title, buckets)
        }
        // Todo o histórico — gráfico por ano
        LfRange.ALL -> {
            val nowYear = cal.get(Calendar.YEAR)
            val startYear = maxOf(2002, nowYear - 15)
            val buckets = ArrayList<BucketSpec>()
            for (y in startYear..nowYear) {
                val a = Calendar.getInstance().apply {
                    clear()
                    set(Calendar.YEAR, y)
                    set(Calendar.MONTH, Calendar.JANUARY)
                    set(Calendar.DAY_OF_MONTH, 1)
                    startOfDay(this)
                }
                val b = Calendar.getInstance().apply {
                    clear()
                    set(Calendar.YEAR, y + 1)
                    set(Calendar.MONTH, Calendar.JANUARY)
                    set(Calendar.DAY_OF_MONTH, 1)
                    startOfDay(this)
                }
                val from = sec(a)
                val to = sec(b)
                buckets.add(BucketSpec(y.toString(), from, to, isNow(from, to)))
            }
            RangeSpec("Tempo todo", buckets)
        }
        // Plays por semana do mês (blocos de 7 dias a partir do dia 1)
        LfRange.MONTH -> {
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.add(Calendar.MONTH, offset)
            val daysIn = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val buckets = ArrayList<BucketSpec>(5)
            var d = 1
            while (d <= daysIn) {
                val endDay = minOf(d + 6, daysIn)
                val a = cal.clone() as Calendar
                a.set(Calendar.DAY_OF_MONTH, d)
                val b = cal.clone() as Calendar
                b.set(Calendar.DAY_OF_MONTH, endDay)
                b.add(Calendar.DAY_OF_MONTH, 1)
                val from = sec(a)
                val to = sec(b)
                buckets.add(BucketSpec("$d–$endDay", from, to, isNow(from, to)))
                d += 7
            }
            val title = SimpleDateFormat("MMMM 'de' yyyy", ptBr).format(cal.time)
                .replaceFirstChar { it.titlecase(ptBr) }
            RangeSpec(title, buckets)
        }
        // Plays por mês do ano
        LfRange.YEAR -> {
            cal.set(Calendar.DAY_OF_YEAR, 1)
            cal.add(Calendar.YEAR, offset)
            val year = cal.get(Calendar.YEAR)
            val buckets = ArrayList<BucketSpec>(12)
            for (m in 0 until 12) {
                val a = cal.clone() as Calendar
                a.set(Calendar.MONTH, m)
                a.set(Calendar.DAY_OF_MONTH, 1)
                val b = a.clone() as Calendar
                b.add(Calendar.MONTH, 1)
                val from = sec(a)
                val to = sec(b)
                buckets.add(BucketSpec(monthNames[m], from, to, isNow(from, to)))
            }
            RangeSpec(year.toString(), buckets)
        }
    }
}

/** Contagens por bucket + rankings do intervalo, calculados só a partir do CSV local. */
@Suppress("UNUSED_PARAMETER")
private suspend fun loadRaw(user: String, spec: RangeSpec, sem: Semaphore): RawData? =
    withContext(Dispatchers.Default) {
        val nowSec = System.currentTimeMillis() / 1000L
        // "Tempo todo" (vários anos): rankings sobre o histórico inteiro
        val isAllTimeYears = spec.title == "Tempo todo" && spec.buckets.size > 1
        val counts = spec.buckets.map { b ->
            if (b.fromSec > nowSec) 0 else LastFmHistoryStore.countBetween(b.fromSec, b.toSec)
        }
        val fromForChart = if (isAllTimeYears) null else spec.fromSec
        val toForChart = if (isAllTimeYears) null else spec.toSec
        RawData(
            counts,
            LastFmHistoryStore.chart(ChartKind.TRACKS, fromForChart, toForChart),
            LastFmHistoryStore.chart(ChartKind.ARTISTS, fromForChart, toForChart),
            LastFmHistoryStore.chart(ChartKind.ALBUMS, fromForChart, toForChart)
        )
    }

// ---------------------------------------------------------------------------------------------
// Tela
// ---------------------------------------------------------------------------------------------

@Composable
fun LastFmDashboardScreen(
    tracks: List<Track>,
    appColors: AppColors,
    onBack: () -> Unit,
    /** Adiciona faixas (ids da biblioteca) aos favoritos do app; devolve quantas eram novas. */
    onAddFavorites: (List<String>) -> Int = { 0 }
) {
    val retroVideoState by com.tolete.player.video.RetrospectiveVideoGenerator.state.collectAsState()
    val retroVideoRunning = retroVideoState as? com.tolete.player.video.RetrospectiveVideoGenerator.State.Running
    var hiddenCardVideoGeneration by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(retroVideoRunning?.generationId) { hiddenCardVideoGeneration = null }
    // Back tratado em TolereApp (com prioridade sobre Now Playing quando ambos abertos).
    // Mantém handler local desabilitado via callback do pai quando NP está aberto.

    val user by LastFmScrobbler.username.collectAsStateWithLifecycle()
    val editsVersion by ScrobbleEdits.version.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf(LfTab.SCROBBLES) }
    val expiredOnEntry = remember(user) {
        user?.takeIf { it.isNotBlank() }?.let(LastFmClient::beginDashboardSession) ?: false
    }
    var refreshKey by remember(user) { mutableIntStateOf(if (expiredOnEntry) 1 else 0) }
    // Sobe após importar favoritos para a lista da aba Favoritos recarregar.
    var favoritesVersion by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    // O dashboard lê só o CSV local: sobe a cada novo scrobble/importação para as telas recarregarem.
    val historyVersion by LastFmHistoryStore.version.collectAsStateWithLifecycle()

    LaunchedEffect(user, refreshKey) {
        if (user.isNullOrBlank()) return@LaunchedEffect
        delay(LastFmClient.DASHBOARD_CACHE_TTL_MS)
        LastFmClient.clearReadCache()
        LastFmClient.touchDashboardAccess(user!!)
        refreshKey++
    }

    // Índice dos nomes originais; refeito quando a biblioteca ou as edições mudam
    val resolver by produceState<OriginalResolver?>(null, tracks, editsVersion) {
        value = withContext(Dispatchers.Default) { OriginalResolver(tracks) }
    }

    val backdrop = rememberGraphicsLayer()
    val navPadding = 110.dp

    Box(
        Modifier
            .fillMaxSize()
            // impede toques de "vazar" para a tela de baixo
            .clickable(enabled = true, indication = null,
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            ) { }
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    if (GlassConfig.quality == GlassQuality.LIGHT) {
                        drawContent()
                    } else {
                        backdrop.record { this@drawWithContent.drawContent() }
                        drawLayer(backdrop)
                    }
                }
        ) {
            FloatingGradientBackground(appColors, Modifier.matchParentSize())
            FloatingIconsBackground(kind = "lastfm")
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                // Cabeçalho
                Row(
                    Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Voltar", tint = Color.White)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Scrobbles", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        Text(
                            user?.takeIf { it.isNotBlank() }?.let { "@$it · histórico local" } ?: "histórico local",
                            fontSize = 12.sp, color = Color.White.copy(0.6f), maxLines = 1
                        )
                    }
                    IconButton(onClick = {
                        LastFmClient.clearReadCache()
                        user?.takeIf { it.isNotBlank() }?.let(LastFmClient::touchDashboardAccess)
                        // Só recarrega a partir do CSV local (nada é baixado do Last.fm aqui)
                        refreshKey++
                    }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Atualizar", tint = appColors.accent)
                    }
                }

                val u = user.orEmpty()
                run {
                    Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)) {
                        when (tab) {
                            LfTab.SCROBBLES -> ScrobbleList(u, false, refreshKey + historyVersion, resolver, appColors, navPadding, tracks)
                            LfTab.LOVED -> ScrobbleList(
                                u, true, refreshKey + favoritesVersion, resolver, appColors, navPadding, tracks,
                                onAddFavorites = onAddFavorites,
                                onFavoritesImported = { favoritesVersion++ }
                            )
                            LfTab.DATA -> DataTab(u, refreshKey + historyVersion, resolver, appColors, navPadding)
                            LfTab.PROFILE -> ProfileTab(u, refreshKey + historyVersion, resolver, appColors, navPadding)
                        }
                    }
                }
            }
        }

        // Mesma barra de vidro da tela inicial, com as abas do dashboard
        LiquidGlassTabBar(
            items = lfTabs,
            selected = tab,
            onSelected = { tab = it },
            backdrop = backdrop,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        )
        // Os vídeos em lote têm seu diálogo no RetrospectiveExportSheet; esta é a única
        // instância para os geradores individuais dos info cards Last.fm.
        if (retroVideoRunning != null && !retroVideoRunning.batch &&
            hiddenCardVideoGeneration != retroVideoRunning.generationId
        ) {
            RetrospectiveVideoProgressDialog(
                running = retroVideoRunning,
                onCancel = { com.tolete.player.video.RetrospectiveVideoGenerator.cancel() },
                onHide = { hiddenCardVideoGeneration = retroVideoRunning.generationId }
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Histórico de scrobbles / Favoritos (lista paginada)
// ---------------------------------------------------------------------------------------------

@Composable
private fun ScrobbleList(
    user: String,
    loved: Boolean,
    refreshKey: Int,
    resolver: OriginalResolver?,
    appColors: AppColors,
    bottomPadding: Dp,
    tracks: List<Track>,
    onAddFavorites: (List<String>) -> Int = { 0 },
    onFavoritesImported: () -> Unit = {}
) {
    val context = LocalContext.current
    val items = remember(user, loved, refreshKey) { mutableStateListOf<ScrobbleItem>() }
    var page by remember(user, loved, refreshKey) { mutableIntStateOf(0) }
    var totalPages by remember(user, loved, refreshKey) { mutableIntStateOf(1) }
    var total by remember(user, loved, refreshKey) { mutableIntStateOf(0) }
    var loading by remember(user, loved, refreshKey) { mutableStateOf(false) }
    var failed by remember(user, loved, refreshKey) { mutableStateOf(false) }
    var searchQuery by remember(user, loved, refreshKey) { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var detail by remember { mutableStateOf<DetailTarget?>(null) }

    fun loadNext() {
        if (loading || page >= totalPages) return
        loading = true
        failed = false
        scope.launch {
            if (loved) {
                // Favoritos = favoritos do próprio app (a API de faixas amadas do Last.fm agora exige Pro).
                val favs = withContext(Dispatchers.IO) {
                    val ids = com.tolete.player.data.FavoritesFile.favoriteIds(context)
                    tracks.filter { it.id in ids }
                        .sortedBy { it.title.lowercase(Locale.getDefault()) }
                        .map { t ->
                            ScrobbleItem(
                                title = t.title,
                                artist = t.artist,
                                album = t.album.takeIf { a -> a.isNotBlank() }
                            )
                        }
                }
                items.addAll(favs)
                page = 1
                totalPages = 1
                total = favs.size
            } else {
                // CSV local é a única fonte: paginado de 200 em 200 até o fim do arquivo.
                val pageSize = 200
                val (localTotal, chunk) = withContext(Dispatchers.IO) {
                    LastFmHistoryStore.scrobbleCount() to
                        LastFmHistoryStore.scrobblePage(page * pageSize, pageSize)
                }
                items.addAll(chunk)
                page += 1
                totalPages = ((localTotal + pageSize - 1) / pageSize).coerceAtLeast(1)
                total = localTotal
            }
            loading = false
        }
    }

    LaunchedEffect(user, loved, refreshKey) { loadNext() }

    val filtered = remember(items.toList(), searchQuery, resolver) {
        val q = searchQuery.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) items.toList()
        else items.filter { sc ->
            val (artist, title) = resolver?.track(sc.artist, sc.title) ?: (sc.artist to sc.title)
            val album = sc.album?.let { al -> resolver?.album(sc.artist, al)?.second ?: al }.orEmpty()
            title.lowercase(Locale.getDefault()).contains(q) ||
                artist.lowercase(Locale.getDefault()).contains(q) ||
                album.lowercase(Locale.getDefault()).contains(q) ||
                sc.title.lowercase(Locale.getDefault()).contains(q) ||
                sc.artist.lowercase(Locale.getDefault()).contains(q)
        }
    }

    // ---- Importar favoritos (faixas amadas) do Last.fm para os favoritos do app ----
    var importing by remember { mutableStateOf(false) }
    var importMsg by remember(user) { mutableStateOf<String?>(null) }
    fun importLoved() {
        if (importing || user.isBlank()) return
        importing = true
        importMsg = "Buscando favoritos no Last.fm…"
        scope.launch {
            val res = LastFmClient.getAllLoved(user) { n, tot -> importMsg = "Lendo favoritos do Last.fm… $n/$tot" }
            if (res.items.isEmpty()) {
                importMsg = if (res.error != null)
                    "Não foi possível importar: ${res.error}\n\nO Last.fm pode restringir a lista de faixas amadas na API (ex.: contas Pro)."
                else "Você ainda não tem faixas favoritas no Last.fm."
                importing = false
                return@launch
            }
            // Casa cada faixa amada com uma faixa da biblioteca (nome do Last.fm → arquivo local).
            val (ids, missing) = withContext(Dispatchers.Default) {
                val r = resolver ?: OriginalResolver(tracks)
                val found = LinkedHashSet<String>()
                var miss = 0
                for (it in res.items) {
                    val t = r.trackRef(it.artist, it.title)
                    if (t != null) found.add(t.id) else miss++
                }
                found.toList() to miss
            }
            val added = withContext(Dispatchers.Main) { onAddFavorites(ids) }
            onFavoritesImported()
            importMsg = buildString {
                append("$added favorito(s) importado(s)")
                val already = ids.size - added
                if (already > 0) append(" · $already já era(m) favorito(s)")
                if (missing > 0) append(" · $missing não encontrado(s) na biblioteca")
                if (!res.complete) append("\nLeitura incompleta (${res.items.size} de ${res.total})${res.error?.let { e -> ": $e" } ?: ""}.")
            }
            importing = false
        }
    }

    Column(Modifier.fillMaxSize()) {
        if (loved && user.isNotBlank()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(appColors.accent.copy(0.15f))
                    .clickable(enabled = !importing) { importLoved() }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (importing) {
                    CircularProgressIndicator(color = appColors.accent, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    "Importar favoritos do Last.fm",
                    color = appColors.accent,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            }
            importMsg?.let {
                Text(
                    it,
                    color = Color.White.copy(0.6f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp)
                )
            }
        }
        androidx.compose.foundation.text.BasicTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 15.sp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(0.08f))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            decorationBox = { inner ->
                Box {
                    if (searchQuery.isEmpty()) {
                        Text(
                            if (loved) "Pesquisar favoritos…" else "Pesquisar scrobbles…",
                            color = Color.White.copy(0.4f),
                            fontSize = 15.sp
                        )
                    }
                    inner()
                }
            }
        )
        if (total > 0) {
            Text(
                if (searchQuery.isNotBlank()) {
                    "${filtered.size} resultado(s) · $total no total"
                } else if (loved) "$total faixas favoritas" else "$total scrobbles",
                color = Color.White.copy(0.6f),
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 6.dp, start = 4.dp)
            )
        }
        when {
            items.isEmpty() && loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = appColors.accent)
            }
            items.isEmpty() && failed -> CenterMessage(withFailureReason("Não foi possível carregar. Verifique a conexão e toque em atualizar."))
            items.isEmpty() -> CenterMessage(
                if (loved) "Nenhuma faixa favorita no app ainda."
                else "Nenhum scrobble no histórico local ainda. Os novos scrobbles são salvos aqui automaticamente."
            )
            filtered.isEmpty() -> CenterMessage("Nenhum resultado para “$searchQuery”.")
            else -> LazyColumn(
                contentPadding = PaddingValues(bottom = bottomPadding),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered.size) { i ->
                    val it = filtered[i]
                    val (artist, title) = remember(it, resolver) {
                        resolver?.track(it.artist, it.title) ?: (it.artist to it.title)
                    }
                    val album = remember(it, resolver) {
                        it.album?.let { al -> resolver?.album(it.artist, al)?.second ?: al }
                    }
                    val rowCtx = LocalContext.current
                    var lovedNow by remember(it.artist, it.title) { mutableStateOf(false) }
                    ListRow(
                        title = title,
                        subtitle = artist,
                        secondarySubtitle = album,
                        trailing = when {
                            it.nowPlaying -> "ouvindo agora"
                            it.dateMs != null -> formatWhen(it.dateMs)
                            else -> ""
                        },
                        trailingColor = if (it.nowPlaying) appColors.accent else Color.White.copy(0.5f),
                        nowPlaying = it.nowPlaying,
                        art = { TrackArt(resolver, it.artist, it.title, it.album) },
                        onClick = { detail = DetailTarget(artist, title, album, rawArtist = it.artist, rawTitle = it.title) },
                        onSubtitleClick = { detail = DetailTarget(artist, "", mode = "artist", rawArtist = it.artist) },
                        onSecondarySubtitleClick = {
                            album?.let { al -> detail = DetailTarget(artist, al, al, "album", rawArtist = it.artist) }
                        },
                        onEdit = if (it.nowPlaying) {
                            {
                                rowCtx.startActivity(
                                    android.content.Intent(
                                        rowCtx,
                                        com.tolete.player.scrobble.ScrobbleEditActivity::class.java
                                    ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        } else null,
                        isLoved = lovedNow,
                        onToggleLove = if (it.nowPlaying) {
                            {
                                val track = resolver?.trackRef(it.artist, it.title)
                                    ?: LastFmScrobbler.current.value
                                if (track != null) {
                                    scope.launch {
                                        val next = !lovedNow
                                        val ok = withContext(Dispatchers.IO) {
                                            LastFmScrobbler.setLoved(track, next)
                                        }
                                        if (ok) lovedNow = next
                                    }
                                }
                            }
                        } else null
                    )
                }
                if (page < totalPages) {
                    item {
                        LaunchedEffect(page) { loadNext() }
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            if (failed) {
                                Text(
                                    "Falhou — toque para tentar de novo",
                                    color = appColors.accent,
                                    modifier = Modifier.clickable { loadNext() }.padding(8.dp)
                                )
                            } else {
                                CircularProgressIndicator(Modifier.size(24.dp), color = appColors.accent, strokeWidth = 2.dp)
                            }
                        }
                    }
                }
            }
        }
    }

    detail?.let { target ->
        LfEntityDetailSheet(
            user = user,
            artist = target.artist,
            title = target.title,
            album = target.album,
            resolver = resolver,
            initialMode = target.mode,
            appColors = appColors,
            rawArtist = target.rawArtist,
            rawTitle = target.rawTitle,
            onDismiss = { detail = null }
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Dados (semanal / mensal / anual) + gráfico de plays
// ---------------------------------------------------------------------------------------------

@Composable
private fun DataTab(
    user: String,
    refreshKey: Int,
    resolver: OriginalResolver?,
    appColors: AppColors,
    bottomPadding: Dp
) {
    var range by remember { mutableStateOf(LfRange.WEEK) }
    var offset by remember { mutableIntStateOf(0) }
    var kind by remember { mutableStateOf(ChartKind.TRACKS) }
    var showPeriodSummary by remember { mutableStateOf(false) }
    var showExportRetrospective by remember { mutableStateOf(false) }
    // Cópia dos dados no momento em que a exportação foi aberta. A cada 4 min o dashboard se atualiza
    // e `data` fica null por instantes; sem esta cópia a janela de exportação saía da tela no meio
    // da geração dos vídeos (e voltava zerada, cancelando tudo).
    var exportRaw by remember { mutableStateOf<RawData?>(null) }
    var detailTarget by remember { mutableStateOf<DetailTarget?>(null) }
    val sem = remember { Semaphore(4) }
    val cache = remember(user) { HashMap<String, RawData>() }

    val spec = remember(range, offset, refreshKey) { buildRange(range, offset, System.currentTimeMillis()) }
    val cacheKey = "${range.name}|$offset|$refreshKey"
    var raw by remember(cacheKey) { mutableStateOf(cache[cacheKey]) }
    var failed by remember(cacheKey) { mutableStateOf(false) }

    LaunchedEffect(cacheKey, user) {
        if (raw == null) {
            failed = false
            val r = loadRaw(user, spec, sem)
            if (r != null) {
                cache[cacheKey] = r
                raw = r
            } else {
                failed = true
            }
        }
    }

    val data = raw
    val shown by remember(data, kind, resolver) {
        derivedStateOf {
            when {
                data == null -> emptyList()
                kind == ChartKind.TRACKS -> mergeTracks(data.tracks, resolver)
                kind == ChartKind.ARTISTS -> mergeArtists(data.artists, resolver)
                else -> mergeAlbums(data.albums, resolver)
            }.take(50)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = bottomPadding),
        modifier = Modifier.fillMaxSize()
    ) {
        // Semanal / Mensal / Anual
        item {
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LfRange.entries.forEach { r ->
                    Chip(r.label, range == r, appColors) { range = r; offset = 0 }
                }
            }
        }
        // Navegação entre períodos — toque no título abre sumário
        item {
            if (range == LfRange.ALL) {
                Text(
                    spec.title,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clickable { showPeriodSummary = true }
                )
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { offset-- }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Período anterior", tint = Color.White)
                    }
                    Text(
                        spec.title,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showPeriodSummary = true }
                            .padding(vertical = 6.dp)
                    )
                    IconButton(onClick = { if (offset < 0) offset++ }, enabled = offset < 0) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = "Próximo período",
                            tint = if (offset < 0) Color.White else Color.White.copy(0.25f)
                        )
                    }
                }
            }
        }
        item {
            Text(
                "Retrospectiva",
                color = Color.Black,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(appColors.accent)
                    .clickable(enabled = data != null) {
                        exportRaw = data
                        showExportRetrospective = true
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
        when {
            data == null && !failed -> item {
                Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = appColors.accent)
                }
            }
            data == null -> item {
                Text(
                    withFailureReason("Não foi possível carregar os dados. Toque em atualizar para tentar de novo."),
                    color = Color.White.copy(0.7f),
                    modifier = Modifier.padding(16.dp)
                )
            }
            else -> {
                // Total + gráfico de plays
                item {
                    val total = data.counts.sum()
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White.copy(0.10f))
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("$total", color = appColors.accent, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (total == 1) "play" else "plays",
                                color = Color.White.copy(0.7f),
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                        Text(
                            when (range) {
                                LfRange.WEEK -> "por dia da semana"
                                LfRange.MONTH -> "por semana do mês (dias 1–7, 8–14, …)"
                                LfRange.YEAR -> "por mês do ano"
                                LfRange.ALL -> "por ano"
                            },
                            color = Color.White.copy(0.5f),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        PlaysBarChart(spec.buckets, data.counts, appColors)
                    }
                    Spacer(Modifier.height(14.dp))
                }
                // Músicas / Artistas / Álbuns
                item {
                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ChartKind.TRACKS to "Músicas",
                            ChartKind.ARTISTS to "Artistas",
                            ChartKind.ALBUMS to "Álbuns"
                        ).forEach { (k, label) -> Chip(label, kind == k, appColors) { kind = k } }
                    }
                }
                if (shown.isEmpty()) {
                    item {
                        Text("Nada tocado neste período.", color = Color.White.copy(0.6f), modifier = Modifier.padding(8.dp))
                    }
                } else {
                    items(shown.size) { i ->
                        val c = shown[i]
                        ListRow(
                            rank = i + 1,
                            title = c.name,
                            subtitle = c.artist,
                            trailing = if (c.plays == 1) "1 play" else "${c.plays} plays",
                            trailingColor = appColors.accent,
                            art = {
                                when (kind) {
                                    ChartKind.TRACKS -> TrackArt(resolver, c.artist, c.name, null)
                                    ChartKind.ARTISTS -> ArtistArt(resolver, c.name)
                                    ChartKind.ALBUMS -> AlbumArt(resolver, c.artist, c.name)
                                }
                            },
                            onClick = {
                                detailTarget = when (kind) {
                                    ChartKind.TRACKS -> DetailTarget(c.artist, c.name)
                                    ChartKind.ARTISTS -> DetailTarget(c.name, "", mode = "artist")
                                    ChartKind.ALBUMS -> DetailTarget(c.artist, c.name, c.name, "album")
                                }
                            },
                            onSubtitleClick = if (kind == ChartKind.TRACKS || kind == ChartKind.ALBUMS) {
                                { detailTarget = DetailTarget(c.artist, "", mode = "artist") }
                            } else null
                        )
                    }
                }
            }
        }
    }

    if (showPeriodSummary) {
        PeriodSummarySheet(
            range = range,
            offset = offset,
            spec = spec,
            data = data,
            loading = data == null && !failed,
            appColors = appColors,
            onPeriodChange = { selectedRange, selectedOffset ->
                range = selectedRange
                offset = selectedOffset
            },
            onDismiss = { showPeriodSummary = false }
        )
    }
    val frozenExport = exportRaw
    if (showExportRetrospective && frozenExport != null) {
        RetrospectiveExportSheet(
            description = "Período: ${spec.title}\nGera 10 cards a partir dos dados do Last.fm, com nomes ajustados às tags originais. Depois você pode compartilhar/salvar as fotos e exportar vídeos (com música) de todos os cards ou de cada card separadamente.",
            createManifest = { ctx ->
                val mergedTracks = mergeTracks(frozenExport.tracks, resolver)
                val mergedArtists = mergeArtists(frozenExport.artists, resolver)
                val mergedAlbums = mergeAlbums(frozenExport.albums, resolver)
                com.tolete.player.data.RetrospectiveExporter.exportFromRaw(
                    context = ctx,
                    user = user,
                    rangeLabel = range.label,
                    periodTitle = spec.title,
                    totalPlays = frozenExport.counts.sum(),
                    bucketLabels = spec.buckets.map { it.label },
                    bucketCounts = frozenExport.counts,
                    topTracks = mergedTracks.map {
                        com.tolete.player.data.RetrospectiveExporter.ChartRow(it.name, it.artist, it.plays)
                    },
                    topArtists = mergedArtists.map {
                        com.tolete.player.data.RetrospectiveExporter.ChartRow(it.name, it.artist, it.plays)
                    },
                    topAlbums = mergedAlbums.map {
                        com.tolete.player.data.RetrospectiveExporter.ChartRow(it.name, it.artist, it.plays)
                    }
                )
            },
            appColors = appColors,
            libraryTracks = emptyList(), // resolver já carrega a lib; fotos usam LibraryCache
            onDismiss = { showExportRetrospective = false }
        )
    }
    detailTarget?.let { target ->
        LfEntityDetailSheet(
            user = user,
            artist = target.artist,
            title = target.title,
            album = target.album,
            resolver = resolver,
            initialMode = target.mode,
            appColors = appColors,
            onDismiss = { detailTarget = null }
        )
    }
}

@Composable
private fun PeriodSummarySheet(
    range: LfRange,
    offset: Int,
    spec: RangeSpec,
    data: RawData?,
    loading: Boolean,
    appColors: AppColors,
    onPeriodChange: (LfRange, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var showPeriodIndex by remember { mutableStateOf(false) }
    val indexOptions = remember(range) {
        buildPeriodIndexOptions(range, System.currentTimeMillis())
    }

    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(spec.title, color = Color.White, fontWeight = FontWeight.SemiBold)
        },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    when (range) {
                        LfRange.WEEK -> "Sumário da semana"
                        LfRange.MONTH -> "Sumário do mês"
                        LfRange.YEAR -> "Sumário do ano"
                        LfRange.ALL -> "Sumário de todo o tempo"
                    },
                    color = Color.White.copy(0.6f),
                    fontSize = 13.sp
                )

                Text("Ver gráfico por intervalo", color = Color.White.copy(0.7f), fontSize = 12.sp)
                Text(
                    "Índice de períodos · ${spec.title}",
                    color = Color.Black,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(appColors.accent)
                        .clickable { showPeriodIndex = true }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                )

                if (data == null) {
                    Box(
                        Modifier.fillMaxWidth().height(145.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (loading) {
                            CircularProgressIndicator(color = appColors.accent, modifier = Modifier.size(28.dp))
                        } else {
                            Text(
                                withFailureReason("Não foi possível carregar os dados deste intervalo."),
                                color = Color.White.copy(0.65f),
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    Text(
                        when (range) {
                            LfRange.WEEK -> "Plays por dia da semana"
                            LfRange.MONTH -> "Plays por semana do mês"
                            LfRange.YEAR -> "Plays por mês do ano"
                            LfRange.ALL -> "Plays por ano"
                        },
                        color = Color.White.copy(0.6f),
                        fontSize = 12.sp
                    )
                    PlaysBarChart(spec.buckets, data.counts, appColors)

                    val total = data.counts.sum()
                    val peakIdx = data.counts.indices.maxByOrNull { data.counts[it] } ?: 0
                    val peakLabel = spec.buckets.getOrNull(peakIdx)?.label ?: "—"
                    val peakCount = data.counts.getOrElse(peakIdx) { 0 }
                    val activeBuckets = data.counts.count { it > 0 }
                    val topTrack = data.tracks.firstOrNull()
                    val topArtist = data.artists.firstOrNull()
                    val topAlbum = data.albums.firstOrNull()

                    SummaryLine("Total de plays", "$total")
                    SummaryLine("Pico ($peakLabel)", "$peakCount plays")
                    SummaryLine("Períodos ativos", "$activeBuckets / ${spec.buckets.size}")
                    topTrack?.let {
                        SummaryLine("Música #1", "${it.name}${if (it.artist.isNotBlank()) " — ${it.artist}" else ""} (${it.plays})")
                    }
                    topArtist?.let {
                        SummaryLine("Artista #1", "${it.name} (${it.plays})")
                    }
                    topAlbum?.let {
                        SummaryLine("Álbum #1", "${it.name}${if (it.artist.isNotBlank()) " — ${it.artist}" else ""} (${it.plays})")
                    }
                }
            }
        },
        confirmButton = {
            Text(
                "Fechar",
                color = appColors.accent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clickable(onClick = onDismiss)
                    .padding(8.dp)
            )
        }
    )

    if (showPeriodIndex) {
        Dialog(
            onDismissRequest = { showPeriodIndex = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(appColors.surface)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Índice de períodos", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    when (range) {
                        LfRange.WEEK -> "Semanas disponíveis"
                        LfRange.MONTH -> "Meses disponíveis"
                        LfRange.YEAR, LfRange.ALL -> "Anos disponíveis"
                    },
                    color = Color.White.copy(0.6f),
                    fontSize = 13.sp
                )
                LazyColumn(
                    Modifier.fillMaxWidth().height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(indexOptions) { option ->
                        val selected = option.range == range && option.offset == offset
                        Text(
                            option.title,
                            color = if (selected) Color.Black else Color.White,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) appColors.accent else Color.White.copy(0.06f))
                                .clickable {
                                    showPeriodIndex = false
                                    onPeriodChange(option.range, option.offset)
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                        )
                    }
                }
                Text(
                    "Fechar",
                    color = appColors.accent,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .align(Alignment.End)
                        .clickable { showPeriodIndex = false }
                        .padding(8.dp)
                )
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Column {
        Text(label, color = Color.White.copy(0.5f), fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

/**
 * Exportação compartilhada: recebe um gerador de manifesto e cuida das fotos e vídeos.
 */
@Composable
internal fun RetrospectiveExportSheet(
    description: String,
    createManifest: suspend (android.content.Context) -> String,
    appColors: AppColors,
    libraryTracks: List<Track> = emptyList(),
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var busy by remember { mutableStateOf(false) }
    var resultMsg by remember { mutableStateOf<String?>(null) }
    var photoFiles by remember { mutableStateOf<List<java.io.File>>(emptyList()) }
    var exportDir by remember { mutableStateOf<java.io.File?>(null) }
    var showStories by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val genState by com.tolete.player.video.RetrospectiveVideoGenerator.state.collectAsState()
    val runningVideo = genState as? com.tolete.player.video.RetrospectiveVideoGenerator.State.Running
    var hiddenVideoGeneration by remember { mutableStateOf<Long?>(null) }
    var activeBatchGeneration by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(runningVideo?.generationId) { hiddenVideoGeneration = null }

    val retroTheme = remember(appColors) {
        com.tolete.player.data.RetrospectiveCardRenderer.ThemeColors(
            primary = appColors.accent.toArgb(),
            secondary = appColors.gradientTop.toArgb(),
            surface = appColors.surface.toArgb(),
            isLight = appColors.isLight
        )
    }

    var videoFiles by remember { mutableStateOf<Map<String, java.io.File>>(emptyMap()) }
    var videoBusy by remember { mutableStateOf(false) }
    var videoMsg by remember { mutableStateOf<String?>(null) }

    fun runExport() {
        busy = true
        resultMsg = null
        videoFiles = emptyMap()
        videoMsg = null
        scope.launch {
            try {
                resultMsg = "Salvando manifesto…"
                val path = withContext(Dispatchers.IO) {
                    createManifest(context)
                }
                val dir = java.io.File(path)
                exportDir = dir
                resultMsg = "Gerando fotos…"
                val lib = withContext(Dispatchers.IO) {
                    libraryTracks.ifEmpty {
                        com.tolete.player.data.LibraryCache(context).load().orEmpty()
                    }
                }
                val photos = withContext(Dispatchers.IO) {
                    com.tolete.player.data.RetrospectivePhotoGenerator.generateAll(context, dir, lib, retroTheme)
                }
                photoFiles = photos.photos
                resultMsg = if (photos.photos.isEmpty()) {
                    "Falha: ${photos.failed.firstOrNull() ?: "nenhuma foto gerada"}"
                } else "${photos.photos.size} fotos prontas"
                if (photos.photos.isNotEmpty()) showStories = true
            } catch (e: Exception) {
                resultMsg = "Falha: ${e.message}"
            } finally {
                busy = false
            }
        }
    }

    var videoCards by remember { mutableStateOf<List<com.tolete.player.video.RetrospectiveVideoGenerator.CardAudioOptions>?>(null) }
    var videoOpts by remember { mutableStateOf(com.tolete.player.video.RetrospectiveVideoGenerator.VideoOptions()) }
    /** Quando não é null, as opções e a geração valem só para este card (ex.: "005"). */
    var singleVideoCardId by remember { mutableStateOf<String?>(null) }

    /**
     * Abre as opções (duração e música) antes de renderizar os vídeos: de todos os cards
     * ([onlyCardId] = null) ou só de um card.
     */
    fun openVideoOptions(onlyCardId: String? = null) {
        val dir = exportDir ?: return
        if (videoBusy) return
        videoBusy = true
        videoMsg = "Carregando músicas da biblioteca…"
        scope.launch {
            try {
                val lib = withContext(Dispatchers.IO) {
                    libraryTracks.ifEmpty {
                        com.tolete.player.data.LibraryCache(context).load().orEmpty()
                    }
                }
                val all = com.tolete.player.video.RetrospectiveVideoGenerator.audioOptions(context, dir, lib)
                val only = onlyCardId?.let { id -> all.filter { it.cardId == id } }.orEmpty()
                if (only.isNotEmpty()) {
                    singleVideoCardId = onlyCardId
                    videoCards = only
                } else {
                    singleVideoCardId = null
                    videoCards = all
                }
                videoMsg = null
            } catch (e: Exception) {
                videoMsg = "Falha ao carregar as opções: ${e.message}"
            } finally {
                videoBusy = false
            }
        }
    }

    /**
     * Renderiza os vídeos na mesma pasta das fotos (sem refazer o manifesto nem as fotos).
     * A geração roda em escopo do app + serviço em primeiro plano (não depende desta tela), e o
     * progresso/resultado chega pelo estado do gerador (efeito logo abaixo).
     */
    fun runVideos(options: com.tolete.player.video.RetrospectiveVideoGenerator.VideoOptions) {
        val dir = exportDir ?: return
        if (videoBusy) return
        videoBusy = true
        videoMsg = "Preparando vídeos…"
        scope.launch {
            try {
                val lib = withContext(Dispatchers.IO) {
                    libraryTracks.ifEmpty {
                        com.tolete.player.data.LibraryCache(context).load().orEmpty()
                    }
                }
                val started = com.tolete.player.video.RetrospectiveVideoGenerator.start(
                    context = context,
                    exportDir = dir,
                    libraryTracks = lib,
                    theme = retroTheme,
                    options = options
                )
                if (started) {
                    activeBatchGeneration = when (val current =
                        com.tolete.player.video.RetrospectiveVideoGenerator.state.value
                    ) {
                        is com.tolete.player.video.RetrospectiveVideoGenerator.State.Running -> current.generationId
                        is com.tolete.player.video.RetrospectiveVideoGenerator.State.Finished -> current.generationId
                        is com.tolete.player.video.RetrospectiveVideoGenerator.State.Failed -> current.generationId
                        else -> null
                    }
                } else {
                    videoBusy = false
                    videoMsg = "Já existe uma geração de vídeo em andamento"
                }
            } catch (e: Throwable) {
                videoMsg = "Falha nos vídeos: ${e.message ?: e.javaClass.simpleName}"
                videoBusy = false
            }
        }
    }

    LaunchedEffect(genState, activeBatchGeneration) {
        when (val st = genState) {
            is com.tolete.player.video.RetrospectiveVideoGenerator.State.Running -> {
                if (st.batch && st.generationId == activeBatchGeneration) {
                    videoBusy = true
                    videoMsg = "Card ${(st.index + 1).coerceAtMost(st.total)}/${st.total} · " +
                        "progresso geral ${(st.overallFrac * 100).toInt()}%"
                }
            }
            is com.tolete.player.video.RetrospectiveVideoGenerator.State.Finished -> {
                if (st.generationId != activeBatchGeneration) return@LaunchedEffect
                val vid = st.result
                // Soma aos vídeos já gerados (exportar um card não apaga os outros da tela).
                videoFiles = videoFiles + vid.videos.associateBy { it.nameWithoutExtension }
                val cancelled = vid.failed.any { it.equals("cancelado", ignoreCase = true) }
                val otherFailures = vid.failed.filterNot { it.equals("cancelado", ignoreCase = true) }
                videoMsg = when {
                    cancelled && vid.videos.isNotEmpty() -> "${vid.videos.size} vídeo(s) pronto(s) · geração cancelada"
                    cancelled -> "Geração cancelada antes de concluir um vídeo"
                    vid.videos.isEmpty() -> "Nenhum vídeo gerado: ${otherFailures.firstOrNull() ?: "erro desconhecido"}"
                    otherFailures.isNotEmpty() -> "${vid.videos.size} vídeo(s) pronto(s) · falhou: ${otherFailures.first()}"
                    vid.videos.size == 1 -> "Vídeo pronto"
                    else -> "${vid.videos.size} vídeos prontos"
                }
                videoBusy = false
                activeBatchGeneration = null
                com.tolete.player.video.RetrospectiveVideoGenerator.consume()
            }
            is com.tolete.player.video.RetrospectiveVideoGenerator.State.Failed -> {
                if (st.generationId != activeBatchGeneration) return@LaunchedEffect
                videoMsg = if (st.message == "cancelado") "Geração cancelada" else "Falha nos vídeos: ${st.message}"
                videoBusy = false
                activeBatchGeneration = null
                com.tolete.player.video.RetrospectiveVideoGenerator.consume()
            }
            com.tolete.player.video.RetrospectiveVideoGenerator.State.Idle -> Unit
        }
    }

    if (showStories && photoFiles.isNotEmpty()) {
        RetrospectiveStoriesViewer(
            photos = photoFiles,
            videos = videoFiles,
            videoBusy = videoBusy,
            videoMsg = videoMsg,
            appColors = appColors,
            onClose = {
                // Fechar o viewer não cancela o serviço; a geração continua em segundo plano.
                showStories = false
                onDismiss()
            },
            onExportVideos = { cardId -> openVideoOptions(cardId) },
            onCancelVideos = {
                com.tolete.player.video.RetrospectiveVideoGenerator.cancel()
                videoMsg = "Cancelando…"
            }
        )
        if (runningVideo != null && runningVideo.batch &&
            hiddenVideoGeneration != runningVideo.generationId
        ) {
            RetrospectiveVideoProgressDialog(
                running = runningVideo,
                onCancel = { com.tolete.player.video.RetrospectiveVideoGenerator.cancel() },
                onHide = { hiddenVideoGeneration = runningVideo.generationId }
            )
        }
        videoCards?.let { cardsOpt ->
            RetrospectiveVideoOptionsDialog(
                cards = cardsOpt,
                initial = videoOpts,
                title = if (singleVideoCardId != null) "Vídeo deste card" else "Opções dos vídeos",
                onDismiss = { videoCards = null },
                onGenerate = { opts ->
                    // guarda as escolhas gerais (sem o filtro de card) para a próxima vez
                    videoOpts = opts
                    videoCards = null
                    runVideos(singleVideoCardId?.let { opts.copy(onlyCardIds = setOf(it)) } ?: opts)
                }
            )
        }
        return
    }

    AppAlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Exportar retrospectiva", color = Color.White, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "$description\n" +
                        "Os cards são gerados em fotos (stories); depois você pode compartilhar/salvar e exportar vídeos (com música), de todos os cards ou de cada card separadamente.",
                    color = Color.White.copy(0.75f),
                    fontSize = 13.sp
                )
                resultMsg?.let {
                    Text(it, color = appColors.accent, fontSize = 13.sp)
                }
                if (busy) {
                    CircularProgressIndicator(color = appColors.accent, modifier = Modifier.size(28.dp))
                }
            }
        },
        confirmButton = {
            Text(
                if (busy) "Gerando…" else "Gerar fotos",
                color = if (busy) Color.White.copy(0.4f) else appColors.accent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clickable(enabled = !busy) { runExport() }
                    .padding(8.dp)
            )
        },
        dismissButton = {
            Text(
                if (busy) "Cancelar" else "Fechar",
                color = Color.White.copy(0.7f),
                modifier = Modifier
                    .clickable {
                        if (busy) {
                            com.tolete.player.video.RetrospectiveVideoGenerator.cancel()
                            resultMsg = "Cancelando…"
                        } else onDismiss()
                    }
                    .padding(8.dp)
            )
        }
    )
}

/**
 * Viewer fullscreen estilo stories. A foto é mostrada inteira (sem cortar as laterais em telas mais
 * altas que 9:16); o fundo da tela usa a cor do próprio card, então as sobras ficam invisíveis.
 */
@Composable
private fun RetrospectiveStoriesViewer(
    photos: List<java.io.File>,
    videos: Map<String, java.io.File>,
    videoBusy: Boolean,
    videoMsg: String?,
    appColors: AppColors,
    onClose: () -> Unit,
    /** [cardId] = id do card ("001"…) para exportar só esse vídeo; null = todos os cards. */
    onExportVideos: (cardId: String?) -> Unit,
    onCancelVideos: () -> Unit
) {
    val context = LocalContext.current
    var index by remember { mutableIntStateOf(0) }
    val photo = photos.getOrNull(index) ?: return
    val isLast = index >= photos.lastIndex
    val video = videos[photo.nameWithoutExtension]

    // Cor de fundo do card (amostrada na borda direita, longe das formas decorativas)
    val bg by produceState(Color.Black, photo) {
        value = withContext(Dispatchers.IO) {
            try {
                val o = android.graphics.BitmapFactory.Options().apply { inSampleSize = 8 }
                val bmp = android.graphics.BitmapFactory.decodeFile(photo.absolutePath, o)
                val c = bmp?.getPixel(bmp.width - 1, bmp.height / 2)
                bmp?.recycle()
                if (c != null) Color(c) else Color.Black
            } catch (_: Exception) { Color.Black }
        }
    }
    val fg = if (bg.luminance() > 0.5f) Color(0xFF14101C) else Color.White

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(bg)
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 10.dp, end = 2.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        photos.forEachIndexed { i, _ ->
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (i <= index) fg else fg.copy(0.25f))
                            )
                        }
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Fechar", tint = fg)
                    }
                }

                Box(Modifier.weight(1f).fillMaxWidth()) {
                    coil.compose.AsyncImage(
                        model = photo,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    Row(Modifier.fillMaxSize()) {
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clickable(indication = null, interactionSource = remember {
                                    androidx.compose.foundation.interaction.MutableInteractionSource()
                                }) { if (index > 0) index-- else onClose() }
                        )
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clickable(indication = null, interactionSource = remember {
                                    androidx.compose.foundation.interaction.MutableInteractionSource()
                                }) { if (index < photos.lastIndex) index++ }
                        )
                    }
                }

                Column(
                    Modifier
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 36.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Compartilhar",
                            color = Color.Black,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .clickable {
                                    ShareImageActions.shareFile(
                                        context, photo, "Retrospectiva Lyron",
                                        "Minha retrospectiva no Lyron", "image/jpeg"
                                    )
                                }
                                .padding(vertical = 12.dp)
                        )
                        Text(
                            "Salvar",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(appColors.accent.copy(0.9f))
                                .clickable { ShareImageActions.saveToLyron(context, photo, "Retrospectives") }
                                .padding(vertical = 12.dp)
                        )
                    }

                    // ----- vídeos -----
                    when {
                        videoBusy -> {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = fg,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    videoMsg ?: "Gerando vídeos…",
                                    color = fg,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "Cancelar",
                                    color = fg.copy(0.8f),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.clickable(onClick = onCancelVideos).padding(6.dp)
                                )
                            }
                        }
                        video != null -> {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    "Compartilhar vídeo",
                                    color = fg,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(fg.copy(0.16f))
                                        .clickable {
                                            ShareImageActions.shareFile(
                                                context, video, "Retrospectiva Lyron",
                                                "Minha retrospectiva no Lyron", "video/mp4"
                                            )
                                        }
                                        .padding(vertical = 12.dp)
                                )
                                Text(
                                    "Salvar vídeo",
                                    color = fg,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(fg.copy(0.16f))
                                        .clickable { ShareImageActions.saveToLyron(context, video, "Retrospectives") }
                                        .padding(vertical = 12.dp)
                                )
                            }
                            Text(
                                "Refazer o vídeo deste card…",
                                color = fg.copy(0.85f),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onExportVideos(photo.nameWithoutExtension) }
                                    .padding(vertical = 6.dp)
                            )
                        }
                        else -> {
                            // vídeo só deste card (música e trecho próprios)
                            Text(
                                "Exportar vídeo deste card…",
                                color = fg,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(fg.copy(0.16f))
                                    .clickable { onExportVideos(photo.nameWithoutExtension) }
                                    .padding(vertical = 12.dp)
                            )
                            Text(
                                if (videos.isEmpty()) "Exportar vídeos de todos os cards…" else "Exportar vídeos de todos os cards de novo…",
                                color = fg.copy(0.85f),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onExportVideos(null) }
                                    .padding(vertical = 6.dp)
                            )
                        }
                    }
                    if (!videoBusy && !videoMsg.isNullOrBlank()) {
                        Text(videoMsg, color = fg.copy(0.8f), fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }

                    if (isLast) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                "Salvar todas as fotos",
                                color = fg,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(fg.copy(0.10f))
                                    .clickable {
                                        photos.forEach { ShareImageActions.saveToLyron(context, it, "Retrospectives") }
                                    }
                                    .padding(vertical = 10.dp)
                            )
                            if (videos.isNotEmpty()) {
                                Text(
                                    "Salvar todos os vídeos",
                                    color = fg,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(fg.copy(0.10f))
                                        .clickable {
                                            videos.values.sortedBy { it.name }.forEach {
                                                ShareImageActions.saveToLyron(context, it, "Retrospectives")
                                            }
                                        }
                                        .padding(vertical = 10.dp)
                                )
                            }
                        }
                    }
                    Text(
                        "${index + 1} / ${photos.size}",
                        color = fg.copy(0.6f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaysBarChart(buckets: List<BucketSpec>, counts: List<Int>, appColors: AppColors) {
    val max = (counts.maxOrNull() ?: 0).coerceAtLeast(1)
    val barMax = 120.dp
    val compact = buckets.size > 7
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(barMax + 22.dp), verticalAlignment = Alignment.Bottom) {
            buckets.forEachIndexed { i, b ->
                val count = counts.getOrElse(i) { 0 }
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        "$count",
                        color = if (b.current) appColors.accent else Color.White.copy(0.85f),
                        fontSize = if (compact) 9.sp else 11.sp,
                        fontWeight = if (b.current) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(Modifier.height(3.dp))
                    val h = if (count == 0) 3.dp else (barMax * (count.toFloat() / max)).coerceAtLeast(6.dp)
                    Box(
                        Modifier
                            .width(if (compact) 14.dp else 24.dp)
                            .height(h)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (count == 0) Brush.verticalGradient(listOf(Color.White.copy(0.25f), Color.White.copy(0.25f)))
                                else Brush.verticalGradient(
                                    listOf(
                                        appColors.accent.copy(alpha = if (b.current) 1f else 0.85f),
                                        appColors.accent.copy(alpha = if (b.current) 0.55f else 0.40f)
                                    )
                                )
                            )
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            buckets.forEach { b ->
                Text(
                    b.label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    color = if (b.current) appColors.accent else Color.White.copy(0.6f),
                    fontSize = if (compact) 10.sp else 11.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Perfil
// ---------------------------------------------------------------------------------------------

@Composable
private fun ProfileTab(
    user: String,
    refreshKey: Int,
    resolver: OriginalResolver?,
    appColors: AppColors,
    bottomPadding: Dp
) {
    val context = LocalContext.current
    var detailTarget by remember(user, refreshKey) { mutableStateOf<DetailTarget?>(null) }
    val local by produceState<LastFmHistoryStore.Summary?>(null, user, refreshKey) {
        value = withContext(Dispatchers.Default) { LastFmHistoryStore.summary() }
    }
    // Foto/nome/país vêm do Last.fm só como enfeite; falha silenciosa (a API agora exige Pro).
    val remote by produceState<LastFmClient.UserInfo?>(null, user, refreshKey) {
        value = if (user.isBlank()) null else LastFmClient.getUserInfo(user)
    }
    val topArtists by produceState<List<ChartItem>?>(null, user, refreshKey) {
        value = withContext(Dispatchers.Default) { LastFmHistoryStore.chart(ChartKind.ARTISTS, null, null, 5) }
    }
    val topTracks by produceState<List<ChartItem>?>(null, user, refreshKey) {
        value = withContext(Dispatchers.Default) { LastFmHistoryStore.chart(ChartKind.TRACKS, null, null, 5) }
    }
    val topAlbums by produceState<List<ChartItem>?>(null, user, refreshKey) {
        value = withContext(Dispatchers.Default) { LastFmHistoryStore.chart(ChartKind.ALBUMS, null, null, 5) }
    }
    val favCount = remember(refreshKey) { com.tolete.player.data.FavoritesFile.favoriteIds(context).size.toLong() }

    val sum = local
    val i: LastFmClient.UserInfo? = if (sum == null) null else LastFmClient.UserInfo(
        name = remote?.name ?: user.ifBlank { "Histórico local" },
        realName = remote?.realName,
        url = remote?.url ?: user.takeIf { it.isNotBlank() }?.let { "https://www.last.fm/user/$it" },
        country = remote?.country,
        imageUrl = remote?.imageUrl,
        playCount = sum.plays,
        artistCount = sum.artists,
        trackCount = sum.tracks,
        albumCount = sum.albums,
        lovedCount = remote?.lovedCount ?: favCount,
        registeredAtMs = remote?.registeredAtMs ?: sum.firstMs
    )
    if (i == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = appColors.accent)
        }
        return
    }

    val fmtDate = remember { SimpleDateFormat("dd/MM/yyyy", ptBr) }
    LazyColumn(contentPadding = PaddingValues(bottom = bottomPadding), modifier = Modifier.fillMaxSize()) {
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(0.10f))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(72.dp).clip(CircleShape).background(appColors.accent.copy(0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (i.imageUrl != null) {
                        AsyncImage(
                            model = i.imageUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = appColors.accent, modifier = Modifier.size(36.dp))
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(i.realName ?: i.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (user.isNotBlank()) Text("@${i.name}", color = Color.White.copy(0.6f), fontSize = 13.sp)
                    val extra = listOfNotNull(
                        i.country,
                        i.registeredAtMs?.let { "desde ${fmtDate.format(java.util.Date(it))}" }
                    ).joinToString(" · ")
                    if (extra.isNotBlank()) Text(extra, color = Color.White.copy(0.5f), fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("Scrobbles", i.playCount, appColors, Modifier.weight(1f))
                    StatCard("Favoritas", i.lovedCount, appColors, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("Artistas", i.artistCount, appColors, Modifier.weight(1f))
                    StatCard("Álbuns", i.albumCount, appColors, Modifier.weight(1f))
                    StatCard("Músicas", i.trackCount, appColors, Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        val ta = topArtists?.let { mergeArtists(it, resolver) }.orEmpty()
        if (ta.isNotEmpty()) {
            item { SectionTitle("Artistas mais ouvidos (geral)") }
            items(ta.size) { n ->
                ListRow(rank = n + 1, title = ta[n].name, subtitle = "", trailing = "${ta[n].plays} plays", trailingColor = appColors.accent,
                    art = { ArtistArt(resolver, ta[n].name) },
                    onClick = { detailTarget = DetailTarget(ta[n].name, "", mode = "artist") })
            }
        }
        val tt = topTracks?.let { mergeTracks(it, resolver) }.orEmpty()
        if (tt.isNotEmpty()) {
            item { SectionTitle("Músicas mais ouvidas (geral)") }
            items(tt.size) { n ->
                ListRow(rank = n + 1, title = tt[n].name, subtitle = tt[n].artist, trailing = "${tt[n].plays} plays", trailingColor = appColors.accent,
                    art = { TrackArt(resolver, tt[n].artist, tt[n].name, null) },
                    onClick = { detailTarget = DetailTarget(tt[n].artist, tt[n].name) },
                    onSubtitleClick = { detailTarget = DetailTarget(tt[n].artist, "", mode = "artist") })
            }
        }
        val tal = topAlbums?.let { mergeAlbums(it, resolver) }.orEmpty()
        if (tal.isNotEmpty()) {
            item { SectionTitle("Álbuns mais ouvidos (geral)") }
            items(tal.size) { n ->
                ListRow(
                    rank = n + 1,
                    title = tal[n].name,
                    subtitle = tal[n].artist,
                    trailing = "${tal[n].plays} plays",
                    trailingColor = appColors.accent,
                    art = { AlbumArt(resolver, tal[n].artist, tal[n].name) },
                    onClick = { detailTarget = DetailTarget(tal[n].artist, tal[n].name, tal[n].name, "album") },
                    onSubtitleClick = { detailTarget = DetailTarget(tal[n].artist, "", mode = "artist") }
                )
            }
        }
        i.url?.let { url ->
            item {
                Spacer(Modifier.height(16.dp))
                Text(
                    "Abrir perfil no Last.fm",
                    color = appColors.accent,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(appColors.accent.copy(0.15f))
                        .clickable {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            } catch (_: Exception) { }
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }
    detailTarget?.let { target ->
        LfEntityDetailSheet(
            user = user,
            artist = target.artist,
            title = target.title,
            album = target.album,
            resolver = resolver,
            initialMode = target.mode,
            appColors = appColors,
            onDismiss = { detailTarget = null }
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Pedaços reutilizáveis
// ---------------------------------------------------------------------------------------------

@Composable
private fun Chip(label: String, selected: Boolean, appColors: AppColors, onClick: () -> Unit) {
    Text(
        label,
        color = if (selected) Color.Black else Color.White.copy(0.85f),
        fontSize = 13.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) appColors.accent else Color.White.copy(0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
private fun ListRow(
    title: String,
    subtitle: String,
    trailing: String,
    trailingColor: Color,
    rank: Int? = null,
    art: (@Composable () -> Unit)? = null,
    nowPlaying: Boolean = false,
    secondarySubtitle: String? = null,
    onSubtitleClick: (() -> Unit)? = null,
    onSecondarySubtitleClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onToggleLove: (() -> Unit)? = null,
    isLoved: Boolean = false
) {
    val shape = RoundedCornerShape(if (nowPlaying) 28.dp else 14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = if (nowPlaying) 6.dp else 6.dp, horizontal = 4.dp)
            .clip(shape)
            .then(
                if (nowPlaying) {
                    // Visual próximo do mini player: pill arredondado com fundo suave
                    Modifier
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
                } else Modifier
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(
                start = if (nowPlaying) 10.dp else 4.dp,
                end = if (nowPlaying) 4.dp else 4.dp,
                top = if (nowPlaying) 8.dp else 8.dp,
                bottom = if (nowPlaying) 8.dp else 8.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (rank != null) {
            Text("$rank", color = Color.White.copy(0.45f), fontSize = 13.sp, modifier = Modifier.width(28.dp))
        }
        if (art != null) {
            art()
            Spacer(Modifier.width(if (nowPlaying) 12.dp else 12.dp))
        }
        Column(Modifier.weight(1f).padding(end = 4.dp)) {
            Text(
                title,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (nowPlaying) 15.sp else 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    color = Color.White.copy(if (nowPlaying) 0.75f else 0.55f),
                    fontSize = if (nowPlaying) 12.sp else 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (onSubtitleClick != null) Modifier.clickable(onClick = onSubtitleClick) else Modifier
                )
            }
            if (!secondarySubtitle.isNullOrBlank() && !nowPlaying) {
                Text(
                    secondarySubtitle,
                    color = Color.White.copy(0.45f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (onSecondarySubtitleClick != null) Modifier.clickable(onClick = onSecondarySubtitleClick) else Modifier
                )
            }
            if (nowPlaying) {
                Text(
                    "● ouvindo agora",
                    color = trailingColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (nowPlaying) {
            // Mini-player style: Editar + Favoritar (sem next/previous)
            if (onEdit != null) {
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "Editar scrobble",
                        tint = Color.White.copy(0.9f)
                    )
                }
            }
            if (onToggleLove != null) {
                IconButton(onClick = onToggleLove) {
                    Icon(
                        if (isLoved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isLoved) "Desfavoritar" else "Favoritar",
                        tint = if (isLoved) trailingColor else Color.White.copy(0.9f)
                    )
                }
            }
        } else if (trailing.isNotBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(trailing, color = trailingColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Cache em memória das imagens da web (vazio = já tentou e não achou). */
private object WebArt {
    private val cache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val sem = Semaphore(2)
    // Imagem "estrelinha" padrão do Last.fm (não é uma foto de verdade)
    private const val LASTFM_PLACEHOLDER = "2a96cbd8b46e442fc41c2b86b821562f"

    suspend fun get(key: String, loader: suspend () -> String?): String? {
        cache[key]?.let { return it.ifEmpty { null } }
        val r = sem.withPermit {
            withContext(Dispatchers.IO) { try { loader() } catch (_: Exception) { null } }
        }?.takeUnless { it.contains(LASTFM_PLACEHOLDER) }
        cache[key] = r ?: ""
        return r
    }
}

/** Mostra a imagem local (se existir) e só então busca na web. [webKey] null = não buscar. */
@Composable
private fun LfArt(
    local: String?,
    webKey: String?,
    round: Boolean,
    size: Dp = 44.dp,
    webLoader: suspend () -> String?
) {
    val localOk = remember(local) { !local.isNullOrBlank() && java.io.File(local).exists() }
    val networkAllowed = ArtistImageResolver.isAutomaticLookupAllowed()
    val web by produceState<String?>(null, localOk, webKey, networkAllowed) {
        value = if (localOk || webKey == null || !networkAllowed) null else WebArt.get(webKey, webLoader)
    }
    ArtImage(
        path = if (localOk) local else web,
        size = size,
        shape = if (round) CircleShape else RoundedCornerShape(10.dp)
    )
}

@Composable
private fun TrackArt(r: OriginalResolver?, artist: String, title: String, album: String?) {
    val local = remember(r, artist, title, album) {
        r?.trackArt(artist, title) ?: album?.takeIf { it.isNotBlank() }?.let { r?.albumArt(artist, it) }
    }
    val hasAlbum = !album.isNullOrBlank()
    val key = when {
        r == null || artist.isBlank() -> null
        hasAlbum -> "al|$artist|$album"
        else -> "ar|$artist"
    }
    LfArt(local, key, round = false) {
        if (hasAlbum) LastFmClient.getAlbumInfo(album!!, artist)?.imageUrl
        else ArtistImageResolver.resolve(artist).imageUrl
    }
}

@Composable
private fun ArtistArt(r: OriginalResolver?, name: String) {
    val local = remember(r, name) { r?.artistArt(name) }
    LfArt(local, if (r == null || name.isBlank()) null else "ar|$name", round = true) {
        ArtistImageResolver.resolve(name).imageUrl
    }
}

@Composable
private fun AlbumArt(r: OriginalResolver?, artist: String, album: String) {
    val local = remember(r, artist, album) { r?.albumArt(artist, album) }
    LfArt(local, if (r == null || album.isBlank()) null else "al|$artist|$album", round = false) {
        LastFmClient.getAlbumInfo(album, artist)?.imageUrl
    }
}

@Composable
private fun StatCard(label: String, value: Long, appColors: AppColors, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(0.10f))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            java.text.NumberFormat.getIntegerInstance(ptBr).format(value),
            color = appColors.accent,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(label, color = Color.White.copy(0.65f), fontSize = 12.sp)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        color = Color.White,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 4.dp)
    )
}

/** Anexa à mensagem o motivo real da última falha de leitura do Last.fm (se houver). */
private fun withFailureReason(base: String): String =
    LastFmClient.lastError?.let { "$base\n\n($it)" } ?: base

@Composable
private fun CenterMessage(text: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text, color = Color.White.copy(0.65f), textAlign = TextAlign.Center)
    }
}

private fun formatWhen(ms: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - ms
    return when {
        diff < 60_000L -> "agora"
        diff < 3_600_000L -> "há ${diff / 60_000L} min"
        diff < 86_400_000L -> "há ${diff / 3_600_000L} h"
        else -> {
            val sameYear = Calendar.getInstance().apply { timeInMillis = ms }.get(Calendar.YEAR) ==
                Calendar.getInstance().get(Calendar.YEAR)
            SimpleDateFormat(if (sameYear) "dd/MM HH:mm" else "dd/MM/yy HH:mm", ptBr).format(java.util.Date(ms))
        }
    }
}

/** Sem dados globais do Last.fm (API Pro), mostra só os scrobbles locais. */
private fun entityStatRows(user: Long, listeners: Long, global: Long): Array<Pair<String, String>> =
    if (listeners == 0L && global == 0L) arrayOf("Seus scrobbles" to formatCount(user))
    else arrayOf(
        "Seus scrobbles" to formatCount(user),
        "Ouvintes" to formatCount(listeners),
        "Scrobbles totais" to formatCount(global)
    )

private fun formatCount(n: Long): String = java.text.NumberFormat
    .getIntegerInstance(ptBr)
    .format(n)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LfEntityDetailSheet(
    user: String,
    artist: String,
    title: String,
    album: String?,
    resolver: OriginalResolver? = null,
    initialMode: String = "track",
    appColors: AppColors,
    firstPlayedAt: Long? = null,
    lastPlayedAt: Long = 0L,
    trackRef: Track? = null,
    rawArtist: String? = null,
    rawTitle: String? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetPalette = menuPalette(appColors, LocalMenuVisualStyle.current)
    var mode by remember(initialMode) { mutableStateOf(initialMode) } // track | artist | album
    val queryTrack = remember(resolver, artist, title) {
        resolver?.scrobbleTrack(artist, title) ?: (artist to title)
    }
    val queryArtist = remember(resolver, artist) { resolver?.scrobbleArtist(artist) ?: artist }
    val queryAlbum = remember(resolver, artist, album) {
        if (album.isNullOrBlank()) null else resolver?.scrobbleAlbum(artist, album) ?: (artist to album)
    }
    val historyTrackRef = trackRef ?: resolver?.trackRef(artist, title)
    val trackDateCandidates = remember(queryTrack, artist, title, historyTrackRef, rawArtist, rawTitle) {
        buildList {
            // Nomes exatos da linha tocada (como estão no CSV) têm prioridade sobre os mapeados.
            if (!rawArtist.isNullOrBlank() && !rawTitle.isNullOrBlank()) add(rawArtist to rawTitle)
            add(queryTrack)
            add(artist to title)
            historyTrackRef?.let { local ->
                add(local.artist to local.title)
                val sent = com.tolete.player.data.LastFmScrobbler.metaFor(local)
                add(sent.artist to sent.track)
            }
        }.distinct()
    }
    val trackStats by produceState<LastFmClient.TrackStats?>(null, queryTrack, user) {
        value = if (queryTrack.second.isBlank()) null else withContext(Dispatchers.IO) {
            val local = trackDateCandidates.maxOfOrNull { (a, t) -> LastFmHistoryStore.trackPlays(a, t) } ?: 0
            val remote = LastFmClient.getTrackStats(queryTrack.first, queryTrack.second, user.takeIf { it.isNotBlank() })
            remote?.copy(userPlayCount = maxOf(remote.userPlayCount, local.toLong()))
                ?: LastFmClient.TrackStats(
                    title = queryTrack.second, artist = queryTrack.first, album = null,
                    userPlayCount = local.toLong(), listeners = 0L, globalPlayCount = 0L,
                    url = null, imageUrl = null
                )
        }
    }
    val artistStats by produceState<LastFmClient.EntityStats?>(null, queryArtist, user) {
        value = withContext(Dispatchers.IO) {
            val local = maxOf(
                LastFmHistoryStore.artistPlays(queryArtist),
                rawArtist?.let { LastFmHistoryStore.artistPlays(it) } ?: 0
            )
            val remote = LastFmClient.getArtistStats(queryArtist, user.takeIf { it.isNotBlank() })
            remote?.copy(userPlayCount = maxOf(remote.userPlayCount, local.toLong()))
                ?: LastFmClient.EntityStats(
                    name = queryArtist, userPlayCount = local.toLong(), listeners = 0L,
                    globalPlayCount = 0L, url = null, imageUrl = null
                )
        }
    }
    val albumStats by produceState<LastFmClient.EntityStats?>(null, queryAlbum, user) {
        value = queryAlbum?.let { (queryArtist, queryAlbumName) ->
            withContext(Dispatchers.IO) {
                val local = maxOf(
                    LastFmHistoryStore.albumPlays(queryArtist, queryAlbumName),
                    rawArtist?.let { LastFmHistoryStore.albumPlays(it, queryAlbumName) } ?: 0
                )
                val remote = LastFmClient.getAlbumStats(queryArtist, queryAlbumName, user.takeIf { it.isNotBlank() })
                remote?.copy(userPlayCount = maxOf(remote.userPlayCount, local.toLong()))
                    ?: LastFmClient.EntityStats(
                        name = queryAlbumName, artist = queryArtist, userPlayCount = local.toLong(),
                        listeners = 0L, globalPlayCount = 0L, url = null, imageUrl = null
                    )
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetPalette.container,
        contentColor = sheetPalette.content,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(sheetPalette.content.copy(0.35f))
            )
        }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                listOf(
                    "track" to "Música",
                    "artist" to "Artista",
                    "album" to "Álbum",
                    "history" to "Histórico"
                ).forEach { (key, label) ->
                    if (key == "album" && album.isNullOrBlank()) return@forEach
                    Chip(label, mode == key, appColors) { mode = key }
                }
            }
            Spacer(Modifier.height(16.dp))

            when (mode) {
                "track" -> {
                    val s = trackStats
                    Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        artist,
                        color = Color.White.copy(0.7f),
                        fontSize = 14.sp,
                        modifier = Modifier.clickable { mode = "artist" }
                    )
                    album?.let {
                        Text(
                            it,
                            color = Color.White.copy(0.5f),
                            fontSize = 13.sp,
                            modifier = Modifier.clickable { mode = "album" }
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    if (s == null) {
                        CircularProgressIndicator(color = appColors.accent, modifier = Modifier.size(28.dp))
                    } else {
                        StatsGrid(appColors, *entityStatRows(s.userPlayCount, s.listeners, s.globalPlayCount))
                        s.url?.let { url ->
                            Spacer(Modifier.height(14.dp))
                            Text(
                                "Abrir no Last.fm",
                                color = appColors.accent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(appColors.accent.copy(0.15f))
                                    .clickable {
                                        try {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        } catch (_: Exception) { }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    EntityShareButton(
                        appColors = appColors,
                        user = user,
                        kind = EntityShareCard.Kind.TRACK,
                        name = title,
                        subtitle = artist,
                        enabled = s != null,
                        plays = {
                            val local = withContext(Dispatchers.IO) {
                                var best = 0
                                for ((a, t) in trackDateCandidates) {
                                    best = maxOf(best, LastFmHistoryStore.playTimes(a, t).size)
                                }
                                best
                            }
                            if (local > 0) local else (s?.userPlayCount ?: 0L).toInt()
                        },
                        localArt = trackRef?.artPath?.takeIf { java.io.File(it).exists() }
                            ?: resolver?.trackArt(artist, title)
                            ?: album?.takeIf { it.isNotBlank() }?.let { resolver?.albumArt(artist, it) },
                        remoteArt = {
                            if (album.isNullOrBlank()) ArtistImageResolver.resolve(artist).imageUrl
                            else LastFmClient.getAlbumInfo(album, artist)?.imageUrl
                        }
                    )
                    EntityVideoButton(
                        appColors = appColors,
                        user = user,
                        kind = EntityShareCard.Kind.TRACK,
                        name = title,
                        subtitle = artist,
                        enabled = s != null,
                        suggestedTrack = trackRef ?: resolver?.trackRef(artist, title),
                        plays = {
                            val local = withContext(Dispatchers.IO) {
                                var best = 0
                                for ((a, t) in trackDateCandidates) {
                                    best = maxOf(best, LastFmHistoryStore.playTimes(a, t).size)
                                }
                                best
                            }
                            if (local > 0) local else (s?.userPlayCount ?: 0L).toInt()
                        },
                        localArt = trackRef?.artPath?.takeIf { java.io.File(it).exists() }
                            ?: resolver?.trackArt(artist, title)
                            ?: album?.takeIf { it.isNotBlank() }?.let { resolver?.albumArt(artist, it) },
                        remoteArt = {
                            if (album.isNullOrBlank()) ArtistImageResolver.resolve(artist).imageUrl
                            else LastFmClient.getAlbumInfo(album, artist)?.imageUrl
                        }
                    )
                }
                "artist" -> {
                    val s = artistStats
                    Text(artist, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(16.dp))
                    if (s == null) {
                        CircularProgressIndicator(color = appColors.accent, modifier = Modifier.size(28.dp))
                    } else {
                        StatsGrid(appColors, *entityStatRows(s.userPlayCount, s.listeners, s.globalPlayCount))
                        s.url?.let { url ->
                            Spacer(Modifier.height(14.dp))
                            Text(
                                "Abrir artista no Last.fm",
                                color = appColors.accent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(appColors.accent.copy(0.15f))
                                    .clickable {
                                        try {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        } catch (_: Exception) { }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    EntityShareButton(
                        appColors = appColors,
                        user = user,
                        kind = EntityShareCard.Kind.ARTIST,
                        name = artist,
                        subtitle = null,
                        enabled = s != null,
                        plays = { (s?.userPlayCount ?: 0L).toInt() },
                        localArt = resolver?.artistArt(artist),
                        remoteArt = { ArtistImageResolver.resolve(artist).imageUrl }
                    )
                    EntityVideoButton(
                        appColors = appColors,
                        user = user,
                        kind = EntityShareCard.Kind.ARTIST,
                        name = artist,
                        subtitle = null,
                        enabled = s != null,
                        suggestedTrack = trackRef,
                        plays = { (s?.userPlayCount ?: 0L).toInt() },
                        localArt = resolver?.artistArt(artist),
                        remoteArt = { ArtistImageResolver.resolve(artist).imageUrl }
                    )
                }
                "history" -> {
                    val dateFmt = remember {
                        java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
                    }
                    // O histórico vale para a música, o artista e o álbum (quando há álbum).
                    var histScope by remember(initialMode) { mutableStateOf("track") }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("track" to "Música", "artist" to "Artista", "album" to "Álbum").forEach { (key, label) ->
                            if (key == "album" && album.isNullOrBlank()) return@forEach
                            Chip(label, histScope == key, appColors) { histScope = key }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    if (histScope == "artist") {
                        val times by produceState(emptyList<Long>(), queryArtist, rawArtist) {
                            value = withContext(Dispatchers.IO) {
                                val a = LastFmHistoryStore.artistTimes(queryArtist)
                                val b = rawArtist?.let { LastFmHistoryStore.artistTimes(it) }.orEmpty()
                                if (b.size > a.size) b else a
                            }
                        }
                        PlayTimesSection(appColors, artist, null, times, dateFmt, "artist")
                    } else if (histScope == "album" && !album.isNullOrBlank()) {
                        val times by produceState(emptyList<Long>(), queryAlbum, rawArtist) {
                            value = withContext(Dispatchers.IO) {
                                val (qa, qal) = queryAlbum ?: (artist to album.orEmpty())
                                val a = LastFmHistoryStore.albumTimes(qa, qal)
                                val b = rawArtist?.let { LastFmHistoryStore.albumTimes(it, qal) }.orEmpty()
                                if (b.size > a.size) b else a
                            }
                        }
                        PlayTimesSection(appColors, album.orEmpty(), artist, times, dateFmt, "album")
                    } else {
                    Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Text(artist, color = Color.White.copy(0.7f), fontSize = 14.sp)
                    Spacer(Modifier.height(16.dp))
                    // Usa o histórico local (scrobbles history.csv); se vazio, tenta a página pública do Last.fm.
                    val localTimes by produceState(emptyList<Long>(), queryTrack, trackDateCandidates) {
                        value = withContext(Dispatchers.IO) {
                            var best: List<Long> = emptyList()
                            for ((a, t) in trackDateCandidates) {
                                val times = LastFmHistoryStore.playTimes(a, t)
                                if (times.size > best.size) best = times
                            }
                            if (best.isEmpty()) {
                                best = LastFmHistoryStore.playTimes(queryTrack.first, queryTrack.second)
                            }
                            best
                        }
                    }
                    val lfDates by produceState<LastFmClient.TrackPlayDates?>(null, queryTrack, user, localTimes) {
                        if (localTimes.isNotEmpty()) {
                            value = LastFmClient.TrackPlayDates(
                                firstPlayedMs = localTimes.minOrNull(),
                                lastPlayedMs = localTimes.maxOrNull(),
                                historyScanComplete = true
                            )
                            return@produceState
                        }
                        value = withContext(Dispatchers.IO) {
                            LastFmClient.getUserTrackPlayDates(
                                user,
                                queryTrack.first,
                                queryTrack.second,
                                candidates = trackDateCandidates
                            )
                        }
                    }
                    val firstLabel = (localTimes.minOrNull() ?: lfDates?.firstPlayedMs)?.takeIf { it > 0L }?.let {
                        dateFmt.format(java.util.Date(it))
                    } ?: "—"
                    val lastLabel = (localTimes.maxOrNull() ?: lfDates?.lastPlayedMs)?.takeIf { it > 0L }?.let {
                        dateFmt.format(java.util.Date(it))
                    } ?: "—"
                    StatsGrid(
                        appColors,
                        "Primeira vez reproduzida" to firstLabel,
                        "Última vez reproduzida" to lastLabel
                    )
                    Text(
                        when {
                            localTimes.isNotEmpty() ->
                                "Fonte: scrobbles history.csv · ${localTimes.size} scrobble(s) local(is)"
                            lfDates == null ->
                                "Sem dados locais desta faixa. Os novos scrobbles são salvos automaticamente; para trazer o histórico antigo, veja o aviso em Configurações → Scrobbling."
                            lfDates?.firstPlayedMs == null && lfDates?.lastPlayedMs == null ->
                                "Nenhum scrobble correspondente encontrado."
                            else -> "Fonte: página pública do Last.fm (importar o histórico dá a lista completa)"
                        },
                        color = Color.White.copy(0.45f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    if (localTimes.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        var playsExpanded by remember(queryTrack) { mutableStateOf(false) }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { playsExpanded = !playsExpanded }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Todas as reproduções (${localTimes.size})",
                                color = Color.White.copy(0.85f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                if (playsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = Color.White.copy(0.7f)
                            )
                        }
                        androidx.compose.animation.AnimatedVisibility(visible = playsExpanded) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 240.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                localTimes.forEach { ts ->
                                    Text(
                                        dateFmt.format(java.util.Date(ts)),
                                        color = Color.White.copy(0.75f),
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                    val s = trackStats
                    var loved by remember(queryTrack, s?.userLoved) {
                        mutableStateOf(s?.userLoved == true)
                    }
                    var loveBusy by remember { mutableStateOf(false) }
                    val scope = rememberCoroutineScope()
                    Spacer(Modifier.height(16.dp))
                    val canLove = trackRef != null && com.tolete.player.data.LastFmScrobbler.isLoggedIn()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(appColors.accent.copy(0.15f))
                            .clickable(enabled = canLove && !loveBusy) {
                                val t = trackRef ?: return@clickable
                                loveBusy = true
                                val next = !loved
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        com.tolete.player.data.LastFmScrobbler.setLoved(t, next)
                                    }
                                    if (ok) loved = next
                                    loveBusy = false
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (loveBusy) {
                            CircularProgressIndicator(color = appColors.accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                        }
                        Text(
                            when {
                                !canLove -> "Entre no Last.fm para favoritar"
                                loved -> "Remover dos favoritos do Last.fm"
                                else -> "Favoritar no Last.fm"
                            },
                            color = appColors.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    }
                }
                else -> {
                    val s = albumStats
                    Text(album.orEmpty(), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Text(artist, color = Color.White.copy(0.7f), fontSize = 14.sp)
                    Spacer(Modifier.height(16.dp))
                    if (s == null) {
                        CircularProgressIndicator(color = appColors.accent, modifier = Modifier.size(28.dp))
                    } else {
                        StatsGrid(appColors, *entityStatRows(s.userPlayCount, s.listeners, s.globalPlayCount))
                        s.url?.let { url ->
                            Spacer(Modifier.height(14.dp))
                            Text(
                                "Abrir álbum no Last.fm",
                                color = appColors.accent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(appColors.accent.copy(0.15f))
                                    .clickable {
                                        try {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        } catch (_: Exception) { }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    EntityShareButton(
                        appColors = appColors,
                        user = user,
                        kind = EntityShareCard.Kind.ALBUM,
                        name = album.orEmpty(),
                        subtitle = artist,
                        enabled = s != null,
                        plays = { (s?.userPlayCount ?: 0L).toInt() },
                        localArt = album?.takeIf { it.isNotBlank() }?.let { resolver?.albumArt(artist, it) },
                        remoteArt = { LastFmClient.getAlbumInfo(album.orEmpty(), artist)?.imageUrl }
                    )
                    EntityVideoButton(
                        appColors = appColors,
                        user = user,
                        kind = EntityShareCard.Kind.ALBUM,
                        name = album.orEmpty(),
                        subtitle = artist,
                        enabled = s != null,
                        suggestedTrack = trackRef,
                        plays = { (s?.userPlayCount ?: 0L).toInt() },
                        localArt = album?.takeIf { it.isNotBlank() }?.let { resolver?.albumArt(artist, it) },
                        remoteArt = { LastFmClient.getAlbumInfo(album.orEmpty(), artist)?.imageUrl }
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * Histórico local de um artista ou álbum: primeira/última reprodução e a lista de todas as
 * reproduções (recolhível). Usa só o history.csv, como a aba de histórico da música.
 */
@Composable
private fun PlayTimesSection(
    appColors: AppColors,
    heading: String,
    subtitle: String?,
    times: List<Long>,
    dateFmt: java.text.DateFormat,
    scopeKey: String
) {
    Text(heading, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
    subtitle?.let { Text(it, color = Color.White.copy(0.7f), fontSize = 14.sp) }
    Spacer(Modifier.height(16.dp))
    val first = times.minOrNull()?.takeIf { it > 0L }?.let { dateFmt.format(java.util.Date(it)) } ?: "—"
    val last = times.maxOrNull()?.takeIf { it > 0L }?.let { dateFmt.format(java.util.Date(it)) } ?: "—"
    StatsGrid(
        appColors,
        "Primeira vez reproduzido" to first,
        "Última vez reproduzido" to last,
        "Reproduções locais" to times.size.toString()
    )
    Text(
        if (times.isEmpty())
            "Sem dados locais. Os novos scrobbles são salvos automaticamente; para trazer o histórico antigo, veja o aviso em Configurações → Scrobbling."
        else "Fonte: scrobbles history.csv",
        color = Color.White.copy(0.45f),
        fontSize = 12.sp,
        modifier = Modifier.padding(top = 8.dp)
    )
    if (times.isNotEmpty()) {
        Spacer(Modifier.height(14.dp))
        var expanded by remember(scopeKey, heading) { mutableStateOf(false) }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = !expanded }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Todas as reproduções (${times.size})",
                color = Color.White.copy(0.85f),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Icon(
                if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = Color.White.copy(0.7f)
            )
        }
        androidx.compose.animation.AnimatedVisibility(visible = expanded) {
            // Lazy: um artista pode ter milhares de reproduções.
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 240.dp)) {
                items(times) { ts ->
                    Text(
                        dateFmt.format(java.util.Date(ts)),
                        color = Color.White.copy(0.75f),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsGrid(appColors: AppColors, vararg rows: Pair<String, String>) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(0.08f))
            .border(1.dp, Color.White.copy(0.12f), RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        rows.forEach { (label, value) ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = Color.White.copy(0.65f), modifier = Modifier.weight(1f))
                Text(value, color = appColors.accent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

private fun loadBitmapFromUrl(url: String): android.graphics.Bitmap? = try {
    val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
    conn.connectTimeout = 8_000
    conn.readTimeout = 8_000
    conn.inputStream.use { android.graphics.BitmapFactory.decodeStream(it) }
} catch (_: Exception) {
    null
}

/** Constrói uma vez o mesmo info card usado tanto na foto quanto no vídeo. */
private suspend fun buildEntityShareFile(
    context: android.content.Context,
    appColors: AppColors,
    user: String,
    kind: EntityShareCard.Kind,
    name: String,
    subtitle: String?,
    playCount: Int,
    localArt: String?,
    remoteArt: suspend () -> String?
): java.io.File {
    val (userPhoto, entityPhoto) = withContext(Dispatchers.IO) {
        val userBmp = LastFmClient.getUserInfo(user)?.imageUrl?.let { loadBitmapFromUrl(it) }
        val entityBmp = localArt?.let { decodeSampledFile(it, 1400) }
            ?: remoteArt()?.let { loadBitmapFromUrl(it) }
        userBmp to entityBmp
    }
    var card: android.graphics.Bitmap? = null
    try {
        card = withContext(Dispatchers.Default) {
            EntityShareCard.build(
                context = context,
                kind = kind,
                username = user,
                entityName = name,
                entitySubtitle = subtitle,
                playCount = playCount,
                userPhoto = userPhoto,
                entityPhoto = entityPhoto,
                accent = appColors.accent.toArgb()
            )
        }
        val file = java.io.File(context.cacheDir, "lf_share_${System.currentTimeMillis()}.jpg")
        withContext(Dispatchers.IO) {
            java.io.FileOutputStream(file).use { out ->
                card!!.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, out)
            }
        }
        return file
    } finally {
        card?.recycle()
        userPhoto?.recycle()
        if (entityPhoto !== userPhoto) entityPhoto?.recycle()
    }
}

/** Botão "Compartilhar card (foto)" do info card, usado em Música, Artista e Álbum. */
@Composable
private fun EntityShareButton(
    appColors: AppColors,
    user: String,
    kind: EntityShareCard.Kind,
    name: String,
    subtitle: String?,
    enabled: Boolean,
    plays: suspend () -> Int,
    localArt: String?,
    remoteArt: suspend () -> String?
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val active = enabled && !busy
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(if (enabled) 0.08f else 0.04f))
            .clickable(enabled = active) {
                busy = true
                scope.launch {
                    try {
                        val count = plays()
                        val file = buildEntityShareFile(ctx, appColors, user, kind, name, subtitle, count, localArt, remoteArt)
                        ShareImageActions.offerSaveOrShare(
                            context = ctx,
                            cacheFile = file,
                            subdir = "Last.fm Cards",
                            shareTitle = "Compartilhar info card",
                            shareText = "Scrobbles · $name · Lyron Music Player",
                            mime = "image/jpeg",
                            dialogTitle = "Info card pronto"
                        )
                    } catch (e: Throwable) {
                        android.widget.Toast.makeText(
                            ctx, "Não foi possível gerar o card: ${e.message ?: e.javaClass.simpleName}",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    } finally {
                        busy = false
                    }
                }
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.Share, contentDescription = null, tint = appColors.accent)
        Spacer(Modifier.width(10.dp))
        Text(
            if (busy) "Gerando…" else "Salvar/compartilhar foto",
            color = appColors.accent,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/** Gera vídeo curto a partir do info card e do trecho escolhido da biblioteca local. */
@Composable
private fun EntityVideoButton(
    appColors: AppColors,
    user: String,
    kind: EntityShareCard.Kind,
    name: String,
    subtitle: String?,
    enabled: Boolean,
    suggestedTrack: Track?,
    plays: suspend () -> Int,
    localArt: String?,
    remoteArt: suspend () -> String?
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var showOptions by remember { mutableStateOf(false) }
    var library by remember { mutableStateOf<List<Track>>(emptyList()) }
    var libraryLoaded by remember { mutableStateOf(false) }
    var libraryLoading by remember { mutableStateOf(false) }
    var expectedVideo by remember { mutableStateOf<java.io.File?>(null) }
    var requestActive by remember { mutableStateOf(false) }
    var expectedGenerationId by remember { mutableStateOf<Long?>(null) }
    val generatorState by com.tolete.player.video.RetrospectiveVideoGenerator.state.collectAsState()

    LaunchedEffect(generatorState, expectedVideo, requestActive, expectedGenerationId) {
        val expected = expectedVideo?.takeIf { requestActive } ?: return@LaunchedEffect
        when (val st = generatorState) {
            is com.tolete.player.video.RetrospectiveVideoGenerator.State.Finished -> {
                if (st.generationId != expectedGenerationId) return@LaunchedEffect
                val video = st.result.videos.firstOrNull { it.absolutePath == expected.absolutePath }
                if (video != null) {
                    ShareImageActions.offerSaveOrShare(
                        context = ctx,
                        cacheFile = video,
                        subdir = "Last.fm Cards",
                        shareTitle = "Compartilhar vídeo do Last.fm",
                        shareText = "Info card de $name · Lyron Music Player",
                        mime = "video/mp4",
                        dialogTitle = "Vídeo do info card pronto"
                    )
                } else {
                    android.widget.Toast.makeText(
                        ctx,
                        "O vídeo do info card não foi encontrado entre os resultados da geração.",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
                if (st.generationId == expectedGenerationId) {
                    expectedVideo = null
                    requestActive = false
                    expectedGenerationId = null
                    busy = false
                    com.tolete.player.video.RetrospectiveVideoGenerator.consume()
                }
            }
            is com.tolete.player.video.RetrospectiveVideoGenerator.State.Failed -> {
                if (st.generationId != expectedGenerationId) return@LaunchedEffect
                android.widget.Toast.makeText(
                    ctx,
                    if (st.message == "cancelado") "Geração do vídeo cancelada" else "Falha ao gerar vídeo: ${st.message}",
                    android.widget.Toast.LENGTH_LONG
                ).show()
                expectedVideo = null
                requestActive = false
                expectedGenerationId = null
                busy = false
                com.tolete.player.video.RetrospectiveVideoGenerator.consume()
            }
            else -> Unit
        }
    }

    fun openOptions() {
        showOptions = true
        if (libraryLoaded || libraryLoading) return
        libraryLoading = true
        scope.launch {
            try {
                library = withContext(Dispatchers.IO) {
                    com.tolete.player.data.LibraryCache(ctx).load().orEmpty()
                }
                libraryLoaded = true
            } catch (_: Exception) {
                library = emptyList()
                libraryLoaded = true
            } finally {
                libraryLoading = false
            }
        }
    }

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(if (enabled) 0.08f else 0.04f))
            .clickable(enabled = enabled) {
                if (busy) {
                    com.tolete.player.video.RetrospectiveVideoGenerator.cancel()
                } else {
                    openOptions()
                }
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.Movie, contentDescription = null, tint = appColors.accent)
        Spacer(Modifier.width(10.dp))
        val progress = (generatorState as? com.tolete.player.video.RetrospectiveVideoGenerator.State.Running)?.frac
        Text(
            when {
                busy && progress != null -> "Gerando vídeo ${(progress * 100).toInt()}% · toque para cancelar"
                busy -> "Gerando vídeo… · toque para cancelar"
                else -> "Gerar vídeo do card"
            },
            color = appColors.accent,
            fontWeight = FontWeight.SemiBold
        )
    }

    if (showOptions) {
        EntityCardVideoOptionsDialog(
            kind = kind,
            entityName = name,
            entitySubtitle = subtitle,
            libraryTracks = library,
            libraryLoading = libraryLoading,
            suggestedTrack = suggestedTrack,
            onDismiss = { showOptions = false },
            onGenerate = { track, clip ->
                showOptions = false
                busy = true
                scope.launch {
                    var cardFile: java.io.File? = null
                    try {
                        val count = plays()
                        val card = buildEntityShareFile(ctx, appColors, user, kind, name, subtitle, count, localArt, remoteArt)
                        cardFile = card
                        val outDir = java.io.File(ctx.cacheDir, "lastfm_card_videos").apply { mkdirs() }
                        val out = java.io.File(outDir, "lastfm_${System.currentTimeMillis()}.mp4")
                        expectedVideo = out
                        val started = com.tolete.player.video.RetrospectiveVideoGenerator.startCardVideo(
                            context = ctx,
                            cardImage = card,
                            audioTrack = track,
                            clip = clip,
                            output = out
                        )
                        if (!started) {
                            expectedVideo = null
                            requestActive = false
                            expectedGenerationId = null
                            card.delete()
                            busy = false
                            android.widget.Toast.makeText(ctx, "Já existe uma geração de vídeo em andamento", android.widget.Toast.LENGTH_SHORT).show()
                        } else {
                            expectedGenerationId = when (val current =
                                com.tolete.player.video.RetrospectiveVideoGenerator.state.value
                            ) {
                                is com.tolete.player.video.RetrospectiveVideoGenerator.State.Running -> current.generationId
                                is com.tolete.player.video.RetrospectiveVideoGenerator.State.Finished -> current.generationId
                                is com.tolete.player.video.RetrospectiveVideoGenerator.State.Failed -> current.generationId
                                else -> null
                            }
                            requestActive = true
                        }
                    } catch (e: Throwable) {
                        cardFile?.delete()
                        expectedVideo = null
                        requestActive = false
                        expectedGenerationId = null
                        busy = false
                        android.widget.Toast.makeText(
                            ctx,
                            "Não foi possível gerar o vídeo: ${e.message ?: e.javaClass.simpleName}",
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        )
    }
}

/** Decodifica uma imagem local reduzindo para no máximo [maxSide] px no lado menor (economiza memória). */
private fun decodeSampledFile(path: String, maxSide: Int): android.graphics.Bitmap? = try {
    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    android.graphics.BitmapFactory.decodeFile(path, bounds)
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= maxSide && bounds.outHeight / (sample * 2) >= maxSide) sample *= 2
    android.graphics.BitmapFactory.decodeFile(
        path, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
    )
} catch (_: Exception) {
    null
}

/** Cartão de estatísticas da faixa atual, compartilhado com o menu Now Playing. */
@Composable
internal fun NowPlayingLastFmInfoSheet(
    user: String,
    track: Track,
    tracks: List<Track>,
    appColors: AppColors,
    firstPlayedAt: Long? = null,
    lastPlayedAt: Long = 0L,
    onDismiss: () -> Unit
) {
    val resolver = remember(tracks) { OriginalResolver(tracks) }
    LfEntityDetailSheet(
        user = user,
        artist = track.artist,
        title = track.title,
        album = track.album.takeIf { it.isNotBlank() },
        resolver = resolver,
        appColors = appColors,
        firstPlayedAt = firstPlayedAt,
        lastPlayedAt = lastPlayedAt,
        trackRef = track,
        onDismiss = onDismiss
    )
}
