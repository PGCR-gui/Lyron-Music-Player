package com.tolete.player.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Menu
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
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.ThumbDownOffAlt
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.ThumbUpOffAlt
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.tolete.player.data.Album
import com.tolete.player.data.ArtistMetaStore
import com.tolete.player.data.LyricLine
import com.tolete.player.data.Playlist
import com.tolete.player.data.Track

// ---------------------------------------------------------------------------------------------
// Skin "Play Música": visual inspirado no antigo Google Play Música, com tema claro e escuro.
// A skin é um "casco" completo (Ouça agora, Biblioteca com abas, páginas de artista/álbum/playlist,
// busca, mini player e Tocando agora) alimentado pelo mesmo MusicViewModel da skin clássica.
// ---------------------------------------------------------------------------------------------

@Immutable
data class PmColors(
    val bar: Color,
    val status: Color,
    val bg: Color,
    val card: Color,
    val text: Color,
    val subtext: Color,
    val accent: Color,
    val divider: Color,
    val chip: Color,
    val isLight: Boolean
)

internal val PmLightColors = PmColors(
    bar = Color(0xFFFF5722),
    status = Color(0xFFD04418),
    bg = Color(0xFFF5F5F5),
    card = Color(0xFFFAFAFA),
    text = Color(0xFF212121),
    subtext = Color(0xFF757575),
    accent = Color(0xFFFF5722),
    divider = Color(0xFFE0E0E0),
    chip = Color(0xFFE6E6E8),
    isLight = true
)

internal val PmDarkColors = PmColors(
    bar = Color(0xFFE64A19),
    status = Color(0xFFB53A12),
    bg = Color(0xFF1C1C1C),
    card = Color(0xFF2A2A2A),
    text = Color(0xFFF2F2F2),
    subtext = Color(0xFFB0B0B0),
    accent = Color(0xFFFF7043),
    divider = Color(0xFF3C3C3C),
    chip = Color(0xFF3A3A3C),
    isLight = false
)

internal val LocalPm = staticCompositionLocalOf { PmLightColors }

/** Habilitado pela raiz do app somente quando a skin Play Música está selecionada. */
internal val LocalSettingsPmEnabled = staticCompositionLocalOf { false }

@Composable
internal fun settingsTextColor(alpha: Float = 1f, classic: Color = Color.White): Color {
    val pm = LocalPm.current
    return if (LocalSettingsPmEnabled.current) pm.text.copy(alpha = alpha) else classic.copy(alpha = alpha)
}

@Composable
internal fun settingsMutedColor(alpha: Float = 0.55f, classic: Color = Color.White): Color {
    val pm = LocalPm.current
    return if (LocalSettingsPmEnabled.current) pm.subtext.copy(alpha = alpha) else classic.copy(alpha = alpha)
}

@Composable
internal fun settingsSurfaceColor(classicAlpha: Float = 0.08f): Color {
    val pm = LocalPm.current
    return if (LocalSettingsPmEnabled.current) pm.card else Color.White.copy(alpha = classicAlpha)
}

@Composable
internal fun settingsSelectedSurfaceColor(classicAlpha: Float = 0.14f): Color {
    val pm = LocalPm.current
    return if (LocalSettingsPmEnabled.current) pm.chip else Color.White.copy(alpha = classicAlpha)
}

@Composable
internal fun settingsDividerColor(classicAlpha: Float = 0.12f): Color {
    val pm = LocalPm.current
    return if (LocalSettingsPmEnabled.current) pm.divider else Color.White.copy(alpha = classicAlpha)
}

@Composable
internal fun settingsAccentColor(classic: Color = Color(0xFFFF7043)): Color =
    if (LocalSettingsPmEnabled.current) LocalPm.current.accent else classic

/** Ações que a skin delega ao TolereApp (diálogos e telas que continuam sendo do app). */
class PmActions(
    val onOpenNowPlaying: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onOpenFileManager: () -> Unit,
    val onOpenHelp: () -> Unit,
    val onAddToPlaylist: (List<Track>) -> Unit,
    val onEditTags: (Track) -> Unit
)

private val PmCardShape = RoundedCornerShape(2.dp)

private fun pmCount(n: Int) = if (n == 1) "1 música" else "$n músicas"

private fun pmTotalDuration(ms: Long): String {
    val totalMin = ms / 60_000L
    return if (totalMin >= 60) "${totalMin / 60} h ${totalMin % 60} min" else "$totalMin min"
}

// ---------------------------------------------------------------------------------------------
// Peças básicas
// ---------------------------------------------------------------------------------------------

@Composable
private fun PmArt(
    path: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    iconSize: Dp = 28.dp
) {
    val pm = LocalPm.current
    val ctx = LocalContext.current
    var failed by remember(path) { mutableStateOf(false) }
    val request = remember(path) {
        if (path.isNullOrBlank()) null
        else ImageRequest.Builder(ctx)
            .data(path)
            .memoryCacheKey("$path@pm")
            .crossfade(false)
            .build()
    }
    Box(modifier.clip(shape).background(pm.chip), contentAlignment = Alignment.Center) {
        if (request != null && !failed) {
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { failed = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = pm.subtext.copy(alpha = 0.55f),
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
private fun PmOverflow(
    items: () -> List<Pair<String, () -> Unit>>,
    modifier: Modifier = Modifier,
    tint: Color = LocalPm.current.subtext
) {
    val pm = LocalPm.current
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).clickable { open = true },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.MoreVert, contentDescription = "Mais opções", tint = tint, modifier = Modifier.size(22.dp))
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            modifier = Modifier.background(pm.card)
        ) {
            items().forEach { (label, action) ->
                DropdownMenuItem(
                    text = { Text(label, color = pm.text, fontSize = 15.sp) },
                    onClick = {
                        open = false
                        action()
                    }
                )
            }
        }
    }
}

@Composable
private fun PmPlayCircle(onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val pm = LocalPm.current
    Box(
        modifier
            .size(size)
            .shadow(2.dp, CircleShape)
            .clip(CircleShape)
            .background(if (pm.isLight) Color(0xFFEFEFEF) else Color(0xFF3A3A3A))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Rounded.PlayArrow,
            contentDescription = "Reproduzir",
            tint = if (pm.isLight) Color(0xFF616161) else Color(0xFFE0E0E0),
            modifier = Modifier.size(size * 0.6f)
        )
    }
}

@Composable
private fun PmFab(
    playing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    val pm = LocalPm.current
    Box(
        modifier
            .size(size)
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(Color(0xFFFF5722))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (playing) "Pausar" else "Reproduzir",
            tint = Color.White,
            modifier = Modifier.size(size * 0.55f)
        )
    }
}

