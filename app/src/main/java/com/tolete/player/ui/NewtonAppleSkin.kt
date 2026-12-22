package com.tolete.player.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.withContext
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Airplay
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.tolete.player.data.Track
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import android.content.Context
import android.media.AudioManager
import java.util.Locale

private val NewtonBackground = Color(0xFF09090B)
private val NewtonSurface = Color(0xFF1C1C1E)
private val NewtonSurfaceRaised = Color(0xFF2C2C2E)
private val NewtonAccent = Color(0xFFFA2D48)
private val NewtonPrimary = Color(0xFFF5F5F7)
private val NewtonSecondary = Color(0xFFA1A1A6)

private fun newtonCodecLabel(track: Track): String {
    val codec = track.codec?.trim()?.takeIf {
        it.isNotEmpty() && !it.contains("dolby", ignoreCase = true) && !it.contains("atmos", ignoreCase = true)
    }?.lowercase(Locale.ROOT).orEmpty()
    val extension = track.path.substringAfterLast('.', "").lowercase(Locale.ROOT)
    val source = codec.ifBlank { extension }
    return when {
        source.contains("flac") -> "FLAC"
        source.contains("mp3") || source.contains("mpeg") -> "MP3"
        source.contains("alac") -> "ALAC"
        source.contains("aac") || source == "m4a" -> "AAC"
        source.contains("wav") || source.contains("pcm") -> "WAV"
        source.contains("opus") -> "OPUS"
        source.contains("ogg") || source.contains("vorbis") -> "OGG"
        source.contains("dsd") || source == "dsf" || source == "dff" -> "DSD"
        source.isNotBlank() -> source.uppercase(Locale.ROOT)
        else -> "ÁUDIO"
    }
}

private enum class NewtonTab(val title: String) {
    LISTEN("Ouvir"), EXPLORE("Explorar"), LIBRARY("Biblioteca"), SEARCH("Buscar")
}

