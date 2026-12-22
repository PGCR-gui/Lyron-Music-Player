package com.tolete.player.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.BatteryManager
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.rememberUpdatedState
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.tolete.player.data.Track
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin

// ---------------------------------------------------------------------------------------------
// Preferências da skin (leitura reativa sem mexer no ViewModel)
// ---------------------------------------------------------------------------------------------

/** Opções da skin iPod: cor do dispositivo (temas do Ly's Place), som de clique e vibração da roda. */
internal object IPodPrefs {
    private const val PREFS = "tolete"
    private const val K_DEVICE = "ipod_device"
    private const val K_BLACK_LEGACY = "ipod_black"
    private const val K_CLICK = "ipod_click_sound"
    private const val K_HAPTICS = "ipod_haptics"
    private var loaded = false

    /** "SILVER", "BLACK", o nome de um AppThemeId ou "DYNAMIC" (cores da capa que toca). */
    var device by mutableStateOf("SILVER")
        private set
    var clickSound by mutableStateOf(true)
        private set
    var haptics by mutableStateOf(true)
        private set

    /** Cores extraídas da capa atual, usadas quando o dispositivo é "Dinâmico". */
    var dynamicColors by mutableStateOf<AppColors?>(null)
        private set

    /** Dispositivo escuro (tudo menos o Prata): define o esquema das telas de configurações do app. */
    val dark: Boolean get() = device != "SILVER"

    fun load(context: Context) {
        if (loaded) return
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        device = p.getString(K_DEVICE, null) ?: if (p.getBoolean(K_BLACK_LEGACY, false)) "BLACK" else "SILVER"
        if (IPodDevices.none { it.id == device }) device = "SILVER"
        clickSound = p.getBoolean(K_CLICK, true)
        haptics = p.getBoolean(K_HAPTICS, true)
        loaded = true
    }

    fun setDevice(context: Context, id: String) {
        device = id
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(K_DEVICE, id).apply()
    }

    fun setClickSound(context: Context, value: Boolean) {
        clickSound = value
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(K_CLICK, value).apply()
    }

    fun setHaptics(context: Context, value: Boolean) {
        haptics = value
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(K_HAPTICS, value).apply()
    }

    fun updateDynamicColors(colors: AppColors?) {
        dynamicColors = colors
    }
}

/** O "tic" da roda: um estalo curto sintetizado (sem arquivo de áudio), tocado como som de interface. */
private object IPodClick {
    private var track: AudioTrack? = null
    private var failed = false

