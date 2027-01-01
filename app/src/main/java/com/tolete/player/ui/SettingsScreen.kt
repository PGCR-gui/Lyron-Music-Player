package com.tolete.player.ui

import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.draw.drawWithContent
import kotlin.math.roundToInt
import android.content.Intent
import android.content.Context
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tolete.player.data.LibrarySettings
import com.tolete.player.data.LyricsEmbedder
import com.tolete.player.data.SourceFolder
import com.tolete.player.ui.MusicViewModel
import com.tolete.player.ui.MusicViewModel.AppThemeId
import com.tolete.player.ui.MusicViewModel.ShuffleType
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class SettingsPage { NONE, MENU, LIBRARY, FOLDERS, ORGANIZE, APPEARANCE, LYRICS_VIEWER, LYRICS_EDITOR, ABOUT, FONT_CREDITS, CHANGELOG, LICENSES, PLAYER, BACKUP, VISUALIZER, ADVANCED, SCROBBLE, LYRICS_CONTRIBUTIONS }

internal data class SettingsEntry(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val onClick: () -> Unit
)

@androidx.annotation.Keep
@Composable
fun SettingsScreen(
    page: SettingsPage,
    folders: List<SourceFolder>,
    totalTracks: Int,
    isScanning: Boolean,
    scanCount: Int,
    themeId: AppThemeId,
    lyricsFontPath: String?,
    lyricsTranslationFontPath: String? = null,
    lyricsBackingFontPath: String? = null,
    uiFontPath: String?,
    librarySettings: LibrarySettings,
    appColors: AppColors,
    onNavigate: (SettingsPage) -> Unit,
    onBack: () -> Unit,
    onAddFolder: () -> Unit,
    onRemoveFolder: (String) -> Unit,
    onRefresh: () -> Unit,
    onThemeSelected: (AppThemeId) -> Unit,
    dynamicDefaultColor: Int = 0xFF009889.toInt(),
    onDynamicDefaultColorChange: (Int) -> Unit = {},
    dynamicFloatColors: List<Int> = emptyList(),
    onDynamicFloatColorsChange: (List<Int>) -> Unit = {},
    onPickFont: () -> Unit,
    onClearFont: () -> Unit,
    onPickUiFont: () -> Unit,
    onClearUiFont: () -> Unit,
    onSelectUiFont: (String?) -> Unit = {},
    onSelectLyricsFont: (String?) -> Unit = {},
    onPickTranslationFont: () -> Unit = {},
    onClearTranslationFont: () -> Unit = {},
    onSelectTranslationFont: (String?) -> Unit = {},
    onPickBackingFont: () -> Unit = {},
    onClearBackingFont: () -> Unit = {},
    onSelectBackingFont: (String?) -> Unit = {},
    onSplitArtistsChange: (Boolean) -> Unit,
    onArtistSeparatorsChange: (String) -> Unit,
    onArtistExceptionsChange: (String) -> Unit,
    onSplitGenresChange: (Boolean) -> Unit,
    onGenreSeparatorsChange: (String) -> Unit,
    onIgnoredFoldersChange: (String) -> Unit = {},
    onPickIgnoredFolder: () -> Unit = {},
    onMinDurationSecChange: (Int) -> Unit = {},
    blacklistedTracks: List<MusicViewModel.BlacklistedTrack> = emptyList(),
    onRestoreBlacklistedTrack: (MusicViewModel.BlacklistedTrack) -> Unit = {},
    onClearTrackBlacklist: () -> Unit = {},
    onFirstLetterOrderChange: (Boolean) -> Unit = {},
    onIgnoreArticlesChange: (Boolean) -> Unit = {},
    onIgnoredArticlesChange: (String) -> Unit = {},
    onArtistAlbumSortDefaultChange: (String) -> Unit = {},
    onArtistTrackSortDefaultChange: (String) -> Unit = {},
    onArtistAutoFetchModeChange: (String) -> Unit = {},
    lastFmUsername: String? = null,
    onLastFmUsernameChange: (String?) -> Unit = {},
    lastFmSyncMessage: String? = null,
    onSyncLastFm: () -> Unit = {},
    onClearPlaybackHistory: () -> Unit = {},
    onClearFavorites: () -> Unit = {},
    libraryRootPath: String? = null,
    onPickLibraryRoot: () -> Unit = {},
    onBulkRenameByTags: () -> Unit = {},
    onMoveToLibraryRoot: () -> Unit = {},
    organizeStatus: String? = null,
    allFilesMode: Boolean = false,
    onAllFilesModeChange: (Boolean) -> Unit = {},
    onRequestAllFilesPermission: () -> Unit = {},
    autoFetchLyrics: Boolean = false,
    onAutoFetchLyricsChange: (Boolean) -> Unit = {},
    autoLyricsSaveTarget: LyricsEmbedder.Target = LyricsEmbedder.Target.LRC_FILE,
    onAutoLyricsSaveTargetChange: (LyricsEmbedder.Target) -> Unit = {},
    preferNeteaseRomanization: Boolean = false,
    onPreferNeteaseRomanizationChange: (Boolean) -> Unit = {},
    lyricsPopupEnabled: Boolean = false,
    onLyricsPopupEnabledChange: (Boolean) -> Unit = {},
    searchStaggerMs: Int = 50,
    onSearchStaggerMsChange: (Int) -> Unit = {},
    lyricsTypeOrder: List<String> = listOf("WORD", "SYNCED", "PLAIN"),
    onMoveLyricsType: (Int, Int) -> Unit = { _, _ -> },
    lyricsSourceOrder: List<String> = listOf("LYRON_REPOSITORY", "LRC_RED", "LRCLIB", "QQ_MUSIC", "NETEASE", "KUGOU"),
    onMoveLyricsSource: (Int, Int) -> Unit = { _, _ -> },
    shuffleType: ShuffleType = ShuffleType.ABSOLUTE,
    onShuffleTypeChange: (ShuffleType) -> Unit = {},
    lyricsFontSize: Float = 22f,
    onLyricsFontSizeChange: (Float) -> Unit = {},
    lyricsPrimaryColor: Int = 0xFFFFFFFF.toInt(),
    onLyricsPrimaryColorChange: (Int) -> Unit = {},
    lyricsCoverDynamic: Boolean = false,
    onLyricsCoverDynamicChange: (Boolean) -> Unit = {},
    lyricsSecondaryColor: Int = 0x66FFFFFF.toInt(),
    onLyricsSecondaryColorChange: (Int) -> Unit = {},
    lyricsBorderColor: Int = 0xFF000000.toInt(),
    onLyricsBorderColorChange: (Int) -> Unit = {},
    lyricsBorderWidth: Float = 0f,
    onLyricsBorderWidthChange: (Float) -> Unit = {},
    lyricsBackingBorderColor: Int = lyricsBorderColor,
    onLyricsBackingBorderColorChange: (Int) -> Unit = {},
    lyricsBackingBorderWidth: Float = lyricsBorderWidth,
    onLyricsBackingBorderWidthChange: (Float) -> Unit = {},
    lyricsTranslationBorderColor: Int = lyricsBorderColor,
    onLyricsTranslationBorderColorChange: (Int) -> Unit = {},
    lyricsTranslationBorderWidth: Float = lyricsBorderWidth,
    onLyricsTranslationBorderWidthChange: (Float) -> Unit = {},
    lyricsTranslationColor: Int = 0xFFB0BEC5.toInt(),
    onLyricsTranslationColorChange: (Int) -> Unit = {},
    lyricsBackingColor: Int = 0xFFCE93D8.toInt(),
    onLyricsBackingColorChange: (Int) -> Unit = {},
    lyricsBackingSecondaryColor: Int = 0x99CE93D8.toInt(),
    onLyricsBackingSecondaryColorChange: (Int) -> Unit = {},
    onExportBackup: (MusicViewModel.BackupOptions) -> Unit = {},
    onImportBackup: (MusicViewModel.BackupOptions) -> Unit = {},
    splashEnabled: Boolean = true,
    onSplashEnabledChange: (Boolean) -> Unit = {},
    splashSoundEnabled: Boolean = true,
    onSplashSoundChange: (Boolean) -> Unit = {},
    floatingIconsEnabled: Boolean = true,
    onFloatingIconsChange: (Boolean) -> Unit = {},
    glassQuality: GlassQuality = GlassQuality.FULL,
    onGlassQualityChange: (GlassQuality) -> Unit = {},
    homeButtonFontPath: String? = null,
    onHomeButtonFontSelect: (String?) -> Unit = {},
    homeButtonColor: Int = 0xFFFFFFFF.toInt(),
    onHomeButtonColorChange: (Int) -> Unit = {},
    shareFontPath: String? = null,
    onShareFontSelect: (String?) -> Unit = {},
    shareTextColor: Int = 0xFFF5F5FA.toInt(),
    onShareTextColorChange: (Int) -> Unit = {},
    shareBgColor: Int = 0xFF121212.toInt(),
    onShareBgColorChange: (Int) -> Unit = {},
    shareBrandColor: Int = 0xFFFFFFFF.toInt(),
    onShareBrandColorChange: (Int) -> Unit = {},
    fadeMs: Int = 300,
    onFadeMsChange: (Int) -> Unit = {},
    crossfadeMs: Int = 0,
    onCrossfadeMsChange: (Int) -> Unit = {},
    seekBarStyle: SeekBarStyle = SeekBarStyle.Standard,
    onSeekBarStyleChange: (SeekBarStyle) -> Unit = {},
    seekBarWaveformTheme: WaveformTheme = WaveformTheme.BARS,
    onSeekBarWaveformThemeChange: (WaveformTheme) -> Unit = {},
    liveWaveformEnabled: Boolean = false,
    onLiveWaveformEnabledChange: (Boolean) -> Unit = {},
    liveWaveformFps: Int = 30,
    onLiveWaveformFpsChange: (Int) -> Unit = {},
    immersiveNowPlaying: Boolean = false,
    onImmersiveNowPlayingChange: (Boolean) -> Unit = {},
    audioOutput: MusicViewModel.AudioOutputBackend = MusicViewModel.AudioOutputBackend.DEFAULT,
    onAudioOutputChange: (MusicViewModel.AudioOutputBackend) -> Unit = {},
    bitPerfect: Boolean = false,
    onBitPerfectChange: (Boolean) -> Unit = {},
    playCountThreshold: Int = 70,
    onPlayCountThresholdChange: (Int) -> Unit = {},
    playCountMinutes: Int = 0,
    onPlayCountMinutesChange: (Int) -> Unit = {},
    milkPresetCount: Int = 0,
    milkIntervalSec: Int = 30,
    onPickMilkFiles: () -> Unit = {},
    onClearMilkPresets: () -> Unit = {},
    onMilkIntervalChange: (Int) -> Unit = {},
    milkSwitchMode: String = "TIME",
    onMilkSwitchModeChange: (String) -> Unit = {},
    milkPresetOrder: String = "RANDOM",
    onMilkPresetOrderChange: (String) -> Unit = {},
    milkFavoritesOnly: Boolean = false,
    onMilkFavoritesOnlyChange: (Boolean) -> Unit = {},
    onManageMilkPresets: () -> Unit = {},
    onOpenRecommendedPresets: () -> Unit = {},
    onPickDataFolder: () -> Unit = {},
    lyricsEmphasisFontPath: String? = null,
    onSelectLyricsEmphasisFont: (String?) -> Unit = {},
    menuVisualStyle: MenuVisualStyle = MenuVisualStyle.COLORFUL,
    onMenuVisualStyleChange: (MenuVisualStyle) -> Unit = {},
    photoThemePath: String? = null,
    onPickPhotoTheme: () -> Unit = {},
    onClearPhotoTheme: () -> Unit = {},
    photoThemeBlur: Float = 0.55f,
    onPhotoThemeBlurChange: (Float) -> Unit = {},
    dynamicAlbumBlur: Boolean = false,
    onDynamicAlbumBlurChange: (Boolean) -> Unit = {},
    alphabetScrollerStyle: MusicViewModel.AlphabetScrollerStyle = MusicViewModel.AlphabetScrollerStyle.GLASS,
    onAlphabetScrollerStyleChange: (MusicViewModel.AlphabetScrollerStyle) -> Unit = {},
    appSkin: MusicViewModel.AppSkin = MusicViewModel.AppSkin.CLASSIC,
    onAppSkinChange: (MusicViewModel.AppSkin) -> Unit = {},
    playMusicLight: Boolean = true,
    onPlayMusicLightChange: (Boolean) -> Unit = {},
    waveformTheme: WaveformTheme = WaveformTheme.BARS,
    onWaveformThemeChange: (WaveformTheme) -> Unit = {},
    nyxTLight: Boolean = true,
    onNyxTLightChange: (Boolean) -> Unit = {}
) {
    val title = when (page) {
        SettingsPage.LIBRARY -> "Biblioteca"
        SettingsPage.FOLDERS -> "Pastas de música"
        SettingsPage.ORGANIZE -> "Organizar biblioteca"
        SettingsPage.APPEARANCE -> "Aparência"
        SettingsPage.LYRICS_VIEWER -> "Visualizador de legendas"
        SettingsPage.LYRICS_EDITOR -> "Editor de letras"
        SettingsPage.ABOUT -> "Sobre"
        SettingsPage.FONT_CREDITS -> "Créditos das fontes"
        SettingsPage.CHANGELOG -> "Logs de atualização"
        SettingsPage.LICENSES -> "Licenças dos serviços"
        SettingsPage.PLAYER -> "Player"
        SettingsPage.BACKUP -> "Backup"
        SettingsPage.VISUALIZER -> "Visualizador (.milk)"
        SettingsPage.ADVANCED -> "Avançado"
        SettingsPage.LYRICS_CONTRIBUTIONS -> "Contribuições de letras"
        SettingsPage.SCROBBLE -> "Scrobbling (Last.fm)"
        else -> "Configurações"
    }

    val usesFlatSkinSettings = appSkin == MusicViewModel.AppSkin.PLAY_MUSIC ||
        appSkin == MusicViewModel.AppSkin.NEWTON_APPLE ||
        appSkin == MusicViewModel.AppSkin.NYXT ||
        appSkin == MusicViewModel.AppSkin.IPOD
    val pm = LocalPm.current
    // Fundo que os menus de vidro desta tela enxergam (a tela inicial fica pausada por baixo).
    val menuLayer = androidx.compose.ui.graphics.rememberGraphicsLayer()
    val menuCapture = remember(menuLayer) { MenuCapture(menuLayer) }
    androidx.compose.runtime.CompositionLocalProvider(LocalMenuCapture provides menuCapture) {
    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { menuCapture.origin = it.positionOnScreen() }
            .drawWithContent {
                if (menuCapture.active) {
                    menuCapture.layer.record { this@drawWithContent.drawContent() }
                    drawLayer(menuCapture.layer)
                } else drawContent()
            }
            .background(if (usesFlatSkinSettings) pm.bg else Color.Transparent)
    ) {
        // As skins Play Música, Maçã de Newton e NyxT usam superfícies planas com as próprias paletas.
        if (usesFlatSkinSettings) {
            Box(Modifier.fillMaxSize().background(pm.bg))
        } else {
            Box(Modifier.fillMaxSize()) {
                FloatingGradientBackground(appColors, Modifier.matchParentSize())
                if (floatingIconsEnabled) {
                    FloatingIconsBackground(kind = "settings")
                }
            }
        }
        Column(
            Modifier
                .fillMaxSize()
                .pointerBlock()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
            }
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val forward = targetState.ordinal >= initialState.ordinal
                if (forward) {
                    (slideInHorizontally(tween(280)) { it / 3 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(240)) { -it / 3 } + fadeOut(tween(180)))
                } else {
                    (slideInHorizontally(tween(280)) { -it / 3 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(240)) { it / 3 } + fadeOut(tween(180)))
                }
            },
            label = "settingsPage",
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { currentPage ->
        when (currentPage) {
            SettingsPage.LIBRARY -> LibraryPage(
                folders = folders,
                totalTracks = totalTracks,
                settings = librarySettings,
                allFilesMode = allFilesMode,
                onOpenFolders = { onNavigate(SettingsPage.ORGANIZE) },
                onSplitArtistsChange = onSplitArtistsChange,
                onArtistSeparatorsChange = onArtistSeparatorsChange,
                onArtistExceptionsChange = onArtistExceptionsChange,
                onSplitGenresChange = onSplitGenresChange,
                onGenreSeparatorsChange = onGenreSeparatorsChange,
                onIgnoredFoldersChange = onIgnoredFoldersChange,
                onPickIgnoredFolder = onPickIgnoredFolder,
                onMinDurationSecChange = onMinDurationSecChange,
                blacklistedTracks = blacklistedTracks,
                onRestoreBlacklistedTrack = onRestoreBlacklistedTrack,
                onClearTrackBlacklist = onClearTrackBlacklist,
                onFirstLetterOrderChange = onFirstLetterOrderChange,
                onIgnoreArticlesChange = onIgnoreArticlesChange,
                onIgnoredArticlesChange = onIgnoredArticlesChange,
                onArtistAlbumSortDefaultChange = onArtistAlbumSortDefaultChange,
                onArtistTrackSortDefaultChange = onArtistTrackSortDefaultChange,
                onArtistAutoFetchModeChange = onArtistAutoFetchModeChange,
                onAllFilesModeChange = onAllFilesModeChange,
                onRequestAllFilesPermission = onRequestAllFilesPermission,
                lastFmUsername = lastFmUsername,
                onLastFmUsernameChange = onLastFmUsernameChange,
                lastFmSyncMessage = lastFmSyncMessage,
                onSyncLastFm = onSyncLastFm,
                onClearPlaybackHistory = onClearPlaybackHistory,
                onClearFavorites = onClearFavorites
            )
            SettingsPage.PLAYER -> PlayerPage(
                autoFetchLyrics = autoFetchLyrics,
                onAutoFetchLyricsChange = onAutoFetchLyricsChange,
                autoLyricsSaveTarget = autoLyricsSaveTarget,
                onAutoLyricsSaveTargetChange = onAutoLyricsSaveTargetChange,
                preferNeteaseRomanization = preferNeteaseRomanization,
                onPreferNeteaseRomanizationChange = onPreferNeteaseRomanizationChange,
                lyricsPopupEnabled = lyricsPopupEnabled,
                onLyricsPopupEnabledChange = onLyricsPopupEnabledChange,
                searchStaggerMs = searchStaggerMs,
                onSearchStaggerMsChange = onSearchStaggerMsChange,
                lyricsTypeOrder = lyricsTypeOrder,
                onMoveLyricsType = onMoveLyricsType,
                lyricsSourceOrder = lyricsSourceOrder,
                onMoveLyricsSource = onMoveLyricsSource,
                shuffleType = shuffleType,
                onShuffleTypeChange = onShuffleTypeChange,
                fadeMs = fadeMs,
                onFadeMsChange = onFadeMsChange,
                crossfadeMs = crossfadeMs,
                onCrossfadeMsChange = onCrossfadeMsChange,
                playCountThreshold = playCountThreshold,
                onPlayCountThresholdChange = onPlayCountThresholdChange,
                playCountMinutes = playCountMinutes,
                onPlayCountMinutesChange = onPlayCountMinutesChange,
                seekBarStyle = seekBarStyle,
                onSeekBarStyleChange = onSeekBarStyleChange,
                seekBarWaveformTheme = seekBarWaveformTheme,
                onSeekBarWaveformThemeChange = onSeekBarWaveformThemeChange,
                liveWaveformEnabled = liveWaveformEnabled,
                onLiveWaveformEnabledChange = onLiveWaveformEnabledChange,
                liveWaveformFps = liveWaveformFps,
                onLiveWaveformFpsChange = onLiveWaveformFpsChange,
                immersiveNowPlaying = immersiveNowPlaying,
                onImmersiveNowPlayingChange = onImmersiveNowPlayingChange,
                audioOutput = audioOutput,
                onAudioOutputChange = onAudioOutputChange,
                bitPerfect = bitPerfect,
                onBitPerfectChange = onBitPerfectChange
            )
            SettingsPage.ORGANIZE -> OrganizeLibraryPage(
                libraryRootPath = libraryRootPath,
                onPickLibraryRoot = onPickLibraryRoot,
                onBulkRenameByTags = onBulkRenameByTags,
                onMoveToLibraryRoot = onMoveToLibraryRoot,
                organizeStatus = organizeStatus
            )
            SettingsPage.FOLDERS -> FoldersPage(
                folders, totalTracks, isScanning, scanCount, onAddFolder, onRemoveFolder, onRefresh
            )
            SettingsPage.APPEARANCE -> AppearancePage(
                themeId = themeId,
                uiFontPath = uiFontPath,
                onThemeSelected = onThemeSelected,
                dynamicDefaultColor = dynamicDefaultColor,
                onDynamicDefaultColorChange = onDynamicDefaultColorChange,
                dynamicFloatColors = dynamicFloatColors,
                onDynamicFloatColorsChange = onDynamicFloatColorsChange,
                onPickUiFont = onPickUiFont,
                onClearUiFont = onClearUiFont,
                onSelectUiFont = onSelectUiFont,
                onOpenLyricsViewer = { onNavigate(SettingsPage.LYRICS_VIEWER) },
                splashEnabled = splashEnabled,
                onSplashEnabledChange = onSplashEnabledChange,
                splashSoundEnabled = splashSoundEnabled,
                onSplashSoundChange = onSplashSoundChange,
                floatingIconsEnabled = floatingIconsEnabled,
                onFloatingIconsChange = onFloatingIconsChange,
                homeButtonFontPath = homeButtonFontPath,
                onHomeButtonFontSelect = onHomeButtonFontSelect,
                onPickHomeButtonFont = onPickUiFont,
                homeButtonColor = homeButtonColor,
                onHomeButtonColorChange = onHomeButtonColorChange,
                shareFontPath = shareFontPath,
                onShareFontSelect = onShareFontSelect,
                onPickShareFont = onPickUiFont,
                shareTextColor = shareTextColor,
                onShareTextColorChange = onShareTextColorChange,
                shareBgColor = shareBgColor,
                onShareBgColorChange = onShareBgColorChange,
                shareBrandColor = shareBrandColor,
                onShareBrandColorChange = onShareBrandColorChange,
                menuVisualStyle = menuVisualStyle,
                onMenuVisualStyleChange = onMenuVisualStyleChange,
                photoThemePath = photoThemePath,
                onPickPhotoTheme = onPickPhotoTheme,
                onClearPhotoTheme = onClearPhotoTheme,
                photoThemeBlur = photoThemeBlur,
                onPhotoThemeBlurChange = onPhotoThemeBlurChange,
                dynamicAlbumBlur = dynamicAlbumBlur,
                onDynamicAlbumBlurChange = onDynamicAlbumBlurChange,
                alphabetScrollerStyle = alphabetScrollerStyle,
                onAlphabetScrollerStyleChange = onAlphabetScrollerStyleChange,
                appSkin = appSkin,
                onAppSkinChange = onAppSkinChange,
                playMusicLight = playMusicLight,
                onPlayMusicLightChange = onPlayMusicLightChange,
                nyxTLight = nyxTLight,
                onNyxTLightChange = onNyxTLightChange,
                waveformTheme = waveformTheme,
                onWaveformThemeChange = onWaveformThemeChange
            )
            SettingsPage.LYRICS_EDITOR -> LyricsEditorSettingsPage(appColors = appColors)
            SettingsPage.LYRICS_VIEWER -> LyricsViewerPage(
                lyricsFontPath = lyricsFontPath,
                lyricsTranslationFontPath = lyricsTranslationFontPath,
                lyricsBackingFontPath = lyricsBackingFontPath,
                lyricsEmphasisFontPath = lyricsEmphasisFontPath,
                lyricsFontSize = lyricsFontSize,
                lyricsPrimaryColor = lyricsPrimaryColor,
                lyricsSecondaryColor = lyricsSecondaryColor,
                lyricsBorderColor = lyricsBorderColor,
                lyricsBorderWidth = lyricsBorderWidth,
                lyricsBackingBorderColor = lyricsBackingBorderColor,
                lyricsBackingBorderWidth = lyricsBackingBorderWidth,
                lyricsTranslationBorderColor = lyricsTranslationBorderColor,
                lyricsTranslationBorderWidth = lyricsTranslationBorderWidth,
                lyricsTranslationColor = lyricsTranslationColor,
                lyricsBackingColor = lyricsBackingColor,
                lyricsBackingSecondaryColor = lyricsBackingSecondaryColor,
                onPickFont = onPickFont,
                onClearFont = onClearFont,
                onSelectFont = onSelectLyricsFont,
                onPickTranslationFont = onPickTranslationFont,
                onClearTranslationFont = onClearTranslationFont,
                onSelectTranslationFont = onSelectTranslationFont,
                onPickBackingFont = onPickBackingFont,
                onClearBackingFont = onClearBackingFont,
                onSelectBackingFont = onSelectBackingFont,
                onSelectLyricsEmphasisFont = onSelectLyricsEmphasisFont,
                onFontSizeChange = onLyricsFontSizeChange,
                onPrimaryColorChange = onLyricsPrimaryColorChange,
                lyricsCoverDynamic = lyricsCoverDynamic,
                onLyricsCoverDynamicChange = onLyricsCoverDynamicChange,
                onSecondaryColorChange = onLyricsSecondaryColorChange,
                onBorderColorChange = onLyricsBorderColorChange,
                onBorderWidthChange = onLyricsBorderWidthChange,
                onBackingBorderColorChange = onLyricsBackingBorderColorChange,
                onBackingBorderWidthChange = onLyricsBackingBorderWidthChange,
                onTranslationBorderColorChange = onLyricsTranslationBorderColorChange,
                onTranslationBorderWidthChange = onLyricsTranslationBorderWidthChange,
                onTranslationColorChange = onLyricsTranslationColorChange,
                onBackingColorChange = onLyricsBackingColorChange,
                onBackingSecondaryColorChange = onLyricsBackingSecondaryColorChange
            )
            SettingsPage.VISUALIZER -> VisualizerPage(
                presetCount = milkPresetCount,
                intervalSec = milkIntervalSec,
                onPickFiles = onPickMilkFiles,
                onClear = onClearMilkPresets,
                onIntervalChange = onMilkIntervalChange,
                switchMode = milkSwitchMode,
                onSwitchModeChange = onMilkSwitchModeChange,
                presetOrder = milkPresetOrder,
                onPresetOrderChange = onMilkPresetOrderChange,
                favoritesOnly = milkFavoritesOnly,
                onFavoritesOnlyChange = onMilkFavoritesOnlyChange,
                onManagePresets = onManageMilkPresets,
                onOpenRecommendedPresets = onOpenRecommendedPresets
            )
            SettingsPage.BACKUP -> BackupPage(
                onExport = onExportBackup,
                onImport = onImportBackup
            )
            SettingsPage.ADVANCED -> AdvancedPage(
                onPickCustomFolder = onPickDataFolder,
                glassQuality = glassQuality,
                onGlassQualityChange = onGlassQualityChange
            )
            SettingsPage.LYRICS_CONTRIBUTIONS -> LyricsContributionsPage(appColors)
            SettingsPage.SCROBBLE -> ScrobblePage()
            SettingsPage.ABOUT -> AboutPage(
                onOpenChangelog = { onNavigate(SettingsPage.CHANGELOG) },
                onOpenLicenses = { onNavigate(SettingsPage.LICENSES) },
                onOpenFontCredits = { onNavigate(SettingsPage.FONT_CREDITS) }
            )
            SettingsPage.FONT_CREDITS -> FontCreditsPage()
            SettingsPage.CHANGELOG -> ChangelogPage()
            SettingsPage.LICENSES -> LicensesPage()
            else -> {
                val settingsCtx = LocalContext.current
                val entries = listOf(
                    SettingsEntry(
                        Icons.Rounded.LibraryMusic,
                        "Biblioteca",
                        "Pastas, acesso amplo e tags"
                    ) { onNavigate(SettingsPage.LIBRARY) },
                    SettingsEntry(
                        Icons.Rounded.PlayArrow,
                        "Player",
                        "Letras automáticas, seekbar, Letras Pop-Up"
                    ) { onNavigate(SettingsPage.PLAYER) },
                    SettingsEntry(
                        Icons.Rounded.Sync,
                        "Scrobbling (Last.fm)",
                        "Entrar na conta e enviar o que você ouve"
                    ) { onNavigate(SettingsPage.SCROBBLE) },
                    SettingsEntry(
                        Icons.Rounded.GraphicEq,
                        "Visualizador",
                        if (milkPresetCount > 0) "$milkPresetCount presets .milk" else "Importe presets .milk"
                    ) { onNavigate(SettingsPage.VISUALIZER) },
                    SettingsEntry(
                        Icons.Rounded.Palette,
                        "Aparência",
                        themeLabel(themeId)
                    ) { onNavigate(SettingsPage.APPEARANCE) },
                    SettingsEntry(
                        Icons.Rounded.Description,
                        "Editor de letras",
                        "Sincronização, tags e personalização da tela de edição"
                    ) { onNavigate(SettingsPage.LYRICS_EDITOR) },
                    SettingsEntry(
                        Icons.Rounded.Folder,
                        "Backup",
                        "Exportar ou importar dados"
                    ) { onNavigate(SettingsPage.BACKUP) },
                    SettingsEntry(
                        Icons.Rounded.Share,
                        "Contribuições de letras",
                        "Reenviar arquivos LRC e instruções para o index.json do GitHub"
                    ) { onNavigate(SettingsPage.LYRICS_CONTRIBUTIONS) },
                    SettingsEntry(
                        Icons.Rounded.Settings,
                        "Avançado",
                        "Pasta de dados, qualidade dos efeitos e gerenciador de espaço"
                    ) { onNavigate(SettingsPage.ADVANCED) },
                    SettingsEntry(
                        Icons.Rounded.Info,
                        "Sobre",
                        "Créditos e informações"
                    ) { onNavigate(SettingsPage.ABOUT) },
                    SettingsEntry(
                        Icons.Rounded.Description,
                        "Reportar bugs e sugerir melhorias",
                        "Abre o formulário de feedback"
                    ) {
                        try {
                            settingsCtx.startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://forms.gle/FTCnrL7DhofQwEV26")
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (_: Exception) {}
                    }
                )
                LazyColumn {
                    items(entries) { e -> EntryRow(e) }
                }
            }
        }
        } // AnimatedContent
        } // Column
    }
    } // outer Box
}