/** Casco independente para a skin Maçã de Newton; usa os mesmos dados e ações do player. */
@Composable
internal fun NewtonAppleShell(
    vm: MusicViewModel,
    actions: PmActions,
    modifier: Modifier = Modifier
) {
    val currentTab by vm.currentTab.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val visible by vm.visibleTracks.collectAsStateWithLifecycle()
    val tracks by vm.tracks.collectAsStateWithLifecycle()
    val sortedTracks by vm.sortedAllTracks.collectAsStateWithLifecycle()
    val artists by vm.artists.collectAsStateWithLifecycle()
    val albums by vm.albums.collectAsStateWithLifecycle()
    val genres by vm.genres.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val currentTrack by vm.nowPlaying.collectAsStateWithLifecycle()
    val playing by vm.playbackButtonIsPlaying.collectAsStateWithLifecycle()
    val isSearching by vm.isSearching.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val searchResults by vm.searchResults.collectAsStateWithLifecycle()
    val searchPending by vm.searchPending.collectAsStateWithLifecycle()

    BackHandler(enabled = isSearching || filter != null) {
        if (isSearching) vm.closeSearch() else vm.clearFilter()
    }

    val selectedTab = when {
        isSearching -> NewtonTab.SEARCH
        currentTab == MusicViewModel.Tab.HOME -> NewtonTab.LISTEN
        currentTab == MusicViewModel.Tab.ALL -> NewtonTab.EXPLORE
        else -> NewtonTab.LIBRARY
    }

    fun selectTab(tab: NewtonTab) {
        when (tab) {
            NewtonTab.LISTEN -> vm.setTab(MusicViewModel.Tab.HOME)
            NewtonTab.EXPLORE -> vm.setTab(MusicViewModel.Tab.ALL)
            NewtonTab.LIBRARY -> vm.setTab(MusicViewModel.Tab.ALBUMS)
            NewtonTab.SEARCH -> vm.openSearch()
        }
    }

    Column(modifier.fillMaxSize().background(NewtonBackground)) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(start = 22.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        filter != null -> filter!!.key.removePrefix("album-key::").removePrefix("composer::")
                        isSearching -> "Buscar"
                        currentTab == MusicViewModel.Tab.HOME -> "Ouvir agora"
                        currentTab == MusicViewModel.Tab.ALL -> "Explorar"
                        else -> "Biblioteca"
                    },
                    color = NewtonPrimary,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text("Maçã de Newton", color = NewtonSecondary, fontSize = 12.sp)
            }
            NewtonFallAction(onClick = actions.onOpenHelp, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Rounded.HelpOutline, "Ajuda", tint = NewtonPrimary)
            }
            NewtonFallAction(onClick = { actions.onOpenSettings() }, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Rounded.Settings, "Configurações", tint = NewtonPrimary)
            }
        }

        if (!isSearching && filter == null && currentTab != MusicViewModel.Tab.HOME) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val categories = listOf(
                    "Músicas" to MusicViewModel.Tab.ALL,
                    "Artistas" to MusicViewModel.Tab.ARTISTS,
                    "Álbuns" to MusicViewModel.Tab.ALBUMS,
                    "Gêneros" to MusicViewModel.Tab.GENRES,
                    "Playlists" to MusicViewModel.Tab.PLAYLISTS
                )
                categories.forEach { (label, tab) ->
                    NewtonFallAction(
                        onClick = { vm.setTab(tab) },
                        modifier = Modifier.clip(CircleShape).background(
                            if (currentTab == tab) NewtonAccent else NewtonSurfaceRaised
                        ).padding(horizontal = 13.dp, vertical = 8.dp)
                    ) {
                        Text(label, color = NewtonPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                isSearching -> NewtonSearchContent(
                    vm = vm,
                    query = searchQuery,
                    results = searchResults,
                    pending = searchPending,
                    onPlay = { list, index ->
                        vm.playTracks(list, index)
                        actions.onOpenNowPlaying()
                    }
                )
                filter != null -> NewtonTrackList(
                    tracks = visible,
                    nowPlayingId = currentTrack?.id,
                    emptyMessage = "Nenhuma faixa nesta seleção",
                    onPlay = { list, index ->
                        vm.playTracks(list, index)
                        actions.onOpenNowPlaying()
                    }
                )
                currentTab == MusicViewModel.Tab.HOME -> {
                    val recent = tracks.take(18)
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Text("Feito para você", color = NewtonPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp))
                        }
                        items(recent, key = { "listen:${it.id}" }) { track ->
                            NewtonTrackRow(track, track.id == currentTrack?.id, NewtonAccent) {
                                vm.playTracks(recent, recent.indexOf(track))
                                actions.onOpenNowPlaying()
                            }
                        }
                    }
                }
                currentTab == MusicViewModel.Tab.ALL -> NewtonTrackList(
                    tracks = sortedTracks,
                    nowPlayingId = currentTrack?.id,
                    emptyMessage = "Sua biblioteca aparecerá aqui",
                    onPlay = { list, index ->
                        vm.playTracks(list, index)
                        actions.onOpenNowPlaying()
                    }
                )
                currentTab == MusicViewModel.Tab.ARTISTS -> NewtonEntityList(
                    items = artists,
                    title = { it.name },
                    subtitle = { "${it.trackCount} músicas" },
                    art = { it.artPath },
                    key = { it.name },
                    onClick = { artist -> vm.openArtist(artist.name) }
                )
                currentTab == MusicViewModel.Tab.ALBUMS -> NewtonEntityList(
                    items = albums,
                    title = { it.name },
                    subtitle = { it.artist + (it.year?.let { year -> " · $year" } ?: "") },
                    art = { it.artPath },
                    key = { it.key },
                    onClick = { album ->
                        vm.setTab(MusicViewModel.Tab.ALBUMS)
                        vm.openGroup("album-key::${album.key}")
                    }
                )
                currentTab == MusicViewModel.Tab.GENRES -> NewtonEntityList(
                    items = genres,
                    title = { it.name },
                    subtitle = { "${it.trackCount} músicas" },
                    art = { it.artPath },
                    key = { it.name },
                    onClick = { genre ->
                        vm.setTab(MusicViewModel.Tab.GENRES)
                        vm.openGroup(genre.name)
                    }
                )
                else -> NewtonEntityList(
                    items = playlists,
                    title = { it.name },
                    subtitle = { "${it.trackIds.size} músicas" },
                    art = { null },
                    key = { it.id },
                    onClick = { playlist ->
                        vm.setTab(MusicViewModel.Tab.PLAYLISTS)
                        vm.openPlaylist(playlist.id)
                    }
                )
            }
        }

        currentTrack?.let { track ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(12.dp))
                    .background(NewtonSurfaceRaised).padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NewtonFallAction(onClick = actions.onOpenNowPlaying, modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NewtonArtwork(track.artPath, Modifier.size(42.dp), track.title)
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Text(track.title, color = NewtonPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(track.artist, color = NewtonSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                IconButton(onClick = vm::previous) { Icon(Icons.Rounded.SkipPrevious, "Anterior", tint = NewtonPrimary) }
                IconButton(onClick = vm::togglePlayPause) { Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Reproduzir/pausar", tint = NewtonPrimary) }
                IconButton(onClick = vm::next) { Icon(Icons.Rounded.SkipNext, "Próxima", tint = NewtonPrimary) }
            }
            Spacer(Modifier.height(2.dp))
        }

        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().background(NewtonSurface).padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                Triple(NewtonTab.LISTEN, Icons.Rounded.Home, "Ouvir"),
                Triple(NewtonTab.EXPLORE, Icons.Rounded.Explore, "Explorar"),
                Triple(NewtonTab.LIBRARY, Icons.Rounded.LibraryMusic, "Biblioteca"),
                Triple(NewtonTab.SEARCH, Icons.Rounded.Search, "Buscar")
            ).forEach { (tab, icon, label) ->
                NewtonFallAction(onClick = { selectTab(tab) }, modifier = Modifier.weight(1f).padding(vertical = 2.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(icon, label, tint = if (selectedTab == tab) NewtonAccent else NewtonSecondary, modifier = Modifier.size(21.dp))
                        Text(label, color = if (selectedTab == tab) NewtonAccent else NewtonSecondary, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun NewtonSearchContent(
    vm: MusicViewModel,
    query: String,
    results: List<Track>,
    pending: Boolean,
    onPlay: (List<Track>, Int) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp).clip(RoundedCornerShape(12.dp)).background(NewtonSurfaceRaised).padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Search, null, tint = NewtonSecondary)
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = query,
                onValueChange = vm::setSearchQuery,
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = NewtonPrimary, fontSize = 16.sp),
                decorationBox = { inner ->
                    if (query.isBlank()) Text("Artistas, músicas e álbuns", color = NewtonSecondary, fontSize = 16.sp)
                    inner()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (pending) Text("Buscando…", color = NewtonSecondary, modifier = Modifier.padding(18.dp))
        else if (results.isEmpty()) Text(if (query.isBlank()) "Busque na sua biblioteca" else "Nenhum resultado", color = NewtonSecondary, modifier = Modifier.padding(18.dp))
        else NewtonTrackList(results, null, "", onPlay)
    }
}

@Composable
private fun NewtonTrackList(
    tracks: List<Track>,
    nowPlayingId: String?,
    emptyMessage: String,
    onPlay: (List<Track>, Int) -> Unit
) {
    if (tracks.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(emptyMessage, color = NewtonSecondary)
        }
    } else {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(tracks, key = { "track:${it.id}" }) { track ->
                NewtonTrackRow(track, track.id == nowPlayingId, NewtonAccent) {
                    onPlay(tracks, tracks.indexOf(track))
                }
            }
        }
    }
}