    private fun ensure(): AudioTrack? {
        track?.let { return it }
        if (failed) return null
        return try {
            val sampleRate = 44_100
            val frames = (sampleRate * 0.014f).toInt()
            val data = ShortArray(frames) { i ->
                val t = i / sampleRate.toFloat()
                val envelope = exp(-t * 380f)
                val tone = sin(2.0 * PI * 2_900.0 * t).toFloat()
                val noise = ((i * 7_919 % 255) / 127.5f - 1f) * 0.35f
                ((tone * 0.75f + noise) * envelope * 0.55f * Short.MAX_VALUE).toInt().toShort()
            }
            val t = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(frames * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            t.write(data, 0, frames)
            track = t
            t
        } catch (_: Throwable) {
            failed = true
            null
        }
    }

    fun play() {
        try {
            val t = ensure() ?: return
            t.stop()
            t.reloadStaticData()
            t.play()
        } catch (_: Throwable) {
            failed = true
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Visual
// ---------------------------------------------------------------------------------------------

private class IPodLook(
    val bodyTop: Color,
    val bodyBottom: Color,
    val bezel: Color,
    val wheelTop: Color,
    val wheelBottom: Color,
    val wheelEdge: Color,
    val wheelInk: Color,
    val centerTop: Color,
    val centerBottom: Color,
    val accent: Color,
    val grain: Boolean,
    val dark: Boolean
)

internal class IPodDevice(val id: String, val label: String)

/** Prata e Preto (como o aparelho original) + os temas coloridos do Ly's Place + um que acompanha a capa. */
internal val IPodDevices = listOf(
    IPodDevice("SILVER", "Prata"),
    IPodDevice("BLACK", "Preto"),
    IPodDevice("DEFAULT", "Padrão"),
    IPodDevice("AQUA", "Aqua"),
    IPodDevice("SUNSET", "Sunset"),
    IPodDevice("FOREST", "Forest"),
    IPodDevice("MIDNIGHT", "Midnight"),
    IPodDevice("ROSE", "Rose"),
    IPodDevice("EMBER", "Ember"),
    IPodDevice("AMOLED", "AMOLED"),
    IPodDevice("TWILIGHT", "Twilight"),
    IPodDevice("DYNAMIC", "Dinâmico (capa)")
)

private val IPodSilver = IPodLook(
    bodyTop = Color(0xFFF6F6F8), bodyBottom = Color(0xFFD6D7DC),
    bezel = Color(0xFF2A2B2F),
    wheelTop = Color(0xFFFFFFFF), wheelBottom = Color(0xFFE2E3E8),
    wheelEdge = Color(0xFFBFC1C8), wheelInk = Color(0xFF8A8D96),
    centerTop = Color(0xFFF1F2F5), centerBottom = Color(0xFFD9DBE1),
    accent = Color(0xFF2F73D9), grain = true, dark = false
)

private val IPodBlackLook = IPodLook(
    bodyTop = Color(0xFF2B2C30), bodyBottom = Color(0xFF111214),
    bezel = Color(0xFF050506),
    wheelTop = Color(0xFF3A3B40), wheelBottom = Color(0xFF1B1C1F),
    wheelEdge = Color(0xFF0A0A0B), wheelInk = Color(0xFFD7D9DE),
    centerTop = Color(0xFF3A3B40), centerBottom = Color(0xFF1E1F23),
    accent = Color(0xFF4C8DF0), grain = true, dark = true
)

/** Dispositivo colorido a partir de um tema do Ly's Place: corpo na cor do tema, roda preta, botão central no accent. */
private fun coloredLook(c: AppColors, lightWheel: Boolean, flatBlack: Boolean): IPodLook {
    val accent = c.accent
    val top = if (flatBlack) Color.Black else lerp(c.gradientTop, accent, 0.55f)
    val bottom = if (flatBlack) Color.Black else lerp(c.gradientBottom, accent, 0.22f)
    return if (lightWheel) {
        IPodLook(
            bodyTop = top, bodyBottom = bottom, bezel = Color(0xFF0B0B0D),
            wheelTop = Color.White, wheelBottom = Color(0xFFE6E6EA),
            wheelEdge = Color(0xFFC4C4CA), wheelInk = accent,
            centerTop = lerp(accent, Color.White, 0.3f), centerBottom = accent,
            accent = accent, grain = true, dark = true
        )
    } else {
        IPodLook(
            bodyTop = top, bodyBottom = bottom, bezel = Color(0xFF0B0B0D),
            wheelTop = Color(0xFF1E1E21), wheelBottom = Color(0xFF0B0B0D),
            wheelEdge = Color.Black, wheelInk = Color.White.copy(alpha = 0.94f),
            centerTop = lerp(accent, Color.White, 0.28f), centerBottom = accent,
            accent = accent, grain = true, dark = true
        )
    }
}

private fun lookFor(id: String): IPodLook = when (id) {
    "SILVER" -> IPodSilver
    "BLACK" -> IPodBlackLook
    "DYNAMIC" -> coloredLook(IPodPrefs.dynamicColors ?: DefaultAppColors, lightWheel = false, flatBlack = false)
    else -> {
        val theme = try { MusicViewModel.AppThemeId.valueOf(id) } catch (_: Throwable) { MusicViewModel.AppThemeId.DEFAULT }
        coloredLook(staticTheme(theme), lightWheel = id == "ROSE", flatBlack = id == "AMOLED")
    }
}

private fun resolveIPodLook(): IPodLook = lookFor(IPodPrefs.device)

/** Cor de bolinha de cada dispositivo na lista "Cor do dispositivo". */
private fun deviceDot(id: String): Color = when (id) {
    "SILVER" -> Color(0xFFDADCE0)
    "BLACK" -> Color(0xFF26262A)
    "DYNAMIC" -> IPodPrefs.dynamicColors?.accent ?: Color(0xFF8E8E93)
    else -> lookFor(id).accent
}

/** Cores das telas de configurações do app quando a skin iPod está ativa (seguem o dispositivo). */
internal fun iPodSettingsColors(): PmColors {
    val look = resolveIPodLook()
    if (!look.dark) {
        return PmColors(
            bar = Color(0xFFE8E8EC), status = Color(0xFFF2F2F5), bg = Color(0xFFF2F2F5),
            card = Color.White, text = Color(0xFF1C1C1E), subtext = Color(0xFF6E6E73),
            accent = look.accent, divider = Color(0xFFD1D1D6), chip = Color(0xFFE5E5EA), isLight = true
        )
    }
    val bg = lerp(look.bodyBottom, Color.Black, 0.55f)
    return PmColors(
        bar = lerp(bg, Color.White, 0.05f), status = bg, bg = bg,
        card = lerp(bg, Color.White, 0.09f), text = Color(0xFFF2F2F7), subtext = Color(0xFFA0A0A8),
        accent = look.accent, divider = Color.White.copy(alpha = 0.12f),
        chip = lerp(bg, look.accent, 0.3f), isLight = false
    )
}

// Tela de cristal líquido
private val LcdBackground = Color(0xFFFAFBFD)
private val LcdHeaderTop = Color(0xFFF1F4F9)
private val LcdHeaderBottom = Color(0xFFC4CEDC)
private val LcdText = Color(0xFF111418)
private val LcdSubtext = Color(0xFF6A7380)
private val LcdSelectTop = Color(0xFF55A0F0)
private val LcdSelectBottom = Color(0xFF1F63CC)

// ---------------------------------------------------------------------------------------------
// Navegação do menu
// ---------------------------------------------------------------------------------------------

private sealed class IPodScreen(val title: String) {
    object Main : IPodScreen("Lyron")
    object Music : IPodScreen("Música")
    object Artists : IPodScreen("Artistas")
    object Albums : IPodScreen("Álbuns")
    object Songs : IPodScreen("Músicas")
    object Genres : IPodScreen("Gêneros")
    object Playlists : IPodScreen("Playlists")
    object MostPlayed : IPodScreen("Mais tocadas")
    object History : IPodScreen("Histórico")
    object Settings : IPodScreen("Configurações")
    object DeviceColor : IPodScreen("Cor do dispositivo")
    class Tracks(title: String, val tracks: List<Track>) : IPodScreen(title)
    object NowPlaying : IPodScreen("Tocando agora")
}

private class IPodRow(
    val label: String,
    val chevron: Boolean = false,
    val value: String? = null,
    val dot: Color? = null,
    val onSelect: () -> Unit
)

private enum class WheelZone { MENU, NEXT, PLAY, PREV, CENTER }

/**
 * Skin inspirada no iPod clássico: corpo branco ou preto, tela LCD com menus em pilha e uma click
 * wheel de verdade — arraste o dedo em círculo para rolar a lista (ou o volume, no Tocando agora),
 * toque nas quatro bordas para Menu/Anterior/Próxima/Tocar-Pausar e no botão central para escolher.
 * Segurar Menu volta ao início; segurar o centro abre o Tocando agora completo (letras e fila).
 */
@Composable
internal fun IPodShell(
    vm: MusicViewModel,
    actions: PmActions,
    openNowPlayingSignal: Int,
    onOpenFullNowPlaying: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    IPodPrefs.load(context)
    val look = resolveIPodLook()

    val tracks by vm.tracks.collectAsState()
    val artists by vm.artists.collectAsState()
    val albums by vm.albums.collectAsState()
    val genres by vm.genres.collectAsState()
    val playlists by vm.playlists.collectAsState()
    val history by vm.history.collectAsState()
    val mostPlayed by vm.mostPlayed.collectAsState()
    val current by vm.nowPlaying.collectAsState()
    val playing by vm.isPlaying.collectAsState()
    val position by vm.positionMs.collectAsState()
    val duration by vm.durationMs.collectAsState()
    val hasTrack = current != null

    val stack = remember { mutableStateListOf<IPodScreen>(IPodScreen.Main) }
    val selections = remember { mutableStateListOf(0) }
    val screen = stack.last()

    fun push(next: IPodScreen, initial: Int = 0) {
        if (next is IPodScreen.NowPlaying && stack.last() is IPodScreen.NowPlaying) return
        stack.add(next)
        selections.add(initial)
    }

    fun pop() {
        if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
            selections.removeAt(selections.lastIndex)
        }
    }

    fun playFrom(list: List<Track>, index: Int) {
        vm.playTracks(list, index)
        push(IPodScreen.NowPlaying)
    }

    BackHandler(enabled = stack.size > 1) { pop() }
    LaunchedEffect(openNowPlayingSignal) {
        if (openNowPlayingSignal > 0 && hasTrack) push(IPodScreen.NowPlaying)
    }

    val songs = remember(tracks) { tracks.sortedBy { it.title.lowercase() } }
    val rows: List<IPodRow> = remember(
        screen, tracks, artists, albums, genres, playlists, history, mostPlayed, hasTrack,
        IPodPrefs.device, IPodPrefs.clickSound, IPodPrefs.haptics, IPodPrefs.dynamicColors
    ) {
        when (screen) {
            IPodScreen.Settings -> listOf(
                IPodRow("Cor do dispositivo", chevron = true, value = IPodDevices.firstOrNull { it.id == IPodPrefs.device }?.label) {
                    push(IPodScreen.DeviceColor, IPodDevices.indexOfFirst { it.id == IPodPrefs.device }.coerceAtLeast(0))
                },
                IPodRow("Som de clique", value = if (IPodPrefs.clickSound) "Ligado" else "Desligado") {
                    IPodPrefs.setClickSound(context, !IPodPrefs.clickSound)
                },
                IPodRow("Vibração da roda", value = if (IPodPrefs.haptics) "Ligada" else "Desligada") {
                    IPodPrefs.setHaptics(context, !IPodPrefs.haptics)
                },
                IPodRow("Todas as configurações", chevron = true) { actions.onOpenSettings() }
            )
            IPodScreen.DeviceColor -> IPodDevices.map { device ->
                IPodRow(device.label, dot = deviceDot(device.id)) {
                    IPodPrefs.setDevice(context, device.id)
                    pop()
                }
            }
            IPodScreen.Main -> buildList {
                add(IPodRow("Música", true) { push(IPodScreen.Music) })
                add(IPodRow("Mais tocadas", true) { push(IPodScreen.MostPlayed) })
                add(IPodRow("Histórico", true) { push(IPodScreen.History) })
                add(IPodRow("Embaralhar músicas") {
                    if (tracks.isNotEmpty()) playFrom(tracks.shuffled(), 0)
                })
                add(IPodRow("Pastas", true) { actions.onOpenFileManager() })
                add(IPodRow("Configurações", true) { push(IPodScreen.Settings) })
                if (hasTrack) add(IPodRow("Tocando agora", true) { push(IPodScreen.NowPlaying) })
            }
            IPodScreen.Music -> listOf(
                IPodRow("Playlists", true) { push(IPodScreen.Playlists) },
                IPodRow("Artistas", true) { push(IPodScreen.Artists) },
                IPodRow("Álbuns", true) { push(IPodScreen.Albums) },
                IPodRow("Músicas", true) { push(IPodScreen.Songs) },
                IPodRow("Gêneros", true) { push(IPodScreen.Genres) }
            )
            IPodScreen.Artists -> artists.map { artist ->
                IPodRow(artist.name.ifBlank { "Artista desconhecido" }, true) {
                    val list = tracks.filter { t -> vm.artistNamesOf(t).any { it.equals(artist.name, true) } }
                    push(IPodScreen.Tracks(artist.name, list))
                }
            }
            IPodScreen.Albums -> albums.map { album ->
                IPodRow(album.name.ifBlank { "Álbum desconhecido" }, true) {
                    push(IPodScreen.Tracks(album.name, vm.tracksOfAlbum(album.key)))
                }
            }
            IPodScreen.Songs -> songs.mapIndexed { index, track ->
                IPodRow(track.title.ifBlank { "Título desconhecido" }) { playFrom(songs, index) }
            }
            IPodScreen.Genres -> genres.map { genre ->
                IPodRow(genre.name.ifBlank { "Sem gênero" }, true) {
                    val list = tracks.filter { t -> vm.genreNamesOf(t).any { it.equals(genre.name, true) } }
                    push(IPodScreen.Tracks(genre.name, list))
                }
            }
            IPodScreen.Playlists -> playlists.map { playlist ->
                IPodRow(playlist.name, true) {
                    val byId = tracks.associateBy { it.id }
                    push(IPodScreen.Tracks(playlist.name, playlist.trackIds.mapNotNull { byId[it] }))
                }
            }
            IPodScreen.MostPlayed -> mostPlayed.take(50).mapIndexed { index, track ->
                IPodRow(track.title.ifBlank { "Título desconhecido" }) { playFrom(mostPlayed.take(50), index) }
            }
            IPodScreen.History -> {
                val list = history.distinctBy { it.id }.take(100)
                list.mapIndexed { index, track ->
                    IPodRow(track.title.ifBlank { "Título desconhecido" }) { playFrom(list, index) }
                }
            }
            is IPodScreen.Tracks -> buildList {
                if (screen.tracks.size > 1) add(IPodRow("Embaralhar") { playFrom(screen.tracks.shuffled(), 0) })
                screen.tracks.forEachIndexed { index, track ->
                    add(IPodRow(track.title.ifBlank { "Título desconhecido" }) { playFrom(screen.tracks, index) })
                }
            }
            IPodScreen.NowPlaying -> emptyList()
        }
    }

    // ---- estado do Tocando agora (volume / busca) ----
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var volumeFraction by remember { mutableStateOf(0f) }
    var overlayStamp by remember { mutableStateOf(0L) }
    var overlayVisible by remember { mutableStateOf(false) }
    var scrubMode by remember { mutableStateOf(false) }
    var scrubPos by remember { mutableStateOf(0L) }
    var holdPos by remember { mutableStateOf(0L) }
    var wheelTouchAngle by remember { mutableStateOf<Float?>(null) }
    var wheelRotation by remember { mutableStateOf(0f) }

    LaunchedEffect(overlayStamp) {
        if (overlayStamp == 0L) return@LaunchedEffect
        overlayVisible = true
        delay(1_600)
        overlayVisible = false
    }
    LaunchedEffect(screen) { if (screen !is IPodScreen.NowPlaying) scrubMode = false }

    fun feedback() {
        if (IPodPrefs.haptics) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        if (IPodPrefs.clickSound) IPodClick.play()
    }

    fun onWheelTick(delta: Int) {
        if (screen is IPodScreen.NowPlaying) {
            if (scrubMode) {
                val step = max(1_000L, duration / 80L)
                scrubPos = (scrubPos + delta * step).coerceIn(0L, max(duration, 1L))
                vm.seekTo(scrubPos)
            } else {
                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                val now = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                val next = (now + delta).coerceIn(0, maxVol)
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
                volumeFraction = next / maxVol.toFloat()
            }
            overlayStamp = SystemClock.uptimeMillis()
        } else if (rows.isNotEmpty()) {
            val last = selections.lastIndex
            selections[last] = (selections[last] + delta).coerceIn(0, rows.lastIndex)
            // "Cor do dispositivo": o aparelho muda de cor enquanto a roda gira, como no original.
            if (screen is IPodScreen.DeviceColor) {
                IPodDevices.getOrNull(selections[last])?.let { IPodPrefs.setDevice(context, it.id) }
            }
        }
        feedback()
    }

    fun onCenter() {
        if (screen is IPodScreen.NowPlaying) {
            scrubMode = !scrubMode
            scrubPos = position
            overlayStamp = SystemClock.uptimeMillis()
        } else {
            rows.getOrNull(selections.last())?.onSelect?.invoke()
        }
        feedback()
    }

    fun syncVolume() {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        volumeFraction = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) / maxVol.toFloat()
    }
    LaunchedEffect(screen) { syncVolume() }

    // Dispositivo "Dinâmico": pega as cores da capa que está tocando.
    val artPath = current?.artPath
    LaunchedEffect(artPath, IPodPrefs.device, screen is IPodScreen.DeviceColor) {
        if (IPodPrefs.device == "DYNAMIC" || screen is IPodScreen.DeviceColor) {
            IPodPrefs.updateDynamicColors(withContext(Dispatchers.IO) { colorsFromArt(artPath) })
        }
    }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(look.bodyTop, look.bodyBottom)))) {
    if (look.grain) IPodGrain(Modifier.fillMaxSize(), dark = look.dark)
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wheelSize = minOf(maxWidth * 0.80f, maxHeight * 0.44f)
            val lcdHeight = minOf(maxHeight - wheelSize - 44.dp, maxWidth * 0.95f).coerceAtLeast(160.dp)
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(14.dp))
                // moldura escura + LCD
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(lcdHeight)
                        .shadow(6.dp, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .background(look.bezel)
                        .padding(7.dp)
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(LcdBackground)
                    ) {
                        IPodHeader(
                            title = screen.title,
                            playing = playing,
                            hasTrack = hasTrack
                        )
                        if (screen is IPodScreen.NowPlaying) {
                            IPodNowPlayingLcd(
                                track = current,
                                position = if (scrubMode) scrubPos else position,
                                duration = duration,
                                scrubMode = scrubMode,
                                overlayVisible = overlayVisible,
                                volumeFraction = volumeFraction
                            )
                        } else {
                            val list: @Composable (Modifier) -> Unit = { mod ->
                                IPodList(
                                    modifier = mod,
                                    rows = rows,
                                    selected = selections.last().coerceIn(0, max(0, rows.lastIndex)),
                                    onTapRow = { index ->
                                        selections[selections.lastIndex] = index
                                        rows.getOrNull(index)?.onSelect?.invoke()
                                        feedback()
                                    }
                                )
                            }
                            if (screen is IPodScreen.DeviceColor) {
                                Row(Modifier.fillMaxSize()) {
                                    list(Modifier.weight(1.55f).fillMaxHeight())
                                    IPodDevicePreview(
                                        label = IPodDevices.getOrNull(selections.last())?.label.orEmpty(),
                                        look = look,
                                        modifier = Modifier.weight(1f).fillMaxHeight()
                                    )
                                }
                            } else {
                                list(Modifier.fillMaxSize())
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                IPodWheel(
                    look = look,
                    size = wheelSize,
                    rotation = wheelRotation,
                    touchAngle = wheelTouchAngle,
                    onTouch = { wheelTouchAngle = it },
                    onRotate = { wheelRotation += it },
                    onTick = { delta -> onWheelTick(delta) },
                    onTap = { zone ->
                        when (zone) {
                            WheelZone.MENU -> { pop(); feedback() }
                            WheelZone.NEXT -> { vm.next(); feedback() }
                            WheelZone.PREV -> { vm.previous(); feedback() }
                            WheelZone.PLAY -> { vm.togglePlayPause(); feedback() }
                            WheelZone.CENTER -> onCenter()
                        }
                    },
                    onHold = { zone, first ->
                        when (zone) {
                            WheelZone.NEXT, WheelZone.PREV -> {
                                if (first) holdPos = position
                                val dir = if (zone == WheelZone.NEXT) 1 else -1
                                holdPos = (holdPos + dir * 4_000L).coerceIn(0L, max(duration, 1L))
                                vm.seekTo(holdPos)
                            }
                            WheelZone.MENU -> if (first) {
                                while (stack.size > 1) pop()
                                feedback()
                            }
                            WheelZone.CENTER -> if (first && hasTrack) {
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                onOpenFullNowPlaying()
                            }
                            WheelZone.PLAY -> Unit
                        }
                    }
                )
                Spacer(Modifier.height(26.dp))
            }
        }
    }
    }
}

