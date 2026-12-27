package com.tolete.player.ui

import kotlinx.coroutines.flow.first
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.RadioButton

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import com.tolete.player.R
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material.icons.Icons
import androidx.compose.ui.zIndex
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.foundation.lazy.grid.items as lazyGridItems
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextFieldDefaults
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.Text
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.tolete.player.data.Album
import com.tolete.player.data.Artist
import com.tolete.player.data.ArtistMetaStore
import com.tolete.player.data.LastFmClient
import com.tolete.player.data.AlphaSort
import com.tolete.player.data.Genre
import com.tolete.player.data.Playlist
import com.tolete.player.data.Track
import com.tolete.player.data.LyricLine
import com.tolete.player.data.LyricsEmbedder
import java.io.File

/** Fonte padrão da interface (não afeta letras). Null = sistema. */
val LocalUiFontFamily = staticCompositionLocalOf<FontFamily?> { null }

/**
 * Opção "Ordem alfabética pela primeira letra" (Configurações › Biblioteca).
 * Lida por listas ordenadas e pelo índice lateral A–Z.
 */
internal val LocalFirstLetterOrder = androidx.compose.runtime.compositionLocalOf { false }

/** Assinatura da opção "Ignorar artigos": muda quando liga/desliga ou a lista é editada (chave de remember). */
internal val LocalArticlesSignature = androidx.compose.runtime.compositionLocalOf { "" }

/** Ordem inicial na página do artista: (álbuns: "year"/"name", músicas: "album"/"year"/"title"/"duration"). */
internal val LocalArtistSortDefaults = androidx.compose.runtime.compositionLocalOf { "year" to "title" }
internal val LocalAlphabetScrollerStyle =
    androidx.compose.runtime.compositionLocalOf { MusicViewModel.AlphabetScrollerStyle.GLASS }

private data class GroupItem(
    val title: String,
    val subtitle: String,
    val key: String,
    val artPath: String? = null,
    val round: Boolean = false,
    val isFavorites: Boolean = false,
    /** Se não nulo, a foto é buscada no índice em memória só para a linha visível. */
    val photoName: String? = null
)

private fun faixas(n: Int) = if (n == 1) "1 faixa" else "$n faixas"

/** Fundo padrão das telas do app (fallback estático). */
internal val AppGradient = Brush.verticalGradient(listOf(Color(0xFF241440), Color(0xFF0B0B14)))

/** Faz a tela consumir todos os toques, para não "vazarem" para a tela de baixo. */
internal fun Modifier.pointerBlock(): Modifier = pointerInput(Unit) {}

internal fun formatDuration(ms: Long): String {
    val total = ms / 1000
    return "%d:%02d".format(total / 60, total % 60)
}

private fun tabTitle(tab: MusicViewModel.Tab) = when (tab) {
    MusicViewModel.Tab.HOME -> "Início"
    MusicViewModel.Tab.ALL -> "Todas as músicas"
    MusicViewModel.Tab.ARTISTS -> "Artistas"
    MusicViewModel.Tab.ALBUMS -> "Álbuns"
    MusicViewModel.Tab.GENRES -> "Gêneros"
    MusicViewModel.Tab.PLAYLISTS -> "Playlists"
}