@Composable
private fun NewtonTrackRow(track: Track, selected: Boolean, accent: Color, onClick: () -> Unit) {
    NewtonFallAction(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(NewtonSurface).padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NewtonArtwork(track.artPath, Modifier.size(48.dp), track.title)
            Column(Modifier.weight(1f).padding(start = 11.dp)) {
                Text(track.title, color = if (selected) accent else NewtonPrimary, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist + if (track.album.isNotBlank()) " · ${track.album}" else "", color = NewtonSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun <T> NewtonEntityList(
    items: List<T>,
    title: (T) -> String,
    subtitle: (T) -> String,
    art: (T) -> String?,
    key: (T) -> String,
    onClick: (T) -> Unit
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(items, key = { key(it) }) { item ->
            NewtonFallAction(
                onClick = { onClick(item) },
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(NewtonSurface).padding(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NewtonArtwork(art(item), Modifier.size(52.dp), title(item), round = false)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(title(item), color = NewtonPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(subtitle(item), color = NewtonSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("›", color = NewtonSecondary, fontSize = 24.sp, modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun NewtonArtwork(path: String?, modifier: Modifier, label: String, round: Boolean = true) {
    Box(modifier.clip(if (round) RoundedCornerShape(6.dp) else RoundedCornerShape(10.dp)).background(NewtonSurfaceRaised), contentAlignment = Alignment.Center) {
        if (!path.isNullOrBlank()) {
            AsyncImage(model = path, contentDescription = label, modifier = Modifier.fillMaxSize())
        } else {
            Text("♫", color = NewtonSecondary, fontSize = 22.sp)
        }
    }
}

/** Aplica o trocadilho da skin: o item cai para fora antes de executar a navegação. */
@Composable
private fun NewtonFallAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var falling by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Box(
        modifier
            .graphicsLayer {
                val fraction = progress.value
                translationY = size.height * 1.35f * fraction
                rotationZ = 11f * fraction
                alpha = 1f - fraction
                scaleX = 1f - 0.08f * fraction
                transformOrigin = TransformOrigin(0.5f, 0f)
            }
            .clickable(enabled = !falling) {
                falling = true
                scope.launch {
                    progress.animateTo(1f, tween(durationMillis = 420))
                    onClick()
                    progress.snapTo(0f)
                    falling = false
                }
            },
        contentAlignment = Alignment.Center
    ) { content() }
}

/** Barra grossa e arredondada no estilo do Apple Music: sem bolinha, com o trecho preenchido em branco. */
@Composable
private fun NewtonThickBar(
    fraction: Float,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    live: Boolean = false,
    trackHeight: androidx.compose.ui.unit.Dp = 9.dp
) {
    val latestOnChange by rememberUpdatedState(onChange)
    var widthPx by remember { mutableStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf(0f) }
    val shown = (if (dragging) dragFraction else fraction).coerceIn(0f, 1f)
    Box(
        modifier
            .height(32.dp)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (widthPx > 0f) latestOnChange((offset.x / widthPx).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        dragFraction = if (widthPx > 0f) (offset.x / widthPx).coerceIn(0f, 1f) else 0f
                        if (live) latestOnChange(dragFraction)
                    },
                    onDragEnd = {
                        if (!live) latestOnChange(dragFraction)
                        dragging = false
                    },
                    onDragCancel = { dragging = false },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        if (widthPx > 0f) dragFraction = (change.position.x / widthPx).coerceIn(0f, 1f)
                        if (live) latestOnChange(dragFraction)
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(Modifier.fillMaxWidth().height(trackHeight).clip(CircleShape).background(Color.White.copy(alpha = 0.26f)))
        Box(Modifier.fillMaxWidth(shown).height(trackHeight).clip(CircleShape).background(Color.White.copy(alpha = 0.92f)))
    }
}

@Composable
internal fun NewtonAppleNowPlaying(
    vm: MusicViewModel,
    onClose: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onEditTags: (Track) -> Unit,
    onOpenAlbum: (Track) -> Unit
) {
    val track by vm.nowPlaying.collectAsStateWithLifecycle()
    val playing by vm.playbackButtonIsPlaying.collectAsStateWithLifecycle()
    val position by vm.positionMs.collectAsStateWithLifecycle()
    val duration by vm.durationMs.collectAsStateWithLifecycle()
    val shuffle by vm.shuffle.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val outputMode by vm.audioOutput.collectAsStateWithLifecycle()
    val current = track ?: return
    val fraction = if (duration > 0L) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val isFavorite = playlists.firstOrNull { it.isFavorites }?.trackIds?.contains(current.id) == true
    var menuExpanded by remember { mutableStateOf(false) }
    var showOutputSelector by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var systemVolume by remember(audioManager) {
        mutableStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() /
            audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1))
    }
    LaunchedEffect(audioManager) {
        while (true) {
            systemVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() /
                audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            delay(400)
        }
    }

    // Cores vivas tiradas da capa: o fundo sai de um cinza escuro no topo para a cor da capa embaixo,
    // como no Apple Music; o nome do artista ganha um tom claro da mesma capa.
    val palette by produceState<com.tolete.player.LyricsPopupOverlay.CoverColors?>(null, current.artPath) {
        val path = current.artPath
        value = if (path.isNullOrBlank()) null
        else withContext(kotlinx.coroutines.Dispatchers.IO) { com.tolete.player.LyricsPopupOverlay.coverColorsFor(path) }
    }
    val vivid = palette?.let { Color(it.translation) } ?: NewtonAccent
    val deepColor by animateColorAsState(
        targetValue = lerp(vivid, Color.Black, 0.5f),
        animationSpec = tween(600), label = "newtonDeep"
    )
    val midColor by animateColorAsState(
        targetValue = lerp(Color(0xFF2A2A2E), vivid, 0.28f),
        animationSpec = tween(600), label = "newtonMid"
    )
    val artistTint = lerp(Color.White, vivid, 0.45f)

    BoxWithConstraints(
        Modifier.fillMaxSize().background(NewtonBackground)
            .clickable(interactionSource = null, indication = null, onClick = {})
    ) {
        val artHeight = minOf(maxWidth * 1.06f, maxHeight * 0.58f)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to Color(0xFF28282C),
                        0.45f to midColor,
                        1f to deepColor
                    )
                )
            )
        )
        // Capa em largura total, com as bordas de cima e de baixo se dissolvendo no degradê.
        Box(
            Modifier.fillMaxWidth().height(artHeight).align(Alignment.TopCenter).statusBarsPadding().padding(top = 36.dp)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color.Transparent,
                                0.08f to Color.Black,
                                0.58f to Color.Black,
                                1f to Color.Transparent
                            )
                        ),
                        blendMode = BlendMode.DstIn
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (!current.artPath.isNullOrBlank()) {
                AsyncImage(
                    model = current.artPath,
                    contentDescription = current.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text("♫", color = NewtonSecondary, fontSize = 72.sp)
            }
        }
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Topo: seta de fechar e a alça de arrastar, como na folha do Apple Music.
            Box(Modifier.fillMaxWidth().height(40.dp), contentAlignment = Alignment.Center) {
                NewtonFallAction(onClick = onClose, modifier = Modifier.size(44.dp).align(Alignment.CenterStart)) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Fechar Tocando agora", tint = NewtonPrimary, modifier = Modifier.size(30.dp))
                }
                Box(Modifier.width(36.dp).height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.4f)))
            }
            Spacer(Modifier.weight(1f))
            // Título grande e artista em tom claro, com estrela e reticências em círculos translúcidos.
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(current.title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(current.artist, color = artistTint, fontSize = 24.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(
                    Modifier.size(40.dp).clip(CircleShape)
                        .background(Color.White.copy(alpha = if (isFavorite) 0.62f else 0.24f))
                        .clickable { vm.toggleFavorite(current.id) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = if (isFavorite) "Remover dos favoritos" else "Adicionar aos favoritos",
                        tint = if (isFavorite) Color(0xFF3B1A16) else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Box {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.24f))
                            .clickable { menuExpanded = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.MoreHoriz, "Mais opções", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Adicionar à playlist") },
                            onClick = { menuExpanded = false; onAddToPlaylist(current) }
                        )
                        DropdownMenuItem(
                            text = { Text("Editar tags") },
                            onClick = { menuExpanded = false; onEditTags(current) }
                        )
                        DropdownMenuItem(
                            text = { Text("Álbum: ${current.album.ifBlank { "desconhecido" }}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            onClick = { menuExpanded = false; onOpenAlbum(current) }
                        )
                        DropdownMenuItem(
                            text = { Text(if (shuffle) "Aleatório: ligado" else "Aleatório: desligado") },
                            onClick = { menuExpanded = false; vm.toggleShuffle() }
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            NewtonThickBar(
                fraction = fraction,
                onChange = { vm.seekTo((it * duration).toLong()) },
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(formatDuration(position), color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(
                    newtonCodecLabel(current), color = Color.White.copy(alpha = 0.55f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Text("-${formatDuration((duration - position).coerceAtLeast(0L))}", color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
            // Controles sem círculo: retroceder, pausa em duas barras grossas e avançar.
            Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = vm::previous, modifier = Modifier.size(72.dp)) {
                    Icon(Icons.Rounded.FastRewind, "Anterior", tint = Color.White, modifier = Modifier.size(56.dp))
                }
                Box(Modifier.size(84.dp).clip(CircleShape).clickable { vm.togglePlayPause() }, contentAlignment = Alignment.Center) {
                    if (playing) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            repeat(2) {
                                Box(Modifier.size(width = 19.dp, height = 62.dp).clip(RoundedCornerShape(5.dp)).background(Color.White))
                            }
                        }
                    } else {
                        Icon(Icons.Rounded.PlayArrow, "Reproduzir", tint = Color.White, modifier = Modifier.size(78.dp))
                    }
                }
                IconButton(onClick = vm::next, modifier = Modifier.size(72.dp)) {
                    Icon(Icons.Rounded.FastForward, "Próxima", tint = Color.White, modifier = Modifier.size(56.dp))
                }
            }
            // Volume: alto-falantes pequenos nas pontas e a mesma barra grossa da reprodução.
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.VolumeDown, "Volume", tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(22.dp))
                NewtonThickBar(
                    fraction = systemVolume.coerceIn(0f, 1f),
                    onChange = { value ->
                        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                        val nextVolume = (value * maxVolume).toInt().coerceIn(0, maxVolume)
                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVolume, 0)
                        systemVolume = nextVolume.toFloat() / maxVolume
                    },
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                    live = true
                )
                Icon(Icons.Rounded.VolumeUp, "Aumentar volume", tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(22.dp))
            }
            Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                NewtonNowPlayingAction(Icons.Rounded.Subtitles, "Letras", Modifier.size(52.dp), onOpenLyrics)
                NewtonNowPlayingAction(Icons.Rounded.Airplay, "Saída", Modifier.size(52.dp)) { showOutputSelector = true }
                NewtonNowPlayingAction(Icons.Rounded.QueueMusic, "Fila", Modifier.size(52.dp), onOpenQueue)
            }
        }
    }

    if (showOutputSelector) {
        AlertDialog(
            onDismissRequest = { showOutputSelector = false },
            title = { Text("Saída de áudio") },
            text = {
                Column {
                    Text("Escolha como o player processa o áudio.", color = NewtonSecondary, fontSize = 13.sp)
                    listOf(
                        MusicViewModel.AudioOutputBackend.DEFAULT to "Padrão do sistema",
                        MusicViewModel.AudioOutputBackend.FIDELITY to "Fidelidade de som"
                    ).forEach { (mode, label) ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                vm.setAudioOutput(mode, applyNow = true)
                                showOutputSelector = false
                            }.padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = outputMode == mode, onClick = {
                                vm.setAudioOutput(mode, applyNow = true)
                                showOutputSelector = false
                            })
                            Text(label, color = NewtonPrimary, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showOutputSelector = false }) { Text("Fechar") } }
        )
    }
}

@Composable
private fun NewtonNowPlayingAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(modifier.clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = label, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(28.dp))
    }
}