@Composable
internal fun EntryRow(e: SettingsEntry) {
    val iconSurface = settingsSelectedSurfaceColor(0.10f)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = e.onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconSurface),
            contentAlignment = Alignment.Center
        ) {
            Icon(e.icon, contentDescription = null, tint = settingsTextColor())
        }
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(e.title, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(e.subtitle, fontSize = 13.sp, color = settingsMutedColor(0.55f))
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = settingsMutedColor(0.4f)
        )
    }
}


@Composable
private fun AdvancedPage(
    onPickCustomFolder: () -> Unit,
    glassQuality: GlassQuality,
    onGlassQualityChange: (GlassQuality) -> Unit
) {
    val context = LocalContext.current
    var mode by remember {
        mutableStateOf(com.tolete.player.data.LyronStorage.getMode())
    }
    val customPath = com.tolete.player.data.LyronStorage.getCustomRootPath()

    fun applyMode(m: com.tolete.player.data.LyronStorage.Mode, path: String? = null) {
        com.tolete.player.data.LyronStorage.setMode(context, m, path)
        mode = m
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            "Pasta de dados",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = settingsTextColor(),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            "Escolha onde o app salva playlists, favoritos, histórico, fotos de artistas e infos.",
            fontSize = 13.sp,
            color = settingsTextColor(0.6f),
            modifier = Modifier.padding(bottom = 16.dp)
        )

        DataFolderOption(
            selected = mode == com.tolete.player.data.LyronStorage.Mode.DEFAULT,
            title = "Padrão",
            subtitle = "emulated/0/Lyron",
            onClick = { applyMode(com.tolete.player.data.LyronStorage.Mode.DEFAULT) }
        )
        DataFolderOption(
            selected = mode == com.tolete.player.data.LyronStorage.Mode.INTERNAL,
            title = "Interno",
            subtitle = "Salva internamente no app. Trechos de letra exportados continuam sendo salvos em Lyron/Lyrics Cards e vídeos em Lyron/Lyrics Videos; Cards de retrospectivas e do Last.fm também continuam em suas próprias pastas.",
            onClick = { applyMode(com.tolete.player.data.LyronStorage.Mode.INTERNAL) }
        )
        DataFolderOption(
            selected = mode == com.tolete.player.data.LyronStorage.Mode.CUSTOM,
            title = "Personalizado",
            subtitle = customPath ?: "Toque para escolher uma pasta",
            onClick = {
                onPickCustomFolder()
            }
        )

        Spacer(Modifier.height(24.dp))
        Text(
            "Ao mudar a pasta, dados existentes na pasta anterior não são movidos automaticamente. Use Backup se precisar transferir.",
            fontSize = 12.sp,
            color = settingsTextColor(0.45f)
        )

        Spacer(Modifier.height(28.dp))
        Text(
            "Contribuição de letras",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = settingsTextColor(),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            "Este nome será usado em sync_by no trecho de index.json. Se deixar vazio, o Lyron perguntará antes de gerar os arquivos para compartilhar.",
            fontSize = 13.sp,
            color = settingsTextColor(0.6f),
            modifier = Modifier.padding(bottom = 12.dp)
        )
        val prefs = remember(context) {
            context.getSharedPreferences("tolete", Context.MODE_PRIVATE)
        }
        var lyricsSyncBy by remember {
            mutableStateOf(
                prefs.getString(LyricsContributionShareHelper.SYNC_BY_PREFERENCE_KEY, "").orEmpty()
            )
        }
        OutlinedTextField(
            value = lyricsSyncBy,
            onValueChange = { value ->
                lyricsSyncBy = value
                prefs.edit().putString(LyricsContributionShareHelper.SYNC_BY_PREFERENCE_KEY, value).apply()
            },
            label = { Text("Nome para sync_by") },
            placeholder = { Text("Usuário do GitHub") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(32.dp))
        Text(
            "Efeitos de vidro",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = settingsTextColor(),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            "As barras e o mini player usam vidro; os menus também usam esses efeitos quando o estilo Vidro está selecionado. Os efeitos mais pesados gastam GPU e bateria; reduza se o app travar ou esquentar.",
            fontSize = 13.sp,
            color = settingsTextColor(0.6f),
            modifier = Modifier.padding(bottom = 16.dp)
        )
        DataFolderOption(
            selected = glassQuality == GlassQuality.FULL,
            title = "Completo",
            subtitle = "Lente com distorção, desfoque e brilho. A distorção só funciona no Android 13+.",
            onClick = { onGlassQualityChange(GlassQuality.FULL) }
        )
        DataFolderOption(
            selected = glassQuality == GlassQuality.NO_DISTORTION,
            title = "Sem distorção",
            subtitle = "Mantém o desfoque do fundo, sem o efeito de lente.",
            onClick = { onGlassQualityChange(GlassQuality.NO_DISTORTION) }
        )
        DataFolderOption(
            selected = glassQuality == GlassQuality.LIGHT,
            title = "Leve",
            subtitle = "Sem desfoque nem distorção: fundo translúcido simples. O mais leve para o aparelho.",
            onClick = { onGlassQualityChange(GlassQuality.LIGHT) }
        )

        Spacer(Modifier.height(32.dp))
        Text(
            "Armazenamento",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = settingsTextColor(),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            "Veja quanto espaço o app usa e limpe o cache, cada item separadamente ou todos os dados.",
            fontSize = 13.sp,
            color = settingsTextColor(0.6f),
            modifier = Modifier.padding(bottom = 16.dp)
        )
        val usedBytes by produceState<Long?>(initialValue = null) {
            value = withContext(Dispatchers.IO) {
                try { com.tolete.player.data.StorageManager.computeUsage(context).totalBytes } catch (_: Exception) { null }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(settingsSurfaceColor(0.05f))
                .clickable {
                    context.startActivity(Intent(context, com.tolete.player.ManageSpaceActivity::class.java))
                }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Storage, contentDescription = null, tint = settingsTextColor(0.85f))
            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                Text("Gerenciar espaço", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = settingsTextColor())
                Text(
                    usedBytes?.let { "Dados do app: " + com.tolete.player.data.StorageManager.formatSize(context, it) }
                        ?: "Dados do app, cache e limpeza",
                    fontSize = 12.sp,
                    color = settingsTextColor(0.55f)
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = settingsTextColor(0.4f)
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun LyricsEditorSettingsPage(appColors: AppColors) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("tolete", Context.MODE_PRIVATE)
    }
    // Quanto o editor "adianta" a marcação: o valor é SUBTRAÍDO da posição do player ao sincronizar
    // (compensa o tempo de reação). De 0 a 300 ms, de 5 em 5. Chave nova: a antiga era um valor
    // com sinal e outra semântica, então não é reaproveitada.
    var syncLeadMs by remember {
        mutableStateOf(prefs.getLong("lyrics_editor_sync_lead_ms", 0L).coerceIn(0L, 300L).toInt())
    }
    var simpleShowTimestamps by remember {
        mutableStateOf(prefs.getBoolean("lyrics_editor_simple_show_timestamps", false))
    }
    var simpleShowEffects by remember {
        mutableStateOf(prefs.getBoolean("lyrics_editor_simple_show_effects", true))
    }
    var showWordFxChips by remember {
        mutableStateOf(prefs.getBoolean("lyrics_editor_show_word_fx_chips", true))
    }
    var autoScrollSync by remember {
        mutableStateOf(prefs.getBoolean("lyrics_editor_auto_scroll_sync", true))
    }
    var keepScreenOn by remember {
        mutableStateOf(prefs.getBoolean("lyrics_editor_keep_screen_on", true))
    }
    var previewHoldMs by remember {
        mutableStateOf(prefs.getLong("lyrics_editor_fx_preview_ms", 5000L).toString())
    }
    var dimInactiveWords by remember {
        mutableStateOf(prefs.getBoolean("lyrics_editor_dim_inactive_words", true))
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            "Sincronização",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = settingsTextColor(),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            "Adiantamento do relógio",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = settingsTextColor(),
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            "Ao tocar no relógio para sincronizar, o app marca o tempo um pouco ANTES da posição do player, " +
                "compensando o tempo de reação. Ex.: com 100 ms, sincronizar em 0:25.643 salva 0:25.543.",
            fontSize = 12.sp,
            color = settingsTextColor(0.55f),
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Text(
            if (syncLeadMs == 0) "Desligado (0 ms)" else "$syncLeadMs ms",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = settingsTextColor()
        )
        GlassSlider(
            value = syncLeadMs.toFloat(),
            onValueChange = { v ->
                val snapped = ((v / 5f).roundToInt() * 5).coerceIn(0, 300)
                if (snapped != syncLeadMs) {
                    syncLeadMs = snapped
                    prefs.edit().putLong("lyrics_editor_sync_lead_ms", snapped.toLong()).apply()
                }
            },
            valueRange = 0f..300f,
            steps = 59
        )

        Spacer(Modifier.height(22.dp))
        Text(
            "Aba Simples (tags)",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = settingsTextColor(),
            modifier = Modifier.padding(bottom = 10.dp)
        )
        EditorToggleRow(
            title = "Timestamps na aba Simples",
            subtitle = "Mostra [mm:ss.xx] e <mm:ss.xx> no texto.",
            checked = simpleShowTimestamps,
            onChange = {
                simpleShowTimestamps = it
                prefs.edit().putBoolean("lyrics_editor_simple_show_timestamps", it).apply()
            }
        )
        EditorToggleRow(
            title = "Códigos de efeito na aba Simples",
            subtitle = "Inclui {des}, {ble}, {bur}, {fwk} etc. no texto.",
            checked = simpleShowEffects,
            onChange = {
                simpleShowEffects = it
                prefs.edit().putBoolean("lyrics_editor_simple_show_effects", it).apply()
            }
        )

        Spacer(Modifier.height(14.dp))
        Text(
            "Tela de edição",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = settingsTextColor(),
            modifier = Modifier.padding(bottom = 10.dp)
        )
        EditorToggleRow(
            title = "Chips de efeito nas palavras",
            subtitle = "Mostra o botão FX em cada palavra no modo Palavras.",
            checked = showWordFxChips,
            onChange = {
                showWordFxChips = it
                prefs.edit().putBoolean("lyrics_editor_show_word_fx_chips", it).apply()
            }
        )
        EditorToggleRow(
            title = "Rolar ao sincronizar",
            subtitle = "Ao marcar tempo, a lista sobe se o item estiver perto do fim da tela.",
            checked = autoScrollSync,
            onChange = {
                autoScrollSync = it
                prefs.edit().putBoolean("lyrics_editor_auto_scroll_sync", it).apply()
            }
        )
        EditorToggleRow(
            title = "Manter tela ligada",
            subtitle = "Evita que a tela apague enquanto o editor está aberto.",
            checked = keepScreenOn,
            onChange = {
                keepScreenOn = it
                prefs.edit().putBoolean("lyrics_editor_keep_screen_on", it).apply()
            }
        )
        EditorToggleRow(
            title = "Escurecer palavras inativas",
            subtitle = "No modo Palavras, palavras ainda sem tempo ficam mais discretas.",
            checked = dimInactiveWords,
            onChange = {
                dimInactiveWords = it
                prefs.edit().putBoolean("lyrics_editor_dim_inactive_words", it).apply()
            }
        )

        Spacer(Modifier.height(8.dp))
        Text(
            "Duração do preview de efeito (ms)",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = settingsTextColor(),
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            "Tempo do preview em tela cheia ao segurar um efeito (padrão 5000).",
            fontSize = 12.sp,
            color = settingsTextColor(0.55f),
            modifier = Modifier.padding(bottom = 10.dp)
        )
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BasicTextField(
                value = previewHoldMs,
                onValueChange = { v ->
                    if (v.isEmpty() || v.toLongOrNull() != null) {
                        previewHoldMs = v
                        v.toLongOrNull()?.coerceIn(1000L, 15_000L)?.let {
                            prefs.edit().putLong("lyrics_editor_fx_preview_ms", it).apply()
                        }
                    }
                },
                modifier = Modifier
                    .width(100.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(settingsSurfaceColor(0.10f))
                    .border(1.dp, settingsDividerColor(0.22f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                textStyle = androidx.compose.ui.text.TextStyle(color = settingsTextColor(), fontSize = 15.sp),
                singleLine = true,
                cursorBrush = SolidColor(settingsAccentColor())
            )
            Text("ms", color = settingsTextColor(0.5f), fontSize = 13.sp)
        }

        Spacer(Modifier.height(22.dp))
        Text(
            "Marcadores úteis",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = settingsTextColor(),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            "Palavra: {ble} sangrar · {bur} queimar · {alt} alternar esticar · {fal} queda · {asc} ascensão · {div} ascensão divina · {crc} quebrar · {bug} glitch · {wat} água · {glo} {pop} {des}…\n" +
                "Linha (tela cheia): {fwk} fogos · {fir} fogo · {trl} rastros · {spk} faíscas · {rai} chuva · {sno} neve · {pet} pétalas · {brk} tela quebrada · {glc} glitch · {bkg} tela quebrada + glitch · {dnd} dentes-de-leão · {ceu} celestial · {mix} aleatório\n" +
                "Tipo: {tr} tradução · {bg} backing",
            fontSize = 12.sp,
            color = settingsTextColor(0.6f),
            modifier = Modifier.padding(bottom = 24.dp)
        )
        // appColors reserved for future accent-tinted rows
        @Suppress("UNUSED_VARIABLE")
        val _accent = appColors.accent
    }
}

@Composable
private fun EditorToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(settingsSurfaceColor(0.05f))
            .clickable { onChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = settingsTextColor())
            Text(subtitle, fontSize = 12.sp, color = settingsTextColor(0.55f))
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun DataFolderOption(
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) settingsSelectedSurfaceColor(0.12f) else settingsSurfaceColor(0.05f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (selected) settingsAccentColor(Color(0xFF7C5CFF)) else settingsSurfaceColor(0.2f)),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(settingsSurfaceColor(1f))
                )
            }
        }
        Column(Modifier.padding(start = 14.dp).weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = settingsTextColor())
            Text(subtitle, fontSize = 12.sp, color = settingsTextColor(0.55f))
        }
    }
    Spacer(Modifier.height(8.dp))
}