@Composable
fun TolereApp(
    vm: MusicViewModel,
    onPickFolder: () -> Unit,
    onPickIgnoredFolder: () -> Unit = {},
    onExportM3u: (playlistName: String, content: String) -> Unit = { _, _ -> },
    onImportM3u: () -> Unit = {},
    onPickFont: () -> Unit = {},
    onPickUiFont: () -> Unit = {},
    onPickMilkFiles: () -> Unit = {},
    onDeleteTracks: (List<Track>) -> Unit = {},
    onRequestAllFilesPermission: () -> Unit = {},
    onExportBackup: (MusicViewModel.BackupOptions) -> Unit = {},
    onImportBackup: (MusicViewModel.BackupOptions) -> Unit = {},
    openLastFmDashboard: Boolean = false,
    onOpenLastFmDashboardConsumed: () -> Unit = {},
    openRetrospectiveChoice: Boolean = false,
    retrospectivePeriod: String? = null,
    onRetrospectiveChoiceConsumed: () -> Unit = {},
    openNowPlaying: Boolean = false,
    openNowPlayingTrackId: String? = null,
    onOpenNowPlayingConsumed: () -> Unit = {},
    openNowPlayingLastFmInfo: Boolean = false,
    onOpenNowPlayingLastFmInfoConsumed: () -> Unit = {}
) {
    val tracks by vm.tracks.collectAsStateWithLifecycle()
    val isScanning by vm.isScanning.collectAsStateWithLifecycle()
    val tab by vm.currentTab.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val visible by vm.visibleTracks.collectAsStateWithLifecycle()
    val sortedAllTracks by vm.sortedAllTracks.collectAsStateWithLifecycle()
    val nowPlaying by vm.nowPlaying.collectAsStateWithLifecycle()
    val isPlaying by vm.isPlaying.collectAsStateWithLifecycle()
    val playbackButtonIsPlaying by vm.playbackButtonIsPlaying.collectAsStateWithLifecycle()
    val artists by vm.artists.collectAsStateWithLifecycle()
    val composers by vm.composers.collectAsStateWithLifecycle()
    val albums by vm.albums.collectAsStateWithLifecycle()
    val genres by vm.genres.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val mostPlayed by vm.mostPlayed.collectAsStateWithLifecycle()
    val sourceFolders by vm.sourceFolders.collectAsStateWithLifecycle()
    val favoriteTracks = remember(playlists, tracks) {
        val favIds = playlists.firstOrNull { it.isFavorites }?.trackIds?.toSet() ?: emptySet()
        tracks.filter { it.id in favIds }
    }
    val scanCount by vm.scanCount.collectAsStateWithLifecycle()
    val queue by vm.queue.collectAsStateWithLifecycle()
    val pinnedQueueIds by vm.pinnedQueueIds.collectAsStateWithLifecycle()
    val shuffle by vm.shuffle.collectAsStateWithLifecycle()
    val isSearching by vm.isSearching.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val searchPending by vm.searchPending.collectAsStateWithLifecycle()
    val searchHistory by vm.searchHistory.collectAsStateWithLifecycle()
    val searchResults by vm.searchResults.collectAsStateWithLifecycle()
    val searchArtists by vm.searchArtists.collectAsStateWithLifecycle()
    val searchAlbums by vm.searchAlbums.collectAsStateWithLifecycle()
    val searchGenres by vm.searchGenres.collectAsStateWithLifecycle()
    val searchStaggerMs by vm.searchStaggerMs.collectAsStateWithLifecycle()
    val themeId by vm.themeId.collectAsStateWithLifecycle()
    val appSkin by vm.appSkin.collectAsStateWithLifecycle()
    val pmLight by vm.playMusicLight.collectAsStateWithLifecycle()
    val nyxTLight by vm.nyxTLight.collectAsStateWithLifecycle()
    val isPm = appSkin == MusicViewModel.AppSkin.PLAY_MUSIC
    val isNewtonApple = appSkin == MusicViewModel.AppSkin.NEWTON_APPLE
    val isNyxT = appSkin == MusicViewModel.AppSkin.NYXT
    val isIpod = appSkin == MusicViewModel.AppSkin.IPOD
    IPodPrefs.load(LocalContext.current)
    val ipodBlack = IPodPrefs.dark
    val pmColors = if (pmLight) PmLightColors else PmDarkColors
    val skinSettingsColors = when {
        isPm -> pmColors
        isNewtonApple -> PmColors(
            bar = Color(0xFF09090B), status = Color(0xFF09090B), bg = Color(0xFF09090B),
            card = Color(0xFF1C1C1E), text = Color(0xFFF5F5F7), subtext = Color(0xFFA1A1A6),
            accent = Color(0xFFFA2D48), divider = Color(0xFF48484A), chip = Color(0xFF2C2C2E), isLight = false
        )
        isNyxT && nyxTLight -> PmColors(
            bar = Color(0xFF4553F0), status = Color(0xFFFFFFFF), bg = Color(0xFFFFFFFF),
            card = Color.White, text = Color(0xFF2A3158), subtext = Color(0xFF8D93B8),
            accent = Color(0xFF4553F0), divider = Color(0xFFEEF0F8), chip = Color(0xFFEEF0FF), isLight = true
        )
        isNyxT -> PmColors(
            bar = Color(0xFF4553F0), status = Color(0xFF0E1020), bg = Color(0xFF0E1020),
            card = Color(0xFF171A30), text = Color(0xFFEEF0FF), subtext = Color(0xFF9AA1CC),
            accent = Color(0xFF7C86FF), divider = Color(0xFF22264A), chip = Color(0xFF22264A), isLight = false
        )
        isIpod -> iPodSettingsColors()
        else -> PmLightColors
    }
    // Skin Play Música: true quando o usuário abriu a tela completa clássica (fila, letras, efeitos).
    var pmClassicNowPlaying by remember { mutableStateOf(false) }
    var appleClassicNowPlaying by remember { mutableStateOf(false) }
    var nyxTClassicNowPlaying by remember { mutableStateOf(false) }
    // Skin iPod: o Tocando agora é uma tela do próprio LCD; a versão completa (letras, fila) é a clássica.
    var ipodClassicNowPlaying by remember { mutableStateOf(false) }
    var ipodNowPlayingSignal by remember { mutableStateOf(0) }
    var openNewtonLyricsRequested by remember { mutableStateOf(false) }
    var openNewtonQueueRequested by remember { mutableStateOf(false) }
    val themeRetainTrackColors by vm.themeRetainTrackColors.collectAsStateWithLifecycle()
    val repeatMode by vm.repeatMode.collectAsStateWithLifecycle()
    val lyricsFontPath by vm.lyricsFontPath.collectAsStateWithLifecycle()
    val lyricsTranslationFontPath by vm.lyricsTranslationFontPath.collectAsStateWithLifecycle()
    val lyricsBackingFontPath by vm.lyricsBackingFontPath.collectAsStateWithLifecycle()
    val lyricsEmphasisFontPath by vm.lyricsEmphasisFontPath.collectAsStateWithLifecycle()
    val uiFontPath by vm.uiFontPath.collectAsStateWithLifecycle()
    val librarySettings by vm.librarySettings.collectAsStateWithLifecycle()
    val allFilesMode by vm.allFilesMode.collectAsStateWithLifecycle()
    val blacklistedTracks by vm.blacklistedTracks.collectAsStateWithLifecycle()
    // Indexa as fotos de artista uma vez (IO) e converte .url antigos em .jpg
    LaunchedEffect(allFilesMode, librarySettings.artistAutoFetchMode) {
        withContext(Dispatchers.IO) {
            ArtistMetaStore.rebuildPhotoIndex()
            if (com.tolete.player.data.ArtistImageResolver.isAutomaticLookupAllowed()) {
                ArtistMetaStore.migrateLegacyUrlFiles()
            }
        }
    }
    val autoFetchLyrics by vm.autoFetchLyrics.collectAsStateWithLifecycle()
    val autoLyricsSaveTarget by vm.autoLyricsSaveTarget.collectAsStateWithLifecycle()
    val preferNeteaseRomanization by vm.preferNeteaseRomanization.collectAsStateWithLifecycle()
    val lyricsPopupEnabled by vm.lyricsPopupEnabled.collectAsStateWithLifecycle()
    val lyricsTypeOrder by vm.lyricsTypeOrder.collectAsStateWithLifecycle()
    val lyricsSourceOrder by vm.lyricsSourceOrder.collectAsStateWithLifecycle()
    val shuffleType by vm.shuffleType.collectAsStateWithLifecycle()
    val fadeMs by vm.fadeMs.collectAsStateWithLifecycle()
    val crossfadeMs by vm.crossfadeMs.collectAsStateWithLifecycle()
    val seekBarStyle by vm.seekBarStyle.collectAsStateWithLifecycle()
    val seekBarWaveformTheme by vm.seekBarWaveformTheme.collectAsStateWithLifecycle()
    val liveWaveformEnabled by vm.liveWaveformEnabled.collectAsStateWithLifecycle()
    val liveWaveformFps by vm.liveWaveformFps.collectAsStateWithLifecycle()
    val immersiveNowPlaying by vm.immersiveNowPlaying.collectAsStateWithLifecycle()
    val audioOutput by vm.audioOutput.collectAsStateWithLifecycle()
    val glassQuality by vm.glassQuality.collectAsStateWithLifecycle()
    val menuVisualStyle by vm.menuVisualStyle.collectAsStateWithLifecycle()
    val bitPerfect by vm.bitPerfect.collectAsStateWithLifecycle()
    val playCountThreshold by vm.playCountThreshold.collectAsStateWithLifecycle()
    val playCountMinutes by vm.playCountMinutes.collectAsStateWithLifecycle()
    val lastFmUsername by vm.lastFmUsername.collectAsStateWithLifecycle()
    val lastFmSyncMessage by vm.lastFmSyncMessage.collectAsStateWithLifecycle()
    val libraryRootPath by vm.libraryRootPath.collectAsStateWithLifecycle()
    val organizeStatus by vm.organizeStatus.collectAsStateWithLifecycle()
    val milkPresets by vm.milkPresets.collectAsStateWithLifecycle()
    val rootContext = LocalContext.current
    val milkIntervalSec by vm.milkIntervalSec.collectAsStateWithLifecycle()
    val milkSwitchMode by vm.milkSwitchMode.collectAsStateWithLifecycle()
    val milkPresetOrder by vm.milkPresetOrder.collectAsStateWithLifecycle()
    val milkFavoritesOnly by vm.milkFavoritesOnly.collectAsStateWithLifecycle()

    val lyricsFontSize by vm.lyricsFontSize.collectAsStateWithLifecycle()
    val lyricsPrimaryColor by vm.lyricsPrimaryColor.collectAsStateWithLifecycle()
    val lyricsSecondaryColor by vm.lyricsSecondaryColor.collectAsStateWithLifecycle()
    val lyricsCoverDynamic by vm.lyricsCoverDynamic.collectAsStateWithLifecycle()
    val lyricsBorderColor by vm.lyricsBorderColor.collectAsStateWithLifecycle()
    val lyricsBorderWidth by vm.lyricsBorderWidth.collectAsStateWithLifecycle()
    val lyricsBackingBorderColor by vm.lyricsBackingBorderColor.collectAsStateWithLifecycle()
    val lyricsBackingBorderWidth by vm.lyricsBackingBorderWidth.collectAsStateWithLifecycle()
    val lyricsTranslationBorderColor by vm.lyricsTranslationBorderColor.collectAsStateWithLifecycle()
    val lyricsTranslationBorderWidth by vm.lyricsTranslationBorderWidth.collectAsStateWithLifecycle()
    val lyricsTranslationColor by vm.lyricsTranslationColor.collectAsStateWithLifecycle()
    val lyricsBackingColor by vm.lyricsBackingColor.collectAsStateWithLifecycle()
    val lyricsBackingSecondaryColor by vm.lyricsBackingSecondaryColor.collectAsStateWithLifecycle()
    val splashEnabled by vm.splashEnabled.collectAsStateWithLifecycle()
    val splashSoundEnabled by vm.splashSoundEnabled.collectAsStateWithLifecycle()
    val floatingIconsEnabled by vm.floatingIconsEnabled.collectAsStateWithLifecycle()
    val photoThemePath by vm.photoThemePath.collectAsStateWithLifecycle()
    val photoThemeBlur by vm.photoThemeBlur.collectAsStateWithLifecycle()
    val dynamicAlbumBlur by vm.dynamicAlbumBlur.collectAsStateWithLifecycle()
    val alphabetScrollerStyle by vm.alphabetScrollerStyle.collectAsStateWithLifecycle()
    val waveformTheme by vm.waveformTheme.collectAsStateWithLifecycle()
    val homeButtonFontPath by vm.homeButtonFontPath.collectAsStateWithLifecycle()
    val homeButtonColor by vm.homeButtonColor.collectAsStateWithLifecycle()
    val shareFontPath by vm.shareFontPath.collectAsStateWithLifecycle()
    val shareTextColor by vm.shareTextColor.collectAsStateWithLifecycle()
    val shareBgColor by vm.shareBgColor.collectAsStateWithLifecycle()
    val shareBrandColor by vm.shareBrandColor.collectAsStateWithLifecycle()
    val groupSort by vm.groupSort.collectAsStateWithLifecycle()
    val groupOrder by vm.groupOrder.collectAsStateWithLifecycle()
    val trackSort by vm.trackSort.collectAsStateWithLifecycle()
    val trackOrder by vm.trackOrder.collectAsStateWithLifecycle()

    val dynamicDefaultArgb by vm.dynamicDefaultColor.collectAsStateWithLifecycle()
    val dynamicFloatArgb by vm.dynamicFloatColors.collectAsStateWithLifecycle()
    val appColors = rememberAppColors(
        themeId, nowPlaying?.artPath, isPlaying || themeRetainTrackColors,
        dynamicDefaultArgb, dynamicFloatArgb
    )
    val photoThemeScope = rememberCoroutineScope()
    val photoThemePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        photoThemeScope.launch {
            val saved = withContext(Dispatchers.IO) {
                try {
                    val dir = File(rootContext.filesDir, "theme_photos").also { it.mkdirs() }
                    val dest = File(dir, "photo_theme.jpg")
                    rootContext.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (dest.exists() && dest.length() > 0L) dest.absolutePath else null
                } catch (_: Exception) {
                    null
                }
            }
            if (saved != null) {
                vm.setPhotoThemePath(saved)
                android.widget.Toast.makeText(rootContext, "Foto do tema salva", android.widget.Toast.LENGTH_SHORT).show()
            } else {
                android.widget.Toast.makeText(rootContext, "Falha ao salvar a foto", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
    val layoutScale = rememberLayoutScale()

    val uiFontFamily = remember(uiFontPath) {
        BuiltInFonts.resolveFamily(uiFontPath)
    }

    var showNowPlaying by rememberSaveable { mutableStateOf(false) }

    // Animação de capas flutuando ao iniciar reprodução aleatória (embaralhar e tocar todas)
    var shuffleFlyCovers by remember { mutableStateOf<List<String?>>(emptyList()) }
    var showShuffleFlyAnim by remember { mutableStateOf(false) }
    // 0 = Now Playing totalmente abaixo da tela, 1 = no lugar. Lido só dentro de graphicsLayer
    // (não recompõe o app inteiro a cada frame).
    val shuffleLift = remember { androidx.compose.runtime.mutableFloatStateOf(1f) }

    // Pilha simples para o botão voltar do sistema restaurar a tela anterior
    // (ex.: NowPlaying → Artista → voltar restaura NowPlaying)
    var returnToNowPlaying by remember { mutableStateOf(false) }
    var previousFilter by remember { mutableStateOf<MusicViewModel.Filter?>(null) }
    var showFileManager by remember { mutableStateOf(false) }
    var fileManagerMode by remember { mutableStateOf(FileManagerMode.BROWSE) }
    var fileManagerInitialPath by remember { mutableStateOf<String?>(null) }
    var fileManagerFolderCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }
    var artistsShowComposers by remember { mutableStateOf(false) }
    var pendingOrganizeAction by remember { mutableStateOf<String?>(null) } // "rename" | "move"
    var showOrganizeRenameDialog by remember { mutableStateOf(false) }
    var organizeRenameFolder by remember { mutableStateOf<String?>(null) }
    var settingsPage by rememberSaveable { mutableStateOf(SettingsPage.NONE) }
    var showHelp by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val prefs = rootContext.getSharedPreferences("tolete", android.content.Context.MODE_PRIVATE)
        if (!prefs.getBoolean("help_onboarding_done", false)) {
            showHelp = true
        }
    }

    // Multi-seleção / add-to-playlist state
    var selectedTrackIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showSelectionActions by remember { mutableStateOf(false) }
    var selectionInfoTrack by remember { mutableStateOf<Track?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var lyricsEditTrack by remember { mutableStateOf<Track?>(null) }
    var lyricsEditTarget by remember { mutableStateOf(LyricsEmbedder.Target.EMBEDDED) }
    var lyricsEditFromTtml by remember { mutableStateOf(false) }
    /** Track pendente do diálogo "abrir .lrc ou tags embutidas". */
    var lyricsSourcePickTrack by remember { mutableStateOf<Track?>(null) }
    var openLyricsSearchRequested by remember { mutableStateOf(false) }
    var showManageMilkPresets by remember { mutableStateOf(false) }
    var tagEditTrack by remember { mutableStateOf<Track?>(null) }
    var showBatchTagEdit by remember { mutableStateOf(false) }
    var batchTagTracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var showBatchRename by remember { mutableStateOf(false) }
    var batchRenameTracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var showAddToPlaylist by remember { mutableStateOf(false) }
    var addToPlaylistTracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var createPlaylistInitialTrack by remember { mutableStateOf<Track?>(null) }
    var createPlaylistInitialTracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    val selectionMode = selectedTrackIds.isNotEmpty()

    fun playShuffledWithFlyAnim(list: List<Track>) {
        if (list.isEmpty()) return
        val shuffled = list.shuffled()
        val covers = shuffled.map { it.artPath }
            .filter { !it.isNullOrBlank() }
            .distinct()
            .take(48)
        if (covers.isNotEmpty()) {
            shuffleLift.floatValue = 0f
            shuffleFlyCovers = covers
            showShuffleFlyAnim = true
            // O Now Playing já sobe junto com as capas (ver ShuffleFlyCoversOverlay)
            showNowPlaying = true
        }
        vm.playTracks(shuffled, 0)
        if (covers.isEmpty()) showNowPlaying = true
    }

    var showLibraryGames by remember { mutableStateOf(false) }
    var showLastFm by remember { mutableStateOf(false) }
    var showLastFmTrackInfoInNowPlaying by remember { mutableStateOf(false) }
    var showRetrospectiveChoice by remember { mutableStateOf(false) }
    LaunchedEffect(openLastFmDashboard) {
        if (openLastFmDashboard) {
            showLastFm = true
            onOpenLastFmDashboardConsumed()
        }
    }
    LaunchedEffect(openRetrospectiveChoice) {
        if (openRetrospectiveChoice) {
            showRetrospectiveChoice = true
            onRetrospectiveChoiceConsumed()
        }
    }
    LaunchedEffect(openNowPlaying, openNowPlayingLastFmInfo, nowPlaying?.id, openNowPlayingTrackId) {
        val currentTrackId = nowPlaying?.id
        if ((openNowPlaying || openNowPlayingLastFmInfo) && currentTrackId != null &&
            (openNowPlayingTrackId == null || currentTrackId == openNowPlayingTrackId)
        ) {
            showNowPlaying = true
            if (openNowPlayingLastFmInfo) {
                showLastFmTrackInfoInNowPlaying = true
                onOpenNowPlayingLastFmInfoConsumed()
            }
            onOpenNowPlayingConsumed()
        }
    }
    val backdrop = rememberGraphicsLayer()
    val scrollerHost = remember { ScrollerOverlayHost() }
    var backdropOrigin by remember { mutableStateOf(Offset.Zero) }
    // Horizontal: mini player e navegação ficam lado a lado, então reservam bem menos altura.
    val isLandscapeChrome = layoutScale.widthDp > layoutScale.heightDp
    val bottomPadding = when {
        isLandscapeChrome -> 92.dp
        nowPlaying != null -> 190.dp
        else -> 110.dp
    }
    var navBarVisible by remember { mutableStateOf(true) }
    val navBarOffsetY by animateDpAsState(
        targetValue = if (navBarVisible) 0.dp else 140.dp,
        animationSpec = tween(280),
        label = "navBar"
    )
    val navScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // Scroll para cima (conteúdo sobe) → esconde; para baixo → mostra
                if (available.y < -6f) navBarVisible = false
                else if (available.y > 6f) navBarVisible = true
                return Offset.Zero
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                // Se ainda sobra scroll para baixo no pós (chegou no topo), mostra a barra
                if (available.y > 0f) navBarVisible = true
                return Offset.Zero
            }
        }
    }
    // Na aba Início o conteúdo não rola o suficiente; garante barra visível
    LaunchedEffect(tab, filter) {
        if (tab == MusicViewModel.Tab.HOME && filter == null) {
            navBarVisible = true
        }
    }
    // Deslizar o índice alfabético esconde a barra de navegação; ela volta ao soltar.
    LaunchedEffect(IndexScrollerDrag.active) {
        if (IndexScrollerDrag.active) {
            navBarVisible = false
        } else {
            // Pequena pausa: evita a barra "piscar" entre dois arrastos seguidos
            delay(650)
            navBarVisible = true
        }
    }

    BackHandler(enabled = selectionMode && !showNowPlaying) { selectedTrackIds = emptySet() }
    BackHandler(enabled = isSearching && !showNowPlaying) { vm.closeSearch() }
    BackHandler(enabled = filter != null && !isSearching && !showNowPlaying) {
        val prev = previousFilter
        if (prev != null) {
            previousFilter = null
            when (prev.tab) {
                MusicViewModel.Tab.ARTISTS -> vm.openArtist(prev.key)
                MusicViewModel.Tab.ALBUMS -> vm.openAlbum(prev.key)
                MusicViewModel.Tab.PLAYLISTS -> vm.openPlaylist(prev.key)
                else -> {
                    vm.clearFilter()
                    if (prev.tab != null) vm.setTab(prev.tab)
                }
            }
        } else if (returnToNowPlaying) {
            returnToNowPlaying = false
            vm.clearFilter()
            showNowPlaying = true
        } else {
            vm.clearFilter()
        }
    }
    BackHandler(enabled = settingsPage != SettingsPage.NONE && !showNowPlaying) {
        settingsPage = when (settingsPage) {
            SettingsPage.FOLDERS -> SettingsPage.LIBRARY
                            SettingsPage.ORGANIZE -> SettingsPage.LIBRARY
            SettingsPage.LYRICS_VIEWER -> SettingsPage.APPEARANCE
            SettingsPage.LIBRARY, SettingsPage.ORGANIZE, SettingsPage.APPEARANCE, SettingsPage.ABOUT, SettingsPage.PLAYER, SettingsPage.BACKUP, SettingsPage.ADVANCED, SettingsPage.VISUALIZER, SettingsPage.SCROBBLE, SettingsPage.LYRICS_CONTRIBUTIONS -> SettingsPage.MENU
            SettingsPage.CHANGELOG -> SettingsPage.ABOUT
            SettingsPage.LYRICS_VIEWER -> SettingsPage.APPEARANCE
            else -> SettingsPage.NONE
        }
    }
    BackHandler(enabled = tagEditTrack != null && !showNowPlaying) { tagEditTrack = null }
    BackHandler(enabled = lyricsEditTrack != null && !showNowPlaying) { lyricsEditTrack = null }
    BackHandler(enabled = showHelp && !showNowPlaying) { showHelp = false }
    BackHandler(enabled = showFileManager && !showNowPlaying) { showFileManager = false }
    // Prioridade máxima: minimizar Now Playing antes de qualquer tela por baixo
    BackHandler(enabled = showNowPlaying) { showNowPlaying = false }
    // O popup de letras aparece dentro do app, menos na tela Tocando agora (que já mostra a letra).
    val nowPlayingOnScreen = showNowPlaying && nowPlaying != null
    DisposableEffect(nowPlayingOnScreen) {
        com.tolete.player.LyricsPopupOverlay.nowPlayingOpen = nowPlayingOnScreen
        onDispose { com.tolete.player.LyricsPopupOverlay.nowPlayingOpen = false }
    }
    BackHandler(enabled = showLastFm && !showNowPlaying) { showLastFm = false }

    fun openAddToPlaylist(tracks: List<Track>) {
        addToPlaylistTracks = tracks
        showAddToPlaylist = true
    }

    // Menus e diálogos leem o tema atual (ou a cor da capa no modo dinâmico) daqui.
    SideEffect { LiveThemeHolder.colors = appColors }
    CompositionLocalProvider(
        LocalUiFontFamily provides uiFontFamily,
        LocalAppColors provides appColors,
        LocalPm provides skinSettingsColors,
        LocalSettingsPmEnabled provides (isPm || isNewtonApple || isNyxT || isIpod),
        LocalMenuVisualStyle provides menuVisualStyle,
        LocalGlassBackdrop provides backdrop,
        LocalGlassBackdropOrigin provides backdropOrigin,
        LocalScrollerHost provides scrollerHost,
        LocalFirstLetterOrder provides librarySettings.firstLetterOrder,
        LocalArticlesSignature provides (
            if (librarySettings.ignoreArticles) librarySettings.ignoredArticles else ""
        ),
        LocalArtistSortDefaults provides (
            librarySettings.artistAlbumSortDefault to librarySettings.artistTrackSortDefault
        ),
        LocalAlphabetScrollerStyle provides alphabetScrollerStyle,
        LocalWaveformTheme provides waveformTheme
    ) {
    val uiTypography = remember(uiFontFamily) {
        if (uiFontFamily != null) {
            val base = Typography()
            Typography(
                displayLarge = base.displayLarge.copy(fontFamily = uiFontFamily),
                displayMedium = base.displayMedium.copy(fontFamily = uiFontFamily),
                displaySmall = base.displaySmall.copy(fontFamily = uiFontFamily),
                headlineLarge = base.headlineLarge.copy(fontFamily = uiFontFamily),
                headlineMedium = base.headlineMedium.copy(fontFamily = uiFontFamily),
                headlineSmall = base.headlineSmall.copy(fontFamily = uiFontFamily),
                titleLarge = base.titleLarge.copy(fontFamily = uiFontFamily),
                titleMedium = base.titleMedium.copy(fontFamily = uiFontFamily),
                titleSmall = base.titleSmall.copy(fontFamily = uiFontFamily),
                bodyLarge = base.bodyLarge.copy(fontFamily = uiFontFamily),
                bodyMedium = base.bodyMedium.copy(fontFamily = uiFontFamily),
                bodySmall = base.bodySmall.copy(fontFamily = uiFontFamily),
                labelLarge = base.labelLarge.copy(fontFamily = uiFontFamily),
                labelMedium = base.labelMedium.copy(fontFamily = uiFontFamily),
                labelSmall = base.labelSmall.copy(fontFamily = uiFontFamily),
            )
        } else Typography()
    }
    val pmMaterialScheme = if (pmLight) {
        lightColorScheme(
            primary = pmColors.accent,
            onPrimary = Color(0xFF2A160F),
            secondary = pmColors.accent,
            onSecondary = Color(0xFF2A160F),
            background = pmColors.bg,
            onBackground = pmColors.text,
            surface = pmColors.card,
            onSurface = pmColors.text,
            surfaceVariant = pmColors.chip,
            onSurfaceVariant = pmColors.subtext,
            outline = pmColors.divider
        )
    } else {
        darkColorScheme(
            primary = pmColors.accent,
            onPrimary = Color(0xFF2A160F),
            secondary = pmColors.accent,
            onSecondary = Color(0xFF2A160F),
            background = pmColors.bg,
            onBackground = pmColors.text,
            surface = pmColors.card,
            onSurface = pmColors.text,
            surfaceVariant = pmColors.chip,
            onSurfaceVariant = pmColors.subtext,
            outline = pmColors.divider
        )
    }
    val newtonMaterialScheme = darkColorScheme(
        primary = Color(0xFFFA2D48),
        onPrimary = Color.White,
        secondary = Color(0xFFFF6B7D),
        onSecondary = Color(0xFF1C0B0E),
        background = Color(0xFF09090B),
        onBackground = Color(0xFFF5F5F7),
        surface = Color(0xFF1C1C1E),
        onSurface = Color(0xFFF5F5F7),
        surfaceVariant = Color(0xFF2C2C2E),
        onSurfaceVariant = Color(0xFFA1A1A6),
        outline = Color(0xFF48484A)
    )
    MaterialTheme(
        colorScheme = when {
            isPm -> pmMaterialScheme
            isNewtonApple -> newtonMaterialScheme
            isNyxT && nyxTLight -> lightColorScheme(
                primary = Color(0xFF4553F0), onPrimary = Color.White,
                secondary = Color(0xFF4553F0), background = Color(0xFFFFFFFF),
                onBackground = Color(0xFF2A3158), surface = Color.White, onSurface = Color(0xFF2A3158),
                surfaceVariant = Color(0xFFEEF0FF), onSurfaceVariant = Color(0xFF8D93B8)
            )
            isNyxT -> darkColorScheme(
                primary = Color(0xFF7C86FF), onPrimary = Color(0xFF0E1020),
                secondary = Color(0xFF7C86FF), background = Color(0xFF0E1020),
                onBackground = Color(0xFFEEF0FF), surface = Color(0xFF171A30), onSurface = Color(0xFFEEF0FF),
                surfaceVariant = Color(0xFF22264A), onSurfaceVariant = Color(0xFF9AA1CC)
            )
            isIpod && !ipodBlack -> lightColorScheme(
                primary = skinSettingsColors.accent, onPrimary = Color.White,
                secondary = skinSettingsColors.accent, background = Color(0xFFF2F2F5),
                onBackground = Color(0xFF1C1C1E), surface = Color.White, onSurface = Color(0xFF1C1C1E),
                surfaceVariant = Color(0xFFE5E5EA), onSurfaceVariant = Color(0xFF6E6E73)
            )
            isIpod -> darkColorScheme(
                primary = skinSettingsColors.accent, onPrimary = Color.White,
                secondary = skinSettingsColors.accent, background = skinSettingsColors.bg,
                onBackground = skinSettingsColors.text, surface = skinSettingsColors.card, onSurface = skinSettingsColors.text,
                surfaceVariant = skinSettingsColors.chip, onSurfaceVariant = skinSettingsColors.subtext
            )
            else -> lightColorScheme(
                primary = Color(0xFF009889),
                secondary = Color(0xFF009889),
                tertiary = Color(0xFF009889)
            )
        },
        typography = uiTypography
    ) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Transparent,
        contentColor = when {
            isPm -> pmColors.text
            isNyxT && nyxTLight -> Color(0xFF2A3158)
            isIpod && !ipodBlack -> Color(0xFF1C1C1E)
            else -> Color.White
        }
    ) {
        Box(Modifier.fillMaxSize()) {
            // Telas totalmente cobertas deixam de ser desenhadas.
            val npCovers = rememberSettled(
                showNowPlaying && nowPlaying != null && !showShuffleFlyAnim && !(isIpod && !ipodClassicNowPlaying)
            )
            val lyricsCovers = rememberSettled(lyricsEditTrack != null)
            val tagCovers = rememberSettled(tagEditTrack != null)
            val settingsCovers = rememberSettled(settingsPage != SettingsPage.NONE)
            val lastFmCovers = rememberSettled(showLastFm)
            val tagLayerCovered = lyricsCovers || npCovers
            val settingsLayerCovered = tagCovers || tagLayerCovered
            val lastFmLayerCovered = settingsCovers || settingsLayerCovered
            val mainCovered = lastFmCovers || lastFmLayerCovered

            // Fundo global (tema PHOTO): cobre listas, filtros, settings e overlays
            val globalBlurPath = when {
                themeId != MusicViewModel.AppThemeId.PHOTO -> null
                (isPlaying || themeRetainTrackColors) &&
                    dynamicAlbumBlur &&
                    !nowPlaying?.artPath.isNullOrBlank() -> nowPlaying?.artPath
                !photoThemePath.isNullOrBlank() -> photoThemePath
                (isPlaying || themeRetainTrackColors) &&
                    !nowPlaying?.artPath.isNullOrBlank() -> nowPlaying?.artPath
                else -> null
            }
            if (globalBlurPath != null) {
                val blurDp = (8f + photoThemeBlur * 32f).dp
                AsyncImage(
                    model = File(globalBlurPath),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent { if (!mainCovered) drawContent() }
                        .blur(blurDp, BlurredEdgeTreatment.Unbounded)
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f + photoThemeBlur * 0.12f))
                )
            }

            CoverableLayer(mainCovered) {
            // ---------- Conteúdo ----------
            Box(
                Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { backdropOrigin = it.positionOnScreen() }
                    .drawWithContent {
                        if (GlassConfig.quality == GlassQuality.LIGHT) {
                            // Modo leve: o vidro não lê o fundo, então nem gravamos a camada
                            drawContent()
                        } else {
                            backdrop.record { this@drawWithContent.drawContent() }
                            drawLayer(backdrop)
                        }
                    }
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .nestedScroll(navScrollConnection)
                ) {
                    // No tema PHOTO o fundo é a foto global; gradiente só nos outros temas
                    if (themeId != MusicViewModel.AppThemeId.PHOTO) {
                        FloatingGradientBackground(appColors, Modifier.matchParentSize())
                    }
                    if (floatingIconsEnabled && !isPm) {
                        if (isSearching) {
                            FloatingIconsBackground(kind = "search")
                        } else {
                            val floatTab = when {
                                filter?.tab == MusicViewModel.Tab.ARTISTS -> "artistas"
                                filter?.tab == MusicViewModel.Tab.ALBUMS -> "albuns"
                                tab == MusicViewModel.Tab.HOME -> "inicio"
                                tab == MusicViewModel.Tab.ALL -> "musicas"
                                tab == MusicViewModel.Tab.ARTISTS -> "artistas"
                                tab == MusicViewModel.Tab.ALBUMS -> "albuns"
                                tab == MusicViewModel.Tab.GENRES -> "generos"
                                else -> null
                            }
                            if (floatTab != null) {
                                FloatingIconsBackground(kind = floatTab)
                            }
                        }
                    }
                    if (appSkin == MusicViewModel.AppSkin.CLASSIC) Column(Modifier.fillMaxSize().statusBarsPadding()) {
                        if (isSearching) {
                            SearchHeader(
                                query = searchQuery,
                                onQueryChange = vm::setSearchQuery,
                                onClose = vm::closeSearch
                            )
                        } else {
                            Header(
                                title = when {
                                    filter != null && filter!!.tab == MusicViewModel.Tab.PLAYLISTS ->
                                        playlists.firstOrNull { it.id == filter!!.key }?.name ?: filter!!.key
                                    filter != null && filter!!.tab == MusicViewModel.Tab.ALBUMS &&
                                        filter!!.key.startsWith("album-key::") ->
                                        albums.firstOrNull { it.key == filter!!.key.removePrefix("album-key::") }?.name
                                            ?: visible.firstOrNull()?.album.orEmpty()
                                    filter != null -> filter!!.key.removePrefix("composer::")
                                    else -> tabTitle(tab)
                                },
                                showBack = filter != null,
                                onBack = {
                                    val prev = previousFilter
                                    if (prev != null) {
                                        previousFilter = null
                                        when (prev.tab) {
                                            MusicViewModel.Tab.ARTISTS -> vm.openArtist(prev.key)
                                            MusicViewModel.Tab.ALBUMS -> vm.openAlbum(prev.key)
                                            MusicViewModel.Tab.PLAYLISTS -> vm.openPlaylist(prev.key)
                                            else -> {
                                                vm.clearFilter()
                                                if (prev.tab != null) vm.setTab(prev.tab)
                                            }
                                        }
                                    } else if (returnToNowPlaying) {
                                        returnToNowPlaying = false
                                        vm.clearFilter()
                                        showNowPlaying = true
                                    } else {
                                        vm.clearFilter()
                                    }
                                },
                                onOpenSearch = vm::openSearch,
                                onOpenHelp = { showHelp = true },
                                onOpenSettings = { settingsPage = SettingsPage.MENU },
                                onPlayAllShuffled = if (filter == null && !isSearching) {
                                    { playShuffledWithFlyAnim(tracks) }
                                } else null,
                                onOpenFileManager = if (filter == null && !isSearching) {
                                    {
                                        fileManagerMode = FileManagerMode.BROWSE
                                        fileManagerInitialPath = null
                                        fileManagerFolderCallback = null
                                        showFileManager = true
                                    }
                                } else null
                            )
                        }

                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .pointerInput(tab, filter, isSearching, selectionMode) {
                                    if (selectionMode || isSearching || filter != null) return@pointerInput
                                    val tabs = listOf(
                                        MusicViewModel.Tab.HOME,
                                        MusicViewModel.Tab.ALL,
                                        MusicViewModel.Tab.ARTISTS,
                                        MusicViewModel.Tab.ALBUMS,
                                        MusicViewModel.Tab.GENRES
                                    )
                                    var totalDrag = 0f
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            val threshold = 80f
                                            val idx = tabs.indexOf(tab)
                                            if (totalDrag < -threshold && idx < tabs.lastIndex) {
                                                vm.setTab(tabs[idx + 1])
                                            } else if (totalDrag > threshold && idx > 0) {
                                                vm.setTab(tabs[idx - 1])
                                            }
                                            totalDrag = 0f
                                        },
                                        onHorizontalDrag = { _, dragAmount ->
                                            totalDrag += dragAmount
                                        }
                                    )
                                }
                        ) {
                            val contentKey = when {
                                isSearching -> "search"
                                isScanning && tracks.isEmpty() -> "scanning"
                                tracks.isEmpty() -> "empty"
                                filter != null -> "filter:${filter!!.tab}:${filter!!.key}"
                                else -> "tab:${tab.name}"
                            }
                            val tabOrder = listOf(
                                MusicViewModel.Tab.HOME,
                                MusicViewModel.Tab.ALL,
                                MusicViewModel.Tab.ARTISTS,
                                MusicViewModel.Tab.ALBUMS,
                                MusicViewModel.Tab.GENRES
                            )
                            AnimatedContent(
                                targetState = contentKey,
                                transitionSpec = {
                                    val initialTab = initialState.removePrefix("tab:").let { name ->
                                        tabOrder.firstOrNull { it.name == name }
                                    }
                                    val targetTab = targetState.removePrefix("tab:").let { name ->
                                        tabOrder.firstOrNull { it.name == name }
                                    }
                                    val bothTabs = initialTab != null && targetTab != null
                                    val forward = when {
                                        bothTabs -> tabOrder.indexOf(targetTab) >= tabOrder.indexOf(initialTab)
                                        targetState.startsWith("filter:") && !initialState.startsWith("filter:") -> true
                                        initialState.startsWith("filter:") && !targetState.startsWith("filter:") -> false
                                        targetState == "search" -> true
                                        initialState == "search" -> false
                                        else -> true
                                    }
                                    if (bothTabs || targetState.startsWith("filter:") || initialState.startsWith("filter:")) {
                                        // Animação de "scroll" horizontal entre abas/páginas
                                        if (forward) {
                                            (slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(200))) togetherWith
                                                (slideOutHorizontally(tween(340, easing = FastOutSlowInEasing)) { -it } + fadeOut(tween(180)))
                                        } else {
                                            (slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { -it } + fadeIn(tween(200))) togetherWith
                                                (slideOutHorizontally(tween(340, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(180)))
                                        }
                                    } else {
                                        (fadeIn(tween(250)) + slideInVertically(tween(280)) { it / 8 }) togetherWith
                                            (fadeOut(tween(180)) + slideOutVertically(tween(200)) { -it / 8 })
                                    }.using(SizeTransform(clip = false))
                                },
                                label = "mainContent"
                            ) { key ->
                            when {
                                key == "search" || isSearching -> androidx.compose.animation.AnimatedContent(
                                    targetState = searchPending && searchQuery.isNotBlank(),
                                    modifier = Modifier.fillMaxSize(),
                                    transitionSpec = {
                                        if (!targetState) {
                                            (slideInHorizontally(tween(360, easing = FastOutSlowInEasing)) { -it } + fadeIn(tween(220))) togetherWith
                                                fadeOut(tween(140))
                                        } else {
                                            fadeIn(tween(120)) togetherWith
                                                (slideOutHorizontally(tween(140)) { -it } + fadeOut(tween(120)))
                                        }
                                    },
                                    label = "searchResults"
                                ) { pending ->
                                    if (pending) {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Text("Pesquisando…", color = Color.White.copy(0.6f))
                                        }
                                    } else {
                                        SearchResultsPanel(
                                            tracks = searchResults,
                                            artists = searchArtists,
                                            albums = searchAlbums,
                                            genres = searchGenres,
                                            query = searchQuery,
                                            searchPending = false,
                                            searchHistory = searchHistory,
                                            onHistorySelect = vm::setSearchQuery,
                                            onClearHistory = vm::clearSearchHistory,
                                            onRemoveHistoryItem = vm::removeSearchHistoryItem,
                                            nowPlayingId = nowPlaying?.id,
                                            bottomPadding = bottomPadding,
                                            selectedIds = selectedTrackIds,
                                            selectionMode = selectionMode,
                                            staggerMs = searchStaggerMs,
                                            onTrackClick = { index, track ->
                                                if (selectionMode) {
                                                    selectedTrackIds = if (track.id in selectedTrackIds)
                                                        selectedTrackIds - track.id else selectedTrackIds + track.id
                                                } else {
                                                    vm.commitSearchToHistory()
                                                    vm.playTracks(searchResults, index)
                                                }
                                            },
                                            onTrackLongClick = { track ->
                                                selectedTrackIds = selectedTrackIds + track.id
                                            },
                                            onOpenArtist = { name ->
                                                vm.commitSearchToHistory()
                                                vm.openArtist(name)
                                            },
                                            onOpenAlbum = { name ->
                                                vm.commitSearchToHistory()
                                                vm.openAlbum(name)
                                            },
                                            onOpenGenre = { name ->
                                                vm.commitSearchToHistory()
                                                vm.setTab(MusicViewModel.Tab.GENRES)
                                                vm.openGroup(name)
                                            }
                                        )
                                    }
                                }

                                isScanning && tracks.isEmpty() -> Column(
                                    Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator()
                                    Text("Lendo sua biblioteca… $scanCount", modifier = Modifier.padding(top = 16.dp))
                                }

                                tracks.isEmpty() -> Column(
                                    Modifier.fillMaxSize().padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        if (!allFilesMode) "Escolha como carregar sua biblioteca"
                                        else "Nenhuma música encontrada",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                    Text(
                                        when {
                                            allFilesMode -> "Nenhuma faixa encontrada no armazenamento."
                                            else -> "Permita o acesso amplo ao armazenamento ou escolha pastas específicas para carregar sua biblioteca."
                                        },
                                        modifier = Modifier.padding(vertical = 12.dp),
                                        color = Color.White.copy(alpha = 0.7f),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                    if (!allFilesMode) {
                                        Button(onClick = onRequestAllFilesPermission) {
                                            Text("Usar acesso a todos os arquivos")
                                        }
                                        TextButton(onClick = onPickFolder) {
                                            Text("Escolher pastas de música")
                                        }
                                    } else {
                                        Button(onClick = onRequestAllFilesPermission) {
                                            Text("Verificar acesso e escanear")
                                        }
                                    }
                                }

                                filter != null && filter!!.tab == MusicViewModel.Tab.ARTISTS -> {
                                    val artistName = filter!!.key.removePrefix("composer::")
                                    val artistTracks = visible
                                    val albumMap = remember(artistTracks) {
                                        artistTracks
                                            .groupBy { it.album.ifBlank { "Álbum desconhecido" } }
                                            .map { (name, ts) ->
                                                val art = ts.firstOrNull { !it.artPath.isNullOrBlank() }?.artPath
                                                val total = ts.sumOf { it.duration }
                                                val year = ts.mapNotNull { it.year }.maxOrNull()
                                                ArtistAlbumItem(name, ts.size, art, total, year)
                                            }
                                    }
                                    ArtistDetailScreen(
                                        artistName = artistName,
                                        trackCount = artistTracks.size,
                                        totalDurationMs = artistTracks.sumOf { it.duration },
                                        albums = albumMap,
                                        tracks = artistTracks,
                                        bottomPadding = bottomPadding,
                                        nowPlayingId = nowPlaying?.id,
                                        accent = appColors.accent,
                                        artistAutoFetchMode = librarySettings.artistAutoFetchMode,
                                        selectedIds = selectedTrackIds,
                                        selectionMode = selectionMode,
                                        onOpenAlbum = {
                                            previousFilter = filter
                                            returnToNowPlaying = false
                                            vm.openAlbum(it)
                                        },
                                        onPlayAll = { vm.playTracks(artistTracks, 0) },
                                        onShuffle = { playShuffledWithFlyAnim(artistTracks) },
                                        onShareZip = { TrackShareHelper.shareAudioZip(rootContext, it) },
                                        onPlayTracks = { list, index ->
                                            if (selectionMode) {
                                                val track = list.getOrNull(index)
                                                if (track != null) {
                                                    selectedTrackIds = if (track.id in selectedTrackIds)
                                                        selectedTrackIds - track.id else selectedTrackIds + track.id
                                                }
                                            } else {
                                                vm.playTracks(list, index)
                                            }
                                        },
                                        onTrackClick = { index, track ->
                                            if (selectionMode) {
                                                selectedTrackIds = if (track.id in selectedTrackIds)
                                                    selectedTrackIds - track.id else selectedTrackIds + track.id
                                            } else {
                                                vm.playTracks(artistTracks, index)
                                            }
                                        },
                                        onTrackLongClick = { track ->
                                            selectedTrackIds = selectedTrackIds + track.id
                                        },
                                        onRefreshTags = {
                                            vm.forceReloadArtist(artistName) {
                                                android.widget.Toast.makeText(
                                                    rootContext,
                                                    "Tags do artista atualizadas",
                                                    android.widget.Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    )
                                }

                                filter != null && filter!!.tab == MusicViewModel.Tab.ALBUMS -> {
                                    val albumName = if (filter!!.key.startsWith("album-key::")) {
                                        albums.firstOrNull {
                                            it.key == filter!!.key.removePrefix("album-key::")
                                        }?.name ?: visible.firstOrNull()?.album.orEmpty()
                                    } else {
                                        filter!!.key
                                    }
                                    val albumTracks = visible
                                    val art = albumTracks.firstOrNull { !it.artPath.isNullOrBlank() }?.artPath
                                    val artists = remember(albumTracks) {
                                        albumTracks
                                            .flatMap { vm.artistNamesOf(it) }
                                            .distinct()
                                    }
                                    AlbumDetailScreen(
                                        albumName = albumName,
                                        artPath = art,
                                        artists = artists,
                                        tracks = albumTracks,
                                        totalDurationMs = albumTracks.sumOf { it.duration },
                                        nowPlayingId = nowPlaying?.id,
                                        bottomPadding = bottomPadding,
                                        accent = appColors.accent,
                                        artistAutoFetchMode = librarySettings.artistAutoFetchMode,
                                        selectedIds = selectedTrackIds,
                                        selectionMode = selectionMode,
                                        onPlayAll = { vm.playTracks(albumTracks, 0) },
                                        onShuffle = { playShuffledWithFlyAnim(albumTracks) },
                                        onShareZip = { TrackShareHelper.shareAudioZip(rootContext, it) },
                                        onOpenArtist = { name ->
                                            previousFilter = filter
                                            returnToNowPlaying = false
                                            vm.openArtist(name)
                                        },
                                        onTrackClick = { index, track ->
                                            if (selectionMode) {
                                                selectedTrackIds = if (track.id in selectedTrackIds)
                                                    selectedTrackIds - track.id else selectedTrackIds + track.id
                                            } else {
                                                vm.playTracks(albumTracks, index)
                                            }
                                        },
                                        onTrackLongClick = { track ->
                                            selectedTrackIds = selectedTrackIds + track.id
                                        },
                                        onRefreshTags = {
                                            vm.forceReloadAlbum(albumName) {
                                                android.widget.Toast.makeText(
                                                    rootContext,
                                                    "Tags do álbum atualizadas",
                                                    android.widget.Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    )
                                }

                                filter != null && filter!!.tab == MusicViewModel.Tab.PLAYLISTS -> {
                                    val plId = filter!!.key
                                    val pl = playlists.firstOrNull { it.id == plId }
                                    PlaylistTracksScreen(
                                        playlist = pl,
                                        tracks = visible,
                                        nowPlayingId = nowPlaying?.id,
                                        bottomPadding = bottomPadding,
                                        accent = appColors.accent,
                                        selectedIds = selectedTrackIds,
                                        selectionMode = selectionMode,
                                        onPlayAll = { if (visible.isNotEmpty()) vm.playTracks(visible, 0) },
                                        onShuffle = { if (visible.isNotEmpty()) playShuffledWithFlyAnim(visible) },
                                        onTrackClick = { index, track ->
                                            if (selectionMode) {
                                                selectedTrackIds = if (track.id in selectedTrackIds)
                                                    selectedTrackIds - track.id else selectedTrackIds + track.id
                                            } else {
                                                vm.playTracks(visible, index)
                                            }
                                        },
                                        onTrackLongClick = { track ->
                                            selectedTrackIds = selectedTrackIds + track.id
                                        },
                                        onReorder = { ids -> vm.reorderPlaylistTracks(plId, ids) },
                                        onRemove = { trackId -> vm.removeFromPlaylist(plId, trackId) }
                                    )
                                }

                                filter != null || tab == MusicViewModel.Tab.ALL -> {
                                    val listTracks = if (filter == null && tab == MusicViewModel.Tab.ALL) {
                                        sortedAllTracks
                                    } else visible
                                    Column(Modifier.fillMaxSize()) {
                                        if (filter == null && tab == MusicViewModel.Tab.ALL) {
                                            Row(
                                                Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(Modifier.weight(1f)) {
                                                    SortBar(
                                                        isGroup = false,
                                                        groupSort = groupSort,
                                                        groupOrder = groupOrder,
                                                        trackSort = trackSort,
                                                        trackOrder = trackOrder,
                                                        onGroupSort = { s, o -> vm.setGroupSort(s, o) },
                                                        onTrackSort = { s, o -> vm.setTrackSort(s, o) }
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        val all = listTracks
                                                        if (all.isNotEmpty()) playShuffledWithFlyAnim(all)
                                                    }
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Shuffle,
                                                        contentDescription = "Embaralhar todas e tocar",
                                                        tint = appColors.accent
                                                    )
                                                }
                                            }
                                        }
                                        TrackList(
                                            tracks = listTracks,
                                            nowPlayingId = nowPlaying?.id,
                                            bottomPadding = bottomPadding,
                                            showTrackNumbers = filter != null && tab == MusicViewModel.Tab.ALBUMS,
                                            selectedIds = selectedTrackIds,
                                            selectionMode = selectionMode,
                                            onClick = { index, track ->
                                                if (selectionMode) {
                                                    selectedTrackIds = if (track.id in selectedTrackIds)
                                                        selectedTrackIds - track.id else selectedTrackIds + track.id
                                                } else {
                                                    vm.playTracks(listTracks, index)
                                                }
                                            },
                                            onLongClick = { track ->
                                                selectedTrackIds = selectedTrackIds + track.id
                                            }
                                        )
                                    }
                                }

                                tab == MusicViewModel.Tab.HOME -> {
                                    LysPlaceHome(
                                        mostPlayed = mostPlayed,
                                        history = history,
                                        favorites = favoriteTracks,
                                        playlists = playlists,
                                        bottomPadding = bottomPadding,
                                        onPlayTracks = { list, idx -> vm.playTracks(list, idx) },
                                        onOpenPlaylist = { vm.openPlaylist(it) },
                                        onOpenFavorites = { /* favoritas via filtro ou lista */ },
                                        onCreatePlaylist = {
                                            createPlaylistInitialTrack = null; createPlaylistInitialTracks = emptyList()
                                            newPlaylistName = ""
                                            showCreatePlaylist = true
                                        },
                                        onImportPlaylist = onImportM3u,
                                        onExportPlaylist = { pl ->
                                            vm.exportPlaylistM3u(pl.id)?.let { onExportM3u(pl.name, it) }
                                        },
                                        onDeletePlaylist = { pl -> vm.deletePlaylist(pl.id) },
                                        onReorderPlaylists = { ids -> vm.reorderPlaylists(ids) },
                                        playCountOf = vm::playCountOf,
                                        appColors = appColors,
                                        homeButtonFontPath = homeButtonFontPath,
                                        homeButtonColor = homeButtonColor,
                                        selectedIds = selectedTrackIds,
                                        selectionMode = selectionMode,
                                        onTrackClick = { list, index, track ->
                                            if (selectionMode) {
                                                selectedTrackIds = if (track.id in selectedTrackIds)
                                                    selectedTrackIds - track.id else selectedTrackIds + track.id
                                            } else {
                                                vm.playTracks(list, index)
                                            }
                                        },
                                        onTrackLongClick = { track ->
                                            selectedTrackIds = selectedTrackIds + track.id
                                        },
                                        mostPlayedRanked = { kind, filter -> vm.mostPlayedRanked(kind, filter) },
                                        historyInPeriod = { filter -> vm.historyInPeriod(filter) },
                                        onExportTopStats = { kind, filter, items ->
                                            TopStatsShareHelper.share(
                                                context = rootContext,
                                                kind = kind,
                                                period = filter.period,
                                                items = items,
                                                periodText = filter.label().takeIf { filter.isCustom }
                                            )
                                        },
                                        periodPlayCount = { filter -> vm.playCountTotal(filter) },
                                        availableYears = { vm.availableYears() },
                                        historyPlayDates = { filter -> vm.historyLastPlayed(filter) },
                                        onOpenLastFm = { showLastFm = true },
                                        onOpenGames = { showLibraryGames = true },
                                        nowPlayingOpen = showNowPlaying
                                    )
                                }

                                else -> {
                                    val groups = when (tab) {
                                        MusicViewModel.Tab.ARTISTS -> {
                                            // Memoizado: antes era refeito (ordenar + regex + busca de foto por
                                            // artista) a cada recomposição da tela inteira.
                                            val src = if (artistsShowComposers) composers else artists
                                            remember(src, artistsShowComposers, groupSort, groupOrder) {
                                                vm.sortedArtists(src).map { artist ->
                                                    val key = if (artistsShowComposers) "composer::${artist.name}" else artist.name
                                                    GroupItem(
                                                        artist.name, faixas(artist.trackCount), key, artist.artPath,
                                                        round = true,
                                                        photoName = artist.name
                                                    )
                                                }
                                            }
                                        }
                                        MusicViewModel.Tab.ALBUMS -> remember(albums, groupSort, groupOrder) {
                                            vm.sortedAlbums(albums).map {
                                                GroupItem(
                                                    it.name,
                                                    "${it.artist} · ${faixas(it.trackCount)}",
                                                    "album-key::${it.key}",
                                                    it.artPath
                                                )
                                            }
                                        }
                                        MusicViewModel.Tab.GENRES -> remember(genres, groupSort, groupOrder) {
                                            vm.sortedGenres(genres).map {
                                                GroupItem(it.name, faixas(it.trackCount), it.name, it.artPath)
                                            }
                                        }
                                        else -> emptyList()
                                    }
                                    Column(Modifier.fillMaxSize()) {
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(Modifier.weight(1f)) {
                                                SortBar(
                                                    isGroup = true,
                                                    groupSort = groupSort,
                                                    groupOrder = groupOrder,
                                                    trackSort = trackSort,
                                                    trackOrder = trackOrder,
                                                    onGroupSort = { s, o -> vm.setGroupSort(s, o) },
                                                    onTrackSort = { s, o -> vm.setTrackSort(s, o) },
                                                    compact = true
                                                )
                                            }
                                            if (tab == MusicViewModel.Tab.ARTISTS) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    listOf(false to "Artistas", true to "Compositores").forEach { (comp, label) ->
                                                        val sel = artistsShowComposers == comp
                                                        Text(
                                                            label,
                                                            color = if (sel) Color.Black else Color.White.copy(0.85f),
                                                            fontSize = 12.sp,
                                                            fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(20.dp))
                                                                .background(if (sel) appColors.accent else Color.White.copy(0.12f))
                                                                .clickable { artistsShowComposers = comp }
                                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        val onGroupClick = remember(vm) { { k: String -> vm.openGroup(k) } }
                                        GroupList(groups, bottomPadding, onClick = onGroupClick)
                                    }
                                }
                            }
                            } // AnimatedContent
                            if (isScanning && tracks.isNotEmpty()) {
                                LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter))
                            }
                        }
                    }
                    // ---------- Skin Play Música (substitui a interface clássica) ----------
                    if (isPm) {
                        PlayMusicShell(
                            vm = vm,
                            light = pmLight,
                            actions = PmActions(
                                onOpenNowPlaying = { showNowPlaying = true },
                                onOpenSettings = { settingsPage = SettingsPage.MENU },
                                onOpenFileManager = {
                                    fileManagerMode = FileManagerMode.BROWSE
                                    fileManagerInitialPath = null
                                    fileManagerFolderCallback = null
                                    showFileManager = true
                                },
                                onOpenHelp = { showHelp = true },
                                onAddToPlaylist = { list -> openAddToPlaylist(list) },
                                onEditTags = { t -> tagEditTrack = t }
                            )
                        )
                    }
                    if (isNewtonApple) {
                        NewtonAppleShell(
                            vm = vm,
                            actions = PmActions(
                                onOpenNowPlaying = { showNowPlaying = true },
                                onOpenSettings = { settingsPage = SettingsPage.MENU },
                                onOpenFileManager = {
                                    fileManagerMode = FileManagerMode.BROWSE
                                    fileManagerInitialPath = null
                                    fileManagerFolderCallback = null
                                    showFileManager = true
                                },
                                onOpenHelp = { showHelp = true },
                                onAddToPlaylist = { list -> openAddToPlaylist(list) },
                                onEditTags = { t -> tagEditTrack = t }
                            )
                        )
                    }
                    if (isIpod) {
                        IPodShell(
                            vm = vm,
                            actions = PmActions(
                                onOpenNowPlaying = { showNowPlaying = true },
                                onOpenSettings = { settingsPage = SettingsPage.MENU },
                                onOpenFileManager = {
                                    fileManagerMode = FileManagerMode.BROWSE
                                    fileManagerInitialPath = null
                                    fileManagerFolderCallback = null
                                    showFileManager = true
                                },
                                onOpenHelp = { showHelp = true },
                                onAddToPlaylist = { list -> openAddToPlaylist(list) },
                                onEditTags = { t -> tagEditTrack = t }
                            ),
                            openNowPlayingSignal = ipodNowPlayingSignal,
                            onOpenFullNowPlaying = {
                                ipodClassicNowPlaying = true
                                showNowPlaying = true
                            }
                        )
                    }
                    if (isNyxT) {
                        NyxTShell(
                            vm = vm,
                            light = nyxTLight,
                            actions = PmActions(
                                onOpenNowPlaying = { showNowPlaying = true },
                                onOpenSettings = { settingsPage = SettingsPage.MENU },
                                onOpenFileManager = {
                                    fileManagerMode = FileManagerMode.BROWSE
                                    fileManagerInitialPath = null
                                    fileManagerFolderCallback = null
                                    showFileManager = true
                                },
                                onOpenHelp = { showHelp = true },
                                onAddToPlaylist = { list -> openAddToPlaylist(list) },
                                onEditTags = { t -> tagEditTrack = t }
                            )
                        )
                    }
                }
            }

            // ---------- Índice alfabético (fora do conteúdo, para o vidro real) ----------
            ScrollerOverlay(scrollerHost, backdrop)

            // ---------- Barras de vidro flutuantes (só na skin clássica) ----------
            if (appSkin == MusicViewModel.AppSkin.CLASSIC) {
                val chromeModifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .offset(y = navBarOffsetY)
                val miniPlayerSlot: @Composable (Modifier) -> Unit = { m ->
                    nowPlaying?.let {
                        MiniPlayer(
                            track = it,
                            isPlaying = isPlaying,
                            backdrop = backdrop,
                            onClick = { showNowPlaying = true },
                            onPrevious = vm::previous,
                            onToggle = vm::togglePlayPause,
                            onNext = vm::next,
                            modifier = m
                        )
                    }
                }
                val navigationSlot: @Composable (Modifier) -> Unit = { m ->
                    LiquidGlassNavigation(
                        currentTab = tab,
                        onTabSelected = { t ->
                            previousFilter = null
                            returnToNowPlaying = false
                            vm.setTab(t)
                        },
                        backdrop = backdrop,
                        modifier = m
                    )
                }
                if (isLandscapeChrome) {
                    // Horizontal: mini player + navegação na mesma linha (economiza altura)
                    Row(
                        modifier = chromeModifier,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (nowPlaying != null) {
                            miniPlayerSlot(Modifier.weight(0.45f))
                            navigationSlot(Modifier.weight(0.55f))
                        } else {
                            navigationSlot(Modifier.weight(1f))
                        }
                    }
                } else {
                    Column(
                        modifier = chromeModifier,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        miniPlayerSlot(Modifier)
                        navigationSlot(Modifier)
                    }
                }
            }

            // ---------- Escolha de retrospectiva (notificação semanal/mensal/anual) ----------
            if (showRetrospectiveChoice) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { showRetrospectiveChoice = false },
                    title = {
                        Text(
                            when (retrospectivePeriod) {
                                "weekly" -> "Retrospectiva da semana"
                                "monthly" -> "Retrospectiva do mês"
                                "yearly" -> "Retrospectiva do ano"
                                else -> "Retrospectiva"
                            },
                            color = Color.White
                        )
                    },
                    text = {
                        Text(
                            "De onde você quer gerar a retrospectiva?",
                            color = Color.White.copy(0.8f)
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            showRetrospectiveChoice = false
                            showLastFm = true
                        }) { Text("Scrobbles") }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            showRetrospectiveChoice = false
                            // Abre o dashboard; a exportação local fica no fluxo de estatísticas da home
                            showLastFm = true
                        }) { Text("Histórico local") }
                    },
                    containerColor = Color(0xFF1A1A22)
                )
            }
            }

            // ---------- Dashboard do Last.fm ----------
            AnimatedVisibility(
                visible = showLastFm,
                enter = slideInHorizontally(tween(300)) { it } + fadeIn(tween(220)),
                exit = slideOutHorizontally(tween(260)) { it } + fadeOut(tween(180))
            ) {
CoverableLayer(lastFmLayerCovered) {
                LastFmDashboardScreen(
                    tracks = tracks,
                    appColors = appColors,
                    onBack = { showLastFm = false },
                    onAddFavorites = { ids -> vm.addFavorites(ids) }
                )
            }
}

            // ---------- Aviso importante (API do Last.fm) — só na primeira abertura ----------
            val noticePrefs = LocalContext.current.getSharedPreferences(LastFmNotice.PREFS, Context.MODE_PRIVATE)
            var showLastFmNotice by remember {
                mutableStateOf(!noticePrefs.getBoolean(LastFmNotice.PREF_SEEN, false))
            }
            if (showLastFmNotice) {
                LastFmNoticeDialog(onFinished = {
                    noticePrefs.edit().putBoolean(LastFmNotice.PREF_SEEN, true).apply()
                    showLastFmNotice = false
                })
            }

            // ---------- Configurações ----------
            AnimatedVisibility(
                visible = settingsPage != SettingsPage.NONE,
                enter = slideInHorizontally(tween(300)) { it } + fadeIn(tween(220)),
                exit = slideOutHorizontally(tween(260)) { it } + fadeOut(tween(180))
            ) {
CoverableLayer(settingsLayerCovered) {
                SettingsScreen(
                    page = settingsPage,
                    folders = sourceFolders,
                    totalTracks = tracks.size,
                    isScanning = isScanning,
                    scanCount = scanCount,
                    themeId = themeId,
                    lyricsFontPath = lyricsFontPath,
                    lyricsTranslationFontPath = lyricsTranslationFontPath,
                    lyricsBackingFontPath = lyricsBackingFontPath,
                    lyricsEmphasisFontPath = lyricsEmphasisFontPath,
                    uiFontPath = uiFontPath,
                    librarySettings = librarySettings,
                    appColors = appColors,
                    onNavigate = { settingsPage = it },
                    onBack = {
                        settingsPage = when (settingsPage) {
                            SettingsPage.FOLDERS -> SettingsPage.LIBRARY
                            SettingsPage.ORGANIZE -> SettingsPage.LIBRARY
                            SettingsPage.LYRICS_VIEWER -> SettingsPage.APPEARANCE
                            SettingsPage.CHANGELOG, SettingsPage.LICENSES, SettingsPage.FONT_CREDITS -> SettingsPage.ABOUT
                            SettingsPage.LIBRARY, SettingsPage.APPEARANCE,
                            SettingsPage.ABOUT, SettingsPage.PLAYER, SettingsPage.BACKUP, SettingsPage.SCROBBLE,
                            SettingsPage.LYRICS_CONTRIBUTIONS -> SettingsPage.MENU
                            else -> SettingsPage.NONE
                        }
                    },
                    onAddFolder = {
                        fileManagerMode = FileManagerMode.PICK_FOLDER
                        fileManagerInitialPath = null
                        fileManagerFolderCallback = { path ->
                            // Pastas de biblioteca: guarda path file://
                            vm.addFolderPath(path)
                        }
                        showFileManager = true
                    },
                    onRemoveFolder = vm::removeFolder,
                    onRefresh = vm::refreshLibrary,
                    onThemeSelected = vm::setThemeId,
                    menuVisualStyle = menuVisualStyle,
                    onMenuVisualStyleChange = vm::setMenuVisualStyle,
                    dynamicDefaultColor = dynamicDefaultArgb,
                    onDynamicDefaultColorChange = vm::setDynamicDefaultColor,
                    dynamicFloatColors = dynamicFloatArgb,
                    onDynamicFloatColorsChange = vm::setDynamicFloatColors,
                    photoThemePath = photoThemePath,
                    onPickPhotoTheme = { photoThemePicker.launch("image/*") },
                    onClearPhotoTheme = { vm.setPhotoThemePath(null) },
                    photoThemeBlur = photoThemeBlur,
                    onPhotoThemeBlurChange = vm::setPhotoThemeBlur,
                    dynamicAlbumBlur = dynamicAlbumBlur,
                    onDynamicAlbumBlurChange = vm::setDynamicAlbumBlur,
                    alphabetScrollerStyle = alphabetScrollerStyle,
                    onAlphabetScrollerStyleChange = vm::setAlphabetScrollerStyle,
                    appSkin = appSkin,
                    onAppSkinChange = vm::setAppSkin,
                    playMusicLight = pmLight,
                    onPlayMusicLightChange = vm::setPlayMusicLight,
                    nyxTLight = nyxTLight,
                    onNyxTLightChange = vm::setNyxTLight,
                    waveformTheme = waveformTheme,
                    onWaveformThemeChange = vm::setWaveformTheme,
                    onPickFont = { vm.beginFontPickForLyrics(); onPickFont() },
                    onClearFont = { vm.setMainLyricsFontPath(null) },
                    onPickUiFont = onPickUiFont,
                    onClearUiFont = { vm.setUiFontPath(null) },
                    onSelectUiFont = { key -> vm.setUiFontPath(key) },
                    onSelectLyricsFont = { key -> vm.setMainLyricsFontPath(key) },
                    onPickTranslationFont = {
                        // Reusa o picker de fonte: marca destino e abre o mesmo fluxo
                        vm.beginFontPickForTranslation()
                        onPickFont()
                    },
                    onClearTranslationFont = { vm.setLyricsTranslationFontPath(null) },
                    onSelectTranslationFont = { key -> vm.setLyricsTranslationFontPath(key) },
                    onPickBackingFont = {
                        vm.beginFontPickForBacking()
                        onPickFont()
                    },
                    onClearBackingFont = { vm.setLyricsBackingFontPath(null) },
                    onSelectBackingFont = { key -> vm.setLyricsBackingFontPath(key) },
                    onSelectLyricsEmphasisFont = vm::setLyricsEmphasisFontPath,
                    onSplitArtistsChange = vm::setSplitArtists,
                    onArtistSeparatorsChange = vm::setArtistSeparators,
                    onArtistExceptionsChange = vm::setArtistExceptions,
                    onSplitGenresChange = vm::setSplitGenres,
                    onGenreSeparatorsChange = vm::setGenreSeparators,
                    onIgnoredFoldersChange = vm::setIgnoredFolders,
                    onPickIgnoredFolder = {
                        fileManagerMode = FileManagerMode.PICK_FOLDER
                        fileManagerInitialPath = null
                        fileManagerFolderCallback = { path ->
                            val label = path.removePrefix("/storage/emulated/0/").trim('/')
                            val current = vm.librarySettings.value.ignoredFolders
                            val lines = current.split("\n").map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
                            if (lines.none { it.equals(label, ignoreCase = true) }) {
                                lines.add(label)
                                vm.setIgnoredFolders(lines.joinToString("\n"))
                            }
                        }
                        showFileManager = true
                    },
                    onMinDurationSecChange = vm::setMinDurationSec,
                    blacklistedTracks = blacklistedTracks,
                    onRestoreBlacklistedTrack = vm::restoreBlacklistedTrack,
                    onClearTrackBlacklist = vm::clearTrackBlacklist,
                    onFirstLetterOrderChange = vm::setFirstLetterOrder,
                    onIgnoreArticlesChange = vm::setIgnoreArticles,
                    onIgnoredArticlesChange = vm::setIgnoredArticles,
                    onArtistAlbumSortDefaultChange = vm::setArtistAlbumSortDefault,
                    onArtistTrackSortDefaultChange = vm::setArtistTrackSortDefault,
                    onArtistAutoFetchModeChange = vm::setArtistAutoFetchMode,
                    allFilesMode = allFilesMode,
                    onAllFilesModeChange = vm::setAllFilesMode,
                    onRequestAllFilesPermission = onRequestAllFilesPermission,
                    autoFetchLyrics = autoFetchLyrics,
                    onAutoFetchLyricsChange = vm::setAutoFetchLyrics,
                    autoLyricsSaveTarget = autoLyricsSaveTarget,
                    onAutoLyricsSaveTargetChange = vm::setAutoLyricsSaveTarget,
                    preferNeteaseRomanization = preferNeteaseRomanization,
                    onPreferNeteaseRomanizationChange = vm::setPreferNeteaseRomanization,
                    lyricsPopupEnabled = lyricsPopupEnabled,
                    onLyricsPopupEnabledChange = vm::setLyricsPopupEnabled,
                    searchStaggerMs = searchStaggerMs,
                    onSearchStaggerMsChange = vm::setSearchStaggerMs,
                    lyricsTypeOrder = lyricsTypeOrder,
                    onMoveLyricsType = vm::moveLyricsType,
                    lyricsSourceOrder = lyricsSourceOrder,
                    onMoveLyricsSource = vm::moveLyricsSource,
                    shuffleType = shuffleType,
                    onShuffleTypeChange = vm::setShuffleType,
                    fadeMs = fadeMs,
                    onFadeMsChange = vm::setFadeMs,
                    crossfadeMs = crossfadeMs,
                    onCrossfadeMsChange = vm::setCrossfadeMs,
                    seekBarStyle = seekBarStyle,
                    onSeekBarStyleChange = vm::setSeekBarStyle,
                    seekBarWaveformTheme = seekBarWaveformTheme,
                    onSeekBarWaveformThemeChange = vm::setSeekBarWaveformTheme,
                    liveWaveformEnabled = liveWaveformEnabled,
                    onLiveWaveformEnabledChange = vm::setLiveWaveformEnabled,
                    liveWaveformFps = liveWaveformFps,
                    onLiveWaveformFpsChange = vm::setLiveWaveformFps,
                    immersiveNowPlaying = immersiveNowPlaying,
                    onImmersiveNowPlayingChange = vm::setImmersiveNowPlaying,
                    audioOutput = audioOutput,
                    onAudioOutputChange = { vm.setAudioOutput(it, applyNow = true) },
                    bitPerfect = bitPerfect,
                    onBitPerfectChange = { vm.setBitPerfect(it, applyNow = true) },
                    playCountThreshold = playCountThreshold,
                    onPlayCountThresholdChange = vm::setPlayCountThreshold,
                    playCountMinutes = playCountMinutes,
                    onPlayCountMinutesChange = vm::setPlayCountMinutes,
                    lastFmUsername = lastFmUsername,
                    onLastFmUsernameChange = vm::setLastFmUsername,
                    lastFmSyncMessage = lastFmSyncMessage,
                    onSyncLastFm = vm::syncFromLastFm,
                    onClearPlaybackHistory = vm::clearPlaybackHistory,
                    onClearFavorites = vm::clearFavorites,
                    libraryRootPath = libraryRootPath,
                    onPickLibraryRoot = {
                        fileManagerMode = FileManagerMode.PICK_FOLDER
                        fileManagerInitialPath = libraryRootPath
                        fileManagerFolderCallback = { path -> vm.setLibraryRootPath(path) }
                        showFileManager = true
                    },
                    onBulkRenameByTags = {
                        pendingOrganizeAction = "rename"
                        fileManagerMode = FileManagerMode.PICK_FOLDER
                        fileManagerInitialPath = null
                        fileManagerFolderCallback = { path ->
                            organizeRenameFolder = path
                            showOrganizeRenameDialog = true
                        }
                        showFileManager = true
                    },
                    onMoveToLibraryRoot = {
                        pendingOrganizeAction = "move"
                        fileManagerMode = FileManagerMode.PICK_FOLDER
                        fileManagerInitialPath = null
                        fileManagerFolderCallback = { path ->
                            vm.moveFolderToLibraryRoot(path)
                        }
                        showFileManager = true
                    },
                    organizeStatus = organizeStatus,
                    milkPresetCount = milkPresets.size,
                    milkIntervalSec = milkIntervalSec,
                    onPickMilkFiles = onPickMilkFiles,
                    onClearMilkPresets = vm::clearMilkPresets,
                    onMilkIntervalChange = vm::setMilkIntervalSec,
                    milkSwitchMode = milkSwitchMode,
                    onMilkSwitchModeChange = vm::setMilkSwitchMode,
                    milkPresetOrder = milkPresetOrder,
                    onMilkPresetOrderChange = vm::setMilkPresetOrder,
                    milkFavoritesOnly = milkFavoritesOnly,
                    onMilkFavoritesOnlyChange = vm::setMilkFavoritesOnly,
                    onManageMilkPresets = { showManageMilkPresets = true },
                    onOpenRecommendedPresets = {
                        val intent = android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://github.com/projectM-visualizer/presets-cream-of-the-crop")
                        )
                        rootContext.startActivity(intent)
                    },
                    lyricsFontSize = lyricsFontSize,
                    onLyricsFontSizeChange = vm::setLyricsFontSize,
                    lyricsPrimaryColor = lyricsPrimaryColor,
                    onLyricsPrimaryColorChange = vm::setLyricsPrimaryColor,
                    lyricsCoverDynamic = lyricsCoverDynamic,
                    onLyricsCoverDynamicChange = vm::setLyricsCoverDynamic,
                    lyricsSecondaryColor = lyricsSecondaryColor,
                    onLyricsSecondaryColorChange = vm::setLyricsSecondaryColor,
                    lyricsBorderColor = lyricsBorderColor,
                    onLyricsBorderColorChange = vm::setLyricsBorderColor,
                    lyricsBorderWidth = lyricsBorderWidth,
                    onLyricsBorderWidthChange = vm::setLyricsBorderWidth,
                    lyricsBackingBorderColor = lyricsBackingBorderColor,
                    onLyricsBackingBorderColorChange = vm::setLyricsBackingBorderColor,
                    lyricsBackingBorderWidth = lyricsBackingBorderWidth,
                    onLyricsBackingBorderWidthChange = vm::setLyricsBackingBorderWidth,
                    lyricsTranslationBorderColor = lyricsTranslationBorderColor,
                    onLyricsTranslationBorderColorChange = vm::setLyricsTranslationBorderColor,
                    lyricsTranslationBorderWidth = lyricsTranslationBorderWidth,
                    onLyricsTranslationBorderWidthChange = vm::setLyricsTranslationBorderWidth,
                    lyricsTranslationColor = lyricsTranslationColor,
                    onLyricsTranslationColorChange = vm::setLyricsTranslationColor,
                    lyricsBackingColor = lyricsBackingColor,
                    lyricsBackingSecondaryColor = lyricsBackingSecondaryColor,
                    onLyricsBackingSecondaryColorChange = vm::setLyricsBackingSecondaryColor,
                    onLyricsBackingColorChange = vm::setLyricsBackingColor,
                    onExportBackup = onExportBackup,
                    onImportBackup = onImportBackup,
                    splashEnabled = splashEnabled,
                    onSplashEnabledChange = vm::setSplashEnabled,
                    splashSoundEnabled = splashSoundEnabled,
                    onSplashSoundChange = vm::setSplashSoundEnabled,
                    floatingIconsEnabled = floatingIconsEnabled,
                    onFloatingIconsChange = vm::setFloatingIconsEnabled,
                    glassQuality = glassQuality,
                    onGlassQualityChange = vm::setGlassQuality,
                    homeButtonFontPath = homeButtonFontPath,
                    onHomeButtonFontSelect = vm::setHomeButtonFontPath,
                    homeButtonColor = homeButtonColor,
                    onHomeButtonColorChange = vm::setHomeButtonColor,
                    shareFontPath = shareFontPath,
                    onShareFontSelect = vm::setShareFontPath,
                    shareTextColor = shareTextColor,
                    onShareTextColorChange = vm::setShareTextColor,
                    shareBgColor = shareBgColor,
                    onShareBgColorChange = vm::setShareBgColor,
                    shareBrandColor = shareBrandColor,
                    onShareBrandColorChange = vm::setShareBrandColor,
                    onPickDataFolder = {
                        fileManagerMode = FileManagerMode.PICK_FOLDER
                        fileManagerInitialPath = com.tolete.player.data.LyronStorage.getCustomRootPath()
                            ?: "/storage/emulated/0"
                        fileManagerFolderCallback = { path ->
                            com.tolete.player.data.LyronStorage.setMode(
                                rootContext,
                                com.tolete.player.data.LyronStorage.Mode.CUSTOM,
                                path
                            )
                        }
                        showFileManager = true
                    }
                )
            }
}

            AnimatedVisibility(
                visible = tagEditTrack != null,
                enter = slideInVertically(tween(300)) { it } + fadeIn(tween(220)),
                exit = slideOutVertically(tween(260)) { it } + fadeOut(tween(180))
            ) {
CoverableLayer(tagLayerCovered) {
                tagEditTrack?.let { track ->
                    val editCtx = LocalContext.current
                    TagEditorScreen(
                        track = track,
                        appColors = appColors,
                        onClose = { tagEditTrack = null },
                        onSave = { edits ->
                            vm.updateTrackTags(
                                trackId = track.id,
                                fields = edits.toWriterFields()
                            ) { ok, msg ->
                                android.widget.Toast.makeText(editCtx, msg, android.widget.Toast.LENGTH_SHORT).show()
                                if (ok) tagEditTrack = null
                            }
                        },
                        isPlaying = isPlaying,
                        getPosition = vm::currentPosition,
                        onSeek = vm::seekTo,
                        onToggle = vm::togglePlayPause
                    )
                }
            }
}

            AnimatedVisibility(
                visible = showBatchTagEdit && batchTagTracks.isNotEmpty(),
                enter = slideInVertically(tween(300)) { it } + fadeIn(tween(220)),
                exit = slideOutVertically(tween(260)) { it } + fadeOut(tween(180))
            ) {
                val batchCtx = LocalContext.current
                BatchTagEditorScreen(
                    tracks = batchTagTracks,
                    appColors = appColors,
                    onClose = { showBatchTagEdit = false },
                    onApply = { fields ->
                        val ids = batchTagTracks.map { it.id }
                        vm.batchUpdateTagsFull(ids, fields) { ok, fail ->
                            android.widget.Toast.makeText(
                                batchCtx,
                                if (fail == 0) "Tags atualizadas em $ok faixas"
                                else "Atualizadas: $ok · falhas: $fail",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                        showBatchTagEdit = false
                        selectedTrackIds = emptySet()
                    }
                )
            }

            if (showHelp) {
                HelpScreen(
                    onClose = { showHelp = false },
                    onFinishedFirstRun = {
                        rootContext.getSharedPreferences("tolete", android.content.Context.MODE_PRIVATE)
                            .edit().putBoolean("help_onboarding_done", true).apply()
                    }
                )
            }

            // Diálogo: escolher fonte da letra antes de abrir o editor
            lyricsSourcePickTrack?.let { pickTrack ->
                val hasLrc = remember(pickTrack.id) { LyricsEmbedder.hasExternalLrc(pickTrack) }
                val hasTtml = remember(pickTrack.id) { LyricsEmbedder.hasExternalTtml(pickTrack) }
                AppAlertDialog(
                    onDismissRequest = { lyricsSourcePickTrack = null },
                    title = { Text("Editar letra") },
                    text = {
                        Text(
                            if (hasLrc || hasTtml)
                                "Qual fonte de letra deseja abrir?\n\n${if (hasLrc) "• Arquivo .lrc — ao lado da música (salva de volta no .lrc)\n" else ""}${if (hasTtml) "• Sidecar .ttml — abre para conversão; o original não é alterado e Salvar cria .lrc\n" else ""}• Tags embutidas — dentro do arquivo de áudio (salva nas tags)"
                            else
                                "Não há sidecar .lrc ou .ttml ao lado desta música.\nAbrir as tags embutidas do arquivo?"
                        )
                    },
                    confirmButton = {
                        Column {
                            if (hasLrc) {
                                TextButton(
                                    onClick = {
                                        vm.pausePlayback()
                                        lyricsEditTarget = LyricsEmbedder.Target.LRC_FILE
                                        lyricsEditFromTtml = false
                                        lyricsEditTrack = pickTrack
                                        lyricsSourcePickTrack = null
                                        showNowPlaying = false
                                    }
                                ) { Text("Arquivo .lrc") }
                            }
                            if (hasTtml) {
                                TextButton(
                                    onClick = {
                                        vm.pausePlayback()
                                        lyricsEditTarget = LyricsEmbedder.Target.LRC_FILE
                                        lyricsEditFromTtml = true
                                        lyricsEditTrack = pickTrack
                                        lyricsSourcePickTrack = null
                                        showNowPlaying = false
                                    }
                                ) { Text("Converter sidecar .ttml → .lrc") }
                            }
                            TextButton(
                                onClick = {
                                    vm.pausePlayback()
                                    lyricsEditTarget = LyricsEmbedder.Target.EMBEDDED
                                    lyricsEditFromTtml = false
                                    lyricsEditTrack = pickTrack
                                    lyricsSourcePickTrack = null
                                    showNowPlaying = false
                                }
                            ) { Text(if (hasLrc || hasTtml) "Tags embutidas" else "Abrir tags embutidas") }
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { lyricsSourcePickTrack = null }) {
                            Text("Cancelar")
                        }
                    }
                )
            }

            AnimatedVisibility(
                visible = lyricsEditTrack != null,
                enter = slideInVertically(tween(300)) { it } + fadeIn(tween(220)),
                exit = slideOutVertically(tween(260)) { it } + fadeOut(tween(180))
            ) {
CoverableLayer(npCovers) {
                lyricsEditTrack?.let { track ->
                    val editCtx = LocalContext.current
                    val target = lyricsEditTarget
                    // Carrega a fonte escolhida ANTES de montar o editor.
                    // LyricsEditorScreen usa remember { initialLines } e não reage a updates assíncronos.
                    var loadedLines by remember(track.id, target, lyricsEditFromTtml) { mutableStateOf<List<LyricLine>?>(null) }
                    LaunchedEffect(track.id, target, lyricsEditFromTtml) {
                        loadedLines = null
                        val fromSource = when {
                            lyricsEditFromTtml -> withContext(Dispatchers.IO) { LyricsEmbedder.loadExternalTtml(track) }
                            target == LyricsEmbedder.Target.LRC_FILE -> vm.loadExternalLyrics(track)
                            else -> vm.loadEmbeddedLyrics(track)
                        }
                        // Se a fonte escolhida está vazia mas o player mostra uma letra (vinda de
                        // .elrc/.ttml, de outra tag ou da busca online), abre o editor com ela em vez
                        // de um editor em branco — salvar em branco parecia "apagar" a letra.
                        loadedLines = if (fromSource.isNotEmpty()) fromSource
                        else if (lyricsEditFromTtml) emptyList()
                        else try { vm.loadLyrics(track) } catch (_: Exception) { emptyList() }
                    }
                    if (loadedLines == null) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(0.9f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = appColors.accent)
                        }
                    } else {
                        // key força recomposição limpa quando a fonte/letra muda
                        key(track.id, target, lyricsEditFromTtml, loadedLines!!.size) {
                            LyricsEditorScreen(
                                track = track,
                                initialLines = loadedLines!!,
                                onSave = { lines, saveTarget, watermarkBy ->
                                    val ok = vm.saveSyncedLyrics(track, lines, saveTarget, watermarkBy)
                                    val msg = when {
                                        ok && saveTarget == LyricsEmbedder.Target.LRC_FILE -> "Letra salva no arquivo .lrc"
                                        ok && saveTarget == LyricsEmbedder.Target.EMBEDDED -> "Letra salva nas tags do arquivo"
                                        saveTarget == LyricsEmbedder.Target.LRC_FILE ->
                                            "Falha ao salvar .lrc: " + (LyricsEmbedder.lastError ?: "o Android não autorizou a gravação nesta pasta")
                                        else -> "Falha ao salvar letra nas tags: " + (LyricsEmbedder.lastError ?: "erro desconhecido")
                                    }
                                    android.widget.Toast.makeText(editCtx, msg, if (ok) android.widget.Toast.LENGTH_SHORT else android.widget.Toast.LENGTH_LONG).show()
                                    if (ok) {
                                        com.tolete.player.data.LyricsAutoFetch.notifyChanged()
                                        lyricsEditTrack = null
                                    }
                                },
                                onClose = {
                                    lyricsEditTrack = null
                                },
                                appColors = appColors,
                                initialTarget = target,
                                sourceWasTtml = lyricsEditFromTtml
                            )
                        }
                    }
                }
            }
}

            // ---------- Tocando agora ----------
            if (showManageMilkPresets) {
                MilkPresetPickerDialog(
                    presets = milkPresets,
                    currentPath = null,
                    onDismiss = { showManageMilkPresets = false },
                    onSelect = { },
                    onDelete = { path -> vm.deleteMilkPreset(path) },
                    manageMode = true
                )
            }

            if (showLibraryGames) {
                BackHandler(enabled = true) { showLibraryGames = false }
                LibraryGamesScreen(
                    tracks = tracks,
                    onBack = { showLibraryGames = false },
                    appColors = appColors,
                    playCountOf = { id -> vm.playCountOf(id) },
                    artistNamesOf = { track -> vm.artistNamesOf(track) }
                )
            }

            // ---------- Tocando agora da skin Play Música ----------
            LaunchedEffect(showNowPlaying) {
                if (!showNowPlaying) {
                    pmClassicNowPlaying = false
                    appleClassicNowPlaying = false
                    nyxTClassicNowPlaying = false
                    ipodClassicNowPlaying = false
                }
            }
            // Skin iPod: pedidos externos para abrir o Tocando agora (notificação etc.) viram uma tela do LCD.
            LaunchedEffect(showNowPlaying, isIpod, ipodClassicNowPlaying) {
                if (isIpod && showNowPlaying && !ipodClassicNowPlaying) {
                    ipodNowPlayingSignal++
                    showNowPlaying = false
                }
            }
            AnimatedVisibility(
                visible = isNewtonApple && showNowPlaying && nowPlaying != null && !appleClassicNowPlaying,
                enter = slideInVertically(tween(300)) { it } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(260)) { it } + fadeOut(tween(160))
            ) {
                BackHandler(enabled = true) { showNowPlaying = false }
                NewtonAppleNowPlaying(
                    vm = vm,
                    onClose = { showNowPlaying = false },
                    onOpenLyrics = {
                        openNewtonLyricsRequested = true
                        appleClassicNowPlaying = true
                    },
                    onOpenQueue = {
                        openNewtonQueueRequested = true
                        appleClassicNowPlaying = true
                    },
                    onAddToPlaylist = { t -> openAddToPlaylist(listOf(t)) },
                    onEditTags = { t ->
                        showNowPlaying = false
                        tagEditTrack = t
                    },
                    onOpenAlbum = { t ->
                        showNowPlaying = false
                        vm.openAlbum(t.album)
                    }
                )
            }
            AnimatedVisibility(
                visible = isPm && showNowPlaying && nowPlaying != null && !pmClassicNowPlaying,
                enter = slideInVertically(tween(300)) { it } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(260)) { it } + fadeOut(tween(160))
            ) {
                BackHandler(enabled = true) { showNowPlaying = false }
                PlayMusicNowPlaying(
                    vm = vm,
                    light = pmLight,
                    onClose = { showNowPlaying = false },
                    onOpenFull = { pmClassicNowPlaying = true },
                    onAddToPlaylist = { list -> openAddToPlaylist(list) },
                    onEditTags = { t ->
                        tagEditTrack = t
                        showNowPlaying = false
                    },
                    onEditLyrics = { t ->
                        vm.pausePlayback()
                        lyricsSourcePickTrack = t
                    },
                    onSearchLyrics = {
                        openLyricsSearchRequested = true
                        pmClassicNowPlaying = true
                    }
                )
            }
            AnimatedVisibility(
                visible = isNyxT && showNowPlaying && nowPlaying != null && !nyxTClassicNowPlaying,
                enter = slideInVertically(tween(300)) { it } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(260)) { it } + fadeOut(tween(160))
            ) {
                NyxTNowPlaying(
                    vm = vm,
                    light = nyxTLight,
                    onClose = { showNowPlaying = false },
                    onOpenLyrics = {
                        openNewtonLyricsRequested = true
                        nyxTClassicNowPlaying = true
                    },
                    onOpenQueue = {
                        openNewtonQueueRequested = true
                        nyxTClassicNowPlaying = true
                    },
                    onAddToPlaylist = { t -> openAddToPlaylist(listOf(t)) },
                    onEditTags = { t ->
                        tagEditTrack = t
                        showNowPlaying = false
                    }
                )
            }

            val liftScreenHPx = with(LocalDensity.current) {
                LocalConfiguration.current.screenHeightDp.dp.toPx()
            }
            AnimatedVisibility(
                visible = showNowPlaying && nowPlaying != null &&
                    (appSkin == MusicViewModel.AppSkin.CLASSIC || (isPm && pmClassicNowPlaying) || (isNewtonApple && appleClassicNowPlaying) || (isNyxT && nyxTClassicNowPlaying) || (isIpod && ipodClassicNowPlaying)),
                modifier = Modifier.graphicsLayer {
                    // Durante a animação das capas, o Now Playing é "levantado" por elas
                    translationY = if (showShuffleFlyAnim) (1f - shuffleLift.floatValue) * liftScreenHPx else 0f
                },
                enter = if (showShuffleFlyAnim) {
                    fadeIn(tween(120))
                } else {
                    slideInVertically(tween(320)) { it } + fadeIn(tween(240))
                },
                exit = slideOutVertically(tween(280)) { it } + fadeOut(tween(200))
            ) {
                // Registrado dentro do overlay para ter prioridade máxima sobre seções/Home/Last.fm
                BackHandler(enabled = true) { showNowPlaying = false }
                nowPlaying?.let { current ->
                    // Deriva de playlists (StateFlow) para recompor imediatamente ao favoritar
                    val isFavorite = playlists
                        .firstOrNull { it.isFavorites }
                        ?.trackIds
                        ?.contains(current.id) == true
                    val playerDur by vm.durationMs.collectAsStateWithLifecycle()
                    // Tema dinâmico das letras: cores da capa (vale para o Tocando agora e para o vídeo).
                    val coverPal = rememberLyricsCoverPalette(current.artPath, lyricsCoverDynamic)
                    NowPlayingScreen(
                        track = current,
                        isPlaying = isPlaying,
                        playButtonIsPlaying = playbackButtonIsPlaying,
                        shuffle = shuffle,
                        repeatMode = repeatMode,
                        queue = queue,
                        isFavorite = isFavorite,
                        lyricsFontPath = lyricsFontPath,
                        lyricsTranslationFontPath = lyricsTranslationFontPath,
                        lyricsBackingFontPath = lyricsBackingFontPath,
                        lyricsEmphasisFontPath = lyricsEmphasisFontPath,
                        audioOutputMode = audioOutput,
                        getPosition = vm::currentPosition,
                        playerDurationMs = playerDur,
                        onClose = { showNowPlaying = false },
                        onPrevious = vm::previous,
                        onToggle = vm::togglePlayPause,
                        onNext = vm::next,
                        onSeek = vm::seekTo,
                        getPlaybackSpeed = vm::currentPlaybackSpeed,
                        onPlaybackSpeed = vm::setPlaybackSpeed,
                        onToggleShuffle = vm::toggleShuffle,
                        onCycleRepeat = vm::cycleRepeatMode,
                        onSkipToQueueItem = vm::skipToQueueItem,
                        onMoveQueueItem = vm::moveQueueItem,
                        onRemoveFromQueue = vm::removeFromQueue,
                        onToggleFavoriteTrack = { t -> vm.toggleFavorite(t.id) },
                        onDeleteTrack = { t -> onDeleteTracks(listOf(t)) },
                        onPlayNextFromQueue = { t -> vm.playNext(t) },
                        pinnedQueueIds = pinnedQueueIds,
                        onTogglePinQueue = { t -> vm.togglePinQueueItem(t) },
                        isFavoriteCheck = { id -> vm.isFavorite(id) },
                        onToggleFavorite = { vm.toggleFavorite(current.id) },
                        onAddToPlaylist = { openAddToPlaylist(listOf(current)) },
                        onAddTracksToPlaylist = { list -> openAddToPlaylist(list) },
                        onAddToBlacklist = {
                            vm.addToTrackBlacklist(current)
                        },
                        onEditTags = {
                            tagEditTrack = current
                            showNowPlaying = false
                        },
                        onEditLyrics = {
                            vm.pausePlayback()
                            lyricsSourcePickTrack = current
                        },
                        artistNames = remember(current.artist, librarySettings) { vm.artistNamesOf(current) },
                        onOpenArtist = { name ->
                            returnToNowPlaying = true
                            previousFilter = null
                            showNowPlaying = false
                            vm.openArtist(name)
                        },
                        onOpenAlbum = {
                            returnToNowPlaying = true
                            previousFilter = null
                            showNowPlaying = false
                            vm.openAlbum(current.album)
                        },
                        loadLyrics = { vm.loadLyrics(current) },
                        searchLyrics = { t, a -> vm.searchLyrics(t, a) },
                        embedLyricsResult = { r, target, includeTranslations ->
                            vm.embedLyricsResult(current, r, target, includeTranslations)
                        },
                        appColors = appColors,
                        lastFmUsername = lastFmUsername,
                        libraryTracks = tracks,
                        openLastFmTrackInfo = showLastFmTrackInfoInNowPlaying,
                        onLastFmTrackInfoConsumed = { showLastFmTrackInfoInNowPlaying = false },
                        milkPresets = milkPresets,
                        onDeletePreset = { path -> vm.deleteMilkPreset(path) },
                        milkIntervalSec = milkIntervalSec,
                        milkSwitchMode = milkSwitchMode,
                        milkPresetOrder = milkPresetOrder,
                        milkFavoritesOnly = milkFavoritesOnly,
                        lyricsFontSize = lyricsFontSize,
                        lyricsPrimaryColor = if (coverPal != null) coverPal.primary else lyricsPrimaryColor,
                        lyricsSecondaryColor = if (coverPal != null) ((coverPal.primary and 0xFFFFFF) or 0x66000000) else lyricsSecondaryColor,
                        lyricsBorderColor = if (coverPal != null) coverPal.border else lyricsBorderColor,
                        lyricsBorderWidth = lyricsBorderWidth,
                        lyricsBackingBorderColor = if (coverPal != null) coverPal.border else lyricsBackingBorderColor,
                        lyricsBackingBorderWidth = lyricsBackingBorderWidth,
                        lyricsTranslationBorderColor = if (coverPal != null) coverPal.border else lyricsTranslationBorderColor,
                        lyricsTranslationBorderWidth = lyricsTranslationBorderWidth,
                        lyricsTranslationColor = if (coverPal != null) coverPal.translation else lyricsTranslationColor,
                        lyricsBackingColor = if (coverPal != null) coverPal.translation else lyricsBackingColor,
                        lyricsBackingSecondaryColor = if (coverPal != null) ((coverPal.translation and 0xFFFFFF) or 0x66000000) else lyricsBackingSecondaryColor,
                        playCount = vm.playCountOf(current.id),
                        firstPlayedAt = vm.firstPlayedAtOf(current.id).takeIf { it > 0L },
                        lastPlayedAt = vm.lastPlayedAt(current.id),
                        lyricsPopupEnabled = lyricsPopupEnabled,
                        onLyricsPopupEnabledChange = vm::setLyricsPopupEnabled,
                        openLyricsSearchRequested = openLyricsSearchRequested,
                        onLyricsSearchRequestConsumed = { openLyricsSearchRequested = false },
                        openNewtonLyricsRequested = openNewtonLyricsRequested,
                        onNewtonLyricsRequestConsumed = { openNewtonLyricsRequested = false },
                        openNewtonQueueRequested = openNewtonQueueRequested,
                        onNewtonQueueRequestConsumed = { openNewtonQueueRequested = false },
                        seekBarStyle = seekBarStyle,
                        seekWaveformTheme = seekBarWaveformTheme,
                        liveWaveformEnabled = liveWaveformEnabled,
                        liveWaveformFps = liveWaveformFps,
                        immersiveNowPlaying = immersiveNowPlaying,
                        genreNames = remember(current.genre, librarySettings) { vm.genreNamesOf(current) },
                        onOpenGenre = { name ->
                            returnToNowPlaying = true
                            previousFilter = null
                            showNowPlaying = false
                            vm.setTab(MusicViewModel.Tab.GENRES)
                            vm.openGroup(name)
                        },
                        onOpenContainingFolder = {
                            val path = current.path
                            if (path.isNotBlank()) {
                                fileManagerMode = FileManagerMode.BROWSE
                                fileManagerInitialPath = path
                                fileManagerFolderCallback = null
                                showNowPlaying = false
                                showFileManager = true
                            }
                        }
                    )
                }
            }

            // ---------- FAB de multi-seleção ----------
            if (selectionMode) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(bottom = bottomPadding + 16.dp, end = 20.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    GlassSurface(
                        backdrop = backdrop,
                        shape = CircleShape,
                        style = GlassStyle.Lens,
                        modifier = Modifier
                            .size(56.dp)
                            .clickable { showSelectionActions = true }
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                "${selectedTrackIds.size}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            if (showSelectionActions && selectionMode) {
                // Inclui catálogo, resultados e listas auxiliares: a seleção pode ter vindo de
                // consultas diferentes enquanto a busca permanece ativa.
                val pool = remember(isSearching, searchResults, visible, favoriteTracks, history, mostPlayed, tracks) {
                    (searchResults + visible + favoriteTracks + history + mostPlayed + tracks).distinctBy { it.id }
                }
                // Na ordem em que foram selecionadas (selectedTrackIds preserva a ordem de inserção)
                val selectedTracks = remember(selectedTrackIds, pool) {
                    val byId = pool.associateBy { it.id }
                    selectedTrackIds.mapNotNull { byId[it] }
                }
                val shareCtx = LocalContext.current
                SelectionActionsMenu(
                    count = selectedTracks.size,
                    backdrop = backdrop,
                    onDismiss = { showSelectionActions = false },
                    onClearSelection = {
                        showSelectionActions = false
                        selectedTrackIds = emptySet()
                    },
                    onSelectAll = {
                        val favIds = favoriteTracks.map { it.id }.toSet()
                        val histIds = history.map { it.id }.toSet()
                        val mostIds = mostPlayed.map { it.id }.toSet()
                        val candidates = when {
                            isSearching -> searchResults
                            selectedTrackIds.isNotEmpty() && selectedTrackIds.all { it in favIds } -> favoriteTracks
                            selectedTrackIds.isNotEmpty() && selectedTrackIds.all { it in histIds } -> history
                            selectedTrackIds.isNotEmpty() && selectedTrackIds.all { it in mostIds } -> mostPlayed
                            else -> visible
                        }
                        selectedTrackIds = candidates.map { it.id }.toSet()
                    },
                    onPlayNext = {
                        vm.playNextAll(selectedTracks)
                        showSelectionActions = false
                        selectedTrackIds = emptySet()
                    },
                    onPlayLast = {
                        vm.playLastAll(selectedTracks)
                        showSelectionActions = false
                        selectedTrackIds = emptySet()
                    },
                    onAddToPlaylist = {
                        showSelectionActions = false
                        openAddToPlaylist(selectedTracks)
                    },
                    onFavorite = {
                        selectedTracks.forEach { vm.toggleFavorite(it.id) }
                        showSelectionActions = false
                        selectedTrackIds = emptySet()
                    },
                    onShare = {
                        TrackShareHelper.shareAudioZip(shareCtx, selectedTracks)
                        showSelectionActions = false
                    },
                    onShowInfo = if (selectedTracks.size == 1) {
                        {
                            showSelectionActions = false
                            selectionInfoTrack = selectedTracks.first()
                        }
                    } else null,
                    onEditTags = {
                        showSelectionActions = false
                        if (selectedTracks.size == 1) {
                            tagEditTrack = selectedTracks.first()
                            selectedTrackIds = emptySet()
                        } else {
                            batchTagTracks = selectedTracks
                            showBatchTagEdit = true
                        }
                    },
                    onRenameBatch = {
                        showSelectionActions = false
                        batchRenameTracks = selectedTracks
                        showBatchRename = true
                    },
                    onDelete = {
                        showSelectionActions = false
                        showDeleteConfirm = true
                    }
                )
            }

            if (showBatchRename && batchRenameTracks.isNotEmpty()) {
                BatchRenameDialog(
                    tracks = batchRenameTracks,
                    onDismiss = {
                        showBatchRename = false
                        batchRenameTracks = emptyList()
                    },
                    onConfirm = { pattern ->
                        // Renomeia arquivos com base no padrão de tags
                        batchRenameTracks.forEach { t ->
                            val newName = applyRenamePattern(pattern, t)
                            // Tenta renomear via ViewModel se disponível
                            try {
                                vm.renameTrackFile(t, newName)
                            } catch (_: Exception) {}
                        }
                        showBatchRename = false
                        batchRenameTracks = emptyList()
                        selectedTrackIds = emptySet()
                    }
                )
            }

            if (showOrganizeRenameDialog && organizeRenameFolder != null) {
                val dummyTracks = remember(organizeRenameFolder) {
                    listOf(
                        Track(
                            id = "org_dummy",
                            title = "Título",
                            artist = "Artista",
                            album = "Álbum",
                            genre = "",
                            duration = 0L,
                            uri = android.net.Uri.EMPTY,
                            path = "",
                            folder = ""
                        )
                    )
                }
                BatchRenameDialog(
                    tracks = dummyTracks,
                    onDismiss = {
                        showOrganizeRenameDialog = false
                        organizeRenameFolder = null
                        pendingOrganizeAction = null
                    },
                    onConfirm = { pattern ->
                        val folder = organizeRenameFolder
                        showOrganizeRenameDialog = false
                        organizeRenameFolder = null
                        pendingOrganizeAction = null
                        if (folder != null) {
                            vm.bulkRenameFolderByPattern(folder, pattern)
                        }
                    }
                )
            }


            if (showDeleteConfirm && selectedTrackIds.isNotEmpty()) {
                val pool = remember(isSearching, searchResults, visible, favoriteTracks, history, mostPlayed, tracks) {
                    if (isSearching) searchResults
                    else (visible + favoriteTracks + history + mostPlayed + tracks).distinctBy { it.id }
                }
                val tracksToDelete = remember(selectedTrackIds, pool) {
                    val byId = pool.associateBy { it.id }
                    selectedTrackIds.mapNotNull { byId[it] }
                }
                val count = selectedTrackIds.size
                AppAlertDialog(
                    onDismissRequest = { showDeleteConfirm = false },
                    title = { Text(if (count == 1) "Excluir permanentemente?" else "Excluir $count faixas?") },
                    text = {
                        Text(
                            if (count == 1) "O arquivo será apagado do armazenamento. Esta ação não pode ser desfeita."
                            else "Os arquivos serão apagados do armazenamento. Esta ação não pode ser desfeita."
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                onDeleteTracks(tracksToDelete)
                                showDeleteConfirm = false
                                selectedTrackIds = emptySet()
                            }
                        ) { Text("Excluir", color = MaterialTheme.colorScheme.error) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirm = false }) {
                            Text("Cancelar")
                        }
                    }
                )
            }

            // Informações técnicas da faixa selecionada (menu de multi-seleção)
            selectionInfoTrack?.let { infoTrack ->
                TechDetailsDialog(
                    track = infoTrack,
                    onDismiss = { selectionInfoTrack = null },
                    playCount = vm.playCountOf(infoTrack.id),
                    artistNames = vm.artistNamesOf(infoTrack),
                    genreNames = vm.genreNamesOf(infoTrack),
                    onOpenArtist = { name ->
                        previousFilter = filter
                        returnToNowPlaying = false
                        vm.openArtist(name)
                    },
                    onOpenAlbum = {
                        previousFilter = filter
                        returnToNowPlaying = false
                        vm.openAlbum(infoTrack.album)
                    },
                    onOpenGenre = { name ->
                        previousFilter = filter
                        returnToNowPlaying = false
                        vm.setTab(MusicViewModel.Tab.GENRES)
                        vm.openGroup(name)
                    },
                    onOpenFolder = {
                        val path = infoTrack.path
                        if (path.isNotBlank()) {
                            fileManagerMode = FileManagerMode.BROWSE
                            fileManagerInitialPath = path
                            fileManagerFolderCallback = null
                            showFileManager = true
                        }
                    }
                )
            }

            // ---------- Adicionar a playlist ----------
            if (showAddToPlaylist && addToPlaylistTracks.isNotEmpty()) {
                AddToPlaylistDialog(
                    playlists = playlists,
                    onDismiss = {
                        showAddToPlaylist = false
                        addToPlaylistTracks = emptyList()
                    },
                    onSelect = { plId ->
                        addToPlaylistTracks.forEach { vm.addToPlaylist(plId, it.id) }
                        showAddToPlaylist = false
                        addToPlaylistTracks = emptyList()
                        selectedTrackIds = emptySet()
                    },
                    onCreateNew = {
                        createPlaylistInitialTrack = addToPlaylistTracks.firstOrNull(); createPlaylistInitialTracks = addToPlaylistTracks
                        newPlaylistName = ""
                        showAddToPlaylist = false
                        showCreatePlaylist = true
                    }
                )
            }

            // ---------- Criar playlist ----------
            if (showCreatePlaylist) {
                AppAlertDialog(
                    onDismissRequest = { showCreatePlaylist = false },
                    title = { Text("Nova playlist") },
                    text = {
                        OutlinedTextField(
                            value = newPlaylistName,
                            onValueChange = { newPlaylistName = it },
                            singleLine = true,
                            label = { Text("Nome") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val id = vm.createPlaylist(
                                newPlaylistName,
                                createPlaylistInitialTracks.map { it.id }
                            )
                            showCreatePlaylist = false
                            createPlaylistInitialTrack = null; createPlaylistInitialTracks = emptyList()
                        }) { Text("Criar") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showCreatePlaylist = false }) { Text("Cancelar") }
                    }
                )
            }

            // Animação de capas flutuando (embaralhar e tocar)
            if (showShuffleFlyAnim && shuffleFlyCovers.isNotEmpty()) {
                ShuffleFlyCoversOverlay(
                    covers = shuffleFlyCovers,
                    lift = shuffleLift,
                    onFinished = {
                        shuffleLift.floatValue = 1f
                        showShuffleFlyAnim = false
                        shuffleFlyCovers = emptyList()
                        showNowPlaying = true
                    }
                )
            }
        }
    }
    } // MaterialTheme

            // Gerenciador de arquivos: tela própria (cobre nav e conteúdo)
            if (showFileManager) {
                FileManagerScreen(
                    mode = fileManagerMode,
                    initialPath = fileManagerInitialPath,
                    floatingIconsEnabled = floatingIconsEnabled,
                    appColors = appColors,
                    backdrop = backdrop,
                    onClose = {
                        showFileManager = false
                        fileManagerFolderCallback = null
                    },
                    onFolderPicked = fileManagerFolderCallback,
                    onTracksMayHaveChanged = { vm.refreshLibrary() },
                    onPlayFolderTracks = { folderTracks, startIndex ->
                        val libraryTracksByPath = tracks.associateBy { it.path }
                        val tracksWithLibraryArtwork = folderTracks.map { folderTrack ->
                            libraryTracksByPath[folderTrack.path] ?: folderTrack
                        }
                        vm.playTracks(tracksWithLibraryArtwork, startIndex)
                    }
                )
            }

    } // CompositionLocalProvider
}