// ---------------------------------------------------------------------------------------------
// LCD
// ---------------------------------------------------------------------------------------------

@Composable
private fun IPodHeader(title: String, playing: Boolean, hasTrack: Boolean) {
    val context = LocalContext.current
    val battery by produceState(100) {
        while (true) {
            value = try {
                (context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager)
                    .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
            } catch (_: Throwable) {
                100
            }
            delay(30_000)
        }
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(30.dp)
            .background(Brush.verticalGradient(listOf(LcdHeaderTop, LcdHeaderBottom)))
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            title, color = LcdText, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1,
            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 40.dp)
        )
        if (hasTrack) {
            Icon(
                if (playing) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, null,
                tint = LcdText, modifier = Modifier.size(17.dp).align(Alignment.CenterStart)
            )
        }
        Canvas(Modifier.size(width = 24.dp, height = 11.dp).align(Alignment.CenterEnd)) {
            val body = Size(size.width - 3.dp.toPx(), size.height)
            drawRoundRect(LcdText, Offset.Zero, body, CornerRadius(2.dp.toPx()), style = Stroke(1.2.dp.toPx()))
            drawRect(LcdText, Offset(body.width, size.height * 0.3f), Size(2.2.dp.toPx(), size.height * 0.4f))
            val fill = (body.width - 3.dp.toPx()) * battery / 100f
            drawRoundRect(
                if (battery <= 20) Color(0xFFE5483B) else Color(0xFF3DB84A),
                Offset(1.5.dp.toPx(), 1.5.dp.toPx()),
                Size(fill, size.height - 3.dp.toPx()),
                CornerRadius(1.dp.toPx())
            )
        }
    }
}

