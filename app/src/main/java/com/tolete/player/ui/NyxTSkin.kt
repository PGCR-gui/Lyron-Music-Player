package com.tolete.player.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.tolete.player.data.Album
import com.tolete.player.data.Artist
import com.tolete.player.data.Genre
import com.tolete.player.data.LyricLine
import com.tolete.player.data.Playlist
import com.tolete.player.data.Track
import com.tolete.player.visualizer.AudioTap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private data class NyxPalette(
    val background: Color,
    val surface: Color,
    val raised: Color,
    val text: Color,
    val secondary: Color,
    val muted: Color,
    val accent: Color,
    val accentSoft: Color,
    val divider: Color,
    val activeChip: Color
)

// Paleta inspirada no Nyx original: fundo branco, azul-anil vibrante e texto azul-marinho profundo.
private fun nyxPalette(light: Boolean) = if (light) {
    NyxPalette(
        background = Color(0xFFFFFFFF),
        surface = Color(0xFFFFFFFF),
        raised = Color(0xFFEEF0FF),
        text = Color(0xFF2A3158),
        secondary = Color(0xFF8D93B8),
        muted = Color(0xFFC5C9E6),
        accent = Color(0xFF4553F0),
        accentSoft = Color(0xFF7480FF),
        divider = Color(0xFFEEF0F8),
        activeChip = Color(0xFFEEF0FF)
    )
} else {
    NyxPalette(
        background = Color(0xFF0E1020),
        surface = Color(0xFF171A30),
        raised = Color(0xFF22264A),
        text = Color(0xFFEEF0FF),
        secondary = Color(0xFF9AA1CC),
        muted = Color(0xFF565C8A),
        accent = Color(0xFF7C86FF),
        accentSoft = Color(0xFFA2AAFF),
        divider = Color(0xFF22264A),
        activeChip = Color(0xFF22264A)
    )
}

private val NyxTabs = listOf(
    MusicViewModel.Tab.HOME to "Início",
    MusicViewModel.Tab.ALL to "Músicas",
    MusicViewModel.Tab.ALBUMS to "Álbum",
    MusicViewModel.Tab.ARTISTS to "Artista",
    MusicViewModel.Tab.GENRES to "Gênero",
    MusicViewModel.Tab.PLAYLISTS to "Playlist"
)

private val NyxGenreGradients = listOf(
    Color(0xFF0E8F8F) to Color(0xFF2BB8A8),
    Color(0xFF7A3CFF) to Color(0xFFD14BFF),
    Color(0xFFD1304A) to Color(0xFFFF6B5E),
    Color(0xFF1F3FD6) to Color(0xFF4D8BFF),
    Color(0xFFE0568F) to Color(0xFFFF9BB7),
    Color(0xFF2F2F3A) to Color(0xFF585868)
)