/**
 * Capas sobem de baixo para cima ao iniciar reprodução aleatória e "levantam" o Now Playing,
 * que vem logo atrás da onda de capas e chega ao lugar quando a animação termina.
 * Ao terminar, chama [onFinished].
 */
@Composable
private fun ShuffleFlyCoversOverlay(
    covers: List<String?>,
    lift: androidx.compose.runtime.MutableFloatState,
    onFinished: () -> Unit
) {
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenH = with(density) { configuration.screenHeightDp.dp.toPx() }
    val screenW = with(density) { configuration.screenWidthDp.dp.toPx() }
    val coverSizeDp = 64.dp
    val coverSizePx = with(density) { coverSizeDp.toPx() }
    val durationMs = 3000
    val coverCount = 40
    val columns = 6
    val items = remember(covers) {
        val pool = covers.filterNotNull().distinct()
        if (pool.isEmpty()) emptyList() else List(coverCount) { i ->
            val path = pool[i % pool.size]
            val col = i % columns
            val xJitter = (((i * 37) % 13) - 6) / 100f
            val delay = (i * 45).coerceAtMost(1100)
            Triple(path, (col + 0.5f) / columns + xJitter, delay)
        }
    }
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(covers) {
        val start = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val elapsed = (now - start) / 1_000_000L
            progress = (elapsed.toFloat() / durationMs).coerceIn(0f, 1f)
            // Now Playing logo atrás da frente da onda de capas
            val sheetT = ((elapsed - 250f) / (durationMs - 250f)).coerceIn(0f, 1f)
            lift.floatValue = FastOutSlowInEasing.transform(sheetT)
            if (elapsed >= durationMs + 80) break
        }
        lift.floatValue = 1f
        onFinished()
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.30f * (1f - progress)))
    ) {
        items.forEach { (path, xFrac, delayMs) ->
            val localT = ((progress * durationMs - delayMs) / (durationMs - delayMs).toFloat()).coerceIn(0f, 1f)
            if (localT <= 0f) return@forEach
            val eased = FastOutSlowInEasing.transform(localT)
            // Sobe de baixo da tela até acima do topo
            val y = screenH + coverSizePx - eased * (screenH + coverSizePx * 2.2f)
            val x = xFrac * screenW
            val rot = (eased - 0.5f) * 24f * if ((path.hashCode() and 1) == 0) 1f else -1f
            val scale = 0.9f + 0.15f * (1f - kotlin.math.abs(eased - 0.5f) * 2f)
            val alpha = when {
                localT < 0.08f -> localT / 0.08f
                localT > 0.85f -> ((1f - localT) / 0.15f).coerceIn(0f, 1f)
                else -> 1f
            }
            Box(
                Modifier
                    .graphicsLayer {
                        translationX = x - coverSizePx / 2f
                        translationY = y
                        rotationZ = rot
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    }
                    .size(coverSizeDp)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                ArtImage(path = path, size = coverSizeDp, shape = RoundedCornerShape(10.dp))
            }
        }
    }
}

