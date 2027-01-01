package com.tolete.player

import android.os.Bundle
import android.widget.Toast
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tolete.player.data.LyronStorage
import com.tolete.player.data.StorageManager
import com.tolete.player.ui.FloatingIconsBackground
import com.tolete.player.ui.FileManagerScreen
import com.tolete.player.ui.MusicViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * Gerenciar espaço — categorias detalhadas (como no app completo) + ícones flutuantes managespace.
 */
class ManageSpaceActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                val vm: MusicViewModel = viewModel()
                val floating by vm.floatingIconsEnabled.collectAsState()
                ManageSpaceScreen(
                    floating = floating,
                    onBack = { finish() },
                    onAfterClearLibrary = {
                        try { vm.refreshLibrary() } catch (_: Exception) { }
                    }
                )
            }
        }
    }
}

private enum class SpaceCategory {
    CACHE, LIBRARY, ANIMATED_COVERS, PLAYLISTS, FONTS_VIZ, SETTINGS, EXPORTED_LYRICS, RETROSPECTIVES
}

private data class CategoryStat(
    val category: SpaceCategory,
    val title: String,
    val description: String,
    val bytes: Long
)

private data class SpaceBreakdown(
    val totalBytes: Long = 0L,
    val items: List<CategoryStat> = emptyList()
)

private data class SpaceBrowseSpec(val rootPath: String, val allowedPaths: List<String>)