@Composable
private fun IPodList(rows: List<IPodRow>, selected: Int, onTapRow: (Int) -> Unit, modifier: Modifier = Modifier) {
    val state = rememberLazyListState()
    // Mantém a linha escolhida sempre visível enquanto a roda gira.
    LaunchedEffect(selected, rows.size) {
        val visible = state.layoutInfo.visibleItemsInfo
        if (visible.isEmpty()) {
            state.scrollToItem(max(0, selected - 2))
        } else {
            val first = visible.first().index
            val last = visible.last().index
            if (selected <= first) state.scrollToItem(max(0, selected - 1))
            else if (selected >= last) state.scrollToItem(max(0, selected - (last - first) + 1))
        }
    }
    val scrollFraction = if (rows.size <= 1) 0f else selected / (rows.size - 1).toFloat()
    Box(modifier) {
        LazyColumn(state = state, modifier = Modifier.fillMaxSize()) {
            itemsIndexed(rows) { index, row ->
                val isSelected = index == selected
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(31.dp)
                        .background(
                            if (isSelected) Brush.verticalGradient(listOf(LcdSelectTop, LcdSelectBottom))
                            else Brush.verticalGradient(listOf(LcdBackground, LcdBackground))
                        )
                        .clickable { onTapRow(index) }
                        .padding(start = 11.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (row.dot != null) {
                        Box(
                            Modifier
                                .padding(end = 8.dp)
                                .size(15.dp)
                                .clip(CircleShape)
                                .background(Brush.verticalGradient(listOf(lerp(row.dot, Color.White, 0.35f), row.dot)))
                                .border(1.dp, Color(0x55000000), CircleShape)
                        )
                    }
                    Text(
                        row.label,
                        color = if (isSelected) Color.White else LcdText,
                        fontSize = 17.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (row.value != null) {
                        Text(
                            row.value,
                            color = if (isSelected) Color.White.copy(alpha = 0.9f) else LcdSubtext,
                            fontSize = 14.sp,
                            maxLines = 1,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                    if (row.chevron) {
                        Icon(
                            Icons.Rounded.ChevronRight, null,
                            tint = if (isSelected) Color.White else LcdSubtext, modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
        if (rows.isEmpty()) {
            Text(
                "Nada aqui ainda.", color = LcdSubtext, fontSize = 14.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 40.dp)
            )
        }
        // indicador de rolagem
        if (rows.size > 7) {
            BoxWithConstraints(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(5.dp).padding(vertical = 3.dp)) {
                val thumb = 26.dp
                Box(
                    Modifier
                        .padding(top = (maxHeight - thumb) * scrollFraction)
                        .size(width = 3.dp, height = thumb)
                        .clip(CircleShape)
                        .background(Color(0x99404858))
                )
            }
        }
    }
}

/** Granulado fino sobre o corpo colorido, como o acabamento texturizado do aparelho no vídeo de referência. */
@Composable
private fun IPodGrain(modifier: Modifier, dark: Boolean) {
    val points = remember {
        val random = java.util.Random(7L)
        List(2600) { Offset(random.nextFloat(), random.nextFloat()) }
    }
    Canvas(modifier) {
        val scaled = points.map { Offset(it.x * size.width, it.y * size.height) }
        val half = scaled.size / 2
        drawPoints(scaled.subList(0, half), PointMode.Points, Color.White.copy(alpha = if (dark) 0.07f else 0.35f), 2f)
        drawPoints(scaled.subList(half, scaled.size), PointMode.Points, Color.Black.copy(alpha = if (dark) 0.22f else 0.06f), 2f)
    }
}

/** Painel de prévia à direita de "Cor do dispositivo": título, ícone do aparelho na cor escolhida e o nome. */
@Composable
private fun IPodDevicePreview(label: String, look: IPodLook, modifier: Modifier = Modifier) {
    Column(
        modifier.background(Brush.verticalGradient(listOf(Color(0xFF959CA6), Color(0xFF5C626B)))),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Cor do\nDispositivo", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, lineHeight = 18.sp, modifier = Modifier.padding(top = 10.dp)
        )
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(width = 34.dp, height = 58.dp)) {
                val corner = CornerRadius(6.dp.toPx())
                drawRoundRect(Brush.verticalGradient(listOf(look.bodyTop, look.bodyBottom)), Offset.Zero, size, corner)
                drawRoundRect(Color.White, Offset.Zero, size, corner, style = Stroke(2.5.dp.toPx()))
                drawRoundRect(
                    Color(0xCC20242A), Offset(size.width * 0.14f, size.height * 0.1f),
                    Size(size.width * 0.72f, size.height * 0.34f), CornerRadius(2.dp.toPx())
                )
                drawCircle(look.wheelBottom, size.width * 0.3f, Offset(size.width / 2f, size.height * 0.72f))
                drawCircle(look.centerBottom, size.width * 0.12f, Offset(size.width / 2f, size.height * 0.72f))
            }
        }
        Text(
            label, color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 2,
            modifier = Modifier.padding(horizontal = 6.dp).padding(bottom = 10.dp)
        )
    }
}

@Composable
private fun IPodNowPlayingLcd(
    track: Track?,
    position: Long,
    duration: Long,
    scrubMode: Boolean,
    overlayVisible: Boolean,
    volumeFraction: Float
) {
    if (track == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Nada tocando", color = LcdSubtext, fontSize = 16.sp)
        }
        return
    }
    val safeDuration = max(duration, 1L)
    val progress = (position.toFloat() / safeDuration).coerceIn(0f, 1f)
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)) {
        Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .aspectRatio(1f)
                    .shadow(4.dp, RoundedCornerShape(3.dp))
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFFDDE2EA)),
                contentAlignment = Alignment.Center
            ) {
                if (!track.artPath.isNullOrBlank()) {
                    AsyncImage(
                        model = track.artPath, contentDescription = null,
                        contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.MusicNote, null, tint = LcdSubtext, modifier = Modifier.size(44.dp))
                }
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(track.title.ifBlank { "Título desconhecido" }, color = LcdText, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(track.artist.ifBlank { "Artista desconhecido" }, color = LcdText, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(track.album.ifBlank { "Álbum desconhecido" }, color = LcdSubtext, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(8.dp))
        // barra de progresso, trocada pela de volume quando a roda mexe no volume
        if (overlayVisible && !scrubMode) {
            Row(Modifier.fillMaxWidth().height(34.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.VolumeDown, null, tint = LcdText, modifier = Modifier.size(18.dp))
                IPodBar(volumeFraction, showMarker = false, modifier = Modifier.weight(1f).padding(horizontal = 6.dp))
                Icon(Icons.Rounded.VolumeUp, null, tint = LcdText, modifier = Modifier.size(18.dp))
            }
        } else {
            Column(Modifier.fillMaxWidth().height(34.dp)) {
                IPodBar(progress, showMarker = scrubMode, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                    Text(formatDuration(position), color = LcdText, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Text("-" + formatDuration((duration - position).coerceAtLeast(0L)), color = LcdText, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun IPodBar(fraction: Float, showMarker: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.height(14.dp)) {
        val h = 9.dp.toPx()
        val top = (size.height - h) / 2f
        drawRoundRect(Color(0xFFC8CFDA), Offset(0f, top), Size(size.width, h), CornerRadius(h / 2f))
        val w = size.width * fraction.coerceIn(0f, 1f)
        if (w > 0f) {
            drawRoundRect(
                Brush.verticalGradient(listOf(LcdSelectTop, LcdSelectBottom), startY = top, endY = top + h),
                Offset(0f, top), Size(w, h), CornerRadius(h / 2f)
            )
        }
        drawRoundRect(Color(0xFF8F98A8), Offset(0f, top), Size(size.width, h), CornerRadius(h / 2f), style = Stroke(1.dp.toPx()))
        if (showMarker) {
            val cx = w.coerceIn(5.dp.toPx(), size.width - 5.dp.toPx())
            drawCircle(Color.White, 6.5.dp.toPx(), Offset(cx, size.height / 2f))
            drawCircle(Color(0xFF1F63CC), 6.5.dp.toPx(), Offset(cx, size.height / 2f), style = Stroke(2.dp.toPx()))
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Click wheel
// ---------------------------------------------------------------------------------------------

/**
 * A roda: arrastar em círculo gera "tics" (a cada ~17°; mais rápido, saltos maiores só nas listas
 * longas); toque simples nas bordas/centro; segurar Anterior/Próxima avança a faixa.
 */
@Composable
private fun IPodWheel(
    look: IPodLook,
    size: androidx.compose.ui.unit.Dp,
    rotation: Float,
    touchAngle: Float?,
    onTouch: (Float?) -> Unit,
    onRotate: (Float) -> Unit,
    onTick: (Int) -> Unit,
    onTap: (WheelZone) -> Unit,
    onHold: (WheelZone, Boolean) -> Unit
) {
    // O pointerInput não reinicia: sem isto ele ficaria preso aos lambdas da primeira composição
    // (tela, linhas e posição antigas), e o botão central/roda agiriam sobre o menu errado.
    val currentOnTouch by rememberUpdatedState(onTouch)
    val currentOnRotate by rememberUpdatedState(onRotate)
    val currentOnTick by rememberUpdatedState(onTick)
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnHold by rememberUpdatedState(onHold)
    Box(
        Modifier
            .size(size)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(look.wheelTop, look.wheelBottom)))
            .border(1.dp, look.wheelEdge, CircleShape)
            .pointerInput(Unit) {
                val tickStep = 0.30f           // ~17°
                val engage = 0.16f             // ~9°: abaixo disso ainda é um toque
                val holdMs = 450L
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(this.size.width / 2f, this.size.height / 2f)
                    val outer = this.size.width / 2f
                    val inner = outer * 0.36f
                    val rel0 = down.position - center
                    if (rel0.getDistance() > outer) return@awaitEachGesture
                    down.consume()

                    val deg = Math.toDegrees(atan2(rel0.y, rel0.x).toDouble())
                    val zone = when {
                        rel0.getDistance() < inner -> WheelZone.CENTER
                        deg > -45 && deg <= 45 -> WheelZone.NEXT
                        deg > 45 && deg <= 135 -> WheelZone.PLAY
                        deg > -135 && deg <= -45 -> WheelZone.MENU
                        else -> WheelZone.PREV
                    }
                    var last = atan2(rel0.y, rel0.x)
                    var accum = 0f
                    var travelled = 0f
                    var rotating = false
                    var holdFired = false
                    var holdFirst = true
                    val startedAt = SystemClock.uptimeMillis()
                    currentOnTouch(last)
                    try {
                        while (true) {
                            val event = withTimeoutOrNull(110) { awaitPointerEvent() }
                            if (event == null) {
                                // dedo parado: contagem do "segurar"
                                if (!rotating && SystemClock.uptimeMillis() - startedAt > holdMs) {
                                    holdFired = true
                                    currentOnHold(zone, holdFirst)
                                    holdFirst = false
                                }
                                continue
                            }
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (!rotating && !holdFired) currentOnTap(zone)
                                break
                            }
                            val rel = change.position - center
                            if (rel.getDistance() > inner * 0.5f) {
                                val angle = atan2(rel.y, rel.x)
                                var d = angle - last
                                if (d > PI.toFloat()) d -= (2 * PI).toFloat()
                                if (d < -PI.toFloat()) d += (2 * PI).toFloat()
                                last = angle
                                currentOnTouch(angle)
                                accum += d
                                travelled += abs(d)
                                if (travelled > engage) rotating = true
                                if (rotating) {
                                    currentOnRotate(d)
                                    while (accum >= tickStep) { accum -= tickStep; currentOnTick(1) }
                                    while (accum <= -tickStep) { accum += tickStep; currentOnTick(-1) }
                                }
                            }
                            change.consume()
                        }
                    } finally {
                        currentOnTouch(null)
                    }
                }
            }
    ) {
        // marcas giratórias: acompanham o dedo, dando a sensação de roda de verdade
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            for (i in 0 until 36) {
                val a = rotation + i * (2f * PI.toFloat() / 36f)
                val major = i % 3 == 0
                val rr = r * 0.935f
                drawCircle(
                    look.wheelInk.copy(alpha = if (major) 0.32f else 0.16f),
                    radius = r * (if (major) 0.014f else 0.009f),
                    center = Offset(c.x + cos(a) * rr, c.y + sin(a) * rr)
                )
            }
            // botão central
            val ir = r * 0.36f
            drawCircle(Brush.verticalGradient(listOf(look.centerTop, look.centerBottom), startY = c.y - ir, endY = c.y + ir), ir, c)
            drawCircle(look.wheelEdge, ir, c, style = Stroke(1.dp.toPx()))
            // brilho do dedo
            touchAngle?.let { a ->
                val rr = r * 0.68f
                drawCircle(
                    look.wheelInk.copy(alpha = 0.22f),
                    radius = r * 0.13f,
                    center = Offset(c.x + cos(a) * rr, c.y + sin(a) * rr)
                )
            }
        }
        Text(
            "MENU", color = look.wheelInk, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = size * 0.095f)
        )
        Icon(
            Icons.Rounded.FastForward, null, tint = look.wheelInk,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = size * 0.085f).size(size * 0.11f)
        )
        Icon(
            Icons.Rounded.FastRewind, null, tint = look.wheelInk,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = size * 0.085f).size(size * 0.11f)
        )
        Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = size * 0.085f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.PlayArrow, null, tint = look.wheelInk, modifier = Modifier.size(size * 0.085f))
            Icon(Icons.Rounded.Pause, null, tint = look.wheelInk, modifier = Modifier.size(size * 0.085f))
        }
    }
}