@Composable
internal fun ArtImage(
    path: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp)
) {
    val ctx = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    // Sem File(path).exists() aqui: era I/O de disco (na pasta /storage/emulated/0, via FUSE)
    // na thread principal, uma vez por linha a cada recomposição/scroll.
    // Se o arquivo não existir, o Coil dispara onError e mostramos o ícone.
    var failed by remember(path) { mutableStateOf(false) }
    val request = remember(path, px) {
        if (path.isNullOrBlank()) null
        else ImageRequest.Builder(ctx)
            .data(path)
            .size(px, px)
            // Chave explícita: evita o Coil chamar File.lastModified() na thread principal
            .memoryCacheKey("$path@$px")
            .crossfade(false)
            .build()
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center
    ) {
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
                tint = Color.White.copy(alpha = 0.35f),
                modifier = Modifier.size(size * 0.45f)
            )
        }
    }
}

@Composable
private fun Header(
    title: String,
    showBack: Boolean,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenSettings: () -> Unit,
    onPlayAllShuffled: (() -> Unit)? = null,
    onOpenFileManager: (() -> Unit)? = null
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showBack) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Voltar")
            }
        }
        Text(
            text = title,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = if (showBack) 0.dp else 12.dp)
        )
        Box(
            Modifier
                .height(36.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.12f))
                .clickable(onClick = onOpenSearch)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = "Buscar",
                    modifier = Modifier.size(18.dp),
                    tint = Color.White.copy(0.85f)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Buscar",
                    fontSize = 13.sp,
                    color = Color.White.copy(0.7f)
                )
            }
        }
        if (onPlayAllShuffled != null) {
            IconButton(onClick = onPlayAllShuffled) {
                Icon(Icons.Rounded.Shuffle, contentDescription = "Tocar todas aleatório")
            }
        }
        if (onOpenFileManager != null) {
            IconButton(onClick = onOpenFileManager) {
                Image(
                    painter = painterResource(R.drawable.ic_header_files),
                    contentDescription = "Gerenciador de arquivos",
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        IconButton(onClick = onOpenHelp) {
            Image(
                painter = painterResource(R.drawable.ic_help_button),
                contentDescription = "Ajuda",
                modifier = Modifier.size(28.dp)
            )
        }
        IconButton(onClick = onOpenSettings) {
            Image(
                painter = painterResource(R.drawable.ic_header_settings),
                contentDescription = "Configurações",
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchResultsPanel(
    tracks: List<Track>,
    artists: List<Artist>,
    albums: List<Album>,
    genres: List<Genre>,
    query: String,
    searchPending: Boolean,
    searchHistory: List<String>,
    onHistorySelect: (String) -> Unit,
    onClearHistory: () -> Unit,
    onRemoveHistoryItem: (String) -> Unit = {},
    nowPlayingId: String?,
    bottomPadding: Dp,
    selectedIds: Set<String>,
    selectionMode: Boolean,
    staggerMs: Int = 50,
    onTrackClick: (Int, Track) -> Unit,
    onTrackLongClick: (Track) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenGenre: (String) -> Unit
) {
    val searchCtx = LocalContext.current
    val revealed = remember(query) { mutableSetOf<Int>() }
    // Pré-carrega as capas de TODOS os resultados (inclusive os fora da tela), com a mesma chave
    // de cache do ArtImage, para não aparecerem vazias ao rolar.
    val artPx = with(LocalDensity.current) { 48.dp.roundToPx() }
    LaunchedEffect(tracks, artists, albums, genres, artPx) {
        val paths = LinkedHashSet<String>()
        artists.take(20).forEach { a ->
            (ArtistMetaStore.cachedPhotoPath(a.name) ?: a.artPath)?.let { paths.add(it) }
        }
        albums.take(20).forEach { al -> al.artPath?.let { paths.add(it) } }
        genres.take(20).forEach { g -> g.artPath?.let { paths.add(it) } }
        tracks.forEach { t -> t.artPath?.let { paths.add(it) } }
        val loader = searchCtx.imageLoader
        for (path in paths.asSequence().filter { it.isNotBlank() }.take(SEARCH_PREFETCH_MAX)) {
            loader.enqueue(
                ImageRequest.Builder(searchCtx)
                    .data(path)
                    .size(artPx, artPx)
                    .memoryCacheKey("$path@$artPx")
                    .build()
            )
            kotlinx.coroutines.yield()
        }
    }
    if (query.isBlank()) {
        LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding)) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Pesquisas recentes",
                        modifier = Modifier.weight(1f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(0.6f)
                    )
                    if (searchHistory.isNotEmpty()) {
                        Text(
                            "Limpar",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 13.sp,
                            modifier = Modifier.clickable(onClick = onClearHistory).padding(6.dp)
                        )
                    }
                }
            }
            if (searchHistory.isEmpty()) {
                item {
                    Text(
                        "Os resultados em que você tocar aparecerão aqui.",
                        color = Color.White.copy(0.45f),
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                }
            } else {
                items(searchHistory, key = { it.lowercase() }) { term ->
                    var showItemMenu by remember(term) { mutableStateOf(false) }
                    Box(Modifier.fillMaxWidth()) {
                        Text(
                            term,
                            color = Color.White.copy(0.9f),
                            fontSize = 15.sp,
                            modifier = Modifier.fillMaxWidth()
                                .combinedClickable(
                                    onClick = { onHistorySelect(term) },
                                    onLongClick = { showItemMenu = true }
                                )
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        )
                        AppDropdownMenu(
                            expanded = showItemMenu,
                            onDismissRequest = { showItemMenu = false },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.appMenuOutline(RoundedCornerShape(14.dp))
                        ) {
                            LensMenuItem(
                                text = {
                                    Text("Limpar este item", color = MaterialTheme.colorScheme.onSurface)
                                },
                                onClick = {
                                    showItemMenu = false
                                    onRemoveHistoryItem(term)
                                }
                            )
                        }
                    }
                }
            }
        }
        return
    }
    val hasGroups = artists.isNotEmpty() || albums.isNotEmpty() || genres.isNotEmpty()
    if (!hasGroups && tracks.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                if (searchPending) "Pesquisando…" else "Nenhum resultado encontrado.",
                color = Color.White.copy(0.6f)
            )
        }
        return
    }
    // Categorias de resultado (sem aba "Tudo"): só aparecem os tipos que têm resultado.
    // Com mais de uma categoria, há uma barra com pílula arrastável e as páginas deslizam
    // horizontalmente, como na navegação principal. Com uma só, mostra a lista direto.
    val available = buildList {
        if (tracks.isNotEmpty()) add(SearchTab.TRACKS)
        if (artists.isNotEmpty()) add(SearchTab.ARTISTS)
        if (albums.isNotEmpty()) add(SearchTab.ALBUMS)
        if (genres.isNotEmpty()) add(SearchTab.GENRES)
    }
    val showTabs = available.size >= 2
    val availableState = androidx.compose.runtime.rememberUpdatedState(available)
    val pagerState = androidx.compose.foundation.pager.rememberPagerState(pageCount = { available.size })
    // Guarda a categoria atual para mantê-la quando o conjunto de categorias muda durante a busca.
    var lastTab by remember(query) { mutableStateOf(available.first()) }
    LaunchedEffect(pagerState) {
        androidx.compose.runtime.snapshotFlow { pagerState.settledPage }.collect { page ->
            availableState.value.getOrNull(page)?.let { lastTab = it }
        }
    }
    LaunchedEffect(available, query) {
        val idx = available.indexOf(lastTab).takeIf { it >= 0 } ?: 0
        if (idx != pagerState.currentPage) pagerState.scrollToPage(idx)
    }
    val counts = mapOf(
        SearchTab.TRACKS to tracks.size,
        SearchTab.ARTISTS to artists.size,
        SearchTab.ALBUMS to albums.size,
        SearchTab.GENRES to genres.size
    )
    val revealedByTab = remember(query) { mutableMapOf<SearchTab, MutableSet<Int>>() }
    val tabScope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize()) {
        if (showTabs) {
            SearchTypeTabs(
                tabs = available,
                pagerState = pagerState,
                counts = counts,
                onSelect = { index -> tabScope.launch { pagerState.animateScrollToPage(index) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
        Box(Modifier.weight(1f)) {
            androidx.compose.foundation.pager.HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = showTabs && !selectionMode,
                key = { page -> available.getOrNull(page)?.name ?: page }
            ) { page ->
                val tab = available.getOrNull(page)
                if (tab != null) {
                    val pageRevealed = revealedByTab.getOrPut(tab) { mutableSetOf() }
                    if (tab == SearchTab.TRACKS) {
                        TrackList(
                            tracks = tracks,
                            nowPlayingId = nowPlayingId,
                            bottomPadding = bottomPadding,
                            showTrackNumbers = false,
                            selectedIds = selectedIds,
                            selectionMode = selectionMode,
                            onClick = onTrackClick,
                            onLongClick = onTrackLongClick,
                            showAlphabetScroller = false,
                            staggerAppear = true,
                            staggerMs = staggerMs,
                            staggerRevealed = pageRevealed
                        )
                    } else {
                        SearchGroupedList(
                            // Sem barra (categoria única) o cabeçalho diz o que é; com barra, é redundante.
                            showHeaders = !showTabs,
                            limit = Int.MAX_VALUE,
                            tracks = emptyList(),
                            artists = if (tab == SearchTab.ARTISTS) artists else emptyList(),
                            albums = if (tab == SearchTab.ALBUMS) albums else emptyList(),
                            genres = if (tab == SearchTab.GENRES) genres else emptyList(),
                            nowPlayingId = nowPlayingId,
                            bottomPadding = bottomPadding,
                            selectedIds = selectedIds,
                            selectionMode = selectionMode,
                            staggerMs = staggerMs,
                            revealed = pageRevealed,
                            onTrackClick = onTrackClick,
                            onTrackLongClick = onTrackLongClick,
                            onOpenArtist = onOpenArtist,
                            onOpenAlbum = onOpenAlbum,
                            onOpenGenre = onOpenGenre
                        )
                    }
                }
            }
        }
    }
}

private enum class SearchTab(val label: String) {
    TRACKS("Músicas"),
    ARTISTS("Artistas"),
    ALBUMS("Álbuns"),
    GENRES("Gêneros")
}

/**
 * Barra de categorias em estilo liquid glass, com uma pílula ARRASTÁVEL como a da navegação
 * principal: segure a pílula e deslize para trocar de categoria (o conteúdo acompanha o dedo);
 * ao soltar ela encaixa na categoria mais próxima, considerando a velocidade do gesto. Também
 * acompanha o deslize horizontal da própria lista e rola a barra para manter a aba visível.
 *
 * ATENÇÃO: estas abas ficam DENTRO do conteúdo que o app grava como fundo do vidro (backdrop);
 * um GlassSurface aqui desenharia a camada dentro dela mesma e derruba o app. Por isso o vidro
 * é desenhado (fosco, com borda e brilho), como no índice alfabético.
 */
@Composable
private fun SearchTypeTabs(
    tabs: List<SearchTab>,
    pagerState: androidx.compose.foundation.pager.PagerState,
    counts: Map<SearchTab, Int>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val n = tabs.size
    val barShape = RoundedCornerShape(26.dp)
    val tabShape = RoundedCornerShape(22.dp)
    val density = LocalDensity.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val padPx = with(density) { 4.dp.toPx() }
    val growPx = with(density) { 8.dp.toPx() }

    // Posição/tamanho de cada aba (px) medidos na raiz; relativos ao contêiner na hora de usar.
    val lefts = remember(n) { mutableStateListOf<Float>().apply { repeat(n) { add(0f) } } }
    val widths = remember(n) { mutableStateListOf<Float>().apply { repeat(n) { add(0f) } } }
    var tabH by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var containerX by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var barW by remember { mutableStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var pressed by remember { mutableStateOf(false) }
    val pressAnim by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.55f, stiffness = 450f),
        label = "searchPillPress"
    )

    val maxFraction = (n - 1).coerceAtLeast(0).toFloat()
    // Posição contínua (em "índice de aba"): do dedo enquanto arrasta; senão, da página.
    val fraction = {
        if (dragging) dragFraction
        else (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, maxFraction)
    }
    fun relLeft(i: Int) = lefts[i] - containerX
    val pillLeft = {
        val f = fraction()
        val i = f.toInt().coerceIn(0, n - 1)
        val j = (i + 1).coerceAtMost(n - 1)
        val t = f - i
        androidx.compose.ui.util.lerp(relLeft(i), relLeft(j), t)
    }
    val pillBaseW = {
        val f = fraction()
        val i = f.toInt().coerceIn(0, n - 1)
        val j = (i + 1).coerceAtMost(n - 1)
        androidx.compose.ui.util.lerp(widths[i], widths[j], f - i)
    }
    // Distância entre os centros das abas vizinhas à posição f (usada para converter px em abas)
    fun stepAt(f: Float): Float {
        val i = f.toInt().coerceIn(0, n - 1)
        val j = (i + 1).coerceAtMost(n - 1)
        val ci = relLeft(i) + widths[i] / 2f
        val cj = relLeft(j) + widths[j] / 2f
        val s = cj - ci
        return if (s > 1f) s else widths[i].coerceAtLeast(1f)
    }

    // Mantém a aba atual visível quando a barra rola
    val selectedPage = pagerState.currentPage
    LaunchedEffect(selectedPage, barW, widths.sum(), dragging) {
        if (!dragging && barW > 0 && selectedPage in 0 until n && widths[selectedPage] > 0f) {
            val center = padPx + relLeft(selectedPage) + widths[selectedPage] / 2f
            val target = (center - barW / 2f).toInt().coerceIn(0, scrollState.maxValue)
            scrollState.animateScrollTo(target)
        }
    }

    Box(
        modifier
            .clip(barShape)
            .background(ScrollerGlassFill)
            .border(1.dp, ScrollerGlassRim, barShape)
            .onSizeChanged { barW = it.width }
    ) {
        Box(Modifier.horizontalScroll(scrollState)) {
            Box(
                Modifier
                    .padding(4.dp)
                    .onGloballyPositioned { containerX = it.positionInRoot().x }
                    .pointerInput(n) {
                        val slop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            // Só arrasta quando o dedo começa na pílula; fora dela a barra rola normalmente
                            val pillCenter = pillLeft() + pillBaseW() / 2f
                            val onPill = kotlin.math.abs(down.position.x - pillCenter) <= pillBaseW() / 2f + slop
                            if (!onPill) return@awaitEachGesture
                            val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                            tracker.addPosition(down.uptimeMillis, down.position)
                            pressed = true
                            var started = false
                            var cancelled = false
                            var lastX = down.position.x
                            var lastIdx = -1
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null) { cancelled = true; break }
                                if (!change.pressed) break
                                tracker.addPosition(change.uptimeMillis, change.position)
                                val x = change.position.x
                                if (!started && kotlin.math.abs(x - down.position.x) > slop) {
                                    started = true
                                    dragFraction = fraction()
                                    dragging = true
                                    lastX = x
                                    lastIdx = Math.round(dragFraction)
                                }
                                if (started) {
                                    change.consume()
                                    val step = stepAt(dragFraction)
                                    dragFraction = (dragFraction + (x - lastX) / step).coerceIn(0f, maxFraction)
                                    lastX = x
                                    val f = dragFraction
                                    val page = Math.round(f).coerceIn(0, n - 1)
                                    // O conteúdo acompanha a pílula
                                    scope.launch { pagerState.scrollToPage(page, (f - page).coerceIn(-0.5f, 0.5f)) }
                                    if (page != lastIdx) {
                                        haptic.performHapticFeedback(
                                            androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove
                                        )
                                        lastIdx = page
                                    }
                                }
                            }
                            pressed = false
                            if (started) {
                                val vx = if (cancelled) 0f else tracker.calculateVelocity().x
                                val f = dragFraction
                                val idx = Math.round(f + vx * 0.10f / stepAt(f)).coerceIn(0, n - 1)
                                dragging = false
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            }
                        }
                    }
            ) {
                // Pílula de vidro (desenhada) que desliza sob as abas
                Box(
                    Modifier
                        .offset {
                            androidx.compose.ui.unit.IntOffset(
                                (pillLeft() - growPx * pressAnim / 2f).toInt(), 0
                            )
                        }
                        .layout { measurable, _ ->
                            val w = (pillBaseW() + growPx * pressAnim).toInt().coerceAtLeast(0)
                            val h = tabH.toInt().coerceAtLeast(0)
                            val placeable = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(w, h))
                            layout(w, h) { placeable.place(0, 0) }
                        }
                        .clip(tabShape)
                        .background(Color.White.copy(alpha = 0.24f + 0.08f * pressAnim))
                        .border(1.dp, Color.White.copy(alpha = 0.45f), tabShape)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    tabs.forEachIndexed { index, tab ->
                        val isSel = index == selectedPage
                        val textColor by animateColorAsState(
                            targetValue = if (isSel) Color.White else Color.White.copy(alpha = 0.7f),
                            animationSpec = tween(180),
                            label = "searchTabText"
                        )
                        Row(
                            Modifier
                                .onGloballyPositioned { c ->
                                    val x = c.positionInRoot().x
                                    val w = c.size.width.toFloat()
                                    if (index < lefts.size && lefts[index] != x) lefts[index] = x
                                    if (index < widths.size && widths[index] != w) widths[index] = w
                                    val h = c.size.height.toFloat()
                                    if (tabH != h) tabH = h
                                }
                                .clip(tabShape)
                                .clickable { onSelect(index) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                tab.label,
                                fontSize = 14.sp,
                                fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                color = textColor,
                                maxLines = 1
                            )
                            val count = counts[tab] ?: 0
                            if (count > 0) {
                                Text(
                                    "  $count",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = if (isSel) 0.8f else 0.5f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchGroupedList(
    showHeaders: Boolean,
    limit: Int,
    tracks: List<Track>,
    artists: List<Artist>,
    albums: List<Album>,
    genres: List<Genre>,
    nowPlayingId: String?,
    bottomPadding: Dp,
    selectedIds: Set<String>,
    selectionMode: Boolean,
    staggerMs: Int,
    revealed: MutableSet<Int>,
    onTrackClick: (Int, Track) -> Unit,
    onTrackLongClick: (Track) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenGenre: (String) -> Unit
) {
    val artistsLimited = artists.take(limit)
    val albumsLimited = albums.take(limit)
    val genresLimited = genres.take(limit)
    LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding)) {
        if (artistsLimited.isNotEmpty()) {
            if (showHeaders) item {
                Text(
                    "Artistas",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(0.55f),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }
            itemsIndexed(artistsLimited) { index, a ->
                val metaImg = ArtistMetaStore.cachedPhotoPath(a.name)
                val art = metaImg ?: a.artPath
                StaggeredSearchItem(index = index, staggerMs = staggerMs, revealed = revealed) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onOpenArtist(a.name) }
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtImage(path = art, size = 48.dp, shape = CircleShape)
                        Column(Modifier.weight(1f).padding(start = 14.dp)) {
                            Text(a.name, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                faixas(a.trackCount),
                                fontSize = 13.sp,
                                color = Color.White.copy(0.6f)
                            )
                        }
                    }
                }
            }
        }
        if (albumsLimited.isNotEmpty()) {
            if (showHeaders) item {
                Text(
                    "Álbuns",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(0.55f),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }
            itemsIndexed(albumsLimited) { index, al ->
                StaggeredSearchItem(index = artistsLimited.size + index, staggerMs = staggerMs, revealed = revealed) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAlbum("album-key::${al.key}") }
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtImage(path = al.artPath, size = 48.dp, shape = RoundedCornerShape(10.dp))
                        Column(Modifier.weight(1f).padding(start = 14.dp)) {
                            Text(al.name, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${al.artist} · ${faixas(al.trackCount)}",
                                fontSize = 13.sp,
                                color = Color.White.copy(0.6f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        if (genresLimited.isNotEmpty()) {
            if (showHeaders) item {
                Text(
                    "Gêneros",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(0.55f),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }
            itemsIndexed(genresLimited) { index, g ->
                StaggeredSearchItem(index = artistsLimited.size + albumsLimited.size + index, staggerMs = staggerMs, revealed = revealed) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onOpenGenre(g.name) }
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtImage(path = g.artPath, size = 48.dp, shape = RoundedCornerShape(10.dp))
                        Column(Modifier.weight(1f).padding(start = 14.dp)) {
                            Text(g.name, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                faixas(g.trackCount),
                                fontSize = 13.sp,
                                color = Color.White.copy(0.6f)
                            )
                        }
                    }
                }
            }
        }
        if (tracks.isNotEmpty()) {
            if (showHeaders) item {
                Text(
                    "Faixas",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(0.55f),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }
            itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                val itemIndex = artistsLimited.size + albumsLimited.size + genresLimited.size + index
                val active = track.id == nowPlayingId
                val selected = track.id in selectedIds
                StaggeredSearchItem(index = itemIndex, staggerMs = staggerMs, revealed = revealed) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(if (selected) Color.White.copy(alpha = 0.12f) else Color.Transparent)
                            .combinedClickable(
                                onClick = { onTrackClick(index, track) },
                                onLongClick = { onTrackLongClick(track) }
                            )
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectionMode) {
                            Box(
                                Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Text("✓", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                        }
                        ArtImage(path = track.artPath, size = 48.dp)
                        Column(Modifier.weight(1f).padding(start = 14.dp)) {
                            Text(
                                track.title,
                                fontSize = 16.sp,
                                color = if (active) MaterialTheme.colorScheme.primary else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${track.artist} · ${track.album}",
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.6f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            formatDuration(track.duration),
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SearchHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onClose) {
            Icon(Icons.Rounded.ArrowBack, contentDescription = "Fechar busca")
        }
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 18.sp),
            cursorBrush = SolidColor(Color.White),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            decorationBox = { inner ->
                Box {
                    if (query.isEmpty()) {
                        Text("Buscar músicas…", color = Color.White.copy(0.45f), fontSize = 18.sp)
                    }
                    inner()
                }
            }
        )
        if (query.isNotEmpty()) {
            IconButton(onClick = { onQueryChange("") }) {
                Icon(Icons.Rounded.Close, contentDescription = "Limpar")
            }
        }
    }
}

@Composable
private fun GroupList(items: List<GroupItem>, bottomPadding: Dp, onClick: (String) -> Unit) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val firstLetterOrder = LocalFirstLetterOrder.current
    var draggedLetter by remember { mutableStateOf<Char?>(null) }
    val currentLetter by remember(items, listState, firstLetterOrder) {
        androidx.compose.runtime.derivedStateOf {
            items.getOrNull(listState.firstVisibleItemIndex)?.title
                ?.let { AlphaSort.indexLetter(it, 0, firstLetterOrder) }
        }
    }
    val scrollerLabels = remember(items) { items.map { it.title } }
    // Só esta lista recompõe quando uma foto de artista muda (não a tela inteira)
    val photoVersion = ArtistMetaStore.photoVersion.collectAsStateWithLifecycle().value
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding, end = 20.dp)
        ) {
            items(items, key = { it.key }, contentType = { "group" }) { item ->
                val dimmed = draggedLetter != null &&
                    AlphaSort.indexLetter(item.title, 0, firstLetterOrder) != draggedLetter
                GroupRow(item, photoVersion, onClick, dimmed)
            }
        }
        AlphabetScrollerSlot(
            labels = scrollerLabels,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .padding(top = 12.dp, bottom = AlphabetScrollerBottomGap, end = 2.dp),
            onScrollTo = { idx ->
                scope.launch { listState.scrollToItem(idx.coerceIn(0, items.lastIndex.coerceAtLeast(0))) }
            },
            currentLetter = currentLetter,
            onActiveLetterChange = { draggedLetter = it }
        )
    }
}

@Composable
private fun GroupRow(item: GroupItem, photoVersion: Int, onClick: (String) -> Unit, dimmed: Boolean = false) {
    val rowAlpha by animateFloatAsState(
        targetValue = if (dimmed) 0.30f else 1f,
        animationSpec = tween(140),
        label = "alphabetDim"
    )
    val art = remember(item.photoName, item.artPath, photoVersion) {
        item.photoName?.let { ArtistMetaStore.cachedPhotoPath(it) } ?: item.artPath
    }
    Row(
        Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = rowAlpha }
            .clickable { onClick(item.key) }
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtImage(
            path = art,
            size = 56.dp,
            shape = if (item.round) CircleShape else RoundedCornerShape(10.dp)
        )
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(item.title, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                item.subtitle,
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Índices da primeira ocorrência de cada letra e de cada prefixo de 2 letras (DA, DB…). */
private class AlphaIndex(
    val letters: Map<Char, Int>,
    val prefixes: Map<Char, Map<Char, Int>>
) {
    val isEmpty get() = letters.isEmpty()
}

/**
 * Índices de posição do índice lateral: a primeira faixa de cada letra (A–Z ou '#') e a
 * primeira faixa de cada prefixo de duas letras (DA, DB…).
 * Com [firstLetterOrder] ativo, símbolos no começo do texto (&, (, ', ♪…) não contam e
 * acentos valem pela letra base — igual à ordenação das listas (Configurações › Biblioteca).
 */
private fun buildAlphaIndex(labels: List<String>, firstLetterOrder: Boolean): AlphaIndex {
    val letters = linkedMapOf<Char, Int>()
    val prefixes = linkedMapOf<Char, LinkedHashMap<Char, Int>>()
    labels.forEachIndexed { index, raw ->
        val first = AlphaSort.indexLetter(raw, 0, firstLetterOrder)
        if (first !in letters) letters[first] = index
        if (first != '#') {
            val second = AlphaSort.indexLetter(raw, 1, firstLetterOrder)
            val map = prefixes.getOrPut(first) { linkedMapOf() }
            if (second !in map) map[second] = index
        }
    }
    return AlphaIndex(letters, prefixes)
}

/**
 * Arrasto em andamento no índice alfabético. Enquanto ativo, a barra de navegação de vidro
 * se esconde para não cobrir a lista; volta ao soltar (ver [IndexScrollerDrag] na tela).
 */
internal object IndexScrollerDrag {
    var active by androidx.compose.runtime.mutableStateOf(false)
}

/** Espaço livre abaixo do índice, para o Z não ficar colado no fim da tela. */
private val AlphabetScrollerBottomGap = 56.dp

/** Largura reservada: trilho (24) + espaço (6) + mini trilho (30) + língua (62) + folga. */
private val AlphabetScrollerTotalWidth = 130.dp

private val AlphabetLetters = listOf('#') + ('A'..'Z').toList()

/** Altura de cada inicial do mini trilho: poucas iniciais = trilho curto, muitas = trilho alto. */
private val DetailPrefixItemHeight = 22.dp

/**
 * Segundas letras que realmente existem em [letter] (DA, DB…), na ordem do índice.
 * Iniciais sem músicas simplesmente não aparecem no mini trilho.
 */
private fun secondKeysOf(index: AlphaIndex, letter: Char): List<Char> {
    val map = index.prefixes[letter] ?: return emptyList()
    return AlphabetLetters.filter { it in map }
}

/** Geometria do mini trilho de prefixos: qual inicial está sob o dedo, e onde o trilho fica. */
private class DetailRail(val prefixIndex: Int, val topPx: Float, val heightPx: Float)

/**
 * Mini trilho com altura adaptada ao número de iniciais, centralizado no dedo (e preso
 * dentro do trilho principal). A posição do dedo escolhe a inicial na mesma proporção,
 * então o desenho e o toque batem.
 */
private fun detailRailAt(y: Float, trackH: Float, itemPx: Float, count: Int): DetailRail {
    val h = trackH.coerceAtLeast(1f)
    if (count <= 0) return DetailRail(-1, 0f, 0f)
    val slots = count.coerceAtLeast(2) // folga mínima para o vidro não ficar apertado
    val railH = (slots * itemPx).coerceAtMost(h)
    val top = (y - railH / 2f).coerceIn(0f, (h - railH).coerceAtLeast(0f))
    val rel = ((y - top) / railH.coerceAtLeast(1f)).coerceIn(0f, 0.9999f)
    return DetailRail((rel * count).toInt().coerceIn(0, count - 1), top, railH)
}

/** Aparência de vidro do índice (o conteúdo da lista não pode ser amostrado aqui, então é um vidro "fosco" desenhado). */
private val ScrollerGlassFill = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.11f))
)
private val ScrollerGlassRim = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.35f))
)
private val TongueGlassFill = Brush.horizontalGradient(
    listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.20f))
)