/** Cartão com capa quadrada, botão de play, título, subtítulo e menu (álbuns, artistas etc.). */
@Composable
private fun PmMediaCard(
    title: String,
    subtitle: String?,
    artPath: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onPlay: (() -> Unit)? = null,
    menu: (() -> List<Pair<String, () -> Unit>>)? = null
) {
    val pm = LocalPm.current
    Column(
        modifier
            .shadow(2.dp, PmCardShape)
            .background(pm.card)
            .clickable(onClick = onClick)
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
            PmArt(artPath, Modifier.fillMaxSize(), iconSize = 44.dp)
            if (onPlay != null) {
                PmPlayCircle(
                    onClick = onPlay,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, top = 8.dp, bottom = 10.dp, end = if (menu != null) 0.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    color = pm.text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle.orEmpty().ifBlank { " " },
                    color = pm.subtext,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (menu != null) PmOverflow(menu)
        }
    }
}

/** Grade de N colunas dentro de uma LazyColumn. */
private fun <T> LazyListScope.pmGrid(
    list: List<T>,
    columns: Int,
    cell: @Composable (T) -> Unit
) {
    items(list.chunked(columns)) { row ->
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            row.forEach { Box(Modifier.weight(1f)) { cell(it) } }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun PmSectionTitle(text: String, modifier: Modifier = Modifier) {
    val pm = LocalPm.current
    Text(
        text,
        color = pm.text,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier.padding(start = 28.dp, end = 16.dp, top = 22.dp, bottom = 10.dp)
    )
}

@Composable
private fun PmTrackRow(
    track: Track,
    onClick: () -> Unit,
    menu: () -> List<Pair<String, () -> Unit>>,
    modifier: Modifier = Modifier,
    number: Int? = null,
    showArt: Boolean = false,
    current: Boolean = false
) {
    val pm = LocalPm.current
    Row(
        modifier
            .fillMaxWidth()
            .background(pm.card)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showArt) {
            PmArt(track.artPath, Modifier.size(48.dp), iconSize = 22.dp)
            Spacer(Modifier.width(14.dp))
        } else if (number != null) {
            Text(
                number.toString(),
                color = pm.subtext,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(30.dp)
            )
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
            Text(
                track.title,
                color = if (current) pm.accent else pm.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${track.artist} · ${formatDuration(track.duration)}",
                color = pm.subtext,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        PmOverflow(menu)
    }
}

@Composable
private fun PmShuffleRow(onClick: () -> Unit) {
    val pm = LocalPm.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(pm.card)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = pm.accent, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(24.dp))
        Text("ORDEM ALEATÓRIA", color = pm.accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

// ---------------------------------------------------------------------------------------------
// Barra superior
// ---------------------------------------------------------------------------------------------

@Composable
private fun PmAppBar(
    title: String,
    navIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onNav: () -> Unit,
    onSearch: (() -> Unit)?,
    modifier: Modifier = Modifier,
    below: (@Composable ColumnScope.() -> Unit)? = null
) {
    val pm = LocalPm.current
    Column(modifier.fillMaxWidth().background(pm.bar)) {
        Box(Modifier.fillMaxWidth().background(pm.status).statusBarsPadding())
        Row(Modifier.fillMaxWidth().height(60.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.padding(start = 8.dp).size(44.dp).clip(CircleShape).clickable(onClick = onNav),
                contentAlignment = Alignment.Center
            ) {
                Icon(navIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
            }
            Text(
                title,
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 18.dp)
            )
            if (onSearch != null) {
                Box(
                    Modifier.padding(end = 8.dp).size(44.dp).clip(CircleShape).clickable(onClick = onSearch),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Pesquisar", tint = Color.White, modifier = Modifier.size(26.dp))
                }
            }
        }
        below?.invoke(this)
    }
}

@Composable
private fun PmTabs(
    tabs: List<Pair<MusicViewModel.Tab, String>>,
    selected: MusicViewModel.Tab,
    onSelect: (MusicViewModel.Tab) -> Unit
) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
        tabs.forEach { (tab, label) ->
            val sel = tab == selected
            Column(
                Modifier
                    .clickable { onSelect(tab) }
                    .padding(top = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    label,
                    color = if (sel) Color.White else Color.White.copy(alpha = 0.78f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(if (sel) Color.White else Color.Transparent)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Casco da skin
// ---------------------------------------------------------------------------------------------

@Composable
fun PlayMusicShell(
    vm: MusicViewModel,
    light: Boolean,
    actions: PmActions,
    modifier: Modifier = Modifier
) {
    val pm = if (light) PmLightColors else PmDarkColors
    val tab by vm.currentTab.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val visible by vm.visibleTracks.collectAsStateWithLifecycle()
    val tracks by vm.tracks.collectAsStateWithLifecycle()
    val sortedAll by vm.sortedAllTracks.collectAsStateWithLifecycle()
    val nowPlaying by vm.nowPlaying.collectAsStateWithLifecycle()
    val buttonPlaying by vm.playbackButtonIsPlaying.collectAsStateWithLifecycle()
    val artists by vm.artists.collectAsStateWithLifecycle()
    val albums by vm.albums.collectAsStateWithLifecycle()
    val genres by vm.genres.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val mostPlayed by vm.mostPlayed.collectAsStateWithLifecycle()
    val isSearching by vm.isSearching.collectAsStateWithLifecycle()
    val photoVersion = ArtistMetaStore.photoVersion.collectAsStateWithLifecycle().value

    var drawerOpen by remember { mutableStateOf(false) }
    var autoList by remember { mutableStateOf<Pair<String, List<Track>>?>(null) }

    BackHandler(enabled = drawerOpen) { drawerOpen = false }
    BackHandler(enabled = autoList != null && !isSearching && filter == null) { autoList = null }

    fun goTab(t: MusicViewModel.Tab) {
        autoList = null
        vm.setTab(t)
    }
    fun openAlbumKey(key: String) {
        vm.setTab(MusicViewModel.Tab.ALBUMS)
        vm.openGroup("album-key::$key")
    }
    fun openGenre(name: String) {
        vm.setTab(MusicViewModel.Tab.GENRES)
        vm.openGroup(name)
    }
    fun openPlaylist(id: String) {
        vm.setTab(MusicViewModel.Tab.PLAYLISTS)
        vm.openPlaylist(id)
    }
    fun playList(list: List<Track>, index: Int = 0) {
        if (list.isNotEmpty()) vm.playTracks(list, index)
    }
    fun shuffleList(list: List<Track>) {
        if (list.isEmpty()) return
        vm.playTracks(list.shuffled(), 0)
        actions.onOpenNowPlaying()
    }
    fun trackMenu(track: Track): List<Pair<String, () -> Unit>> = listOf(
        "Tocar a seguir" to { vm.playNext(track) },
        "Adicionar à fila" to { vm.playLast(track) },
        "Adicionar à playlist" to { actions.onAddToPlaylist(listOf(track)) },
        (if (vm.isFavorite(track.id)) "Remover dos favoritos" else "Favoritar") to { vm.toggleFavorite(track.id) },
        "Ir para o artista" to { vm.openArtist(track.artist) },
        "Ir para o álbum" to { openAlbumKey(vm.albumIdentity(track)) },
        "Editar tags" to { actions.onEditTags(track) }
    )
    fun albumMenu(album: Album): List<Pair<String, () -> Unit>> = listOf(
        "Reproduzir" to { playList(vm.tracksOfAlbum(album.key)) },
        "Ordem aleatória" to { shuffleList(vm.tracksOfAlbum(album.key)) },
        "Tocar a seguir" to { vm.playNextAll(vm.tracksOfAlbum(album.key)) },
        "Adicionar à fila" to { vm.playLastAll(vm.tracksOfAlbum(album.key)) },
        "Adicionar à playlist" to { actions.onAddToPlaylist(vm.tracksOfAlbum(album.key)) }
    )

    CompositionLocalProvider(LocalPm provides pm) {
        Box(modifier.fillMaxSize().background(pm.bg)) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    val f = filter
                    val auto = autoList
                    when {
                        isSearching -> PmSearchPage(
                            vm = vm,
                            currentId = nowPlaying?.id,
                            onPlay = { list, i -> playList(list, i) },
                            onOpenAlbum = { openAlbumKey(it) },
                            trackMenu = ::trackMenu
                        )
                        f != null && f.tab == MusicViewModel.Tab.ARTISTS && !f.key.startsWith("composer::") -> {
                            val name = f.key
                            val photo = remember(name, photoVersion) {
                                ArtistMetaStore.cachedPhotoPath(name)
                                    ?: artists.firstOrNull { it.name.equals(name, true) }?.artPath
                                    ?: visible.firstNotNullOfOrNull { it.artPath }
                            }
                            val keys = remember(visible) { visible.map { vm.albumIdentity(it) }.toSet() }
                            val artistAlbums = remember(albums, keys) { albums.filter { it.key in keys } }
                            PmDetailPage(
                                heroArt = photo,
                                title = name,
                                subtitle = "${pmCount(visible.size)} · ${artistAlbums.size} " +
                                    if (artistAlbums.size == 1) "álbum" else "álbuns",
                                playing = buttonPlaying && visible.any { it.id == nowPlaying?.id },
                                onBack = { vm.clearFilter() },
                                onSearch = { vm.openSearch() },
                                onFab = { playList(visible) }
                            ) {
                                if (artistAlbums.isNotEmpty()) {
                                    item { PmSectionTitle("Na minha coleção") }
                                    pmGrid(artistAlbums, 2) { album ->
                                        PmMediaCard(
                                            title = album.name,
                                            subtitle = album.year?.toString() ?: pmCount(album.trackCount),
                                            artPath = album.artPath,
                                            onClick = { openAlbumKey(album.key) },
                                            onPlay = { playList(vm.tracksOfAlbum(album.key)) },
                                            menu = { albumMenu(album) }
                                        )
                                    }
                                }
                                item { PmSectionTitle("Músicas") }
                                item { PmShuffleRow { shuffleList(visible) } }
                                itemsIndexed(visible) { index, t ->
                                    PmTrackRow(
                                        track = t,
                                        showArt = true,
                                        current = t.id == nowPlaying?.id,
                                        onClick = { playList(visible, index) },
                                        menu = { trackMenu(t) },
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }
                        f != null && f.tab == MusicViewModel.Tab.ALBUMS -> {
                            val album = albums.firstOrNull { f.key == "album-key::${it.key}" }
                            val first = visible.firstOrNull()
                            PmDetailPage(
                                heroArt = album?.artPath ?: first?.artPath,
                                title = album?.name ?: first?.album.orEmpty(),
                                subtitle = buildString {
                                    append(album?.artist ?: first?.artist.orEmpty())
                                    album?.year?.let { append(" · $it") }
                                    append(" · ${pmCount(visible.size)}, ${pmTotalDuration(visible.sumOf { it.duration })}")
                                },
                                playing = buttonPlaying && visible.any { it.id == nowPlaying?.id },
                                onBack = { vm.clearFilter() },
                                onSearch = { vm.openSearch() },
                                onFab = { playList(visible) }
                            ) {
                                itemsIndexed(visible) { index, t ->
                                    PmTrackRow(
                                        track = t,
                                        number = t.trackNumber ?: (index + 1),
                                        current = t.id == nowPlaying?.id,
                                        onClick = { playList(visible, index) },
                                        menu = { trackMenu(t) },
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }
                        f != null -> {
                            val title = when (f.tab) {
                                MusicViewModel.Tab.PLAYLISTS ->
                                    playlists.firstOrNull { it.id == f.key }?.name ?: f.key
                                else -> f.key.removePrefix("composer::")
                            }
                            PmTrackListPage(
                                title = title,
                                list = visible,
                                currentId = nowPlaying?.id,
                                onBack = { vm.clearFilter() },
                                onSearch = { vm.openSearch() },
                                onPlay = { list, i -> playList(list, i) },
                                onShuffle = { shuffleList(visible) },
                                trackMenu = ::trackMenu
                            )
                        }
                        auto != null -> PmTrackListPage(
                            title = auto.first,
                            list = auto.second,
                            currentId = nowPlaying?.id,
                            onBack = { autoList = null },
                            onSearch = { vm.openSearch() },
                            onPlay = { list, i -> playList(list, i) },
                            onShuffle = { shuffleList(auto.second) },
                            trackMenu = ::trackMenu
                        )
                        tab == MusicViewModel.Tab.HOME -> PmListenNowPage(
                            history = history,
                            albums = albums,
                            mostPlayed = mostPlayed,
                            onMenu = { drawerOpen = true },
                            onSearch = { vm.openSearch() },
                            onShuffleAll = { shuffleList(tracks) },
                            onMore = { goTab(MusicViewModel.Tab.ALBUMS) },
                            onOpenAlbum = { openAlbumKey(it) },
                            onPlayAlbum = { playList(vm.tracksOfAlbum(it)) },
                            onPlayTrack = { list, i -> playList(list, i) },
                            albumKeyOf = { vm.albumIdentity(it) },
                            albumMenu = ::albumMenu,
                            trackMenu = ::trackMenu
                        )
                        else -> PmLibraryPage(
                            tab = tab,
                            onTab = { goTab(it) },
                            onMenu = { drawerOpen = true },
                            onSearch = { vm.openSearch() },
                            artists = remember(artists) { vm.sortedArtists(artists) },
                            albums = remember(albums) { vm.sortedAlbums(albums) },
                            genres = remember(genres) { vm.sortedGenres(genres) },
                            playlists = playlists,
                            tracks = tracks,
                            sortedAll = sortedAll,
                            history = history,
                            mostPlayed = mostPlayed,
                            photoVersion = photoVersion,
                            currentId = nowPlaying?.id,
                            onOpenArtist = { vm.openArtist(it) },
                            onOpenAlbum = { openAlbumKey(it) },
                            onOpenGenre = { openGenre(it) },
                            onOpenPlaylist = { openPlaylist(it) },
                            onOpenAuto = { title, list -> autoList = title to list },
                            onPlayAlbum = { playList(vm.tracksOfAlbum(it)) },
                            onPlay = { list, i -> playList(list, i) },
                            onShuffle = { shuffleList(sortedAll) },
                            albumMenu = ::albumMenu,
                            trackMenu = ::trackMenu
                        )
                    }
                }
                nowPlaying?.let { current ->
                    PmMiniPlayer(
                        track = current,
                        playing = buttonPlaying,
                        onClick = actions.onOpenNowPlaying,
                        onToggle = vm::togglePlayPause
                    )
                }
            }

            // ----- Gaveta de navegação -----
            AnimatedVisibility(visible = drawerOpen, enter = fadeIn(tween(160)), exit = fadeOut(tween(140))) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f))
                        .clickable { drawerOpen = false }
                )
            }
            AnimatedVisibility(
                visible = drawerOpen,
                enter = slideInHorizontally(tween(220)) { -it },
                exit = slideOutHorizontally(tween(200)) { -it }
            ) {
                PmDrawer(
                    onHome = { drawerOpen = false; goTab(MusicViewModel.Tab.HOME) },
                    onLibrary = { drawerOpen = false; goTab(MusicViewModel.Tab.ALBUMS) },
                    onFavorites = { drawerOpen = false; openPlaylist(Playlist.FAVORITES_ID) },
                    onFiles = { drawerOpen = false; actions.onOpenFileManager() },
                    onSettings = { drawerOpen = false; actions.onOpenSettings() },
                    onHelp = { drawerOpen = false; actions.onOpenHelp() }
                )
            }
        }
    }
}

@Composable
private fun PmDrawer(
    onHome: () -> Unit,
    onLibrary: () -> Unit,
    onFavorites: () -> Unit,
    onFiles: () -> Unit,
    onSettings: () -> Unit,
    onHelp: () -> Unit
) {
    val pm = LocalPm.current
    Column(
        Modifier
            .fillMaxHeight()
            .width(290.dp)
            .shadow(16.dp)
            .background(pm.card)
    ) {
        Column(Modifier.fillMaxWidth().background(pm.bar)) {
            Box(Modifier.fillMaxWidth().background(pm.status).statusBarsPadding())
            Column(Modifier.padding(horizontal = 20.dp, vertical = 24.dp)) {
                Text("Lyron", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("Play Música", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
            }
        }
        val item: @Composable (androidx.compose.ui.graphics.vector.ImageVector, String, () -> Unit) -> Unit =
            { icon, label, click ->
                Row(
                    Modifier.fillMaxWidth().clickable(onClick = click).padding(horizontal = 20.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, contentDescription = null, tint = pm.subtext, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(30.dp))
                    Text(label, color = pm.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
        Spacer(Modifier.height(8.dp))
        item(Icons.Rounded.Home, "Ouça agora", onHome)
        item(Icons.Rounded.LibraryMusic, "Biblioteca de música", onLibrary)
        item(Icons.Rounded.ThumbUp, "Favoritas", onFavorites)
        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp).height(1.dp).background(pm.divider))
        item(Icons.Rounded.Folder, "Arquivos", onFiles)
        item(Icons.Rounded.Settings, "Configurações", onSettings)
        item(Icons.Rounded.HelpOutline, "Ajuda", onHelp)
    }
}

// ---------------------------------------------------------------------------------------------
// Ouça agora
// ---------------------------------------------------------------------------------------------

@Composable
private fun PmListenNowPage(
    history: List<Track>,
    albums: List<Album>,
    mostPlayed: List<Track>,
    onMenu: () -> Unit,
    onSearch: () -> Unit,
    onShuffleAll: () -> Unit,
    onMore: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onPlayAlbum: (String) -> Unit,
    onPlayTrack: (List<Track>, Int) -> Unit,
    albumKeyOf: (Track) -> String,
    albumMenu: (Album) -> List<Pair<String, () -> Unit>>,
    trackMenu: (Track) -> List<Pair<String, () -> Unit>>
) {
    val pm = LocalPm.current
    // Álbuns tocados recentemente; sem histórico, os primeiros da biblioteca.
    val recent: List<Album> = remember(history, albums) {
        val byKey = albums.associateBy { it.key }
        val fromHistory = history.map(albumKeyOf).distinct().mapNotNull { byKey[it] }
        (if (fromHistory.isNotEmpty()) fromHistory else albums).take(5)
    }
    val top = remember(mostPlayed) { mostPlayed.take(6) }
    Column(Modifier.fillMaxSize()) {
        PmAppBar("Ouça agora", Icons.Rounded.Menu, onMenu, onSearch)
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(start = 28.dp, end = 20.dp, top = 24.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Atividade recente", color = pm.text, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        Text("Reproduzidas ou adicionadas recentemente", color = pm.subtext, fontSize = 14.sp)
                    }
                    Text(
                        "MAIS",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(PmCardShape)
                            .background(Color(0xFFFF5722))
                            .clickable(onClick = onMore)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
            val cells: List<Album?> = listOf<Album?>(null) + recent
            pmGrid(cells, 3) { album ->
                if (album == null) {
                    // Cartão "Ordem aleatória" com mosaico laranja
                    Column(
                        Modifier
                            .shadow(2.dp, PmCardShape)
                            .background(pm.card)
                            .clickable(onClick = onShuffleAll)
                    ) {
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(1f).background(
                                Brush.linearGradient(listOf(Color(0xFFFFAB40), Color(0xFFFF5722), Color(0xFFD50000)))
                            ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                Modifier.size(46.dp).clip(CircleShape).background(Color(0xFF4E2A1A)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Shuffle, null, tint = Color.White, modifier = Modifier.size(26.dp))
                            }
                        }
                        Text(
                            "Ordem aleatória",
                            color = pm.text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            modifier = Modifier.padding(10.dp).height(40.dp)
                        )
                    }
                } else {
                    Column(
                        Modifier
                            .shadow(2.dp, PmCardShape)
                            .background(pm.card)
                            .clickable { onOpenAlbum(album.key) }
                    ) {
                        PmArt(album.artPath, Modifier.fillMaxWidth().aspectRatio(1f), iconSize = 34.dp)
                        Column(Modifier.padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp).height(46.dp)) {
                            Text(
                                album.name,
                                color = pm.text,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                album.artist,
                                color = pm.subtext,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            if (top.isNotEmpty()) {
                item { PmSectionTitle("Mais tocadas") }
                pmGrid(top, 2) { t ->
                    PmMediaCard(
                        title = t.title,
                        subtitle = t.artist,
                        artPath = t.artPath,
                        onClick = { onPlayTrack(top, top.indexOf(t).coerceAtLeast(0)) },
                        onPlay = { onPlayTrack(top, top.indexOf(t).coerceAtLeast(0)) },
                        menu = { trackMenu(t) }
                    )
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Biblioteca de música
// ---------------------------------------------------------------------------------------------

@Composable
private fun PmLibraryPage(
    tab: MusicViewModel.Tab,
    onTab: (MusicViewModel.Tab) -> Unit,
    onMenu: () -> Unit,
    onSearch: () -> Unit,
    artists: List<com.tolete.player.data.Artist>,
    albums: List<Album>,
    genres: List<com.tolete.player.data.Genre>,
    playlists: List<Playlist>,
    tracks: List<Track>,
    sortedAll: List<Track>,
    history: List<Track>,
    mostPlayed: List<Track>,
    photoVersion: Int,
    currentId: String?,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenGenre: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenAuto: (String, List<Track>) -> Unit,
    onPlayAlbum: (String) -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onShuffle: () -> Unit,
    albumMenu: (Album) -> List<Pair<String, () -> Unit>>,
    trackMenu: (Track) -> List<Pair<String, () -> Unit>>
) {
    val pm = LocalPm.current
    val tabs = remember {
        listOf(
            MusicViewModel.Tab.PLAYLISTS to "PLAYLISTS",
            MusicViewModel.Tab.ARTISTS to "ARTISTAS",
            MusicViewModel.Tab.ALBUMS to "ÁLBUNS",
            MusicViewModel.Tab.ALL to "MÚSICAS",
            MusicViewModel.Tab.GENRES to "GÊNEROS"
        )
    }
    Column(Modifier.fillMaxSize()) {
        PmAppBar("Biblioteca de música", Icons.Rounded.Menu, onMenu, onSearch) {
            PmTabs(tabs, tab, onTab)
        }
        when (tab) {
            MusicViewModel.Tab.PLAYLISTS -> {
                val recentlyAdded = remember(tracks) { tracks.sortedByDescending { it.lastModified }.take(200) }
                LazyColumn(Modifier.fillMaxSize()) {
                    item { PmSectionTitle("Playlists automáticas") }
                    val autos = listOf(
                        Triple("Últimas adicionadas", recentlyAdded, recentlyAdded.firstOrNull()?.artPath),
                        Triple("Mais tocadas", mostPlayed, mostPlayed.firstOrNull()?.artPath),
                        Triple("Reproduzidas recentemente", history, history.firstOrNull()?.artPath)
                    ).filter { it.second.isNotEmpty() }
                    pmGrid(autos, 2) { (title, list, art) ->
                        PmMediaCard(
                            title = title,
                            subtitle = pmCount(list.size),
                            artPath = art,
                            onClick = { onOpenAuto(title, list) },
                            onPlay = { onPlay(list, 0) }
                        )
                    }
                    item { PmSectionTitle("Todas as playlists") }
                    val byId = tracks.associateBy { it.id }
                    pmGrid(playlists, 2) { pl ->
                        val list = pl.trackIds.mapNotNull { byId[it] }
                        PmMediaCard(
                            title = pl.name,
                            subtitle = pmCount(list.size),
                            artPath = list.firstNotNullOfOrNull { it.artPath },
                            onClick = { onOpenPlaylist(pl.id) },
                            onPlay = { onPlay(list, 0) }
                        )
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
            MusicViewModel.Tab.ARTISTS -> LazyColumn(Modifier.fillMaxSize()) {
                item { Spacer(Modifier.height(10.dp)) }
                pmGrid(artists, 2) { a ->
                    val photo = remember(a.name, a.artPath, photoVersion) {
                        ArtistMetaStore.cachedPhotoPath(a.name) ?: a.artPath
                    }
                    PmMediaCard(
                        title = a.name,
                        subtitle = pmCount(a.trackCount),
                        artPath = photo,
                        onClick = { onOpenArtist(a.name) }
                    )
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
            MusicViewModel.Tab.ALBUMS -> LazyColumn(Modifier.fillMaxSize()) {
                item { Spacer(Modifier.height(10.dp)) }
                pmGrid(albums, 2) { al ->
                    PmMediaCard(
                        title = al.name,
                        subtitle = al.artist,
                        artPath = al.artPath,
                        onClick = { onOpenAlbum(al.key) },
                        onPlay = { onPlayAlbum(al.key) },
                        menu = { albumMenu(al) }
                    )
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
            MusicViewModel.Tab.GENRES -> LazyColumn(Modifier.fillMaxSize()) {
                item { Spacer(Modifier.height(10.dp)) }
                pmGrid(genres, 2) { g ->
                    PmMediaCard(
                        title = g.name,
                        subtitle = pmCount(g.trackCount),
                        artPath = g.artPath,
                        onClick = { onOpenGenre(g.name) }
                    )
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
            else -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
                item { Spacer(Modifier.height(12.dp)) }
                item { PmShuffleRow(onShuffle) }
                itemsIndexed(sortedAll) { index, t ->
                    PmTrackRow(
                        track = t,
                        current = t.id == currentId,
                        onClick = { onPlay(sortedAll, index) },
                        menu = { trackMenu(t) }
                    )
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Páginas de detalhe
// ---------------------------------------------------------------------------------------------

/** Página com capa/foto grande no topo, nome, botão de play flutuante e o conteúdo da lista. */
@Composable
private fun PmDetailPage(
    heroArt: String?,
    title: String,
    subtitle: String,
    playing: Boolean,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onFab: () -> Unit,
    content: LazyListScope.() -> Unit
) {
    val pm = LocalPm.current
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                PmArt(heroArt, Modifier.fillMaxWidth().aspectRatio(1.1f), iconSize = 72.dp)
            }
            item {
                Box(Modifier.fillMaxWidth().background(pm.card)) {
                    Column(
                        Modifier.fillMaxWidth().padding(start = 20.dp, end = 90.dp, top = 22.dp, bottom = 22.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            title,
                            color = pm.text,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(subtitle, color = pm.subtext, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                    PmFab(
                        playing = playing,
                        onClick = onFab,
                        modifier = Modifier.align(Alignment.TopEnd).offset(y = (-28).dp).padding(end = 20.dp),
                        size = 58.dp
                    )
                }
            }
            content()
            item { Spacer(Modifier.height(24.dp)) }
        }
        // Barra transparente sobre a foto
        Row(
            Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent)))
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.ArrowBack, "Voltar", tint = Color.White, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onSearch), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Search, "Pesquisar", tint = Color.White, modifier = Modifier.size(26.dp))
            }
        }
    }
}

/** Playlist, gênero, compositor ou playlist automática: barra com título e lista de faixas. */
@Composable
private fun PmTrackListPage(
    title: String,
    list: List<Track>,
    currentId: String?,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onShuffle: () -> Unit,
    trackMenu: (Track) -> List<Pair<String, () -> Unit>>
) {
    Column(Modifier.fillMaxSize()) {
        PmAppBar(title, Icons.Rounded.ArrowBack, onBack, onSearch)
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            item { Spacer(Modifier.height(12.dp)) }
            item { PmShuffleRow(onShuffle) }
            itemsIndexed(list) { index, t ->
                PmTrackRow(
                    track = t,
                    showArt = true,
                    current = t.id == currentId,
                    onClick = { onPlay(list, index) },
                    menu = { trackMenu(t) }
                )
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Busca
// ---------------------------------------------------------------------------------------------

@Composable
private fun PmSearchPage(
    vm: MusicViewModel,
    currentId: String?,
    onPlay: (List<Track>, Int) -> Unit,
    onOpenAlbum: (String) -> Unit,
    trackMenu: (Track) -> List<Pair<String, () -> Unit>>
) {
    val pm = LocalPm.current
    val query by vm.searchQuery.collectAsStateWithLifecycle()
    val results by vm.searchResults.collectAsStateWithLifecycle()
    val artists by vm.searchArtists.collectAsStateWithLifecycle()
    val albums by vm.searchAlbums.collectAsStateWithLifecycle()
    val photoVersion = ArtistMetaStore.photoVersion.collectAsStateWithLifecycle().value
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().background(pm.bar)) {
            Box(Modifier.fillMaxWidth().background(pm.status).statusBarsPadding())
            Row(Modifier.fillMaxWidth().height(60.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.padding(start = 8.dp).size(44.dp).clip(CircleShape).clickable { vm.closeSearch() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ArrowBack, "Voltar", tint = Color.White, modifier = Modifier.size(26.dp))
                }
                BasicTextField(
                    value = query,
                    onValueChange = vm::setSearchQuery,
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 19.sp),
                    cursorBrush = SolidColor(Color.White),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { vm.commitSearchToHistory() }),
                    modifier = Modifier.weight(1f).padding(horizontal = 14.dp).focusRequester(focus),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text("Pesquisar na biblioteca", color = Color.White.copy(alpha = 0.7f), fontSize = 19.sp)
                            }
                            inner()
                        }
                    }
                )
            }
        }
        LazyColumn(Modifier.fillMaxSize()) {
            if (artists.isNotEmpty()) {
                item { PmSectionTitle("Artistas") }
                items(artists.take(5)) { a ->
                    val photo = remember(a.name, a.artPath, photoVersion) {
                        ArtistMetaStore.cachedPhotoPath(a.name) ?: a.artPath
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { vm.commitSearchToHistory(); vm.openArtist(a.name) }
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PmArt(photo, Modifier.size(48.dp), shape = CircleShape, iconSize = 22.dp)
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(a.name, color = pm.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(pmCount(a.trackCount), color = pm.subtext, fontSize = 13.sp)
                        }
                    }
                }
            }
            if (albums.isNotEmpty()) {
                item { PmSectionTitle("Álbuns") }
                items(albums.take(6)) { al ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { vm.commitSearchToHistory(); onOpenAlbum(al.key) }
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PmArt(al.artPath, Modifier.size(48.dp), iconSize = 22.dp)
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(al.name, color = pm.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(al.artist, color = pm.subtext, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            if (results.isNotEmpty()) {
                item { PmSectionTitle("Músicas") }
                itemsIndexed(results) { index, t ->
                    PmTrackRow(
                        track = t,
                        showArt = true,
                        current = t.id == currentId,
                        onClick = { vm.commitSearchToHistory(); onPlay(results, index) },
                        menu = { trackMenu(t) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Mini player
// ---------------------------------------------------------------------------------------------

@Composable
private fun PmMiniPlayer(
    track: Track,
    playing: Boolean,
    onClick: () -> Unit,
    onToggle: () -> Unit
) {
    val pm = LocalPm.current
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(10.dp)
            .background(pm.card)
            .clickable(onClick = onClick)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PmArt(track.artPath, Modifier.size(56.dp), iconSize = 24.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, color = pm.text, fontSize = 17.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, color = pm.subtext, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(
            Modifier.size(52.dp).clip(CircleShape).clickable(onClick = onToggle),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (playing) "Pausar" else "Reproduzir",
                tint = pm.text,
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Tocando agora
// ---------------------------------------------------------------------------------------------

@Composable
private fun PmSeekBar(progress: Float, onSeek: (Float) -> Unit, modifier: Modifier = Modifier) {
    val pm = LocalPm.current
    val seek by rememberUpdatedState(onSeek)
    var drag by remember { mutableStateOf<Float?>(null) }
    var widthPx by remember { mutableStateOf(1f) }
    val shown = (drag ?: progress).coerceIn(0f, 1f)
    Box(
        modifier
            .height(30.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { off -> seek((off.x / widthPx).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { off -> drag = (off.x / widthPx).coerceIn(0f, 1f) },
                    onDragEnd = {
                        drag?.let { seek(it) }
                        drag = null
                    },
                    onDragCancel = { drag = null }
                ) { change, _ ->
                    change.consume()
                    drag = (change.position.x / widthPx).coerceIn(0f, 1f)
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val y = size.height / 2f
            drawLine(pm.divider, Offset(0f, y), Offset(size.width, y), strokeWidth = 2.dp.toPx())
            drawLine(Color(0xFFFF5722), Offset(0f, y), Offset(size.width * shown, y), strokeWidth = 3.dp.toPx())
            drawCircle(Color(0xFFFF5722), radius = (if (drag != null) 10.dp else 7.dp).toPx(), center = Offset(size.width * shown, y))
        }
    }
}

@Composable
fun PlayMusicNowPlaying(
    vm: MusicViewModel,
    light: Boolean,
    onClose: () -> Unit,
    onOpenFull: () -> Unit,
    onAddToPlaylist: (List<Track>) -> Unit,
    onEditTags: (Track) -> Unit,
    onEditLyrics: (Track) -> Unit,
    onSearchLyrics: (Track) -> Unit
) {
    val pm = if (light) PmLightColors else PmDarkColors
    val track by vm.nowPlaying.collectAsStateWithLifecycle()
    val buttonPlaying by vm.playbackButtonIsPlaying.collectAsStateWithLifecycle()
    val position by vm.positionMs.collectAsStateWithLifecycle()
    val playerDuration by vm.durationMs.collectAsStateWithLifecycle()
    val shuffle by vm.shuffle.collectAsStateWithLifecycle()
    val repeat by vm.repeatMode.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val current = track ?: return
    var showLyricsPopup by remember(current.id) { mutableStateOf(false) }
    var showLyricsViewer by remember(current.id) { mutableStateOf(false) }
    var lyrics by remember(current.id) { mutableStateOf<List<LyricLine>?>(null) }
    BackHandler(enabled = showLyricsViewer) { showLyricsViewer = false }
    LaunchedEffect(showLyricsPopup, showLyricsViewer, current.id) {
        if ((showLyricsPopup || showLyricsViewer) && lyrics == null) {
            lyrics = try {
                vm.loadLyrics(current)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
    val isFav = playlists.firstOrNull { it.isFavorites }?.trackIds?.contains(current.id) == true
    val duration = if (playerDuration > 0) playerDuration else current.duration

    CompositionLocalProvider(LocalPm provides pm) {
        if (showLyricsViewer) {
            PmLyricsViewer(
                track = current,
                lyrics = lyrics,
                positionMs = position,
                pm = pm,
                onClose = { showLyricsViewer = false },
                onSearch = { onSearchLyrics(current) }
            )
        } else Column(
            Modifier.fillMaxSize().background(pm.bg)
                .clickable(interactionSource = null, indication = null, onClick = {})
        ) {
            // Cabeçalho: miniatura, título e artista (toque recolhe)
            Column(Modifier.fillMaxWidth().background(pm.status)) {
                Box(Modifier.fillMaxWidth().statusBarsPadding())
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(pm.card)
                    .clickable(onClick = onClose)
                    .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PmArt(current.artPath, Modifier.size(56.dp), iconSize = 24.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(current.title, color = pm.text, fontSize = 18.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(current.artist, color = pm.subtext, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onOpenFull), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.QueueMusic, "Fila e letras", tint = pm.text, modifier = Modifier.size(26.dp))
                }
                PmOverflow(
                    items = {
                        listOf(
                            (if (showLyricsPopup) "Desativar letra pop-up neste player" else "Ativar letra pop-up neste player") to {
                                showLyricsPopup = !showLyricsPopup
                            },
                            "Fila, letras e mais" to onOpenFull,
                            "Ver letra em tela cheia" to { showLyricsViewer = true },
                            "Adicionar à playlist" to { onAddToPlaylist(listOf(current)) },
                            "Ir para o artista" to { onClose(); vm.openArtist(current.artist) },
                            "Ir para o álbum" to {
                                onClose()
                                vm.setTab(MusicViewModel.Tab.ALBUMS)
                                vm.openGroup("album-key::${vm.albumIdentity(current)}")
                            },
                            "Editar tags" to { onEditTags(current) },
                            "Editar letra" to { onEditLyrics(current) },
                            "Buscar letra" to { onSearchLyrics(current) }
                        )
                    },
                    tint = pm.text
                )
            }

            // Capa grande com repetir/aleatório nos cantos
            Box(Modifier.weight(1f).fillMaxWidth()) {
                PmArt(current.artPath, Modifier.fillMaxSize(), iconSize = 96.dp)
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable { vm.cycleRepeatMode() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repetir",
                        tint = Color.White.copy(alpha = if (repeat == Player.REPEAT_MODE_OFF) 0.65f else 1f),
                        modifier = Modifier.size(30.dp)
                    )
                }
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable { vm.toggleShuffle() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = "Aleatório",
                        tint = Color.White.copy(alpha = if (shuffle) 1f else 0.65f),
                        modifier = Modifier.size(30.dp)
                    )
                }
                if (showLyricsPopup) {
                    PmLyricsPopup(
                        lyrics = lyrics,
                        positionMs = position,
                        pm = pm,
                        onDismiss = { showLyricsPopup = false }
                    )
                }
            }

            // Barra de progresso e tempos
            Column(Modifier.fillMaxWidth().background(pm.card)) {
                PmSeekBar(
                    progress = if (duration > 0) position.toFloat() / duration else 0f,
                    onSeek = { f -> if (duration > 0) vm.seekTo((f * duration).toLong()) },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Text(formatDuration(position), color = pm.subtext, fontSize = 13.sp)
                    Spacer(Modifier.weight(1f))
                    Text(formatDuration(duration), color = pm.subtext, fontSize = 13.sp)
                }
                // Controles
                Row(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(Modifier.size(48.dp).clip(CircleShape).clickable { vm.toggleFavorite(current.id) }, contentAlignment = Alignment.Center) {
                        Icon(
                            if (isFav) Icons.Rounded.ThumbUp else Icons.Rounded.ThumbUpOffAlt,
                            contentDescription = if (isFav) "Remover dos favoritos" else "Favoritar",
                            tint = if (isFav) pm.accent else pm.text,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Box(Modifier.size(52.dp).clip(CircleShape).clickable { vm.previous() }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.SkipPrevious, "Anterior", tint = pm.text, modifier = Modifier.size(38.dp))
                    }
                    PmFab(playing = buttonPlaying, onClick = { vm.togglePlayPause() }, size = 72.dp)
                    Box(Modifier.size(52.dp).clip(CircleShape).clickable { vm.next() }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.SkipNext, "Próxima", tint = pm.text, modifier = Modifier.size(38.dp))
                    }
                    Box(Modifier.size(48.dp).clip(CircleShape).clickable { vm.toggleShuffle() }, contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Shuffle,
                            contentDescription = if (shuffle) "Desativar aleatório" else "Ativar aleatório",
                            tint = if (shuffle) pm.accent else pm.text,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PmLyricsViewer(
    track: Track,
    lyrics: List<LyricLine>?,
    positionMs: Long,
    pm: PmColors,
    onClose: () -> Unit,
    onSearch: () -> Unit
) {
    val listState = rememberLazyListState()
    val visibleLines = remember(lyrics) {
        lyrics.orEmpty().mapIndexedNotNull { index, line ->
            if (line.isBackground || pmLyricText(line).isBlank()) null else index to line
        }
    }
    val activeIndex = remember(lyrics, positionMs) {
        var found = -1
        lyrics?.forEachIndexed { index, line ->
            if (line.timeMs >= 0L && line.timeMs > positionMs) return@forEachIndexed
            if (line.timeMs >= 0L && !line.isTranslation && !line.isBackground) found = index
        }
        found
    }
    val activeVisibleIndex = visibleLines.indexOfFirst { it.first == activeIndex }
    LaunchedEffect(activeVisibleIndex) {
        if (activeVisibleIndex >= 0) listState.animateScrollToItem(activeVisibleIndex)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(pm.bg)
            .navigationBarsPadding()
    ) {
        Column(Modifier.fillMaxWidth().background(pm.status)) {
            Box(Modifier.fillMaxWidth().statusBarsPadding())
            Row(
                Modifier.fillMaxWidth().height(60.dp).background(pm.bar).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Voltar à reprodução", tint = Color.White, modifier = Modifier.size(26.dp))
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("LETRA", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(track.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fechar letra", tint = Color.White, modifier = Modifier.size(23.dp))
                }
            }
        }
        Text(
            track.artist,
            color = pm.subtext,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().background(pm.card).padding(horizontal = 20.dp, vertical = 12.dp)
        )
        when {
            lyrics == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Carregando letra…", color = pm.subtext, fontSize = 16.sp)
            }
            visibleLines.isEmpty() -> Column(
                Modifier.fillMaxSize().padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = pm.subtext, modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(14.dp))
                Text("Nenhuma letra encontrada", color = pm.text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                Text("Busque uma letra para esta música.", color = pm.subtext, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
                Spacer(Modifier.height(20.dp))
                Row(
                    Modifier.clip(RoundedCornerShape(20.dp)).background(pm.chip).clickable(onClick = onSearch).padding(horizontal = 18.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = pm.accent, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Buscar letra", color = pm.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            else -> LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 24.dp, vertical = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(visibleLines) { _, (sourceIndex, line) ->
                    val isActive = sourceIndex == activeIndex
                    val text = pmLyricText(line)
                    Text(
                        text,
                        color = when {
                            isActive -> pm.text
                            line.isTranslation -> pm.subtext.copy(alpha = 0.75f)
                            else -> pm.subtext.copy(alpha = 0.62f)
                        },
                        fontSize = if (isActive) 24.sp else if (line.isTranslation) 16.sp else 19.sp,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                        textAlign = TextAlign.Start,
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (isActive) Modifier.clip(RoundedCornerShape(8.dp)).background(pm.card).padding(horizontal = 12.dp, vertical = 8.dp) else Modifier)
                    )
                }
            }
        }
    }
}

private val pmLyricsTagRegex = Regex("\\{[^}]+\\}")

private fun pmLyricText(line: LyricLine): String =
    (line.text.ifBlank { line.words.joinToString("") { it.text } })
        .replace(pmLyricsTagRegex, "")
        .trim()

@Composable
private fun PmLyricsPopup(
    lyrics: List<LyricLine>?,
    positionMs: Long,
    pm: PmColors,
    onDismiss: () -> Unit
) {
    val mainIndex = remember(lyrics, positionMs) {
        var found = -1
        if (lyrics != null) {
            for (i in lyrics.indices) {
                val line = lyrics[i]
                if (line.timeMs >= 0L && line.timeMs > positionMs) break
                if (line.timeMs >= 0L && !line.isTranslation && !line.isBackground) found = i
            }
        }
        found
    }
    val mainLine = lyrics?.getOrNull(mainIndex)
    val translation = if (mainLine != null && lyrics != null) {
        lyrics.filter { it.isTranslation && it.timeMs >= 0L && kotlin.math.abs(it.timeMs - mainLine.timeMs) <= 500L }
            .minByOrNull { kotlin.math.abs(it.timeMs - mainLine.timeMs) }
    } else null
    val untimedText = remember(lyrics) {
        lyrics.orEmpty()
            .filter { !it.isBackground && pmLyricText(it).isNotBlank() }
            .joinToString("\n\n") { pmLyricText(it) }
    }
    val hasTimedLyrics = lyrics?.any {
        it.timeMs >= 0L && !it.isTranslation && !it.isBackground
    } == true
    val shape = RoundedCornerShape(20.dp)

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.28f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .shadow(14.dp, shape)
                .clip(shape)
                .background(pm.card.copy(alpha = 0.97f))
                .clickable(onClick = {})
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("LETRA", color = pm.subtext, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fechar letra", tint = pm.subtext, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            when {
                lyrics == null -> Text("Carregando letra…", color = pm.text, fontSize = 16.sp, textAlign = TextAlign.Center)
                lyrics.isEmpty() || untimedText.isBlank() -> Text("Nenhuma letra encontrada para esta música.", color = pm.text, fontSize = 16.sp, textAlign = TextAlign.Center)
                mainLine != null -> {
                    Text(
                        pmLyricText(mainLine),
                        color = pm.text,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis
                    )
                    translation?.let { line ->
                        val text = pmLyricText(line)
                        if (text.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(text, color = pm.subtext, fontSize = 16.sp, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                !hasTimedLyrics -> Text(
                    untimedText,
                    color = pm.text,
                    fontSize = 17.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 8,
                    overflow = TextOverflow.Ellipsis
                )
                else -> Text("A letra ainda não começou.", color = pm.text, fontSize = 16.sp, textAlign = TextAlign.Center)
            }
        }
    }
}