/** Nyxt's library landing screen. It delegates app-owned dialogs and destinations via [actions]. */
@Composable
internal fun NyxTShell(vm: MusicViewModel, light: Boolean, actions: PmActions) {
    val colors = nyxPalette(light)
    val tracks by vm.tracks.collectAsState()
    val artists by vm.artists.collectAsState()
    val albums by vm.albums.collectAsState()
    val genres by vm.genres.collectAsState()
    val playlists by vm.playlists.collectAsState()
    val history by vm.history.collectAsState()
    val mostPlayed by vm.mostPlayed.collectAsState()
    val tab by vm.currentTab.collectAsState()
    val filter by vm.filter.collectAsState()
    val current by vm.nowPlaying.collectAsState()
    val playing by vm.isPlaying.collectAsState()
    val searching by vm.isSearching.collectAsState()
    val searchQuery by vm.searchQuery.collectAsState()
    val searchResults by vm.searchResults.collectAsState()
    var menuOpen by remember { mutableStateOf(false) }

    val filteredTracks = remember(tracks, tab, filter, playlists) {
        val selected = when {
            filter == null -> tracks
            filter?.tab != tab -> tracks
            tab == MusicViewModel.Tab.PLAYLISTS -> {
                val playlist = playlists.firstOrNull { it.id == filter?.key }
                val byId = tracks.associateBy { it.id }
                playlist?.trackIds.orEmpty().mapNotNull { byId[it] }
            }
            tab == MusicViewModel.Tab.ARTISTS && filter?.key?.startsWith("composer::") == true ->
                tracks.filter { it.composer.equals(filter?.key?.removePrefix("composer::"), true) }
            tab == MusicViewModel.Tab.ARTISTS -> tracks.filter { t -> vm.artistNamesOf(t).any { it.equals(filter?.key, true) } }
            tab == MusicViewModel.Tab.ALBUMS -> {
                val key = filter?.key.orEmpty()
                tracks.filter { track ->
                    if (key.startsWith("album-key::")) vm.albumIdentity(track) == key.removePrefix("album-key::")
                    else track.album.trim().equals(key.trim(), ignoreCase = true)
                }
            }
            tab == MusicViewModel.Tab.GENRES -> tracks.filter { t -> vm.genreNamesOf(t).any { it.equals(filter?.key, true) } }
            else -> tracks
        }
        when (tab) {
            MusicViewModel.Tab.HOME -> selected.sortedByDescending { it.lastModified }.take(80)
            else -> selected
        }
    }
    val visibleTracks = if (searching && searchQuery.isNotBlank()) searchResults else filteredTracks
    val filterLabel = filter?.let { activeFilter ->
        when {
            activeFilter.key.startsWith("album-key::") -> albums.firstOrNull {
                it.key == activeFilter.key.removePrefix("album-key::")
            }?.name ?: tracks.firstOrNull {
                vm.albumIdentity(it) == activeFilter.key.removePrefix("album-key::")
            }?.album ?: activeFilter.key.removePrefix("album-key::")
            activeFilter.key.startsWith("composer::") -> activeFilter.key.removePrefix("composer::")
            else -> activeFilter.key
        }
    }

    Column(
        Modifier.fillMaxSize().background(colors.background).statusBarsPadding().navigationBarsPadding()
    ) {
        // Barra superior: menu em "pílula" à esquerda, título centralizado, busca e menu de três pontos.
        Row(
            Modifier.fillMaxWidth().padding(start = 6.dp, end = 4.dp, top = 6.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (searching) {
                IconButton(onClick = { vm.closeSearch() }) {
                    Icon(Icons.Rounded.ArrowBack, "Fechar busca", tint = colors.text)
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = vm::setSearchQuery,
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                    cursorBrush = Brush.verticalGradient(listOf(colors.accent, colors.accent)),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        Box {
                            if (searchQuery.isBlank()) Text("Buscar na biblioteca", color = colors.muted, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            inner()
                        }
                    }
                )
            } else {
                IconButton(onClick = actions.onOpenSettings) {
                    NyxMenuGlyph(colors.accent)
                }
                Text(
                    "Nyxt", color = colors.text, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { vm.openSearch() }) {
                    Icon(Icons.Rounded.Search, "Buscar", tint = colors.accent, modifier = Modifier.size(27.dp))
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Rounded.MoreVert, "Mais opções", tint = colors.accent)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Pastas de música") },
                            leadingIcon = { Icon(Icons.Rounded.FolderOpen, null) },
                            onClick = { menuOpen = false; actions.onOpenFileManager() }
                        )
                        DropdownMenuItem(
                            text = { Text("Ajuda") },
                            leadingIcon = { Icon(Icons.Rounded.HelpOutline, null) },
                            onClick = { menuOpen = false; actions.onOpenHelp() }
                        )
                        DropdownMenuItem(
                            text = { Text("Configurações") },
                            leadingIcon = { Icon(Icons.Rounded.Settings, null) },
                            onClick = { menuOpen = false; actions.onOpenSettings() }
                        )
                    }
                }
            }
        }

        // Abas em texto grande: a selecionada fica enorme e escura, as outras pequenas e esmaecidas.
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            NyxTabs.forEach { (item, label) ->
                val selected = tab == item
                Text(
                    label,
                    color = if (selected) colors.text else colors.muted,
                    fontSize = if (selected) 27.sp else 16.sp,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { vm.setTab(item) }.padding(vertical = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))

        if (!searching && filter != null) {
            Row(
                Modifier.fillMaxWidth().clickable { vm.clearFilter() }.padding(horizontal = 22.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.ArrowBack, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("$filterLabel  ·  toque para voltar", color = colors.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        val playFrom: (List<Track>, Int) -> Unit = { list, index ->
            vm.playTracks(list, index)
            actions.onOpenNowPlaying()
        }
        when {
            searching -> NyxTrackList(visibleTracks, current?.id, colors, onPlay = { index, _ ->
                if (searchQuery.isNotBlank()) vm.commitSearchToHistory()
                playFrom(visibleTracks, index)
            }, onAdd = { actions.onAddToPlaylist(listOf(it)) }, onEdit = actions.onEditTags,
                modifier = Modifier.weight(1f), emptyMessage = "Nenhuma música encontrada para essa busca.")
            tab == MusicViewModel.Tab.HOME && filter == null -> NyxHome(
                colors = colors,
                trackCount = tracks.size, albumCount = albums.size, artistCount = artists.size,
                genreCount = genres.size, playlistCount = playlists.size,
                history = history.distinctBy { it.id }.take(14),
                mostPlayed = mostPlayed.take(5),
                recent = filteredTracks.take(12),
                playCountOf = vm::playCountOf,
                onPlay = playFrom,
                modifier = Modifier.weight(1f),
                emptyMessage = if (tracks.isEmpty()) "Nenhuma música encontrada. Adicione uma pasta para começar sua biblioteca." else ""
            )
            tab == MusicViewModel.Tab.ARTISTS && filter == null -> NyxRowList(
                artists, colors, primary = { it.name },
                secondary = { "${it.trackCount} ${if (it.trackCount == 1) "faixa" else "faixas"}" },
                art = { it.artPath }, round = true, icon = Icons.Rounded.MusicNote,
                onClick = { vm.openGroup(it.name) }, modifier = Modifier.weight(1f), emptyMessage = "Nenhum artista encontrado."
            )
            tab == MusicViewModel.Tab.ALBUMS && filter == null -> NyxAlbumGrid(
                albums, colors,
                onClick = { vm.setTab(MusicViewModel.Tab.ALBUMS); vm.openGroup("album-key::${it.key}") },
                modifier = Modifier.weight(1f), emptyMessage = "Nenhum álbum encontrado."
            )
            tab == MusicViewModel.Tab.GENRES && filter == null -> NyxGenreGrid(
                genres, colors, onClick = { vm.openGroup(it.name) },
                modifier = Modifier.weight(1f), emptyMessage = "Nenhum gênero encontrado."
            )
            tab == MusicViewModel.Tab.PLAYLISTS && filter == null -> NyxRowList(
                playlists, colors, primary = { it.name },
                secondary = { "${it.trackIds.size} ${if (it.trackIds.size == 1) "faixa" else "faixas"}" },
                art = { null }, round = false, icon = Icons.Rounded.LibraryMusic,
                onClick = { vm.openPlaylist(it.id) }, modifier = Modifier.weight(1f), emptyMessage = "Nenhuma playlist encontrada."
            )
            else -> NyxTrackList(visibleTracks, current?.id, colors, onPlay = { index, _ ->
                playFrom(visibleTracks, index)
            }, onAdd = { actions.onAddToPlaylist(listOf(it)) }, onEdit = actions.onEditTags,
                modifier = Modifier.weight(1f), emptyMessage = if (tracks.isEmpty()) "Nenhuma música encontrada. Adicione uma pasta para começar sua biblioteca." else "Nenhuma música encontrada neste grupo.")
        }

        current?.let { track ->
            NyxMiniPlayer(track, playing, colors, onClick = actions.onOpenNowPlaying, onToggle = vm::togglePlayPause)
        }
    }
}

/** Ícone de menu do Nyx: duas barras arredondadas, a de baixo mais curta. */
@Composable
private fun NyxMenuGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(26.dp)) {
        val barHeight = 5.dp.toPx()
        val gap = 5.dp.toPx()
        val radius = CornerRadius(barHeight / 2f, barHeight / 2f)
        val top = (size.height - (barHeight * 2f + gap)) / 2f
        drawRoundRect(color, Offset(0f, top), Size(size.width, barHeight), radius)
        drawRoundRect(color, Offset(0f, top + barHeight + gap), Size(size.width * 0.68f, barHeight), radius)
    }
}

@Composable
private fun NyxArt(
    path: String?,
    colors: NyxPalette,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    iconSize: Dp = 24.dp
) {
    Box(modifier.clip(shape).background(colors.raised), contentAlignment = Alignment.Center) {
        if (!path.isNullOrBlank()) {
            AsyncImage(model = path, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Rounded.MusicNote, null, tint = colors.muted, modifier = Modifier.size(iconSize))
        }
    }
}

@Composable
private fun NyxSectionTitle(text: String, colors: NyxPalette) {
    Text(
        text, color = colors.text, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 12.dp)
    )
}