/**
 * Barrinha na cor dominante + letras discretas; arrastar/tocar rola a lista.
 * Bolha da letra ativa ao lado do dedo.
 */
@Composable
private fun ClassicAlphabetScroller(
    index: AlphaIndex,
    modifier: Modifier = Modifier,
    onScrollTo: (Int) -> Unit
) {
    val present = remember(index) {
        AlphabetLetters.filter { it in index.letters }
    }
    if (present.isEmpty()) return
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val accent = LocalAppColors.current.accent
    // Garante contraste: se o accent for muito escuro, usa branco
    val barColor = remember(accent) {
        val l = 0.2126f * accent.red + 0.7152f * accent.green + 0.0722f * accent.blue
        if (l < 0.35f) Color.White.copy(0.85f) else accent
    }
    var active by remember { mutableStateOf<Char?>(null) }
    var trackH by remember { mutableFloatStateOf(1f) }
    var fingerY by remember { mutableFloatStateOf(0f) }

    fun select(y: Float) {
        fingerY = y
        val h = trackH.coerceAtLeast(1f)
        val frac = (y / h).coerceIn(0f, 0.9999f)
        val i = (frac * present.size).toInt().coerceIn(0, present.lastIndex)
        val letter = present[i]
        if (letter != active) {
            active = letter
            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
            index.letters[letter]?.let(onScrollTo)
        }
    }

    Box(
        modifier
            .width(28.dp)
            .fillMaxHeight()
            .padding(vertical = 6.dp)
            .onGloballyPositioned { trackH = it.size.height.toFloat() }
            .pointerInput(present) {
                detectTapGestures { offset -> select(offset.y) }
            }
            .pointerInput(present) {
                detectVerticalDragGestures(
                    onDragStart = { offset -> select(offset.y) },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        select(change.position.y)
                    },
                    onDragEnd = { active = null },
                    onDragCancel = { active = null }
                )
            }
    ) {
        // Barrinha vertical (sempre visível)
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .width(5.dp)
                .fillMaxHeight()
                .padding(end = 2.dp)
                .clip(RoundedCornerShape(50))
                .background(barColor.copy(alpha = if (active != null) 1f else 0.75f))
        )
        // Letras discretas à esquerda da barrinha
        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            present.forEach { letter ->
                val isActive = letter == active
                Text(
                    text = letter.toString(),
                    color = if (isActive) barColor else Color.White.copy(0.55f),
                    fontSize = if (isActive) 11.sp else 9.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
        val letter = active
        if (letter != null && trackH > 1f) {
            val bubbleY = (fingerY - 16f).coerceIn(0f, (trackH - 32f).coerceAtLeast(0f))
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .offset { androidx.compose.ui.unit.IntOffset(0, bubbleY.toInt()) }
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(barColor)
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letter.toString(),
                    color = Color.Black,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Estilo Slim: barra fina na borda direita (trilho discreto + alça na cor do tema). Ao arrastar,
 * a alça engrossa e um balão com a letra aparece à esquerda, com o canto inferior direito reto
 * apontando para a alça. Só a faixa estreita da borda recebe toque; o resto da área reservada
 * deixa os gestos passarem para a lista.
 */
@Composable
private fun SlimAlphabetScroller(
    index: AlphaIndex,
    modifier: Modifier = Modifier,
    currentLetter: Char? = null,
    onActiveLetterChange: (Char?) -> Unit = {},
    onScrollTo: (Int) -> Unit
) {
    val present = remember(index) { AlphabetLetters.filter { it in index.letters } }
    if (present.isEmpty()) return
    val density = LocalDensity.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val accent = LocalAppColors.current.accent
    val barColor = remember(accent) {
        val l = 0.2126f * accent.red + 0.7152f * accent.green + 0.0722f * accent.blue
        if (l < 0.35f) Color.White.copy(0.9f) else accent
    }
    val onBar = remember(barColor) {
        val l = 0.2126f * barColor.red + 0.7152f * barColor.green + 0.0722f * barColor.blue
        if (l > 0.55f) Color.Black else Color.White
    }
    var dragging by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf<Char?>(null) }
    var shownLetter by remember { mutableStateOf('A') }
    var trackH by remember { mutableFloatStateOf(1f) }
    var fingerY by remember { mutableFloatStateOf(0f) }
    val restFrac = remember(currentLetter, present) {
        val target = currentLetter?.let { AlphabetLetters.indexOf(it) } ?: 0
        val nearest = present.indices.minByOrNull { i ->
            kotlin.math.abs(AlphabetLetters.indexOf(present[i]) - target)
        } ?: 0
        if (present.size <= 1) 0f else nearest.toFloat() / (present.lastIndex)
    }
    val syncedRestFrac by animateFloatAsState(
        targetValue = restFrac,
        animationSpec = tween(180),
        label = "slimScrollSync"
    )

    DisposableEffect(Unit) {
        onDispose { IndexScrollerDrag.active = false }
    }

    val bubbleAnim by animateFloatAsState(
        if (dragging && active != null) 1f else 0f,
        androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 520f),
        label = "slimBubble"
    )
    val thumbGrow by animateFloatAsState(
        if (dragging) 1f else 0f,
        tween(120),
        label = "slimThumb"
    )
    val thumbHeight by animateDpAsState(
        if (dragging) 52.dp else 34.dp,
        tween(120),
        label = "slimThumbHeight"
    )

    val bubbleSize = 54.dp
    val bubblePx = with(density) { bubbleSize.toPx() }
    val vPadPx = with(density) { 6.dp.toPx() }

    fun select(y: Float) {
        val h = trackH.coerceAtLeast(1f)
        fingerY = y.coerceIn(0f, h)
        val frac = (y / h).coerceIn(0f, 0.9999f)
        val letter = present[(frac * present.size).toInt().coerceIn(0, present.lastIndex)]
        if (letter != active) {
            active = letter
            shownLetter = letter
            onActiveLetterChange(letter)
            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
            index.letters[letter]?.let(onScrollTo)
        }
    }

    Box(modifier) {
        val currentThumbHPx = with(density) { thumbHeight.toPx() }
        val centerY = if (dragging) fingerY else syncedRestFrac * trackH
        val thumbTop = (centerY - currentThumbHPx / 2f).coerceIn(0f, (trackH - currentThumbHPx).coerceAtLeast(0f))

        // Faixa de toque estreita, colada na borda
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .width(28.dp)
                .fillMaxHeight()
                .padding(vertical = 6.dp)
                .onSizeChanged { trackH = it.height.toFloat() }
                .pointerInput(present) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        dragging = true
                        IndexScrollerDrag.active = true
                        active = null
                        onActiveLetterChange(null)
                        select(down.position.y)
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                change.consume()
                                select(change.position.y)
                            }
                        } finally {
                            dragging = false
                            IndexScrollerDrag.active = false
                            active = null
                            onActiveLetterChange(null)
                        }
                    }
                }
        ) {
            // Trilho discreto
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 4.dp)
                    .width(2.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.04f),
                                barColor.copy(alpha = if (dragging) 0.26f else 0.13f),
                                Color.White.copy(alpha = 0.04f)
                            )
                        )
                    )
            )
            // Alça
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 3.dp)
                    .offset { androidx.compose.ui.unit.IntOffset(0, thumbTop.toInt()) }
                    .width((3f + 3f * thumbGrow).dp)
                    .height(thumbHeight)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(barColor.copy(alpha = if (dragging) 0.72f else 0.52f), barColor)
                        )
                    )
            )
        }

        // Balão da letra: canto inferior direito reto, apontando para a alça
        if (bubbleAnim > 0.01f) {
            val bubbleTop = (centerY - bubblePx + with(density) { 12.dp.toPx() })
                .coerceIn(0f, (trackH - bubblePx).coerceAtLeast(0f)) + vPadPx
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset {
                        androidx.compose.ui.unit.IntOffset(
                            -(bubbleSize + 16.dp).roundToPx(),
                            bubbleTop.toInt()
                        )
                    }
                    .graphicsLayer {
                        alpha = bubbleAnim.coerceIn(0f, 1f)
                        scaleX = 0.6f + 0.4f * bubbleAnim
                        scaleY = 0.6f + 0.4f * bubbleAnim
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 1f)
                    }
                    .size(bubbleSize)
                    .clip(
                        RoundedCornerShape(
                            topStart = 27.dp, topEnd = 27.dp,
                            bottomStart = 27.dp, bottomEnd = 4.dp
                        )
                    )
                    .background(barColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = shownLetter.toString(),
                    color = onBar,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Índice alfabético lateral em vidro.
 * - Arraste para cima/baixo: uma "língua" de vidro sai de dentro do trilho, colada nele, com a letra.
 * - Ainda arrastando, deslize para a ESQUERDA: abre um mini trilho com os prefixos da letra (DA, DB…).
 *   Volte para a direita para retornar às letras.
 * - Só entram no mini trilho as iniciais com músicas: o vidro fica curto com poucas e alto com muitas.
 * - Enquanto se desliza, [IndexScrollerDrag] fica ativo e a barra de navegação se esconde.
 */
@Composable
private fun AlphabetFastScroller(
    labels: List<String>,
    modifier: Modifier = Modifier,
    backdrop: GraphicsLayer? = null,
    firstLetterOrder: Boolean = false,
    currentLetter: Char? = null,
    onActiveLetterChange: (Char?) -> Unit = {},
    onScrollTo: (Int) -> Unit
) {
    val articlesSig = LocalArticlesSignature.current
    val index = remember(labels, firstLetterOrder, articlesSig) { buildAlphaIndex(labels, firstLetterOrder) }
    if (index.isEmpty) return
    val scrollerStyle = LocalAlphabetScrollerStyle.current
    if (scrollerStyle == MusicViewModel.AlphabetScrollerStyle.CLASSIC) {
        ClassicAlphabetScroller(
            index = index,
            modifier = modifier,
            onScrollTo = onScrollTo
        )
        return
    }
    if (scrollerStyle == MusicViewModel.AlphabetScrollerStyle.SLIM) {
        SlimAlphabetScroller(
            index = index,
            modifier = modifier,
            currentLetter = currentLetter,
            onActiveLetterChange = onActiveLetterChange,
            onScrollTo = onScrollTo
        )
        return
    }
    val density = LocalDensity.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current

    val trackW = 24.dp
    val miniW = 30.dp
    val gap = 6.dp
    val tongueW = 62.dp
    val tongueBodyH = 46.dp
    val flare = 10.dp
    val swipePx = with(density) { 34.dp.toPx() }
    val detailItemPx = with(density) { DetailPrefixItemHeight.toPx() }

    var dragging by remember { mutableStateOf(false) }
    var fingerY by remember { mutableFloatStateOf(0f) }
    var trackHeightPx by remember { mutableFloatStateOf(1f) }
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    var detailLetter by remember { mutableStateOf<Char?>(null) }
    var detailAnchorY by remember { mutableFloatStateOf(0f) }
    var activePrefix by remember { mutableStateOf<Char?>(null) }

    // Se o índice sumir no meio de um arrasto (troca de aba, por exemplo), a barra volta.
    DisposableEffect(Unit) {
        onDispose { IndexScrollerDrag.active = false }
    }

    val springy = androidx.compose.animation.core.spring<Float>(dampingRatio = 0.55f, stiffness = 520f)
    val emerge by animateFloatAsState(if (dragging) 1f else 0f, springy, label = "emerge")
    val detailProgress by animateFloatAsState(
        if (detailLetter != null) 1f else 0f,
        androidx.compose.animation.core.spring(dampingRatio = 0.62f, stiffness = 420f),
        label = "detail"
    )
    val animY by animateFloatAsState(
        fingerY,
        androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 900f),
        label = "tongueY"
    )
    // Esticamento: quanto mais a língua fica "atrasada" em relação ao dedo, mais ela se alonga
    val lagPx = with(density) { 70.dp.toPx() }
    val stretch = (kotlin.math.abs(fingerY - animY) / lagPx).coerceIn(0f, 0.4f)

    fun select(y: Float, dx: Float) {
        val h = trackHeightPx.coerceAtLeast(1f)
        fingerY = y.coerceIn(0f, h)
        val letter = letterAtY(y, h)
        // Entrar/sair do modo detalhado
        val canDetail = activeLetter?.let { it != '#' && index.prefixes[it].orEmpty().isNotEmpty() } == true
        if (detailLetter == null && dx < -swipePx && canDetail) {
            detailLetter = activeLetter
            detailAnchorY = fingerY
            activePrefix = null
            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
        } else if (detailLetter != null && dx > -swipePx * 0.4f) {
            detailLetter = null
            activePrefix = null
            activeLetter = null
        }
        val d = detailLetter
        if (d != null) {
            // O trilho não segue o dedo: permanece ancorado à letra de origem. O toque é
            // mapeado dentro dessa geometria fixa, com clamp nas extremidades.
            val keys = secondKeysOf(index, d)
            val rail = detailRailAt(detailAnchorY, h, detailItemPx, keys.size)
            val rel = ((y - rail.topPx) / rail.heightPx.coerceAtLeast(1f)).coerceIn(0f, 0.9999f)
            val prefixIndex = (rel * keys.size).toInt().coerceIn(0, keys.lastIndex)
            val p = keys.getOrNull(prefixIndex)
            if (p != null && p != activePrefix) {
                activePrefix = p
                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                index.prefixes[d]?.get(p)?.let(onScrollTo)
            }
        } else if (letter != activeLetter) {
            activeLetter = letter
            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
            index.letters[letter]?.let(onScrollTo)
        }
    }

    Box(modifier.width(AlphabetScrollerTotalWidth)) {
        // ---------- Mini trilho de prefixos: só as iniciais com músicas ----------
        val shownDetail = detailLetter ?: activeLetter
        val detailKeys = if (detailProgress > 0.01f && shownDetail != null) {
            secondKeysOf(index, shownDetail)
        } else {
            emptyList()
        }
        if (detailKeys.isNotEmpty()) {
            // Altura conforme o número de iniciais; âncora permanece na letra de origem.
            val rail = detailRailAt(detailAnchorY, trackHeightPx, detailItemPx, detailKeys.size)
            val railHDp = with(density) { rail.heightPx.toDp() }
            ScrollerGlass(
                backdrop = backdrop,
                shape = RoundedCornerShape(50),
                style = ScrollerTrackStyle,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset {
                        androidx.compose.ui.unit.IntOffset(
                            x = -(trackW + gap).roundToPx(),
                            y = rail.topPx.toInt()
                        )
                    }
                    .width(miniW)
                    .height(railHDp)
                    .graphicsLayer {
                        alpha = detailProgress.coerceIn(0f, 1f)
                        translationX = (1f - detailProgress) * (trackW + gap).toPx()
                        scaleX = 0.6f + 0.4f * detailProgress
                        scaleY = 0.85f + 0.15f * detailProgress
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0.5f)
                    }
            ) {
                Column(Modifier.fillMaxSize()) {
                    detailKeys.forEach { second ->
                        val active = activePrefix == second && detailLetter != null
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$shownDetail${if (second == '#') "·" else second.lowercaseChar()}",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) Color.Transparent else Color.White.copy(0.85f),
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }
            } // ScrollerGlass
        }

        // ---------- Trilho principal ----------
        val activeIdx = activeLetter?.let { AlphabetLetters.indexOf(it) } ?: -1
        ScrollerGlass(
            backdrop = backdrop,
            shape = RoundedCornerShape(50),
            style = ScrollerTrackStyle,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(trackW)
                .fillMaxHeight()
                .graphicsLayer {
                    scaleX = 1f + 0.12f * emerge
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0.5f)
                }
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { trackHeightPx = it.height.toFloat() }
                .pointerInput(index) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val startX = down.position.x
                        dragging = true
                        // Barra de navegação se esconde enquanto o índice está sendo deslizado
                        IndexScrollerDrag.active = true
                        detailLetter = null
                        activePrefix = null
                        activeLetter = null
                        select(down.position.y, 0f)
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                change.consume()
                                select(change.position.y, change.position.x - startX)
                            }
                        } finally {
                            dragging = false
                            IndexScrollerDrag.active = false
                            detailLetter = null
                            activePrefix = null
                            activeLetter = null
                        }
                    }
                }
                .padding(vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AlphabetLetters.forEachIndexed { i, letter ->
                val present = letter in index.letters
                val dist = if (activeIdx < 0 || detailLetter != null) 99 else kotlin.math.abs(i - activeIdx)
                val falloff = (1f - dist / 3f).coerceIn(0f, 1f)
                val scale by animateFloatAsState(1f + 0.45f * falloff * falloff, springy, label = "lt")
                Text(
                    text = letter.toString(),
                    fontSize = 10.sp,
                    fontWeight = if (present) FontWeight.SemiBold else FontWeight.Medium,
                    color = when {
                        dist == 0 -> Color.Transparent // a letra "sai" na língua
                        detailLetter == letter -> Color.White
                        present -> Color.White.copy(0.8f)
                        else -> Color.White.copy(0.25f)
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = scale; scaleY = scale
                            translationX = -falloff * falloff * 3.dp.toPx()
                        }
                )
            }
        }
        } // ScrollerGlass

        // ---------- Língua de vidro, colada no trilho ----------
        if (emerge > 0.01f) {
            val label = detailLetter?.let { d ->
                activePrefix?.let { p -> "$d${if (p == '#') "·" else p.lowercaseChar()}" } ?: d.toString()
            } ?: activeLetter?.toString() ?: ""
            val anchorX = trackW - 1.dp + (miniW + gap) * detailProgress
            val totalH = tongueBodyH + flare * 2
            val yOffsetPx = animY - with(density) { totalH.toPx() } / 2f
            ScrollerGlass(
                backdrop = backdrop,
                shape = remember(flare) { TongueShape(flare) },
                style = ScrollerTongueStyle,
                fallbackFill = TongueGlassFill,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset {
                        androidx.compose.ui.unit.IntOffset(
                            x = -anchorX.roundToPx(),
                            y = (yOffsetPx + 6.dp.toPx()).toInt()
                        )
                    }
                    .size(tongueW, totalH)
                    .graphicsLayer {
                        val e = emerge.coerceAtLeast(0f)
                        scaleX = e * (1f - stretch * 0.25f)
                        scaleY = (0.55f + 0.45f * e.coerceAtMost(1.1f)) * (1f + stretch)
                        alpha = e.coerceIn(0f, 1f)
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0.5f)
                    }
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                AnimatedContent(
                    targetState = label,
                    transitionSpec = {
                        val down = (AlphabetLetters.indexOf(targetState.lastOrNull()?.uppercaseChar() ?: '#')) >=
                            (AlphabetLetters.indexOf(initialState.lastOrNull()?.uppercaseChar() ?: '#'))
                        val dir = if (down) 1 else -1
                        (slideInVertically(androidx.compose.animation.core.spring(0.55f, 700f)) { it * dir } +
                            fadeIn(tween(90)) +
                            androidx.compose.animation.scaleIn(initialScale = 0.5f)) togetherWith
                            (slideOutVertically(tween(110)) { -it * dir } +
                                fadeOut(tween(90)) +
                                androidx.compose.animation.scaleOut(targetScale = 0.6f)) using
                            SizeTransform(clip = false)
                    },
                    label = "tongueLetter",
                    modifier = Modifier.padding(start = 12.dp).width(tongueW - 12.dp - flare - 4.dp)
                ) { text ->
                    Text(
                        text,
                        color = Color.White,
                        fontSize = if (text.length > 1) 19.sp else 24.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                }
            }
        }
    }
}