@Composable
private fun ManageSpaceScreen(
    floating: Boolean,
    onBack: () -> Unit,
    onAfterClearLibrary: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var breakdown by remember { mutableStateOf(SpaceBreakdown()) }
    var refreshing by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<SpaceCategory?>(null) }
    var confirmAll by remember { mutableStateOf(false) }
    var browse by remember { mutableStateOf<Pair<SpaceCategory, SpaceBrowseSpec>?>(null) }
    var chooseCacheLocation by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch {
            refreshing = true
            breakdown = withContext(Dispatchers.IO) { computeBreakdown(context) }
            refreshing = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

    fun clearCategory(cat: SpaceCategory) {
        busy = true
        scope.launch {
            withContext(Dispatchers.IO) { performClear(context, cat) }
            if (cat == SpaceCategory.LIBRARY) onAfterClearLibrary()
            Toast.makeText(context, "Limpeza concluída", Toast.LENGTH_SHORT).show()
            busy = false
            refresh()
        }
    }

    fun clearAll() {
        busy = true
        scope.launch {
            withContext(Dispatchers.IO) {
                SpaceCategory.entries
                    .filter { it != SpaceCategory.EXPORTED_LYRICS && it != SpaceCategory.RETROSPECTIVES && it != SpaceCategory.ANIMATED_COVERS }
                    .forEach { performClear(context, it) }
            }
            onAfterClearLibrary()
            Toast.makeText(context, "Dados do app limpos", Toast.LENGTH_SHORT).show()
            busy = false
            refresh()
        }
    }

    fun openCacheLocation(path: File) {
        chooseCacheLocation = false
        browse = SpaceCategory.CACHE to SpaceBrowseSpec(path.absolutePath, listOf(path.absolutePath))
    }

    val cacheBytes = breakdown.items.firstOrNull { it.category == SpaceCategory.CACHE }?.bytes ?: 0L

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF0E0E14))
    ) {
        if (floating) {
            FloatingIconsBackground(kind = "managespace")
        }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.40f)))

        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Voltar",
                        tint = Color.White
                    )
                }
                Text(
                    "Gerenciar espaço",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                "Dados do app",
                color = Color.White.copy(0.5f),
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                if (refreshing) "Calculando..." else formatBytes(breakdown.totalBytes),
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
            )
            Text(
                "Abra uma categoria para examinar os arquivos; use a lixeira para limpar a categoria inteira.",
                color = Color.White.copy(0.45f),
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            breakdown.items.forEach { item ->
                CategoryRow(
                    title = item.title,
                    description = item.description,
                    sizeLabel = if (refreshing) "…" else formatBytes(item.bytes),
                    enabled = !busy && !refreshing,
                    onBrowse = {
                        if (item.category == SpaceCategory.CACHE && context.externalCacheDir != null) {
                            chooseCacheLocation = true
                        } else {
                            browse = item.category to spaceBrowseSpec(context, item.category)
                        }
                    },
                    onDelete = { confirm = item.category }
                )
                Spacer(Modifier.height(8.dp))
            }

            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { confirm = SpaceCategory.CACHE },
                enabled = !busy && !refreshing,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(50)
            ) {
                Text("Limpar cache (${formatBytes(cacheBytes)})")
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { confirmAll = true },
                enabled = !busy && !refreshing,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE53935),
                    contentColor = Color.White
                )
            ) {
                Text("Limpar todos os dados", fontWeight = FontWeight.SemiBold)
            }
            Text(
                "Suas músicas nunca são apagadas. \"Limpar todos os dados\" também preserva as imagens e vídeos de letras exportados; para removê-los, toque em \"Letras exportadas\".",
                color = Color.White.copy(0.45f),
                fontSize = 12.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(top = 10.dp, bottom = 28.dp)
            )
        }
    }

    // O navegador de arquivos é composto POR CIMA da própria tela (não mais num Dialog): numa janela de
    // diálogo os insets de barra de navegação/status não chegam ao Compose e a barra de ações (copiar,
    // mover, renomear, excluir...) ficava abaixo da tela. Aqui valem os mesmos insets do gerenciador normal.
    browse?.let { (category, spec) ->
        BackHandler { browse = null; refresh() }
        Box(Modifier.fillMaxSize().background(Color(0xFF0E0E14))) {
            FileManagerScreen(
                initialPath = spec.rootPath,
                browseRootPath = spec.rootPath,
                allowedPaths = spec.allowedPaths,
                floatingIconsEnabled = floating,
                onClose = { browse = null; refresh() },
                onTracksMayHaveChanged = {
                    if (category == SpaceCategory.LIBRARY) onAfterClearLibrary()
                    refresh()
                }
            )
        }
    }

    if (chooseCacheLocation) {
        AlertDialog(
            onDismissRequest = { chooseCacheLocation = false },
            title = { Text("Examinar cache") },
            text = {
                Column {
                    TextButton(onClick = { openCacheLocation(context.cacheDir) }) { Text("Cache interno") }
                    context.externalCacheDir?.let { dir ->
                        TextButton(onClick = { openCacheLocation(dir) }) { Text("Cache externo") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { chooseCacheLocation = false }) { Text("Cancelar") } }
        )
    }

    confirm?.let { cat ->
        val title = breakdown.items.firstOrNull { it.category == cat }?.title ?: "item"
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Limpar $title?") },
            text = {
                Text(
                    when (cat) {
                        SpaceCategory.LIBRARY -> "Remove a lista de músicas e capas em cache do app. As faixas no armazenamento não são apagadas; a biblioteca será reescaneada."
                        SpaceCategory.EXPORTED_LYRICS -> "Apaga imagens e vídeos de letras que você gerou."
                        SpaceCategory.RETROSPECTIVES -> "Apaga a pasta de retrospectivas (cartões, fotos e vídeos gerados)."
                        SpaceCategory.ANIMATED_COVERS -> "Apaga os arquivos da pasta Lyron/Animated Covers (MP4, WebM, GIF)."
                        SpaceCategory.SETTINGS -> "Remove preferências salvas (tema, equalizador, Last.fm local, etc.)."
                        else -> "Esta ação não pode ser desfeita."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    clearCategory(cat)
                }) { Text("Limpar", color = Color(0xFFE53935)) }
            },
            dismissButton = {
                TextButton(onClick = { confirm = null }) { Text("Cancelar") }
            }
        )
    }

    if (confirmAll) {
        AlertDialog(
            onDismissRequest = { confirmAll = false },
            title = { Text("Limpar todos os dados?") },
            text = {
                Text(
                    "Cache, biblioteca em cache, playlists/histórico, fontes/presets e configurações serão apagados. " +
                        "Músicas no armazenamento, letras exportadas, retrospectivas e capas animadas são preservadas."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmAll = false
                    clearAll()
                }) { Text("Limpar tudo", color = Color(0xFFE53935)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmAll = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun CategoryRow(
    title: String,
    description: String,
    sizeLabel: String,
    enabled: Boolean,
    onBrowse: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(0.07f))
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(
                description,
                color = Color.White.copy(0.45f),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Text(
            sizeLabel,
            color = Color.White.copy(0.85f),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(end = 8.dp)
        )
        IconButton(enabled = enabled, onClick = onBrowse) {
            Icon(Icons.Rounded.FolderOpen, contentDescription = "Ver arquivos", tint = Color.White.copy(0.8f))
        }
        IconButton(enabled = enabled, onClick = onDelete) {
            Icon(Icons.Rounded.Delete, contentDescription = "Limpar categoria", tint = Color.White.copy(0.65f))
        }
    }
}

private fun spaceBrowseSpec(context: android.content.Context, category: SpaceCategory): SpaceBrowseSpec {
    val files = context.filesDir
    val appData = files.parentFile ?: files
    val lyron = LyronStorage.root
    return when (category) {
        SpaceCategory.CACHE -> SpaceBrowseSpec(context.cacheDir.absolutePath, listOf(context.cacheDir.absolutePath))
        SpaceCategory.LIBRARY -> SpaceBrowseSpec(
            files.absolutePath,
            listOf("library.json", "library.json.tmp", "art").map { File(files, it).absolutePath }
        )
        SpaceCategory.ANIMATED_COVERS -> {
            val target = LyronStorage.animatedCovers
            SpaceBrowseSpec(lyron.absolutePath, listOf(target.absolutePath))
        }
        SpaceCategory.PLAYLISTS -> SpaceBrowseSpec(
            lyron.absolutePath,
            listOf("playlists", "artist_photos", "artist_infos", "album_infos", "favorites.json", "playback history.csv")
                .map { File(lyron, it).absolutePath }
        )
        SpaceCategory.FONTS_VIZ -> SpaceBrowseSpec(
            files.absolutePath,
            listOf(File(files, "fonts").absolutePath, File(files, "milk").absolutePath)
        )
        SpaceCategory.SETTINGS -> SpaceBrowseSpec(
            appData.absolutePath,
            listOf(File(appData, "shared_prefs").absolutePath, File(appData, "databases").absolutePath)
        )
        SpaceCategory.EXPORTED_LYRICS -> {
            val exportDirs = if (LyronStorage.getMode() == LyronStorage.Mode.INTERNAL) {
                listOf(File("/storage/emulated/0/Pictures/Lyron"), File("/storage/emulated/0/Movies/Lyron"))
            } else {
                listOf(File(lyron, "Lyrics Images"), File(lyron, "Lyrics Videos"))
            }
            val root = if (LyronStorage.getMode() == LyronStorage.Mode.INTERNAL) {
                Environment.getExternalStorageDirectory() ?: File("/storage/emulated/0")
            } else lyron
            SpaceBrowseSpec(root.absolutePath, exportDirs.map { it.absolutePath })
        }
        SpaceCategory.RETROSPECTIVES -> {
            val target = File(lyron, "Retrospectives")
            SpaceBrowseSpec(lyron.absolutePath, listOf(target.absolutePath))
        }
    }
}

/**
 * Usa o StorageManager (mesma conta da linha "Gerenciar espaço" em Avançado), em vez de ter
 * um cálculo próprio: antes cada tela olhava pastas diferentes e os totais não batiam.
 */
private fun spaceCategoryOf(kind: StorageManager.Kind): SpaceCategory = when (kind) {
    StorageManager.Kind.CACHE -> SpaceCategory.CACHE
    StorageManager.Kind.LIBRARY -> SpaceCategory.LIBRARY
    StorageManager.Kind.ANIMATED_COVERS -> SpaceCategory.ANIMATED_COVERS
    StorageManager.Kind.LYRON_DATA -> SpaceCategory.PLAYLISTS
    StorageManager.Kind.FONTS_PRESETS -> SpaceCategory.FONTS_VIZ
    StorageManager.Kind.SETTINGS -> SpaceCategory.SETTINGS
    StorageManager.Kind.EXPORTS -> SpaceCategory.EXPORTED_LYRICS
    StorageManager.Kind.RETROSPECTIVES -> SpaceCategory.RETROSPECTIVES
}

private fun computeBreakdown(context: android.content.Context): SpaceBreakdown {
    val usage = StorageManager.computeUsage(context)
    val items = (usage.items + usage.exports + usage.retrospectives).map {
        CategoryStat(spaceCategoryOf(it.kind), it.label, it.description, it.bytes)
    }
    return SpaceBreakdown(usage.totalBytes, items)
}

private fun performClear(context: android.content.Context, cat: SpaceCategory) {
    val kind = when (cat) {
        SpaceCategory.CACHE -> StorageManager.Kind.CACHE
        SpaceCategory.LIBRARY -> StorageManager.Kind.LIBRARY
        SpaceCategory.ANIMATED_COVERS -> StorageManager.Kind.ANIMATED_COVERS
        SpaceCategory.PLAYLISTS -> StorageManager.Kind.LYRON_DATA
        SpaceCategory.FONTS_VIZ -> StorageManager.Kind.FONTS_PRESETS
        SpaceCategory.SETTINGS -> StorageManager.Kind.SETTINGS
        SpaceCategory.EXPORTED_LYRICS -> StorageManager.Kind.EXPORTS
        SpaceCategory.RETROSPECTIVES -> StorageManager.Kind.RETROSPECTIVES
    }
    try { StorageManager.clearItem(context, kind) } catch (_: Exception) { }
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f kB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.0f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}