@Composable
private fun NyxStatTile(value: Int, label: String, colors: NyxPalette) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.width(118.dp).height(88.dp)
            .shadow(10.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(colors.accentSoft, colors.accent))),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("$value", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** Aba Início: números da biblioteca, Histórico, Mais tocadas e Adicionadas recentemente. */
@Composable
private fun NyxHome(
    colors: NyxPalette,
    trackCount: Int,
    albumCount: Int,
    artistCount: Int,
    genreCount: Int,
    playlistCount: Int,
    history: List<Track>,
    mostPlayed: List<Track>,
    recent: List<Track>,
    playCountOf: (String) -> Int,
    onPlay: (List<Track>, Int) -> Unit,
    modifier: Modifier = Modifier,
    emptyMessage: String
) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 20.dp)) {
        item {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                NyxStatTile(trackCount, "MÚSICAS", colors)
                NyxStatTile(albumCount, "ÁLBUNS", colors)
                NyxStatTile(artistCount, "ARTISTAS", colors)
                NyxStatTile(genreCount, "GÊNEROS", colors)
                NyxStatTile(playlistCount, "PLAYLISTS", colors)
            }
        }
        if (emptyMessage.isNotBlank()) item {
            Text(emptyMessage, color = colors.secondary, fontSize = 14.sp, modifier = Modifier.padding(24.dp))
        }
        if (history.isNotEmpty()) {
            item { NyxSectionTitle("Histórico", colors) }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    itemsIndexed(history, key = { _, track -> "h-${track.id}" }) { index, track ->
                        Column(
                            Modifier.width(104.dp).clip(RoundedCornerShape(16.dp)).clickable { onPlay(history, index) },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            NyxArt(track.artPath, colors, Modifier.size(104.dp).shadow(8.dp, RoundedCornerShape(18.dp)), RoundedCornerShape(18.dp), 34.dp)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                track.title.ifBlank { "Título desconhecido" }, color = colors.text, fontSize = 13.sp,
                                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        if (mostPlayed.isNotEmpty()) {
            item { NyxSectionTitle("Mais tocadas", colors) }
            itemsIndexed(mostPlayed, key = { _, track -> "m-${track.id}" }) { index, track ->
                val count = playCountOf(track.id)
                NyxTrackRow(
                    track, colors, selected = false, onClick = { onPlay(mostPlayed, index) },
                    trailing = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$count", color = colors.muted, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                            Text(if (count == 1) "vez" else "vezes", color = colors.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
        }
        if (recent.isNotEmpty()) {
            item { NyxSectionTitle("Adicionadas recentemente", colors) }
            itemsIndexed(recent, key = { _, track -> "r-${track.id}" }) { index, track ->
                val days = ((System.currentTimeMillis() - track.lastModified) / 86_400_000L).coerceAtLeast(0L)
                NyxTrackRow(
                    track, colors, selected = false, onClick = { onPlay(recent, index) },
                    trailing = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                if (days == 0L) "hoje" else if (days == 1L) "1 dia" else "$days dias",
                                color = colors.muted, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold
                            )
                            if (days > 0L) Text("atrás", color = colors.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
        }
    }
}

/** Linha de faixa: capa arredondada, título em negrito, artista esmaecido e um item à direita. */
@Composable
private fun NyxTrackRow(
    track: Track,
    colors: NyxPalette,
    selected: Boolean,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NyxArt(track.artPath, colors, Modifier.size(58.dp), RoundedCornerShape(14.dp), 24.dp)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(
                track.title.ifBlank { "Título desconhecido" },
                color = if (selected) colors.accent else colors.text,
                fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                track.artist.ifBlank { "Artista desconhecido" }, color = colors.muted,
                fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        trailing()
    }
}

@Composable
private fun NyxTrackList(
    tracks: List<Track>,
    currentId: String?,
    colors: NyxPalette,
    onPlay: (Int, Track) -> Unit,
    onAdd: (Track) -> Unit,
    onEdit: (Track) -> Unit,
    modifier: Modifier = Modifier,
    emptyMessage: String
) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
            var menuOpen by remember(track.id) { mutableStateOf(false) }
            NyxTrackRow(
                track, colors, selected = track.id == currentId, onClick = { onPlay(index, track) },
                trailing = {
                    Text(formatDuration(track.duration), color = colors.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Box {
                        IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.MoreVert, "Mais ações", tint = colors.muted, modifier = Modifier.size(20.dp))
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(text = { Text("Adicionar à playlist") }, onClick = { menuOpen = false; onAdd(track) })
                            DropdownMenuItem(text = { Text("Editar tags") }, onClick = { menuOpen = false; onEdit(track) })
                        }
                    }
                }
            )
        }
        if (tracks.isEmpty()) item {
            Text(emptyMessage, color = colors.secondary, fontSize = 14.sp, modifier = Modifier.padding(24.dp))
        }
    }
}

@Composable
private fun <T> NyxRowList(
    items: List<T>,
    colors: NyxPalette,
    primary: (T) -> String,
    secondary: (T) -> String,
    art: (T) -> String?,
    round: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: (T) -> Unit,
    modifier: Modifier = Modifier,
    emptyMessage: String
) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        itemsIndexed(items, key = { index, item -> "${primary(item)}-$index" }) { _, item ->
            Row(
                Modifier.fillMaxWidth().clickable { onClick(item) }.padding(horizontal = 18.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val shape: Shape = if (round) CircleShape else RoundedCornerShape(14.dp)
                val artPath = art(item)
                if (artPath.isNullOrBlank()) {
                    Box(Modifier.size(58.dp).clip(shape).background(colors.raised), contentAlignment = Alignment.Center) {
                        Icon(icon, null, tint = colors.accent, modifier = Modifier.size(25.dp))
                    }
                } else {
                    NyxArt(artPath, colors, Modifier.size(58.dp), shape, 24.dp)
                }
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(primary(item), color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Text(secondary(item), color = colors.muted, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (items.isEmpty()) item {
            Text(emptyMessage, color = colors.secondary, fontSize = 14.sp, modifier = Modifier.padding(24.dp))
        }
    }
}

/** Álbuns em grade de duas colunas: capa grande arredondada com título e artista centralizados. */
@Composable
private fun NyxAlbumGrid(
    albums: List<Album>,
    colors: NyxPalette,
    onClick: (Album) -> Unit,
    modifier: Modifier = Modifier,
    emptyMessage: String
) {
    if (albums.isEmpty()) {
        Text(emptyMessage, color = colors.secondary, fontSize = 14.sp, modifier = modifier.padding(24.dp))
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        gridItems(albums) { album ->
            Column(
                Modifier.clip(RoundedCornerShape(20.dp)).clickable { onClick(album) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                NyxArt(
                    album.artPath, colors,
                    Modifier.fillMaxWidth().aspectRatio(1f).shadow(10.dp, RoundedCornerShape(22.dp)),
                    RoundedCornerShape(22.dp), 40.dp
                )
                Spacer(Modifier.height(9.dp))
                Text(
                    album.name.ifBlank { "Álbum desconhecido" }, color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                Text(
                    album.artist, color = colors.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Gêneros em grade de duas colunas: blocos arredondados com a imagem ao fundo e o nome em branco. */
@Composable
private fun NyxGenreGrid(
    genres: List<Genre>,
    colors: NyxPalette,
    onClick: (Genre) -> Unit,
    modifier: Modifier = Modifier,
    emptyMessage: String
) {
    if (genres.isEmpty()) {
        Text(emptyMessage, color = colors.secondary, fontSize = 14.sp, modifier = modifier.padding(24.dp))
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        gridItems(genres) { genre ->
            val (from, to) = NyxGenreGradients[abs(genre.name.hashCode()) % NyxGenreGradients.size]
            val shape = RoundedCornerShape(22.dp)
            Box(
                Modifier.fillMaxWidth().height(104.dp).shadow(8.dp, shape).clip(shape)
                    .background(Brush.linearGradient(listOf(from, to)))
                    .clickable { onClick(genre) },
                contentAlignment = Alignment.Center
            ) {
                if (!genre.artPath.isNullOrBlank()) {
                    AsyncImage(model = genre.artPath, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)))
                }
                Text(
                    genre.name.ifBlank { "Sem gênero" }, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }
    }
}

/** Mini player chapado como o do Nyx: capa, divisória fina, título e um grande botão de reproduzir. */
@Composable
private fun NyxMiniPlayer(track: Track, playing: Boolean, colors: NyxPalette, onClick: () -> Unit, onToggle: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(colors.background)) {
        Spacer(Modifier.fillMaxWidth().height(1.dp).background(colors.divider))
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NyxArt(track.artPath, colors, Modifier.size(54.dp), RoundedCornerShape(14.dp), 22.dp)
            Spacer(Modifier.width(12.dp))
            Spacer(Modifier.width(1.dp).height(42.dp).background(colors.divider))
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(track.title.ifBlank { "Título desconhecido" }, color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist.ifBlank { "Artista desconhecido" }, color = colors.muted, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onToggle, modifier = Modifier.size(52.dp)) {
                Icon(
                    if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    if (playing) "Pausar" else "Reproduzir", tint = colors.text, modifier = Modifier.size(46.dp)
                )
            }
        }
    }
}

/** Barras de pausa arredondadas e largas, como no Now Playing do Nyx. */
@Composable
private fun NyxPauseGlyph(color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
        repeat(2) {
            Box(Modifier.size(width = 17.dp, height = 56.dp).clip(RoundedCornerShape(7.dp)).background(color))
        }
    }
}

/**
 * Tela Tocando agora do Nyxt: capa grande ou letras em foco, linha de atalhos, barra de progresso em anil,
 * controles grandes com brilho e a forma de onda ao vivo no rodapé.
 */
@Composable
internal fun NyxTNowPlaying(
    vm: MusicViewModel,
    light: Boolean,
    onClose: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onEditTags: (Track) -> Unit
) {
    val colors = nyxPalette(light)
    val track by vm.nowPlaying.collectAsState()
    val isPlaying by vm.isPlaying.collectAsState()
    val playingButton by vm.playbackButtonIsPlaying.collectAsState()
    val durationMs by vm.durationMs.collectAsState()
    val queue by vm.queue.collectAsState()
    val shuffle by vm.shuffle.collectAsState()
    val repeatMode by vm.repeatMode.collectAsState()
    val playlists by vm.playlists.collectAsState()
    val context = LocalContext.current
    var lyrics by remember(track?.id) { mutableStateOf<List<LyricLine>>(emptyList()) }
    var shownPosition by remember(track?.id) { mutableStateOf(0L) }
    var waveform by remember { mutableStateOf<FloatArray?>(null) }
    var lyricsMode by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val pcmBuffer = remember { FloatArray(32_000 * 2) }
    val smoothed = remember { FloatArray(480) }

    BackHandler(enabled = true, onBack = onClose)

    LaunchedEffect(track?.id) {
        val currentTrack = track ?: return@LaunchedEffect
        lyrics = emptyList()
        shownPosition = vm.currentPosition()
        lyrics = withContext(Dispatchers.IO) {
            runCatching { com.tolete.player.data.LyricsAutoFetch.loadLocal(context.applicationContext, currentTrack) }
                .getOrDefault(emptyList())
        }
    }
    LaunchedEffect(track?.id, isPlaying) {
        while (isActive) {
            shownPosition = vm.currentPosition()
            delay(if (isPlaying) 100L else 180L)
        }
    }

    // The Now Playing screen alone owns this consumer; it shares AudioTap and the same
    // smoothed Goertzel spectrum converter used by the ordinary live seekbar.
    DisposableEffect(Unit) {
        AudioTap.acquire()
        onDispose { AudioTap.release() }
    }
    LaunchedEffect(isPlaying, track?.id) {
        val periodMs = 33L
        while (isActive) {
            if (isPlaying) {
                val frames = AudioTap.snapshotRecent(pcmBuffer, 24_000)
                if (frames > 32) {
                    waveform = pcmToLiveSpectrumAmpsSmoothed(
                        pcm = pcmBuffer,
                        frames = frames,
                        sampleRate = AudioTap.effectiveSampleRate(),
                        cols = 480,
                        smoothed = smoothed,
                        attack = 0.56f,
                        release = 0.14f
                    )
                }
            } else {
                var any = false
                for (i in smoothed.indices) {
                    if (smoothed[i] > 0.04f) {
                        smoothed[i] *= 0.92f
                        any = true
                    } else {
                        smoothed[i] = 0.04f
                    }
                }
                if (any) waveform = smoothed.copyOf()
            }
            delay(periodMs)
        }
    }

    if (track == null) {
        Column(Modifier.fillMaxSize().background(colors.background).statusBarsPadding().navigationBarsPadding()) {
            IconButton(onClick = onClose) { Icon(Icons.Rounded.ArrowBack, "Fechar", tint = colors.text) }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Nada está tocando", color = colors.secondary) }
        }
        return
    }

    val currentTrack = track!!
    val isFavorite = playlists.firstOrNull { it.isFavorites }?.trackIds?.contains(currentTrack.id) == true
    val duration = max(durationMs, currentTrack.duration).coerceAtLeast(1L)
    val fraction = (shownPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    val synced = remember(lyrics) { lyrics.filter { it.timeMs >= 0L } }
    val activeMainIndex = remember(synced, shownPosition) {
        synced.indices.filter { !synced[it].isTranslation && synced[it].timeMs <= shownPosition }
            .lastOrNull()
    }
    val activeMain = activeMainIndex?.let { synced.getOrNull(it) }
    val translation = activeMainIndex?.let { mainIndex ->
        val candidates = (max(0, mainIndex - 2)..min(synced.lastIndex, mainIndex + 2))
            .mapNotNull { i -> synced.getOrNull(i)?.takeIf { it.isTranslation } }
        candidates.minByOrNull { abs(it.timeMs - activeMain!!.timeMs) }?.takeIf { abs(it.timeMs - activeMain!!.timeMs) <= 4_000L }
    }
    val previousLine = activeMainIndex?.let { i -> (i - 1 downTo 0).firstNotNullOfOrNull { synced[it].takeIf { line -> !line.isTranslation } } }
    val nextLine = activeMainIndex?.let { i -> (i + 1 until synced.size).firstNotNullOfOrNull { synced[it].takeIf { line -> !line.isTranslation } } }

    Column(
        Modifier.fillMaxSize().background(colors.background).statusBarsPadding().navigationBarsPadding()
            .clickable(interactionSource = null, indication = null, onClick = {})
    ) {
        // Cabeçalho: seta para baixo, "TOCANDO AGORA" centralizado e menu de três pontos.
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.KeyboardArrowDown, "Fechar tela de reprodução", tint = colors.text, modifier = Modifier.size(30.dp))
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("TOCANDO AGORA", color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.4.sp)
                Text("Nyxt  ·  ${queue.size} na fila", color = colors.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Rounded.MoreVert, "Mais opções", tint = colors.text)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Adicionar à playlist") },
                        leadingIcon = { Icon(Icons.Rounded.Add, null) },
                        onClick = { menuOpen = false; onAddToPlaylist(currentTrack) }
                    )
                    DropdownMenuItem(
                        text = { Text("Editar tags") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                        onClick = { menuOpen = false; onEditTags(currentTrack) }
                    )
                    DropdownMenuItem(
                        text = { Text("Letra completa") },
                        leadingIcon = { Icon(Icons.Rounded.Subtitles, null) },
                        onClick = { menuOpen = false; onOpenLyrics() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (shuffle) "Aleatório: ligado" else "Aleatório: desligado") },
                        leadingIcon = { Icon(Icons.Rounded.Shuffle, null) },
                        onClick = { menuOpen = false; vm.toggleShuffle() }
                    )
                }
            }
        }

        // Palco: capa grande arredondada ou as letras em destaque.
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (!lyricsMode) {
                val coverSize = min(maxWidth.value * 0.84f, maxHeight.value * 0.96f).dp
                NyxArt(
                    currentTrack.artPath, colors,
                    Modifier.size(coverSize).shadow(18.dp, RoundedCornerShape(24.dp)),
                    RoundedCornerShape(24.dp), 72.dp
                )
            } else {
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 26.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        previousLine?.text.orEmpty(), color = colors.muted, fontSize = 16.sp, lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(24.dp))
                    Text(
                        activeMain?.text ?: if (lyrics.isEmpty()) "Esta música não tem letra" else "♪",
                        color = colors.text, fontSize = 25.sp, lineHeight = 33.sp, fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis
                    )
                    if (!translation?.text.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            translation!!.text, color = colors.accent.copy(alpha = 0.85f), fontSize = 16.sp, lineHeight = 22.sp,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                    Text(
                        nextLine?.text.orEmpty(), color = colors.muted, fontSize = 16.sp, lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(8.dp))
            Text(currentTrack.title, color = colors.text, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(currentTrack.artist, color = colors.muted, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)

            // Linha de cinco atalhos, como no Nyx: capa, letras, fila, playlist e favorito.
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 2.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { lyricsMode = false }) {
                    Icon(Icons.Rounded.GridView, "Mostrar capa", tint = if (!lyricsMode) colors.accent else colors.muted)
                }
                IconButton(onClick = { lyricsMode = true }) {
                    Icon(Icons.Rounded.Subtitles, "Mostrar letras", tint = if (lyricsMode) colors.accent else colors.muted)
                }
                IconButton(onClick = onOpenQueue) { Icon(Icons.Rounded.QueueMusic, "Fila de reprodução", tint = colors.muted) }
                IconButton(onClick = { onAddToPlaylist(currentTrack) }) { Icon(Icons.Rounded.Add, "Adicionar à playlist", tint = colors.muted) }
                IconButton(onClick = { vm.toggleFavorite(currentTrack.id) }) {
                    Icon(
                        if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        if (isFavorite) "Remover dos favoritos" else "Adicionar aos favoritos",
                        tint = if (isFavorite) colors.accent else colors.muted
                    )
                }
            }

            Slider(
                value = fraction,
                onValueChange = { vm.seekTo((it * duration).toLong()) },
                modifier = Modifier.fillMaxWidth().height(28.dp),
                colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent, inactiveTrackColor = colors.raised)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(nyxTime(shownPosition), color = colors.secondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(nyxTime(duration), color = colors.secondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = vm::toggleShuffle, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Rounded.Shuffle, "Aleatório ${if (shuffle) "ligado" else "desligado"}", tint = if (shuffle) colors.accent else colors.text, modifier = Modifier.size(23.dp))
                }
                IconButton(onClick = vm::previous, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Rounded.FastRewind, "Faixa anterior", tint = colors.text, modifier = Modifier.size(38.dp))
                }
                Box(
                    Modifier.size(92.dp)
                        .drawBehind {
                            // Brilho suave em volta do botão de pausa, como no Nyx.
                            drawCircle(
                                Brush.radialGradient(listOf(colors.accent.copy(alpha = 0.30f), Color.Transparent)),
                                radius = size.minDimension / 2f
                            )
                        }
                        .clip(CircleShape)
                        .clickable { vm.togglePlayPause() },
                    contentAlignment = Alignment.Center
                ) {
                    if (playingButton || isPlaying) NyxPauseGlyph(colors.accent)
                    else Icon(Icons.Rounded.PlayArrow, "Reproduzir", tint = colors.accent, modifier = Modifier.size(64.dp))
                }
                IconButton(onClick = vm::next, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Rounded.FastForward, "Próxima faixa", tint = colors.text, modifier = Modifier.size(38.dp))
                }
                IconButton(onClick = vm::cycleRepeatMode, modifier = Modifier.size(44.dp)) {
                    val repeatDescription = when (repeatMode) {
                        Player.REPEAT_MODE_ONE -> "Repetir faixa atual"
                        Player.REPEAT_MODE_ALL -> "Repetir fila"
                        else -> "Repetição desligada"
                    }
                    Icon(
                        if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        repeatDescription,
                        tint = if (repeatMode == Player.REPEAT_MODE_OFF) colors.text else colors.accent,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
        }

        NyxWaveform(waveform, colors.accent, Modifier.fillMaxWidth().height(82.dp))
    }
}

@Composable
private fun NyxWaveform(values: FloatArray?, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val count = values?.size ?: 480
        if (count <= 1 || size.width <= 0f || size.height <= 0f) return@Canvas
        val bottom = size.height * 0.96f
        val points = (0 until count).map { i ->
            val amplitude = (values?.getOrNull(i) ?: 0.035f).coerceIn(0.035f, 1f)
            Offset(size.width * i / (count - 1f), bottom - amplitude * size.height * 0.86f)
        }
        val path = Path().apply {
            moveTo(points.first().x, bottom)
            lineTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val midX = (points[i].x + points[i + 1].x) / 2f
                val midY = (points[i].y + points[i + 1].y) / 2f
                quadraticTo(points[i].x, points[i].y, midX, midY)
            }
            lineTo(points.last().x, points.last().y)
            lineTo(points.last().x, bottom)
            close()
        }
        drawPath(path, Brush.verticalGradient(listOf(accent.copy(alpha = 0.78f), accent.copy(alpha = 0.97f)), startY = 0f, endY = size.height))
        val ridge = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val midX = (points[i].x + points[i + 1].x) / 2f
                val midY = (points[i].y + points[i + 1].y) / 2f
                quadraticTo(points[i].x, points[i].y, midX, midY)
            }
            lineTo(points.last().x, points.last().y)
        }
        drawPath(ridge, accent.copy(alpha = 0.95f), style = Stroke(width = 1.5.dp.toPx()))
        drawLine(accent.copy(alpha = 0.18f), Offset(0f, bottom), Offset(size.width, bottom), strokeWidth = 1.dp.toPx())
    }
}

private fun nyxTime(milliseconds: Long): String {
    val seconds = (milliseconds.coerceAtLeast(0L) / 1000L)
    return "%d:%02d".format(seconds / 60L, seconds % 60L)
}