/** Vidro do índice: vidro real (amostra o fundo) quando há backdrop; senão, vidro fosco desenhado. */
@Composable
private fun ScrollerGlass(
    backdrop: GraphicsLayer?,
    shape: androidx.compose.ui.graphics.Shape,
    style: GlassStyle,
    modifier: Modifier,
    fallbackFill: Brush = ScrollerGlassFill,
    content: @Composable BoxScope.() -> Unit
) {
    if (backdrop != null) {
        GlassSurface(backdrop = backdrop, shape = shape, style = style, modifier = modifier, content = content)
    } else {
        Box(
            modifier.clip(shape).background(fallbackFill).border(1.dp, ScrollerGlassRim, shape),
            content = content
        )
    }
}

private val ScrollerTrackStyle = GlassStyle(
    blur = 8.dp,
    refraction = 6.dp,
    edgeWidth = 10.dp,
    magnification = 0f,
    dispersion = 0.14f,
    saturation = 1.25f,
    veilTop = 0.12f,
    veilBottom = 0.04f,
    backdropTint = 0.06f,
    rim = 0.6f,
    shadow = 4.dp
)

private val ScrollerTongueStyle = GlassStyle(
    blur = 3.dp,
    refraction = 12.dp,
    edgeWidth = 16.dp,
    magnification = 0.08f,
    dispersion = 0.25f,
    saturation = 1.35f,
    veilTop = 0.20f,
    veilBottom = 0.08f,
    backdropTint = 0.10f,
    rim = 0.75f,
    shadow = 6.dp
)

/** Língua que sai do trilho: corpo arredondado à esquerda e "abas" côncavas que se fundem ao trilho. */
private class TongueShape(private val flare: Dp) : androidx.compose.ui.graphics.Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density
    ): androidx.compose.ui.graphics.Outline {
        val w = size.width
        val h = size.height
        val r = with(density) { flare.toPx() }
        val bodyR = (h - 2 * r) / 2f
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(w, 0f)
            quadraticTo(w, r, w - r, r)
            lineTo(bodyR, r)
            arcTo(androidx.compose.ui.geometry.Rect(0f, r, bodyR * 2, h - r), 270f, -180f, false)
            lineTo(w - r, h - r)
            quadraticTo(w, h - r, w, h)
            close()
        }
        return androidx.compose.ui.graphics.Outline.Generic(path)
    }
}

// ---------- Índice desenhado FORA do conteúdo (para usar o vidro real) ----------
/** Uma lista que quer um índice; a posição vem do espaço reservado dentro da lista. */
internal class ScrollerEntry {
    var labels by mutableStateOf<List<String>>(emptyList())
    var onScrollTo by mutableStateOf<(Int) -> Unit>({})
    var onActiveLetterChange by mutableStateOf<(Char?) -> Unit>({})
    var currentLetter by mutableStateOf<Char?>(null)
    var bounds by mutableStateOf(androidx.compose.ui.geometry.Rect.Zero)
    /** Opção "ordem alfabética pela primeira letra" (Configurações › Biblioteca). */
    var firstLetterOrder by mutableStateOf(false)
}

internal class ScrollerOverlayHost {
    val entries = androidx.compose.runtime.mutableStateListOf<ScrollerEntry>()
}

internal val LocalScrollerHost = androidx.compose.runtime.compositionLocalOf<ScrollerOverlayHost?> { null }

/**
 * Reserva o lugar do índice dentro da lista. Se houver um host (tela principal), o índice em si é
 * desenhado por [ScrollerOverlay] fora do conteúdo gravado como fundo do vidro — assim ele pode
 * amostrar a lista atrás dele sem desenhar a si mesmo. Sem host, desenha direto (vidro fosco).
 */
@Composable
private fun AlphabetScrollerSlot(
    labels: List<String>,
    modifier: Modifier,
    onScrollTo: (Int) -> Unit,
    currentLetter: Char? = null,
    onActiveLetterChange: (Char?) -> Unit = {}
) {
    val firstLetterOrder = LocalFirstLetterOrder.current
    val host = LocalScrollerHost.current
    if (host == null) {
        AlphabetFastScroller(
            labels = labels,
            modifier = modifier,
            firstLetterOrder = firstLetterOrder,
            currentLetter = currentLetter,
            onActiveLetterChange = onActiveLetterChange,
            onScrollTo = onScrollTo
        )
        return
    }
    val entry = remember { ScrollerEntry() }
    SideEffect {
        entry.labels = labels
        entry.onScrollTo = onScrollTo
        entry.onActiveLetterChange = onActiveLetterChange
        entry.currentLetter = currentLetter
        entry.firstLetterOrder = firstLetterOrder
    }
    DisposableEffect(host, entry) {
        host.entries.add(entry)
        onDispose { host.entries.remove(entry) }
    }
    Box(
        modifier
            .width(AlphabetScrollerTotalWidth)
            .onGloballyPositioned { entry.bounds = it.boundsInRoot() }
    )
}

/** Desenha os índices registrados, por cima do conteúdo, com o vidro real. */
@Composable
internal fun BoxScope.ScrollerOverlay(host: ScrollerOverlayHost, backdrop: GraphicsLayer) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    var rootW by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    Box(
        Modifier
            .matchParentSize()
            .onGloballyPositioned {
                origin = it.positionInRoot()
                rootW = it.size.width.toFloat()
            }
    ) {
        host.entries.forEach { entry ->
            val b = entry.bounds
            if (b.width <= 0f || b.height <= 0f || entry.labels.isEmpty()) return@forEach
            if (b.right <= origin.x || b.left >= origin.x + rootW) return@forEach // fora da tela (ex.: outra aba)
            androidx.compose.runtime.key(entry) {
                Box(
                    Modifier
                        .offset {
                            androidx.compose.ui.unit.IntOffset(
                                (b.left - origin.x).toInt(),
                                (b.top - origin.y).toInt()
                            )
                        }
                        .size(with(density) { b.width.toDp() }, with(density) { b.height.toDp() })
                ) {
                    AlphabetFastScroller(
                        labels = entry.labels,
                        modifier = Modifier.fillMaxSize(),
                        backdrop = backdrop,
                        firstLetterOrder = entry.firstLetterOrder,
                        currentLetter = entry.currentLetter,
                        onActiveLetterChange = entry.onActiveLetterChange,
                        onScrollTo = { entry.onScrollTo(it) }
                    )
                }
            }
        }
    }
}

private fun letterAtY(y: Float, height: Float): Char {
    if (height <= 0f) return '#'
    val fraction = (y / height).coerceIn(0f, 0.999f)
    val idx = (fraction * AlphabetLetters.size).toInt().coerceIn(0, AlphabetLetters.lastIndex)
    return AlphabetLetters[idx]
}

@Composable
internal fun PlaylistList(
    playlists: List<Playlist>,
    trackCount: (String) -> Int,
    bottomPadding: Dp,
    onOpen: (String) -> Unit,
    onCreate: () -> Unit,
    onImport: () -> Unit,
    onExport: (Playlist) -> Unit,
    onDelete: (Playlist) -> Unit = {},
    onReorder: (List<String>) -> Unit = {}
) {
    val visible = playlists.filter { !it.isFavorites }
    var organizing by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Playlist?>(null) }
    val listState = rememberLazyListState()
    val dragScope = rememberCoroutineScope()
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var dropTargetId by remember { mutableStateOf<String?>(null) }
    var dropAfter by remember { mutableStateOf(false) }
    var autoScrollJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val accent = MaterialTheme.colorScheme.primary

    fun updateDropTarget() {
        val id = draggingId ?: return
        val ids = visible.map { it.id }.toSet()
        val infos = listState.layoutInfo.visibleItemsInfo.filter { (it.key as? String) in ids }
        val me = infos.firstOrNull { it.key == id } ?: return
        val center = me.offset + me.size / 2f + dragOffsetY
        val target = infos.firstOrNull { center >= it.offset && center < it.offset + it.size }
            ?: if (center < (infos.firstOrNull()?.offset ?: 0)) infos.firstOrNull() else infos.lastOrNull()
        if (target == null) return
        dropTargetId = target.key as? String
        dropAfter = target.index > me.index
    }

    fun stopDrag() {
        autoScrollJob?.cancel(); autoScrollJob = null
        draggingId = null; dropTargetId = null; dragOffsetY = 0f
    }

    fun finishDrag() {
        val id = draggingId
        val targetId = dropTargetId
        if (id != null && targetId != null && targetId != id) {
            val ids = visible.map { it.id }.toMutableList()
            val from = ids.indexOf(id)
            val targetIdx = ids.indexOf(targetId)
            if (from >= 0 && targetIdx >= 0) {
                val to = if (dropAfter) {
                    if (targetIdx >= from) targetIdx else targetIdx + 1
                } else {
                    if (targetIdx > from) targetIdx - 1 else targetIdx
                }.coerceIn(0, ids.lastIndex)
                if (to != from) {
                    ids.add(to, ids.removeAt(from))
                    onReorder(ids)
                }
            }
        }
        stopDrag()
    }

    fun startAutoScroll() {
        autoScrollJob?.cancel()
        autoScrollJob = dragScope.launch {
            while (draggingId != null) {
                val info = listState.layoutInfo
                val me = info.visibleItemsInfo.firstOrNull { it.key == draggingId }
                if (me != null) {
                    val top = me.offset + dragOffsetY
                    val bottom = top + me.size
                    val edge = me.size * 0.9f
                    val viewportEnd = info.viewportEndOffset - info.afterContentPadding
                    val delta = when {
                        top < info.viewportStartOffset + edge -> -18f
                        bottom > viewportEnd - edge -> 18f
                        else -> 0f
                    }
                    if (delta != 0f) {
                        dragOffsetY += listState.scrollBy(delta)
                        updateDropTarget()
                    }
                }
                kotlinx.coroutines.delay(16)
            }
        }
    }

    pendingDelete?.let { pl ->
        AppAlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Excluir playlist") },
            text = { Text("“${pl.name}” será excluída. As músicas continuam no aparelho.") },
            confirmButton = {
                TextButton(onClick = { pendingDelete = null; onDelete(pl) }) {
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") } }
        )
    }

    LazyColumn(state = listState, contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding)) {
        item(key = "header") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!organizing) {
                    TextButton(onClick = onCreate) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Nova")
                    }
                    TextButton(onClick = onImport) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Importar .m3u")
                    }
                }
                Spacer(Modifier.weight(1f))
                if (visible.isNotEmpty()) {
                    TextButton(onClick = { stopDrag(); organizing = !organizing }) {
                        Icon(
                            if (organizing) Icons.Rounded.Done else Icons.Rounded.SwapVert,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (organizing) "Concluir" else "Organizar")
                    }
                }
            }
        }
        items(visible, key = { it.id }) { pl ->
            val isDragging = draggingId == pl.id
            val lineAbove = dropTargetId == pl.id && !dropAfter && !isDragging
            val lineBelow = dropTargetId == pl.id && dropAfter && !isDragging
            Box {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            if (isDragging) {
                                translationY = dragOffsetY
                                alpha = 0.92f
                                scaleX = 1.03f
                                scaleY = 1.03f
                                shadowElevation = 16f
                            }
                        }
                        .zIndex(if (isDragging) 1f else 0f)
                        .then(if (isDragging) Modifier.background(Color(0xFF1E1E26), RoundedCornerShape(12.dp)) else Modifier)
                        .clickable(enabled = !organizing) { onOpen(pl.id) }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("♪", fontSize = 22.sp, color = Color.White.copy(0.7f))
                    }
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text(pl.name, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(faixas(trackCount(pl.id)), fontSize = 13.sp, color = Color.White.copy(alpha = 0.6f))
                    }
                    if (organizing) {
                        IconButton(onClick = { pendingDelete = pl }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Excluir playlist", tint = Color(0xFFE53935))
                        }
                        Icon(
                            Icons.Rounded.DragHandle,
                            contentDescription = "Arrastar para reordenar",
                            tint = Color.White.copy(0.55f),
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .size(28.dp)
                                .pointerInput(pl.id) {
                                    detectDragGestures(
                                        onDragStart = {
                                            draggingId = pl.id
                                            dragOffsetY = 0f
                                            dropTargetId = null
                                            updateDropTarget()
                                            startAutoScroll()
                                        },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            dragOffsetY += amount.y
                                            updateDropTarget()
                                        },
                                        onDragEnd = { finishDrag() },
                                        onDragCancel = { stopDrag() }
                                    )
                                }
                        )
                    } else {
                        IconButton(onClick = { onExport(pl) }) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = "Exportar .m3u", tint = Color.White.copy(0.7f))
                        }
                    }
                }
                if (lineAbove) {
                    Box(
                        Modifier.align(Alignment.TopCenter).padding(horizontal = 16.dp).fillMaxWidth()
                            .height(3.dp).clip(RoundedCornerShape(2.dp)).background(accent)
                    )
                }
                if (lineBelow) {
                    Box(
                        Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp).fillMaxWidth()
                            .height(3.dp).clip(RoundedCornerShape(2.dp)).background(accent)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrackList(
    tracks: List<Track>,
    nowPlayingId: String?,
    bottomPadding: Dp,
    showTrackNumbers: Boolean = false,
    selectedIds: Set<String> = emptySet(),
    selectionMode: Boolean = false,
    onClick: (Int, Track) -> Unit,
    onLongClick: (Track) -> Unit,
    showAlphabetScroller: Boolean = true,
    staggerAppear: Boolean = false,
    staggerMs: Int = 50,
    staggerRevealed: MutableSet<Int>? = null,
    /** Texto curto extra por faixa (id -> texto), mostrado sob a duração (ex.: data do play). */
    extraInfo: Map<String, String> = emptyMap()
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val firstLetterOrder = LocalFirstLetterOrder.current
    var draggedLetter by remember { mutableStateOf<Char?>(null) }
    val currentLetter by remember(tracks, listState, firstLetterOrder) {
        androidx.compose.runtime.derivedStateOf {
            tracks.getOrNull(listState.firstVisibleItemIndex)?.title
                ?.let { AlphaSort.indexLetter(it, 0, firstLetterOrder) }
        }
    }
    val scrollerLabels = remember(tracks, showAlphabetScroller) {
        if (showAlphabetScroller) tracks.map { it.title } else emptyList()
    }
    Box(Modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding, end = if (showAlphabetScroller) 20.dp else 0.dp)
    ) {
        itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
            val active = track.id == nowPlayingId
            val selected = track.id in selectedIds
            val dimmed = draggedLetter != null &&
                AlphaSort.indexLetter(track.title, 0, firstLetterOrder) != draggedLetter
            if (staggerAppear) {
                StaggeredSearchItem(index = index, staggerMs = staggerMs, revealed = staggerRevealed) {
                    TrackListRow(
                        track = track,
                        active = active,
                        selected = selected,
                        selectionMode = selectionMode,
                        showTrackNumbers = showTrackNumbers,
                        dimmed = dimmed,
                        onClick = { onClick(index, track) },
                        onLongClick = { onLongClick(track) },
                        extraInfo = extraInfo[track.id]
                    )
                }
            } else {
                TrackListRow(
                    track = track,
                    active = active,
                    selected = selected,
                    selectionMode = selectionMode,
                    showTrackNumbers = showTrackNumbers,
                    dimmed = dimmed,
                    onClick = { onClick(index, track) },
                    onLongClick = { onLongClick(track) },
                    extraInfo = extraInfo[track.id]
                )
            }
        }
    }
    if (showAlphabetScroller && scrollerLabels.isNotEmpty()) {
        AlphabetScrollerSlot(
            labels = scrollerLabels,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .padding(top = 12.dp, bottom = AlphabetScrollerBottomGap, end = 2.dp),
            onScrollTo = { idx ->
                scope.launch { listState.scrollToItem(idx.coerceIn(0, tracks.lastIndex.coerceAtLeast(0))) }
            },
            currentLetter = currentLetter,
            onActiveLetterChange = { draggedLetter = it }
        )
    }
    } // Box
}

/** Só os primeiros itens (os que cabem na tela ao abrir a pesquisa) entram em cascata. */
private const val SEARCH_STAGGER_MAX_ITEMS = 10
private const val SEARCH_PREFETCH_MAX = 400

/**
 * Entrada em cascata dos resultados da pesquisa.
 * Antes, cada item esperava `index * staggerMs` ao ser composto: um item lá embaixo na lista
 * (índice 80 = 4 s) aparecia vazio ao rolar até ele. Agora só os primeiros itens animam, e
 * os demais (ou os já revelados, ao voltar a rolar) aparecem na hora.
 */
@Composable
private fun StaggeredSearchItem(
    index: Int,
    staggerMs: Int = 50,
    revealed: MutableSet<Int>? = null,
    content: @Composable () -> Unit
) {
    val showNow = staggerMs <= 0 ||
        index >= SEARCH_STAGGER_MAX_ITEMS ||
        revealed?.contains(index) == true
    var visible by remember { mutableStateOf(showNow) }
    LaunchedEffect(staggerMs) {
        if (!visible) {
            delay(index * staggerMs.toLong())
            visible = true
        }
        revealed?.add(index)
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 5 },
        exit = fadeOut(tween(120))
    ) {
        content()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrackListRow(
    track: Track,
    active: Boolean,
    selected: Boolean,
    selectionMode: Boolean,
    showTrackNumbers: Boolean,
    dimmed: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    extraInfo: String? = null
) {
    val rowAlpha by animateFloatAsState(
        targetValue = if (dimmed) 0.30f else 1f,
        animationSpec = tween(140),
        label = "alphabetDim"
    )
    Row(
        Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = rowAlpha }
            .background(if (selected) Color.White.copy(alpha = 0.12f) else Color.Transparent)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionMode) {
            Box(
                Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(0.2f)),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Text("✓", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                }
            }
            Spacer(Modifier.width(12.dp))
        } else if (showTrackNumbers) {
            Text(
                track.trackNumber?.toString() ?: "–",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(0.7f),
                modifier = Modifier.width(28.dp)
            )
        }
        ArtImage(path = track.artPath, size = 48.dp)
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(
                track.title,
                fontSize = 16.sp,
                color = if (active) MaterialTheme.colorScheme.primary else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${track.artist} · ${track.album}",
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(Modifier.padding(start = 12.dp), horizontalAlignment = Alignment.End) {
            Text(
                formatDuration(track.duration),
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.6f)
            )
            if (extraInfo != null) {
                Text(
                    extraInfo,
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.45f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MiniPlayer(
    track: Track,
    isPlaying: Boolean,
    backdrop: GraphicsLayer,
    onClick: () -> Unit,
    onPrevious: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassSurface(
        backdrop = backdrop,
        shape = RoundedCornerShape(28.dp),
        style = GlassStyle.Bar,
        blurRadius = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtImage(path = track.artPath, size = 44.dp, shape = RoundedCornerShape(12.dp))
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(track.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, fontSize = 12.sp, color = Color.White.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onPrevious) { Icon(Icons.Rounded.SkipPrevious, contentDescription = "Anterior") }
            IconButton(onClick = onToggle) {
                Icon(
                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pausar" else "Tocar"
                )
            }
            IconButton(onClick = onNext) { Icon(Icons.Rounded.SkipNext, contentDescription = "Próxima") }
        }
    }
}

/** Menu de ações para multi-seleção. */
@Composable
private fun SelectionActionsMenu(
    count: Int,
    backdrop: GraphicsLayer,
    onDismiss: () -> Unit,
    onClearSelection: () -> Unit,
    onSelectAll: () -> Unit = {},
    onPlayNext: () -> Unit,
    onPlayLast: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onFavorite: () -> Unit,
    onShare: () -> Unit = {},
    onShowInfo: (() -> Unit)? = null,
    onEditTags: (() -> Unit)? = null,
    onRenameBatch: (() -> Unit)? = null,
    onDelete: () -> Unit
) {
    val menuStyle = LocalMenuVisualStyle.current
    val pal = menuPalette(LocalAppColors.current, menuStyle)
    val glassMenu = menuStyle == MenuVisualStyle.GLASS
    val menuScrollState = rememberScrollState()
    // onEditTags: 1 faixa = editor completo; várias = edição em lote (Artista/Álbum/Artista do Álbum)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 72.dp) // um pouco mais alto que o fundo da tela
                    .navigationBarsPadding()
                    .clickable(enabled = false) {}
            ) {
                val menuContent: @Composable () -> Unit = {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(
                                when {
                                    glassMenu -> Color.Transparent
                                    menuStyle == MenuVisualStyle.COLORFUL -> pal.container.copy(alpha = 0.72f)
                                    else -> pal.container
                                }
                            )
                            .padding(vertical = 8.dp)
                            .verticalScroll(menuScrollState)
                    ) {
                        Text(
                            if (count == 1) "1 faixa selecionada" else "$count faixas selecionadas",
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = pal.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        MenuRow("Marcar todas", onSelectAll)
                        MenuRow("Reproduzir a seguir", onPlayNext)
                        MenuRow("Reproduzir no final", onPlayLast)
                        MenuRow("Adicionar a uma Playlist", onAddToPlaylist)
                        MenuRow("Favoritar", onFavorite)
                        MenuRow("Compartilhar como ZIP", onShare)
                        if (count == 1 && onShowInfo != null) {
                            MenuRow("Informações", onShowInfo)
                        }
                        if (onEditTags != null) {
                            MenuRow(
                                if (count == 1) "Editar tags" else "Editar tags em lote",
                                onEditTags
                            )
                        }
                        if (onRenameBatch != null) {
                            MenuRow("Renomear por tags", onRenameBatch)
                        }
                        MenuRow("Excluir", onDelete, textColor = pal.danger)
                        MenuRow("Desmarcar Todas", onClearSelection)
                    }
                }
                if (glassMenu) {
                    GlassSurface(
                        backdrop = backdrop,
                        sourceOrigin = LocalGlassBackdropOrigin.current,
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                        style = GlassStyle.Panel.copy(
                            refraction = 6.dp,
                            edgeWidth = 14.dp,
                            magnification = 0.015f,
                            dispersion = 0.18f
                        )
                    ) {
                        if (GlassConfig.quality == GlassQuality.LIGHT) menuContent()
                        else GlassLensContent(scrollState = menuScrollState) { menuContent() }
                    }
                } else {
                    Surface(
                        color = pal.container,
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp)
                    ) { menuContent() }
                }
            }
        }
    }
}

@Composable
private fun MenuRow(label: String, onClick: () -> Unit, textColor: Color = Color.Unspecified) {
    val resolved = if (textColor == Color.Unspecified) {
        menuPalette(LocalAppColors.current, LocalMenuVisualStyle.current).content
    } else textColor
    Text(
        text = label,
        modifier = Modifier
            .fillMaxWidth()
            .lensRow(onClick)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        fontSize = 16.sp,
        color = resolved
    )
}

@Composable
private fun AddToPlaylistDialog(
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    onCreateNew: () -> Unit
) {
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adicionar a playlist") },
        text = {
            Column {
                playlists.forEach { pl ->
                    Text(
                        pl.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(pl.id) }
                            .padding(vertical = 12.dp),
                        fontSize = 16.sp
                    )
                }
                Text(
                    "+ Criar nova playlist",
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onCreateNew)
                        .padding(vertical = 12.dp),
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}


@Composable
private fun SortBar(
    isGroup: Boolean,
    groupSort: MusicViewModel.GroupSort,
    groupOrder: MusicViewModel.SortOrder,
    trackSort: MusicViewModel.TrackSort,
    trackOrder: MusicViewModel.SortOrder,
    onGroupSort: (MusicViewModel.GroupSort, MusicViewModel.SortOrder) -> Unit,
    onTrackSort: (MusicViewModel.TrackSort, MusicViewModel.SortOrder) -> Unit,
    compact: Boolean = false
) {
    var expanded by remember { mutableStateOf(false) }
    val label = if (isGroup) {
        val s = when (groupSort) {
            MusicViewModel.GroupSort.NAME -> "Nome"
            MusicViewModel.GroupSort.TRACK_COUNT -> "Qtd. músicas"
            MusicViewModel.GroupSort.TOTAL_DURATION -> "Duração total"
        }
        val o = if (groupOrder == MusicViewModel.SortOrder.ASC) "↑" else "↓"
        "$s $o"
    } else {
        val s = when (trackSort) {
            MusicViewModel.TrackSort.NAME -> "Nome"
            MusicViewModel.TrackSort.FILE_SIZE -> "Tamanho"
            MusicViewModel.TrackSort.DURATION -> "Duração"
            MusicViewModel.TrackSort.LAST_MODIFIED -> "Atualização"
        }
        val o = if (trackOrder == MusicViewModel.SortOrder.ASC) "↑" else "↓"
        "$s $o"
    }
    Box(
        Modifier
            .then(if (compact) Modifier else Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp))
    ) {
        Row(
            Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(0.10f))
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Ordenar: $label", fontSize = 13.sp, color = Color.White.copy(0.85f))
        }
        AppDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (isGroup) {
                listOf(
                    MusicViewModel.GroupSort.NAME to "Nome",
                    MusicViewModel.GroupSort.TRACK_COUNT to "Quantidade de músicas",
                    MusicViewModel.GroupSort.TOTAL_DURATION to "Duração total"
                ).forEach { (sort, name) ->
                    LensMenuItem(
                        text = { Text("$name ↑") },
                        onClick = {
                            onGroupSort(sort, MusicViewModel.SortOrder.ASC)
                            expanded = false
                        }
                    )
                    LensMenuItem(
                        text = { Text("$name ↓") },
                        onClick = {
                            onGroupSort(sort, MusicViewModel.SortOrder.DESC)
                            expanded = false
                        }
                    )
                }
            } else {
                listOf(
                    MusicViewModel.TrackSort.NAME to "Nome",
                    MusicViewModel.TrackSort.FILE_SIZE to "Tamanho do arquivo",
                    MusicViewModel.TrackSort.DURATION to "Duração da faixa",
                    MusicViewModel.TrackSort.LAST_MODIFIED to "Última atualização"
                ).forEach { (sort, name) ->
                    LensMenuItem(
                        text = { Text("$name ↑") },
                        onClick = {
                            onTrackSort(sort, MusicViewModel.SortOrder.ASC)
                            expanded = false
                        }
                    )
                    LensMenuItem(
                        text = { Text("$name ↓") },
                        onClick = {
                            onTrackSort(sort, MusicViewModel.SortOrder.DESC)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}


private data class ArtistAlbumItem(
    val name: String,
    val trackCount: Int,
    val artPath: String?,
    val totalDurationMs: Long,
    val year: Int? = null
)

@Composable
private fun AlbumWikiInfoSection(
    albumName: String,
    artistName: String?,
    artistAutoFetchMode: String
) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("wikidata_overrides", Context.MODE_PRIVATE)
    }
    val overrideKey = "album_info_${albumName}_${artistName.orEmpty()}"
    var manualInfo by remember {
        mutableStateOf(prefs.getString(overrideKey, null))
    }
    var wikiInfo by remember { mutableStateOf<com.tolete.player.data.WikidataClient.EntityInfo?>(null) }
    var loadingWiki by remember { mutableStateOf(true) }
    var editingInfo by remember { mutableStateOf(false) }
    var editText by remember { mutableStateOf("") }
    var textExpanded by remember { mutableStateOf(false) }


    var lastFmSummary by remember { mutableStateOf<String?>(null) }
    var savedAlbum by remember(albumName, artistName) { mutableStateOf<ArtistMetaStore.Meta?>(null) }
    LaunchedEffect(albumName, artistName, artistAutoFetchMode) {
        loadingWiki = true
        val albumMetaKey = ArtistMetaStore.albumKey(albumName, artistName)
        savedAlbum = withContext(Dispatchers.IO) { ArtistMetaStore.load(context, albumMetaKey) }
        val hasCachedText = !savedAlbum?.text.isNullOrBlank() || !manualInfo.isNullOrBlank()
        if (!hasCachedText && artistAutoFetchMode != "OFF" &&
            com.tolete.player.data.ArtistImageResolver.isAutomaticLookupAllowed()
        ) {
            wikiInfo = withContext(Dispatchers.IO) {
                com.tolete.player.data.WikidataClient.searchAlbum(albumName, artistName)
            }
            val txt = wikiInfo?.extract ?: wikiInfo?.description
            if (txt.isNullOrBlank()) {
                val lfm = withContext(Dispatchers.IO) { LastFmClient.getAlbumInfo(albumName, artistName) }
                lastFmSummary = lfm?.summary
                if (!lfm?.summary.isNullOrBlank() && manualInfo.isNullOrBlank()) {
                    withContext(Dispatchers.IO) {
                        ArtistMetaStore.saveText(context, albumMetaKey, lfm?.summary, "lastfm")
                    }
                }
            } else if (manualInfo.isNullOrBlank()) {
                withContext(Dispatchers.IO) {
                    ArtistMetaStore.saveText(context, albumMetaKey, txt, "wikidata")
                }
            }
        }
        loadingWiki = false
    }

    val displayInfo = manualInfo ?: savedAlbum?.text ?: wikiInfo?.extract ?: wikiInfo?.description ?: lastFmSummary

    Column(Modifier.padding(top = 6.dp)) {
        if (editingInfo) {
            OutlinedTextField(
                value = editText,
                onValueChange = { editText = it },
                modifier = Modifier.fillMaxWidth(),
                textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 13.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.White.copy(0.5f),
                    unfocusedBorderColor = Color.White.copy(0.25f),
                    cursorColor = Color.White
                ),
                minLines = 2,
                maxLines = 6
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = { editingInfo = false }) {
                    Text("Cancelar", color = Color.White.copy(0.7f))
                }
                TextButton(onClick = {
                    manualInfo = editText.trim().ifBlank { null }
                    prefs.edit().putString(overrideKey, manualInfo).apply()
                    editingInfo = false
                }) {
                    Text("Salvar", color = Color(0xFF82B1FF))
                }
            }
        } else {
            when {
                !displayInfo.isNullOrBlank() -> Text(
                    displayInfo,
                    fontSize = 13.sp,
                    color = Color.White.copy(0.72f),
                    maxLines = if (textExpanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { textExpanded = !textExpanded }
                )
                loadingWiki -> Text(
                    "Buscando informações do álbum…",
                    fontSize = 12.sp,
                    color = Color.White.copy(0.4f)
                )
            }
            TextButton(
                onClick = {
                    editText = displayInfo ?: ""
                    editingInfo = true
                },
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
            ) {
                Text(
                    if (displayInfo.isNullOrBlank()) "Adicionar info do álbum" else "Editar info",
                    fontSize = 12.sp,
                    color = Color(0xFF82B1FF)
                )
            }
        }
    }
}

private fun formatTotalDuration(ms: Long): String {
    val totalMin = (ms / 60_000L).toInt()
    return if (totalMin < 60) "$totalMin min"
    else {
        val h = totalMin / 60
        val m = totalMin % 60
        if (m == 0) "${h} h" else "${h} h ${m} min"
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
private fun ArtistDetailScreen(
    artistName: String,
    trackCount: Int,
    totalDurationMs: Long,
    albums: List<ArtistAlbumItem>,
    tracks: List<Track> = emptyList(),
    bottomPadding: Dp,
    nowPlayingId: String? = null,
    accent: Color = Color.White,
    artistAutoFetchMode: String = "ON",
    selectedIds: Set<String> = emptySet(),
    selectionMode: Boolean = false,
    onOpenAlbum: (String) -> Unit,
    onPlayAll: () -> Unit = {},
    onShuffle: () -> Unit = {},
    onTrackClick: (Int, Track) -> Unit = { _, _ -> },
    onTrackLongClick: (Track) -> Unit = {},
    onRefreshTags: (() -> Unit)? = null,
    onPlayTracks: ((List<Track>, Int) -> Unit)? = null,
    onShareZip: (List<Track>) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val metaKey = remember(artistName) { ArtistMetaStore.artistKey(artistName) }
    // Carregado em IO dentro do LaunchedEffect abaixo (nada de disco na composição)
    var savedMeta by remember(artistName) { mutableStateOf<ArtistMetaStore.Meta?>(null) }

    var remoteImage by remember { mutableStateOf<String?>(null) }
    var remoteText by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var editingInfo by remember { mutableStateOf(false) }
    var editText by remember { mutableStateOf("") }
    var textExpanded by remember { mutableStateOf(false) }
    // Busca manual com preview + fonte antes de aplicar
    var showManualSearch by remember { mutableStateOf(false) }
    var manualQuery by remember(artistName) { mutableStateOf(artistName) }
    var manualCandidates by remember {
        mutableStateOf<List<com.tolete.player.data.ArtistImageResolver.Candidate>>(emptyList())
    }
    var manualSearching by remember { mutableStateOf(false) }
    var manualError by remember { mutableStateOf<String?>(null) }
    var manualSourceFilter by remember { mutableStateOf<String?>(null) }
    var manualSortByRes by remember { mutableStateOf(false) }
    fun runManualSearch(q: String) {
        manualSearching = true
        manualError = null
        manualCandidates = emptyList()
        scope.launch {
            try {
                manualCandidates = withContext(Dispatchers.IO) {
                    com.tolete.player.data.ArtistImageResolver.searchCandidates(q.trim())
                }
                if (manualCandidates.isEmpty()) manualError = "Nenhum resultado encontrado"
            } catch (e: Exception) {
                manualError = e.message ?: "Falha na busca"
            } finally {
                manualSearching = false
            }
        }
    }

    // Ordenação dos álbuns do artista: nome ou ano, crescente/decrescente
    val artistSortDefaults = LocalArtistSortDefaults.current
    val articlesSig = LocalArticlesSignature.current
    var albumSortBy by remember { mutableStateOf(artistSortDefaults.first) } // "name" | "year"
    var albumSortAsc by remember { mutableStateOf(true) }
    // Ordenação das músicas do artista: album | year | title | duration
    var trackSortMode by remember { mutableStateOf(artistSortDefaults.second) }
    var trackSortAsc by remember { mutableStateOf(true) }
    val firstLetterOrder = LocalFirstLetterOrder.current
    val sortedArtistTracks = remember(tracks, trackSortMode, trackSortAsc, firstLetterOrder, articlesSig) {
        val alpha = AlphaSort
        val base = when (trackSortMode) {
            "year" -> tracks.sortedWith(compareBy<Track> { it.year ?: Int.MAX_VALUE }.thenBy { alpha.key(it.album, firstLetterOrder) }.thenBy { it.trackNumber ?: Int.MAX_VALUE })
            "title" -> tracks.sortedBy { alpha.key(it.title, firstLetterOrder) }
            "duration" -> tracks.sortedBy { it.duration }
            else -> tracks.sortedWith(compareBy<Track> { alpha.key(it.album, firstLetterOrder) }.thenBy { it.trackNumber ?: Int.MAX_VALUE }.thenBy { alpha.key(it.title, firstLetterOrder) })
        }
        if (trackSortAsc) base else base.reversed()
    }
    var mbYears by remember(artistName) { mutableStateOf<Map<String, Int>>(emptyMap()) }
    LaunchedEffect(artistName, albums, artistAutoFetchMode) {
        if (!com.tolete.player.data.ArtistImageResolver.isAutomaticLookupAllowed()) return@LaunchedEffect
        // Limita a 4 álbuns e busca em paralelo para não travar a UI do artista
        val missing = albums.filter { it.year == null }.map { it.name }.distinct().take(4)
        if (missing.isEmpty()) return@LaunchedEffect
        val map = withContext(Dispatchers.IO) {
            kotlinx.coroutines.coroutineScope {
                missing.map { name ->
                    async {
                        try {
                            name to com.tolete.player.data.MusicBrainzClient.releaseYear(name, artistName)
                        } catch (_: Exception) {
                            name to null
                        }
                    }
                }.awaitAll().mapNotNull { (n, y) -> y?.let { n to it } }.toMap()
            }
        }
        if (map.isNotEmpty()) mbYears = map
    }
    val albumsWithYear = remember(albums, mbYears) {
        albums.map { a ->
            if (a.year != null) a else a.copy(year = mbYears[a.name])
        }
    }
    val sortedAlbums = remember(albumsWithYear, albumSortBy, albumSortAsc, firstLetterOrder, articlesSig) {
        val albums = albumsWithYear
        val alpha = AlphaSort
        val base = when (albumSortBy) {
            "year" -> albums.sortedWith(
                compareBy<ArtistAlbumItem> { it.year ?: Int.MAX_VALUE }.thenBy { alpha.key(it.name, firstLetterOrder) }
            )
            else -> albums.sortedBy { alpha.key(it.name, firstLetterOrder) }
        }
        if (albumSortAsc) base else base.reversed()
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val newMeta = withContext(Dispatchers.IO) {
                    val path = ArtistMetaStore.saveLocalPhoto(context, metaKey, uri)
                    if (path != null) ArtistMetaStore.load(context, metaKey) else null
                }
                if (newMeta != null) {
                    savedMeta = newMeta
                    Toast.makeText(context, "Foto do artista salva", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Falha ao salvar foto", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(artistName) {
        loading = true
        // 1) Cache local (disco sempre fora da thread principal)
        val meta = withContext(Dispatchers.IO) {
            var m = ArtistMetaStore.load(context, metaKey)
            if (m?.text == null) {
                val old = context.getSharedPreferences("wikidata_overrides", Context.MODE_PRIVATE)
                    .getString("artist_info_$artistName", null)
                if (!old.isNullOrBlank()) {
                    ArtistMetaStore.saveText(context, metaKey, old, "manual")
                    m = ArtistMetaStore.load(context, metaKey)
                }
            }
            m
        }
        savedMeta = meta

        // 2) Só vai à rede se faltar foto ou texto; download/gravação também em IO
        val needImage = meta?.displayImage == null
        val needText = meta?.text.isNullOrBlank()
        if (needImage || needText) {
            val resolved = withContext(Dispatchers.IO) {
                val r = com.tolete.player.data.ArtistImageResolver.resolve(artistName)
                if (needImage && !r.imageUrl.isNullOrBlank()) {
                    ArtistMetaStore.saveRemoteImage(context, metaKey, r.imageUrl, r.source)
                }
                if (needText && !r.bio.isNullOrBlank()) {
                    ArtistMetaStore.saveText(context, metaKey, r.bio, r.source)
                }
                r
            }
            if (needImage && !resolved.imageUrl.isNullOrBlank()) remoteImage = resolved.imageUrl
            if (needText && !resolved.bio.isNullOrBlank()) remoteText = resolved.bio
            savedMeta = withContext(Dispatchers.IO) { ArtistMetaStore.load(context, metaKey) }
        }
        loading = false
    }

    val displayInfo = savedMeta?.text ?: remoteText
    val canFetchArtistData = com.tolete.player.data.ArtistImageResolver.isAutomaticLookupAllowed()
    val photoModel: Any? = savedMeta?.localImagePath?.let { File(it) }
        ?: if (canFetchArtistData) savedMeta?.imageUrl ?: remoteImage else null

    var refreshing by remember { mutableStateOf(false) }
    val pullState = rememberPullToRefreshState()

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            if (onRefreshTags == null || refreshing) return@PullToRefreshBox
            refreshing = true
            savedMeta = null
            remoteImage = null
            remoteText = null
            onRefreshTags.invoke()
        },
        state = pullState,
        modifier = Modifier.fillMaxSize()
    ) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(bottom = bottomPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .background(Color.White.copy(0.06f))
                        .combinedClickable(
                            onClick = { },
                            onLongClick = { photoPicker.launch("image/*") }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (photoModel != null) {
                        AsyncImage(
                            model = photoModel,
                            contentDescription = artistName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (loading) {
                        CircularProgressIndicator(
                            color = Color.White.copy(0.6f),
                            modifier = Modifier.size(36.dp)
                        )
                    } else {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            tint = Color.White.copy(0.35f),
                            modifier = Modifier.size(72.dp)
                        )
                    }
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(0.55f))
                                )
                            )
                    )
                    TextButton(
                        onClick = { photoPicker.launch("image/*") },
                        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            if (photoModel != null) "Trocar foto" else "Adicionar foto",
                            fontSize = 12.sp,
                            color = Color.White.copy(0.9f)
                        )
                    }
                }
                Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Text(
                        artistName,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${faixas(trackCount)}  ·  ${formatTotalDuration(totalDurationMs)}",
                        fontSize = 14.sp,
                        color = Color.White.copy(0.65f)
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val accentPlay = LocalAppColors.current.accent
                        Button(
                            onClick = {
                                if (onPlayTracks != null) onPlayTracks.invoke(sortedArtistTracks, 0)
                                else onPlayAll()
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentPlay,
                                contentColor = Color.Black
                            )
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tocar todas", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                if (onPlayTracks != null) onPlayTracks.invoke(sortedArtistTracks.shuffled(), 0)
                                else onShuffle()
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White.copy(0.18f),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Aleatório", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    TextButton(
                        onClick = { onShareZip(sortedArtistTracks) },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    ) { Text("Compartilhar todas em ZIP", color = Color.White.copy(0.9f)) }
                    Spacer(Modifier.height(10.dp))
                    if (editingInfo) {
                        OutlinedTextField(
                            value = editText,
                            onValueChange = { editText = it },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 14.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.White.copy(0.5f),
                                unfocusedBorderColor = Color.White.copy(0.25f),
                                cursorColor = Color.White
                            ),
                            minLines = 3,
                            maxLines = 8
                        )
                        Row(
                            Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { editingInfo = false }) {
                                Text("Cancelar", color = Color.White.copy(0.7f))
                            }
                            TextButton(onClick = {
                                val tx = editText.trim().ifBlank { null }
                                ArtistMetaStore.saveText(context, metaKey, tx, "manual")
                                context.getSharedPreferences("wikidata_overrides", Context.MODE_PRIVATE)
                                    .edit().putString("artist_info_$artistName", tx).apply()
                                savedMeta = ArtistMetaStore.load(context, metaKey)
                                editingInfo = false
                            }) {
                                Text("Salvar", color = Color(0xFF82B1FF))
                            }
                        }
                    } else {
                        if (!displayInfo.isNullOrBlank()) {
                            Text(
                                displayInfo,
                                fontSize = 13.sp,
                                color = Color.White.copy(0.75f),
                                maxLines = if (textExpanded) Int.MAX_VALUE else 6,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable { textExpanded = !textExpanded }
                            )
                        } else if (loading) {
                            Text(
                                "Buscando informações…",
                                fontSize = 13.sp,
                                color = Color.White.copy(0.45f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = {
                                    editText = displayInfo ?: ""
                                    editingInfo = true
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    if (displayInfo.isNullOrBlank()) "Adicionar info" else "Editar info",
                                    fontSize = 12.sp,
                                    color = Color(0xFF82B1FF)
                                )
                            }
                            TextButton(
                                onClick = {
                                    showManualSearch = true
                                    manualQuery = artistName
                                    runManualSearch(artistName)
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    "Busca manual",
                                    fontSize = 12.sp,
                                    color = Color(0xFF82B1FF)
                                )
                            }
                        }
                    }
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(
                    "Álbuns",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(0.9f)
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("name" to "A–Z", "year" to "Ano").forEach { (key, label) ->
                        val sel = albumSortBy == key
                        Text(
                            label,
                            color = if (sel) Color.Black else Color.White.copy(0.85f),
                            fontSize = 13.sp,
                            fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (sel) accent else Color.White.copy(0.12f))
                                .clickable { albumSortBy = key }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (albumSortAsc) "↑ Crescente" else "↓ Decrescente",
                        color = Color.White.copy(0.9f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White.copy(0.12f))
                            .clickable { albumSortAsc = !albumSortAsc }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
        lazyGridItems(sortedAlbums, key = { it.name }) { album ->
            Column(
                Modifier
                    .padding(horizontal = 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onOpenAlbum(album.name) }
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (album.artPath != null) {
                        AsyncImage(
                            model = File(album.artPath),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    album.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = Color.White
                )
                Text(
                    buildString {
                        album.year?.let { append("$it · ") }
                        append("${faixas(album.trackCount)} · ${formatTotalDuration(album.totalDurationMs)}")
                    },
                    fontSize = 12.sp,
                    color = Color.White.copy(0.55f),
                    maxLines = 1
                )
            }
        }
        if (tracks.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    "Músicas",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(0.85f),
                    modifier = Modifier.padding(start = 6.dp, top = 20.dp, bottom = 8.dp)
                )
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Text(
                        "Ordenar músicas",
                        fontSize = 13.sp,
                        color = Color.White.copy(0.55f),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            "album" to "Álbum",
                            "year" to "Ano",
                            "title" to "Nome",
                            "duration" to "Duração"
                        ).forEach { (key, label) ->
                            val sel = trackSortMode == key
                            Text(
                                label,
                                color = if (sel) Color.Black else Color.White.copy(0.85f),
                                fontSize = 12.sp,
                                fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (sel) accent else Color.White.copy(0.12f))
                                    .clickable { trackSortMode = key }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            if (trackSortAsc) "↑" else "↓",
                            color = Color.White.copy(0.9f),
                            fontSize = 14.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(0.12f))
                                .clickable { trackSortAsc = !trackSortAsc }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            items(sortedArtistTracks.size, key = { sortedArtistTracks[it].id }, span = { GridItemSpan(maxLineSpan) }) { index ->
                val track = sortedArtistTracks[index]
                val active = track.id == nowPlayingId
                val selected = track.id in selectedIds
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(if (selected) Color.White.copy(alpha = 0.12f) else Color.Transparent)
                        .combinedClickable(
                            onClick = {
                                if (onPlayTracks != null) onPlayTracks.invoke(sortedArtistTracks, index)
                                else onTrackClick(index, track)
                            },
                            onLongClick = { onTrackLongClick(track) }
                        )
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectionMode) {
                        Box(
                            Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Text("✓", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            track.title,
                            fontSize = 15.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) accent else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            track.album.ifBlank { "Álbum desconhecido" },
                            fontSize = 12.sp,
                            color = Color.White.copy(0.55f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        formatDuration(track.duration),
                        fontSize = 12.sp,
                        color = Color.White.copy(0.45f)
                    )
                }
                HorizontalDivider(
                    color = Color.White.copy(0.08f),
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }
    }
    } // PullToRefreshBox

    LaunchedEffect(refreshing) {
        if (!refreshing) return@LaunchedEffect
        loading = true
        val resolved = withContext(Dispatchers.IO) {
            try { ArtistMetaStore.clear(context, metaKey) } catch (_: Exception) {}
            try {
                context.getSharedPreferences("wikidata_overrides", Context.MODE_PRIVATE)
                    .edit().remove("artist_info_$artistName").apply()
            } catch (_: Exception) {}
            val r = com.tolete.player.data.ArtistImageResolver.resolve(artistName, force = true)
            if (!r.imageUrl.isNullOrBlank()) {
                ArtistMetaStore.saveRemoteImage(context, metaKey, r.imageUrl, r.source)
            }
            if (!r.bio.isNullOrBlank()) {
                ArtistMetaStore.saveText(context, metaKey, r.bio, r.source)
            }
            r
        }
        remoteImage = resolved.imageUrl
        remoteText = resolved.bio
        savedMeta = withContext(Dispatchers.IO) { ArtistMetaStore.load(context, metaKey) }
        loading = false
        refreshing = false
    }

    if (showManualSearch) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(0.55f))
                .clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {
                    showManualSearch = false
                },
            contentAlignment = Alignment.Center
        ) {
            Column(
                Modifier
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight(0.78f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xE61A1528))
                    .border(1.dp, Color.White.copy(0.14f), RoundedCornerShape(22.dp))
                    .clickable(enabled = false) {}
                    .padding(16.dp)
            ) {
                Text(
                    "Busca manual",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Escolha uma opção. A fonte é mostrada antes de aplicar.",
                    fontSize = 12.sp,
                    color = Color.White.copy(0.55f),
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )
                OutlinedTextField(
                    value = manualQuery,
                    onValueChange = { manualQuery = it },
                    singleLine = true,
                    label = { Text("Nome do artista") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White.copy(0.5f),
                        unfocusedBorderColor = Color.White.copy(0.25f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Color.White,
                        focusedLabelColor = Color.White.copy(0.7f),
                        unfocusedLabelColor = Color.White.copy(0.5f)
                    )
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { runManualSearch(manualQuery) },
                        enabled = !manualSearching && manualQuery.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
                    ) {
                        Text("Buscar")
                    }
                    TextButton(onClick = { showManualSearch = false }) {
                        Text("Fechar", color = Color.White.copy(0.8f))
                    }
                }
                Spacer(Modifier.height(12.dp))
                when {
                    manualSearching -> {
                        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = Color(0xFF82B1FF), modifier = Modifier.size(28.dp))
                        }
                    }
                    manualError != null -> {
                        Text(manualError!!, color = Color(0xFFFF8A80))
                    }
                    else -> {
                        val candSources = manualCandidates.map { it.source }.distinct()
                        val candCounts = manualCandidates.groupingBy { it.source }.eachCount()
                        val activeCandSource = manualSourceFilter?.takeIf { it in candSources }
                        val candResolutions = rememberImageResolutions(
                            manualCandidates.mapNotNull { it.imageUrl?.takeIf { u -> u.isNotBlank() } }
                        )
                        val shownCandidates = manualCandidates
                            .filter { activeCandSource == null || it.source == activeCandSource }
                            .let { list ->
                                if (manualSortByRes) list.sortedByDescending { c ->
                                    resolutionPixels(c.imageUrl?.let { u -> candResolutions[u] })
                                } else list
                            }
                        Column(Modifier.weight(1f)) {
                        SourceFilterChips(
                            sources = candSources,
                            counts = candCounts,
                            selected = activeCandSource,
                            onSelect = { manualSourceFilter = it },
                            accent = Color(0xFF82B1FF),
                            contentColor = Color.White,
                            modifier = Modifier.padding(bottom = 8.dp),
                            sortByResolution = manualSortByRes,
                            onToggleSort = { manualSortByRes = !manualSortByRes }
                        )
                        androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f)) {
                            items(shownCandidates.size) { idx ->
                                val c = shownCandidates[idx]
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(0.08f))
                                        .border(1.dp, Color.White.copy(0.1f), RoundedCornerShape(14.dp))
                                        .clickable {
                                            scope.launch {
                                                withContext(Dispatchers.IO) {
                                                    if (!c.imageUrl.isNullOrBlank()) {
                                                        ArtistMetaStore.saveRemoteImage(
                                                            context, metaKey, c.imageUrl, c.source
                                                        )
                                                    }
                                                    if (!c.bio.isNullOrBlank()) {
                                                        ArtistMetaStore.saveText(
                                                            context, metaKey, c.bio, c.source
                                                        )
                                                    }
                                                }
                                                remoteImage = c.imageUrl
                                                remoteText = c.bio
                                                savedMeta = withContext(Dispatchers.IO) {
                                                    ArtistMetaStore.load(context, metaKey)
                                                }
                                                showManualSearch = false
                                            }
                                        }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (!c.imageUrl.isNullOrBlank()) {
                                        coil.compose.AsyncImage(
                                            model = c.imageUrl,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Spacer(Modifier.width(10.dp))
                                    }
                                    Column(Modifier.weight(1f)) {
                                        val candRes = c.imageUrl?.let { u -> candResolutions[u] }
                                        Text(
                                            if (candRes != null) "${c.source} · ${resolutionLabel(candRes)}" else c.source,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF82B1FF)
                                        )
                                        if (!c.bio.isNullOrBlank()) {
                                            Text(
                                                c.bio!!.take(120) + if (c.bio!!.length > 120) "…" else "",
                                                fontSize = 11.sp,
                                                color = Color.White.copy(0.7f),
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        } else {
                                            Text(
                                                "Somente imagem",
                                                fontSize = 11.sp,
                                                color = Color.White.copy(0.5f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        } // Column
                    }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun PlaylistTracksScreen(
    playlist: Playlist?,
    tracks: List<Track>,
    nowPlayingId: String?,
    bottomPadding: Dp,
    accent: Color,
    selectedIds: Set<String>,
    selectionMode: Boolean,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onTrackClick: (Int, Track) -> Unit,
    onTrackLongClick: (Track) -> Unit,
    onReorder: (List<String>) -> Unit,
    onRemove: (String) -> Unit
) {
    var organizing by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val dragScope = rememberCoroutineScope()
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var dropTargetId by remember { mutableStateOf<String?>(null) }
    var dropAfter by remember { mutableStateOf(false) }
    var autoScrollJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val order = remember { mutableStateListOf<Track>().apply { addAll(tracks) } }
    LaunchedEffect(tracks) {
        if (order.map { it.id } != tracks.map { it.id }) {
            order.clear()
            order.addAll(tracks)
        }
    }

    fun updateDropTarget() {
        val id = draggingId ?: return
        val ids = order.map { it.id }.toSet()
        val infos = listState.layoutInfo.visibleItemsInfo.filter { (it.key as? String) in ids }
        val me = infos.firstOrNull { it.key == id } ?: return
        val center = me.offset + me.size / 2f + dragOffsetY
        val target = infos.firstOrNull { center >= it.offset && center < it.offset + it.size }
            ?: if (center < (infos.firstOrNull()?.offset ?: 0)) infos.firstOrNull() else infos.lastOrNull()
        if (target == null) return
        dropTargetId = target.key as? String
        dropAfter = target.index > me.index
    }

    fun stopDrag() {
        autoScrollJob?.cancel(); autoScrollJob = null
        draggingId = null; dropTargetId = null; dragOffsetY = 0f
    }

    fun finishDrag() {
        val id = draggingId
        val targetId = dropTargetId
        if (id != null && targetId != null && targetId != id) {
            val ids = order.map { it.id }.toMutableList()
            val from = ids.indexOf(id)
            val targetIdx = ids.indexOf(targetId)
            if (from >= 0 && targetIdx >= 0) {
                val to = if (dropAfter) {
                    if (targetIdx >= from) targetIdx else targetIdx + 1
                } else {
                    if (targetIdx > from) targetIdx - 1 else targetIdx
                }.coerceIn(0, ids.lastIndex)
                if (to != from) {
                    ids.add(to, ids.removeAt(from))
                    val byId = order.associateBy { it.id }
                    order.clear()
                    order.addAll(ids.mapNotNull { byId[it] })
                    onReorder(ids)
                }
            }
        }
        stopDrag()
    }

    fun startAutoScroll() {
        autoScrollJob?.cancel()
        autoScrollJob = dragScope.launch {
            while (true) {
                val info = listState.layoutInfo
                val viewport = info.viewportEndOffset - info.viewportStartOffset
                val y = (info.visibleItemsInfo.firstOrNull { it.key == draggingId }?.let {
                    it.offset + it.size / 2f + dragOffsetY
                } ?: 0f)
                when {
                    y < info.viewportStartOffset + 80 -> listState.scrollBy(-18f)
                    y > info.viewportEndOffset - 80 -> listState.scrollBy(18f)
                }
                kotlinx.coroutines.delay(16)
            }
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = bottomPadding),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text(
                    playlist?.name ?: "Playlist",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    "${faixas(order.size)}",
                    fontSize = 13.sp,
                    color = Color.White.copy(0.6f),
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val accentPlayAlbum = LocalAppColors.current.accent
                    Button(
                        onClick = onPlayAll,
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentPlayAlbum,
                            contentColor = Color.Black
                        )
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, Modifier.size(20.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tocar", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onShuffle,
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(0.18f), contentColor = Color.White)
                    ) {
                        Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Aleatório", fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (organizing) "Arraste para reordenar · toque no X para remover" else "Faixas",
                        fontSize = 13.sp,
                        color = Color.White.copy(0.55f)
                    )
                    TextButton(onClick = { organizing = !organizing }) {
                        Text(if (organizing) "Concluir" else "Organizar", color = Color(0xFF82B1FF))
                    }
                }
            }
        }
        items(order.size, key = { order[it].id }) { index ->
            val track = order[index]
            val active = track.id == nowPlayingId
            val selected = track.id in selectedIds
            val isDragging = draggingId == track.id
            val lineAbove = organizing && dropTargetId == track.id && !dropAfter && draggingId != track.id
            val lineBelow = organizing && dropTargetId == track.id && dropAfter && draggingId != track.id
            Box(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        if (isDragging) {
                            translationY = dragOffsetY
                            alpha = 0.92f
                            shadowElevation = 12f
                        }
                    }
                    .zIndex(if (isDragging) 1f else 0f)
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(if (selected) Color.White.copy(0.12f) else Color.Transparent)
                        .combinedClickable(
                            onClick = { onTrackClick(index, track) },
                            onLongClick = { onTrackLongClick(track) }
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            track.title,
                            fontSize = 16.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) accent else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            track.artist,
                            fontSize = 13.sp,
                            color = Color.White.copy(0.55f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (organizing) {
                        IconButton(onClick = { onRemove(track.id) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remover da playlist", tint = Color(0xFFE57373))
                        }
                        Icon(
                            Icons.Rounded.DragHandle,
                            contentDescription = "Arrastar",
                            tint = Color.White.copy(0.55f),
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .size(28.dp)
                                .pointerInput(track.id) {
                                    detectDragGestures(
                                        onDragStart = {
                                            draggingId = track.id
                                            dragOffsetY = 0f
                                            dropTargetId = null
                                            updateDropTarget()
                                            startAutoScroll()
                                        },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            dragOffsetY += amount.y
                                            updateDropTarget()
                                        },
                                        onDragEnd = { finishDrag() },
                                        onDragCancel = { stopDrag() }
                                    )
                                }
                        )
                    } else {
                        Text(formatDuration(track.duration), fontSize = 12.sp, color = Color.White.copy(0.45f))
                    }
                }
                if (lineAbove) {
                    Box(
                        Modifier.align(Alignment.TopCenter).padding(horizontal = 16.dp).fillMaxWidth()
                            .height(3.dp).clip(RoundedCornerShape(2.dp)).background(accent)
                    )
                }
                if (lineBelow) {
                    Box(
                        Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp).fillMaxWidth()
                            .height(3.dp).clip(RoundedCornerShape(2.dp)).background(accent)
                    )
                }
            }
        }
    }
}


@Composable
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
private fun AlbumDetailScreen(
    albumName: String,
    artPath: String?,
    artists: List<String>,
    tracks: List<Track>,
    totalDurationMs: Long,
    nowPlayingId: String?,
    bottomPadding: Dp,
    accent: Color,
    artistAutoFetchMode: String = "ON",
    selectedIds: Set<String>,
    selectionMode: Boolean,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onShareZip: (List<Track>) -> Unit = {},
    onOpenArtist: (String) -> Unit,
    onTrackClick: (Int, Track) -> Unit,
    onTrackLongClick: (Track) -> Unit,
    onRefreshTags: (() -> Unit)? = null
) {
    var refreshing by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val pullState = rememberPullToRefreshState()
    LaunchedEffect(refreshing) {
        if (refreshing) {
            kotlinx.coroutines.delay(1200)
            refreshing = false
        }
    }
    val firstLetterOrder = LocalFirstLetterOrder.current
    val discGroups = remember(tracks, firstLetterOrder) {
        val hasDiscs = tracks.any { (it.discNumber ?: 0) > 1 } ||
            tracks.map { it.discNumber ?: 1 }.distinct().size > 1
        if (!hasDiscs) {
            listOf(null to tracks)
        } else {
            tracks
                .groupBy { it.discNumber ?: 1 }
                .toList()
                .sortedBy { it.first }
                .map { (disc, list) ->
                    disc to list.sortedWith(
                        compareBy({ it.trackNumber ?: Int.MAX_VALUE }, { AlphaSort.key(it.title, firstLetterOrder) })
                    )
                }
        }
    }
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            if (onRefreshTags == null || refreshing) return@PullToRefreshBox
            refreshing = true
            onRefreshTags.invoke()
        },
        state = pullState,
        modifier = Modifier.fillMaxSize()
    ) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = bottomPadding),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(240.dp)
            ) {
                if (artPath != null) {
                    AsyncImage(
                        model = File(artPath),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(Modifier.fillMaxSize().background(Color.White.copy(0.06f)))
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.Black.copy(0.15f),
                                    Color.Black.copy(0.55f),
                                    Color.Black.copy(0.92f)
                                )
                            )
                        )
                )
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(8.dp))
                Text(
                    albumName,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2
                )
                Spacer(Modifier.height(6.dp))
                if (artists.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        artists.forEach { name ->
                            Text(
                                name,
                                color = Color(0xFF82B1FF),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.clickable { onOpenArtist(name) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "${faixas(tracks.size)}  ·  ${formatTotalDuration(totalDurationMs)}",
                    fontSize = 13.sp,
                    color = Color.White.copy(0.6f)
                )
                // Info do álbum via Wikidata (editável)
                AlbumWikiInfoSection(
                    albumName = albumName,
                    artistName = artists.firstOrNull(),
                    artistAutoFetchMode = artistAutoFetchMode
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val accentPlayAlbumDetail = LocalAppColors.current.accent
                    Button(
                        onClick = onPlayAll,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentPlayAlbumDetail,
                            contentColor = Color.Black
                        )
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reproduzir", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onShuffle,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White.copy(0.18f),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Shuffle", fontWeight = FontWeight.SemiBold)
                    }
                }
                TextButton(
                    onClick = { onShareZip(tracks) },
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                ) { Text("Compartilhar todas em ZIP", color = Color.White.copy(0.9f)) }
                Spacer(Modifier.height(16.dp))
            }
        }
        // Álbuns multi-disco: seções "Disco N"
        discGroups.forEach { (disc, discTracks) ->
            if (disc != null) {
                item(key = "disc-header-$disc") {
                    Text(
                        "Disco $disc",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(0.7f),
                        modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp)
                    )
                }
            }
            itemsIndexed(discTracks, key = { _, t -> t.id }) { localIndex, track ->
                val index = tracks.indexOfFirst { it.id == track.id }.takeIf { it >= 0 } ?: localIndex
                val active = track.id == nowPlayingId
                val selected = track.id in selectedIds
                Column {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(if (selected) Color.White.copy(0.12f) else Color.Transparent)
                            .combinedClickable(
                                onClick = { onTrackClick(index, track) },
                                onLongClick = { onTrackLongClick(track) }
                            )
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            track.trackNumber?.toString() ?: "${localIndex + 1}",
                            fontSize = 14.sp,
                            color = Color.White.copy(0.45f),
                            modifier = Modifier.width(28.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                track.title,
                                fontSize = 16.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (active) accent else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                track.artist,
                                fontSize = 13.sp,
                                color = Color.White.copy(0.55f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White.copy(0.5f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    HorizontalDivider(
                        color = Color.White.copy(0.08f),
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }
        }
    }
    } // PullToRefreshBox
}

private val DEFAULT_RENAME_PATTERNS = listOf(
    "%ARTIST% - %TITLE%",
    "%TITLE% - %ARTIST%",
    "%TITLE% - %ALBUM%",
    "%TITLE% - %ARTIST% (%ALBUM%)",
    "%TRACK%. %TITLE%",
    "%TRACK%. %TITLE% - %ALBUM%",
    "%TRACK%. %TITLE% - %ARTIST%"
)

fun applyRenamePattern(pattern: String, track: Track): String {
    val trackNum = track.trackNumber?.toString()?.padStart(2, '0') ?: "00"
    return pattern
        .replace("%ARTIST%", track.artist)
        .replace("%TITLE%", track.title)
        .replace("%ALBUM%", track.album)
        .replace("%ALBUM_ARTIST%", track.albumArtist.ifBlank { track.artist })
        .replace("%TRACK%", trackNum)
        .replace("%YEAR%", track.year?.toString() ?: "")
        .replace("%GENRE%", track.genre)
        .replace("%COMPOSER%", "")
        .replace("%COMMENT%", "")
        .replace("%DISC_NUMBER%", "")
        .replace("%RECORD_LABEL%", "")
        .replace("%REMIXER%", "")
        .trim()
        .ifBlank { track.title }
}

@Composable
internal fun BatchRenameDialog(
    tracks: List<Track>,
    totalCount: Int = tracks.size,
    isLoading: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var patterns by remember { mutableStateOf(DEFAULT_RENAME_PATTERNS.toMutableList()) }
    var selected by remember { mutableStateOf(patterns.first()) }
    var showAdd by remember { mutableStateOf(false) }
    var newPattern by remember { mutableStateOf("") }

    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Renomear por tags ($totalCount)") },
        text = {
            Column {
                if (isLoading) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                patterns.forEach { p ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { selected = p }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected == p, onClick = { selected = p })
                        Text(p, Modifier.padding(start = 8.dp), color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                TextButton(onClick = { showAdd = true }) {
                    Text("+ Adicionar padrão")
                }
                if (showAdd) {
                    OutlinedTextField(
                        value = newPattern,
                        onValueChange = { newPattern = it },
                        label = { Text("Padrão") },
                        placeholder = { Text("%ARTIST% - %TITLE%") }
                    )
                    Text(
                        "Códigos: %ARTIST% %TITLE% %ALBUM% %ALBUM_ARTIST% %TRACK% %YEAR% %GENRE%",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = {
                        if (newPattern.isNotBlank()) {
                            patterns = (patterns + newPattern).toMutableList()
                            selected = newPattern
                            newPattern = ""
                            showAdd = false
                        }
                    }) { Text("Concluído") }
                }
                // Preview
                tracks.firstOrNull()?.let { t ->
                    Text(
                        "Ex.: ${applyRenamePattern(selected, t)}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !isLoading, onClick = { onConfirm(selected) }) { Text("Renomear") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}


@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun LysPlaceHome(
    mostPlayed: List<Track>,
    history: List<Track>,
    favorites: List<Track>,
    playlists: List<Playlist>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenFavorites: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onImportPlaylist: () -> Unit = {},
    onExportPlaylist: (Playlist) -> Unit = {},
    onDeletePlaylist: (Playlist) -> Unit = {},
    onReorderPlaylists: (List<String>) -> Unit = {},
    playCountOf: (String) -> Int = { 0 },
    appColors: AppColors,
    homeButtonFontPath: String? = null,
    homeButtonColor: Int = 0xFFFFFFFF.toInt(),
    selectedIds: Set<String> = emptySet(),
    selectionMode: Boolean = false,
    onTrackClick: (List<Track>, Int, Track) -> Unit = { list, idx, _ -> onPlayTracks(list, idx) },
    onTrackLongClick: (Track) -> Unit = {},
    mostPlayedRanked: (MusicViewModel.MostPlayedKind, MusicViewModel.StatsFilter) -> List<MusicViewModel.RankedItem> = { _, _ -> emptyList() },
    historyInPeriod: (MusicViewModel.StatsFilter) -> List<Track> = { emptyList() },
    onExportTopStats: (MusicViewModel.MostPlayedKind, MusicViewModel.StatsFilter, List<MusicViewModel.RankedItem>) -> Unit = { _, _, _ -> },
    periodPlayCount: (MusicViewModel.StatsFilter) -> Int = { 0 },
    availableYears: () -> List<Int> = { emptyList() },
    historyPlayDates: (MusicViewModel.StatsFilter) -> Map<String, Long> = { emptyMap() },
    onOpenLastFm: () -> Unit = {},
    onOpenGames: () -> Unit = {},
    nowPlayingOpen: Boolean = false
) {
    val homeFontFamily = rememberFontFamily(homeButtonFontPath)
    val homeTextColor = Color(homeButtonColor)
    var section by remember { mutableStateOf<String?>(null) }
    var mostKind by remember { mutableStateOf(MusicViewModel.MostPlayedKind.TRACKS) }
    var mostPeriod by remember { mutableStateOf(MusicViewModel.StatsFilter()) }
    var historyPeriod by remember { mutableStateOf(MusicViewModel.StatsFilter()) }
    // Anos com plays no histórico (do mais antigo ao mais recente), para os filtros de ano/mês.
    val statsYears = remember(history, mostPlayed) { availableYears() }
    var showLocalRetrospective by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val homeLandscape = androidx.compose.ui.platform.LocalConfiguration.current
        .let { it.screenWidthDp > it.screenHeightDp }
    // Não intercepta o voltar enquanto o Now Playing está aberto por cima
    BackHandler(enabled = section != null && !nowPlayingOpen) { section = null }
    Box(
        Modifier
            .fillMaxSize()
            // Padding só na home; nas seções o padding vai no contentPadding da lista
            .padding(bottom = if (section == null) bottomPadding else 0.dp)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(if (homeLandscape) 4.dp else 8.dp))
            if (section == null) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "♫  Jogos de música",
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(appColors.accent.copy(alpha = 0.16f))
                            .clickable(onClick = onOpenGames)
                            .padding(horizontal = 14.dp, vertical = if (homeLandscape) 4.dp else 8.dp),
                        color = appColors.accent,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (homeLandscape) 12.sp else 13.sp
                    )
                }
                val homeLabelSp = if (homeLandscape) 17.sp else 20.sp
                // Blocos do desenho (proporções da foto) reutilizados nos dois layouts:
                // - diagonal: Mais Tocadas (cima/esq) + Favoritas (baixo/dir)
                // - Playlists (retângulo) com Histórico em forma de cúpula na base
                val diagonalBlock: @Composable (Modifier) -> Unit = { m ->
                    Box(m) {
                        HomeLiquidGlassButton(
                            label = "MAIS\nTOCADAS",
                            defaultIconRes = R.drawable.ic_mais_tocadas_default,
                            pressedIconRes = R.drawable.ic_mais_tocadas_pressed,
                            onClick = { section = "most" },
                            shape = DiagonalCardShape(upperLeft = true, cornerDp = 30f, gapDp = 8f),
                            iconAlignment = Alignment.TopStart,
                            labelAlignment = androidx.compose.ui.BiasAlignment(-0.32f, -0.30f),
                            labelRotation = -30f,
                            fontSize = homeLabelSp,
                            textColor = homeTextColor,
                            fontFamily = homeFontFamily,
                            modifier = Modifier.fillMaxSize()
                        )
                        HomeLiquidGlassButton(
                            label = "FAVORITAS",
                            defaultIconRes = R.drawable.ic_favoritas_default,
                            pressedIconRes = R.drawable.ic_favoritas_pressed,
                            onClick = { section = "favorites" },
                            shape = DiagonalCardShape(upperLeft = false, cornerDp = 30f, gapDp = 8f),
                            iconAlignment = Alignment.BottomEnd,
                            labelAlignment = androidx.compose.ui.BiasAlignment(0.28f, 0.42f),
                            labelRotation = -26f,
                            fontSize = homeLabelSp,
                            textColor = homeTextColor,
                            fontFamily = homeFontFamily,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                val playlistBlock: @Composable (Modifier) -> Unit = { m ->
                    Box(m) {
                        HomeLiquidGlassButton(
                            label = "PLAYLISTS",
                            defaultIconRes = R.drawable.ic_playlists_default,
                            pressedIconRes = R.drawable.ic_playlists_pressed,
                            onClick = { section = "playlists" },
                            shape = RoundedCornerShape(26.dp),
                            iconAlignment = Alignment.TopEnd,
                            labelAlignment = androidx.compose.ui.BiasAlignment(0f, -0.64f),
                            fontSize = homeLabelSp,
                            textColor = homeTextColor,
                            fontFamily = homeFontFamily,
                            modifier = Modifier.fillMaxSize()
                        )
                        HomeLiquidGlassButton(
                            label = "HISTÓRICO",
                            defaultIconRes = R.drawable.ic_historico_default,
                            pressedIconRes = R.drawable.ic_historico_pressed,
                            onClick = { section = "history" },
                            shape = ArchShape(bottomCornerDp = 20f),
                            iconAlignment = Alignment.BottomStart,
                            labelAlignment = androidx.compose.ui.BiasAlignment(0f, 0.10f),
                            fontSize = homeLabelSp,
                            textColor = homeTextColor,
                            fontFamily = homeFontFamily,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(0.92f)
                                .fillMaxHeight(0.67f)
                                .padding(bottom = 6.dp)
                        )
                    }
                }
                if (homeLandscape) {
                    // Horizontal: os dois blocos lado a lado, ocupando toda a altura disponível
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        diagonalBlock(Modifier.weight(1f).fillMaxHeight())
                        playlistBlock(Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    // Vertical: bloco de cima (~47%) + bloco de baixo (~53%)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        diagonalBlock(Modifier.fillMaxWidth().weight(725f))
                        playlistBlock(Modifier.fillMaxWidth().weight(790f))
                    }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { section = null }) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Voltar", tint = Color.White)
                    }
                    Text(
                        when (section) {
                            "most" -> "Mais Tocadas"
                            "history" -> "Histórico"
                            "playlists" -> "Playlists"
                            else -> "Favoritas"
                        },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    if (section == "most") {
                        Spacer(Modifier.weight(1f))
                        // Atalho para o dashboard do Last.fm
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(appColors.accent.copy(0.15f))
                                .clickable { onOpenLastFm() }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.BarChart,
                                contentDescription = "Dashboard de scrobbles",
                                tint = appColors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Scrobbles",
                                color = appColors.accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                when (section) {
                    "most" -> {
                        val ranked = remember(mostKind, mostPeriod, mostPlayed) {
                            mostPlayedRanked(mostKind, mostPeriod)
                        }
                        Column(Modifier.fillMaxSize()) {
                            // Abas: Músicas / Artistas / Álbuns
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    MusicViewModel.MostPlayedKind.TRACKS to "Músicas",
                                    MusicViewModel.MostPlayedKind.ARTISTS to "Artistas",
                                    MusicViewModel.MostPlayedKind.ALBUMS to "Álbuns"
                                ).forEach { (kind, label) ->
                                    val sel = mostKind == kind
                                    Text(
                                        label,
                                        color = if (sel) Color.Black else Color.White.copy(0.85f),
                                        fontSize = 13.sp,
                                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(if (sel) appColors.accent else Color.White.copy(0.12f))
                                            .clickable { mostKind = kind }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            // Períodos
                            StatsFilterBar(
                                filter = mostPeriod,
                                years = statsYears,
                                accent = appColors.accent,
                                onChange = { mostPeriod = it }
                            )
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Retrospectiva",
                                    color = appColors.accent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(appColors.accent.copy(0.15f))
                                        .clickable {
                                            if (periodPlayCount(mostPeriod) > 0) showLocalRetrospective = true
                                            else android.widget.Toast.makeText(
                                                context,
                                                "Nada para exportar neste período",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Exportar top 10",
                                    color = appColors.accent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(appColors.accent.copy(0.15f))
                                        .clickable {
                                            val top = ranked.take(10)
                                            if (top.isEmpty()) {
                                                android.widget.Toast.makeText(
                                                    context,
                                                    "Nada para exportar neste período",
                                                    android.widget.Toast.LENGTH_SHORT
                                                ).show()
                                            } else {
                                                onExportTopStats(mostKind, mostPeriod, top)
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            if (ranked.isEmpty()) {
                                Text("Nenhuma reprodução registrada neste período.", color = Color.White.copy(0.6f))
                            } else {
                            androidx.compose.foundation.lazy.LazyColumn(
                                contentPadding = PaddingValues(bottom = bottomPadding + 8.dp),
                                modifier = Modifier.weight(1f).fillMaxSize()
                            ) {
                                items(ranked.size) { index ->
                                    val item = ranked[index]
                                    val isTracks = mostKind == MusicViewModel.MostPlayedKind.TRACKS
                                    val trackForRow = if (isTracks) mostPlayed.find { it.id == item.key } else null
                                    val selected = trackForRow != null && trackForRow.id in selectedIds
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .background(if (selected) Color.White.copy(alpha = 0.12f) else Color.Transparent)
                                            .then(
                                                if (isTracks && trackForRow != null) {
                                                    Modifier.combinedClickable(
                                                        onClick = {
                                                            val list = ranked.mapNotNull { r -> mostPlayed.find { it.id == r.key } }
                                                            val idx = list.indexOfFirst { it.id == trackForRow.id }.coerceAtLeast(0)
                                                            if (list.isNotEmpty()) onTrackClick(list, idx, trackForRow)
                                                        },
                                                        onLongClick = { onTrackLongClick(trackForRow) }
                                                    )
                                                } else {
                                                    Modifier.clickable {
                                                        if (item.trackIds.isNotEmpty()) {
                                                            val pool = mostPlayed.filter { it.id in item.trackIds.toSet() }
                                                                .ifEmpty { mostPlayed }
                                                            if (pool.isNotEmpty()) onPlayTracks(pool, 0)
                                                        }
                                                    }
                                                }
                                            )
                                            .padding(vertical = 10.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (selectionMode && isTracks) {
                                            Box(
                                                Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(0.2f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) {
                                                    Text("✓", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                                }
                                            }
                                            Spacer(Modifier.width(10.dp))
                                        }
                                        Text(
                                            "${index + 1}",
                                            color = Color.White.copy(0.45f),
                                            fontSize = 13.sp,
                                            modifier = Modifier.width(28.dp)
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(item.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                item.subtitle,
                                                color = Color.White.copy(0.55f),
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            if (item.count == 1) "1 play" else "${item.count} plays",
                                            color = appColors.accent,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                            } // ranked not empty
                        } // Column most
                    }
                    "history" -> {
                        val hist = remember(historyPeriod, history) { historyInPeriod(historyPeriod) }
                        // Data/hora do último play de cada faixa dentro do filtro (aparece sob a duração)
                        val playDates = remember(historyPeriod, history) {
                            val fmt = java.text.SimpleDateFormat("dd/MM/yy HH:mm", java.util.Locale.getDefault())
                            historyPlayDates(historyPeriod).mapValues { fmt.format(java.util.Date(it.value)) }
                        }
                        Column(Modifier.fillMaxSize()) {
                            StatsFilterBar(
                                filter = historyPeriod,
                                years = statsYears,
                                accent = appColors.accent,
                                onChange = { historyPeriod = it }
                            )
                            Spacer(Modifier.height(8.dp))
                            if (hist.isEmpty()) {
                                Text("Nenhuma faixa neste período.", color = Color.White.copy(0.6f))
                            } else {
                                TrackList(
                                    tracks = hist,
                                    nowPlayingId = null,
                                    bottomPadding = bottomPadding,
                                    showTrackNumbers = false,
                                    selectedIds = selectedIds,
                                    selectionMode = selectionMode,
                                    onClick = { index, track -> onTrackClick(hist, index, track) },
                                    onLongClick = onTrackLongClick,
                                    showAlphabetScroller = false,
                                    extraInfo = playDates
                                )
                            }
                        }
                    }
                    "favorites" -> {
                        if (favorites.isEmpty()) {
                            Text("Nenhuma favorita ainda.", color = Color.White.copy(0.6f))
                        } else {
                            // Lista selecionável (toque longo inicia seleção; toque alterna)
                            TrackList(
                                tracks = favorites,
                                nowPlayingId = null,
                                bottomPadding = bottomPadding,
                                showTrackNumbers = false,
                                selectedIds = selectedIds,
                                selectionMode = selectionMode,
                                onClick = { index, track -> onTrackClick(favorites, index, track) },
                                onLongClick = onTrackLongClick,
                                showAlphabetScroller = false
                            )
                        }
                    }
                    "playlists" -> {
                        PlaylistList(
                            playlists = playlists,
                            trackCount = { id ->
                                playlists.firstOrNull { it.id == id }?.trackIds?.size ?: 0
                            },
                            bottomPadding = 0.dp,
                            onOpen = onOpenPlaylist,
                            onCreate = onCreatePlaylist,
                            onImport = onImportPlaylist,
                            onExport = onExportPlaylist,
                            onDelete = onDeletePlaylist,
                            onReorder = onReorderPlaylists
                        )
                    }
                }
            }
        }
    }
    if (showLocalRetrospective) {
        val periodTitle = if (mostPeriod.isCustom) mostPeriod.label() else when (mostPeriod.period) {
            MusicViewModel.StatsPeriod.ALL_TIME -> "Todo o período"
            MusicViewModel.StatsPeriod.THIS_WEEK -> "Esta semana"
            MusicViewModel.StatsPeriod.LAST_WEEK -> "Semana passada"
            MusicViewModel.StatsPeriod.THIS_MONTH -> "Este mês"
            MusicViewModel.StatsPeriod.LAST_MONTH -> "Mês passado"
            MusicViewModel.StatsPeriod.THIS_YEAR -> "Este ano"
            MusicViewModel.StatsPeriod.LAST_YEAR -> "Ano passado"
        }
        val totalPlays = periodPlayCount(mostPeriod)
        val trackRows = mostPlayedRanked(MusicViewModel.MostPlayedKind.TRACKS, mostPeriod)
            .map { com.tolete.player.data.RetrospectiveExporter.ChartRow(it.title, it.subtitle, it.count) }
        val artistRows = mostPlayedRanked(MusicViewModel.MostPlayedKind.ARTISTS, mostPeriod)
            .map { com.tolete.player.data.RetrospectiveExporter.ChartRow(it.title, "", it.count) }
        val albumRows = mostPlayedRanked(MusicViewModel.MostPlayedKind.ALBUMS, mostPeriod)
            .map { com.tolete.player.data.RetrospectiveExporter.ChartRow(it.title, it.subtitle, it.count) }
        RetrospectiveExportSheet(
            description = "Período: $periodTitle\nCards montados com o histórico de reprodução local do Lyron, sem depender do Last.fm.",
            createManifest = { ctx ->
                com.tolete.player.data.RetrospectiveExporter.exportFromRaw(
                    context = ctx,
                    user = "Histórico local",
                    rangeLabel = "Local",
                    periodTitle = periodTitle,
                    totalPlays = totalPlays,
                    bucketLabels = listOf(periodTitle),
                    bucketCounts = listOf(totalPlays),
                    topTracks = trackRows,
                    topArtists = artistRows,
                    topAlbums = albumRows
                )
            },
            appColors = appColors,
            onDismiss = { showLocalRetrospective = false }
        )
    }
}

@Composable
private fun HomeLiquidGlassButton(
    label: String,
    defaultIconRes: Int,
    pressedIconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(28.dp),
    iconAlignment: Alignment = Alignment.Center,
    labelAlignment: Alignment = Alignment.Center,
    labelRotation: Float = 0f,
    fontSize: androidx.compose.ui.unit.TextUnit = 16.sp,
    textColor: Color = Color.White,
    fontFamily: androidx.compose.ui.text.font.FontFamily? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isPressed) 0.16f else 0.26f),
                        Color.White.copy(alpha = if (isPressed) 0.05f else 0.09f),
                        Color.Black.copy(alpha = 0.10f)
                    )
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.55f),
                        Color.White.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.05f)
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        // Highlight superior estilo liquid glass
        Box(
            Modifier
                .fillMaxWidth()
                .height(20.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = if (isPressed) 0.10f else 0.20f))
        )
        // Ícone na posição inspirada no desenho
        Image(
            painter = painterResource(if (isPressed) pressedIconRes else defaultIconRes),
            contentDescription = null,
            modifier = Modifier
                .align(iconAlignment)
                .padding(14.dp)
                .size(if (iconAlignment == Alignment.Center) 44.dp else 40.dp)
                .graphicsLayer { alpha = if (isPressed) 0.85f else 1f }
        )
        // Rótulo central
        Text(
            label,
            color = textColor,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            fontFamily = fontFamily,
            textAlign = TextAlign.Center,
            lineHeight = fontSize * 1.2f,
            modifier = Modifier
                .align(labelAlignment)
                .padding(horizontal = 12.dp)
                .graphicsLayer { rotationZ = labelRotation },
            style = androidx.compose.ui.text.TextStyle(
                shadow = androidx.compose.ui.graphics.Shadow(
                    color = Color.Black.copy(0.45f),
                    offset = androidx.compose.ui.geometry.Offset(0f, 1.5f),
                    blurRadius = 3f
                )
            )
        )
    }
}


@Composable
internal fun FloatingIconsBackground(kind: String) {
    val baseIcons = remember(kind) {
        when (kind) {
        "inicio" -> listOf(
            R.drawable.ic_float_inicio_1,
            R.drawable.ic_float_inicio_2,
            R.drawable.ic_float_inicio_3
        )
        "musicas" -> listOf(
            R.drawable.ic_float_musicas_1,
            R.drawable.ic_float_musicas_2,
            R.drawable.ic_float_musicas_3
        )
        "artistas" -> listOf(
            R.drawable.ic_float_artistas_1,
            R.drawable.ic_float_artistas_2,
            R.drawable.ic_float_artistas_3
        )
        "albuns" -> listOf(
            R.drawable.ic_float_albuns_1,
            R.drawable.ic_float_albuns_2,
            R.drawable.ic_float_albuns_3
        )
        "generos" -> listOf(
            R.drawable.ic_float_generos_1,
            R.drawable.ic_float_generos_2,
            R.drawable.ic_float_generos_3
        )
        "settings" -> listOf(
            R.drawable.ic_float_settings_1,
            R.drawable.ic_float_settings_2,
            R.drawable.ic_float_settings_3
        )
        "search" -> listOf(
            R.drawable.ic_float_search_1,
            R.drawable.ic_float_search_2,
            R.drawable.ic_float_search_3
        )
        "files" -> listOf(
            R.drawable.ic_float_files_1,
            R.drawable.ic_float_files_2,
            R.drawable.ic_float_files_3
        )
        // Gerenciador de espaço (ManageSpaceActivity / limpeza de dados)
        "managespace" -> listOf(
            R.drawable.ic_float_managespace_1,
            R.drawable.ic_float_managespace_2,
            R.drawable.ic_float_managespace_3
        )
        "help" -> listOf(
            R.drawable.ic_float_help_1,
            R.drawable.ic_float_help_2,
            R.drawable.ic_float_help_3
        )
        "lastfm" -> listOf(
            R.drawable.ic_float_lastfm_1,
            R.drawable.ic_float_lastfm_2,
            R.drawable.ic_float_lastfm_3
        )
        "games" -> listOf(
            R.drawable.ic_float_game_1,
            R.drawable.ic_float_game_2,
            R.drawable.ic_float_game_3
        )
            else -> emptyList()
        }
    }
    if (baseIcons.isEmpty()) return

    // Estilo "símbolos à deriva" (como o fundo do PPSSPP): muitos ícones pequenos e discretos,
    // cada um com sua própria direção/velocidade lenta e rotação contínua, reaparecendo do lado oposto.
    class Floater(
        val bmp: androidx.compose.ui.graphics.ImageBitmap,
        val xFrac: Float,
        val yFrac: Float,
        val sizeDp: Float,
        val baseAlpha: Float,
        val vxDp: Float,        // dp/s
        val vyDp: Float,        // dp/s
        val rot0: Float,        // graus
        val rotSpeed: Float,    // graus/s
        val phase: Float
    )

    val bitmaps = baseIcons.map { ImageBitmap.imageResource(it) }
    val floaters = remember(kind) {
        val rnd = java.util.Random(kind.hashCode().toLong())
        List(48) { i ->
            val ang = rnd.nextFloat() * (Math.PI * 2).toFloat()
            val speed = 3f + rnd.nextFloat() * 9f                       // 3–12 dp/s (lento)
            val rs = (6f + rnd.nextFloat() * 18f) * (if (rnd.nextBoolean()) 1f else -1f)
            Floater(
                bmp = bitmaps[i % bitmaps.size],
                xFrac = rnd.nextFloat(),
                yFrac = rnd.nextFloat(),
                sizeDp = if (kind == "files") 28f + rnd.nextFloat() * 16f else 20f + rnd.nextFloat() * 14f,
                baseAlpha = if (kind == "files") 0.34f + rnd.nextFloat() * 0.24f else 0.14f + rnd.nextFloat() * 0.14f,
                vxDp = kotlin.math.cos(ang) * speed,
                vyDp = kotlin.math.sin(ang) * speed,
                rot0 = rnd.nextFloat() * 360f,
                rotSpeed = rs,
                phase = rnd.nextFloat() * (Math.PI * 2).toFloat()
            )
        }
    }

    // Relógio em segundos. Lido só dentro do draw -> só redesenha, não recompõe.
    val timeSec = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val covered = LocalScreenCovered.current
    LaunchedEffect(Unit) {
        val start = androidx.compose.runtime.withFrameNanos { it }
        while (true) {
            if (covered.value) androidx.compose.runtime.snapshotFlow { covered.value }.first { !it }
            androidx.compose.runtime.withFrameNanos { now ->
                timeSec.floatValue = (now - start) / 1_000_000_000f
            }
        }
    }

    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        val d = density
        val w = size.width
        val h = size.height
        val t = timeSec.floatValue
        // ~1 ícone a cada 7.500 dp² (≈ 40 ícones num celular comum)
        val wDp = w / d
        val hDp = h / d
        val count = ((wDp * hDp) / 7500f).toInt().coerceIn(24, floaters.size)
        for (i in 0 until count) {
            val f = floaters[i]
            val sz = f.sizeDp * d
            val spanX = w + sz * 2f
            val spanY = h + sz * 2f
            // posição linear com "wrap" nas bordas
            var x = (f.xFrac * w + f.vxDp * d * t + sz) % spanX
            var y = (f.yFrac * h + f.vyDp * d * t + sz) % spanY
            if (x < 0f) x += spanX
            if (y < 0f) y += spanY
            x -= sz
            y -= sz
            val rot = f.rot0 + f.rotSpeed * t
            val a = f.baseAlpha * (0.8f + 0.2f * kotlin.math.sin(t * 0.6f + f.phase))
            withTransform({
                rotate(rot, pivot = androidx.compose.ui.geometry.Offset(x + sz / 2f, y + sz / 2f))
            }) {
                drawImage(
                    image = f.bmp,
                    srcOffset = androidx.compose.ui.unit.IntOffset.Zero,
                    srcSize = androidx.compose.ui.unit.IntSize(f.bmp.width, f.bmp.height),
                    dstOffset = androidx.compose.ui.unit.IntOffset(x.toInt(), y.toInt()),
                    dstSize = androidx.compose.ui.unit.IntSize(sz.toInt(), sz.toInt()),
                    alpha = a.coerceIn(0f, 1f),
                    filterQuality = androidx.compose.ui.graphics.FilterQuality.Medium
                )
            }
        }
    }
}


/** Polígono com cantos arredondados (pontos em px). */
private fun roundedPolygonPath(pts: List<Offset>, r: Float): androidx.compose.ui.graphics.Path {
    val path = androidx.compose.ui.graphics.Path()
    val n = pts.size
    for (i in 0 until n) {
        val p0 = pts[(i + n - 1) % n]
        val p1 = pts[i]
        val p2 = pts[(i + 1) % n]
        val v1 = p0 - p1
        val v2 = p2 - p1
        val l1 = v1.getDistance()
        val l2 = v2.getDistance()
        val rr = minOf(r, l1 / 2f, l2 / 2f)
        val a = p1 + v1 * (rr / l1)
        val b = p1 + v2 * (rr / l2)
        if (i == 0) path.moveTo(a.x, a.y) else path.lineTo(a.x, a.y)
        path.quadraticBezierTo(p1.x, p1.y, b.x, b.y)
    }
    path.close()
    return path
}

/**
 * Retângulo dividido por uma diagonal (baixo-esquerda -> cima-direita), como no desenho.
 * upperLeft = true  -> metade de cima/esquerda (Mais Tocadas)
 * upperLeft = false -> metade de baixo/direita (Favoritas)
 * gapDp = espaço entre as duas metades.
 */
private class DiagonalCardShape(
    private val upperLeft: Boolean,
    private val cornerDp: Float,
    private val gapDp: Float
) : Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density
    ): androidx.compose.ui.graphics.Outline {
        val w = size.width
        val h = size.height
        val r = cornerDp * density.density
        val half = gapDp * density.density / 2f
        // extremidades da diagonal (proporções tiradas da foto)
        val c = Offset(w * 0.03f, h * 0.985f)
        val b = Offset(w * 0.995f, h * 0.11f)
        val d = b - c
        val len = d.getDistance()
        val n = Offset(d.y / len, -d.x / len)   // normal apontando p/ cima-esquerda
        val pts = if (upperLeft) {
            val c2 = Offset((c.x + n.x * half).coerceAtLeast(0f), c.y + n.y * half)
            val b2 = Offset(b.x + n.x * half, (b.y + n.y * half).coerceAtLeast(0f))
            listOf(Offset(0f, 0f), Offset(w, 0f), b2, c2)
        } else {
            val c2 = Offset(c.x - n.x * half, (c.y - n.y * half).coerceAtMost(h))
            val b2 = Offset((b.x - n.x * half).coerceAtMost(w), b.y - n.y * half)
            listOf(b2, Offset(w, h), c2)
        }
        return androidx.compose.ui.graphics.Outline.Generic(roundedPolygonPath(pts, r))
    }
}

/** Cúpula/arco: topo arredondado largo, base reta com cantos pequenos (botão Histórico). */
private class ArchShape(private val bottomCornerDp: Float) : Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density
    ): androidx.compose.ui.graphics.Outline {
        val w = size.width
        val h = size.height
        val r = bottomCornerDp * density.density
        val p = androidx.compose.ui.graphics.Path().apply {
            moveTo(0f, h - r)
            lineTo(0f, h * 0.50f)
            cubicTo(0f, h * 0.14f, w * 0.20f, 0f, w * 0.50f, 0f)
            cubicTo(w * 0.80f, 0f, w, h * 0.14f, w, h * 0.50f)
            lineTo(w, h - r)
            quadraticBezierTo(w, h, w - r, h)
            lineTo(r, h)
            quadraticBezierTo(0f, h, 0f, h - r)
            close()
        }
        return androidx.compose.ui.graphics.Outline.Generic(p)
    }
}

/**
 * Filtros do Histórico / Mais tocadas: períodos prontos, mês (expansível, janeiro a dezembro) e ano
 * (do mais antigo ao mais recente do histórico). Mês e ano podem ser combinados (março de 2024) ou o
 * ano pode ficar sozinho (2023). Escolher só o mês usa o ano mais recente do histórico.
 */
@Composable
private fun StatsFilterBar(
    filter: MusicViewModel.StatsFilter,
    years: List<Int>,
    accent: Color,
    onChange: (MusicViewModel.StatsFilter) -> Unit
) {
    var monthsOpen by remember { mutableStateOf(false) }
    @Composable
    fun Pill(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
        Text(
            label,
            color = if (selected) Color.Black else Color.White.copy(0.8f),
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            modifier = modifier
                .clip(RoundedCornerShape(16.dp))
                .background(if (selected) accent else Color.White.copy(0.1f))
                .clickable { onClick() }
                .padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
    Column(Modifier.fillMaxWidth()) {
        StatsPeriodRow(
            selected = if (filter.isCustom) null else filter.period,
            accent = accent,
            onSelect = { onChange(MusicViewModel.StatsFilter(it)) }
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val monthSel = filter.month != null
            Row(
                Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (monthSel) accent else Color.White.copy(0.1f))
                    .clickable { monthsOpen = !monthsOpen }
                    .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    filter.month?.let { MONTH_NAMES_PT[it - 1] } ?: "Mês",
                    color = if (monthSel) Color.Black else Color.White.copy(0.8f),
                    fontSize = 12.sp,
                    fontWeight = if (monthSel) FontWeight.SemiBold else FontWeight.Normal
                )
                Icon(
                    if (monthsOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = if (monthSel) Color.Black else Color.White.copy(0.8f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(years.size) { i ->
                    val y = years[i]
                    val sel = filter.year == y
                    Pill(y.toString(), sel) {
                        // tocar no ano já escolhido desfaz o filtro; senão troca o ano mantendo o mês
                        onChange(
                            if (sel) MusicViewModel.StatsFilter()
                            else MusicViewModel.StatsFilter(year = y, month = filter.month)
                        )
                    }
                }
            }
        }
        AnimatedVisibility(visible = monthsOpen) {
            Column(
                Modifier.padding(top = 4.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (row in 0 until 3) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (col in 0 until 4) {
                            val m = row * 4 + col + 1
                            val sel = filter.month == m
                            Pill(MONTH_NAMES_PT[m - 1], sel, Modifier.weight(1f)) {
                                val y = filter.year ?: years.lastOrNull()
                                onChange(
                                    when {
                                        // tocar no mês escolhido tira o mês e deixa só o ano
                                        sel -> filter.year?.let { MusicViewModel.StatsFilter(year = it) }
                                            ?: MusicViewModel.StatsFilter()
                                        // só o mês: usa automaticamente o ano mais recente do histórico
                                        y != null -> MusicViewModel.StatsFilter(year = y, month = m)
                                        else -> filter
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsPeriodRow(
    selected: MusicViewModel.StatsPeriod?,
    accent: Color,
    onSelect: (MusicViewModel.StatsPeriod) -> Unit
) {
    val periods = listOf(
        MusicViewModel.StatsPeriod.ALL_TIME to "Tempo todo",
        MusicViewModel.StatsPeriod.THIS_WEEK to "Esta semana",
        MusicViewModel.StatsPeriod.LAST_WEEK to "Última semana",
        MusicViewModel.StatsPeriod.THIS_MONTH to "Este mês",
        MusicViewModel.StatsPeriod.LAST_MONTH to "Último mês",
        MusicViewModel.StatsPeriod.THIS_YEAR to "Este ano",
        MusicViewModel.StatsPeriod.LAST_YEAR to "Último ano"
    )
    androidx.compose.foundation.lazy.LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        items(periods.size) { i ->
            val (period, label) = periods[i]
            val sel = selected == period
            Text(
                label,
                color = if (sel) Color.Black else Color.White.copy(0.8f),
                fontSize = 12.sp,
                fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (sel) accent else Color.White.copy(0.1f))
                    .clickable { onSelect(period) }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }
    }
}
