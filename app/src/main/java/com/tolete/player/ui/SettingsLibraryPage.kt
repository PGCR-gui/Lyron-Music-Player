package com.tolete.player.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tolete.player.data.LibrarySettings
import com.tolete.player.data.SourceFolder
import com.tolete.player.ui.MusicViewModel.AppThemeId
import com.tolete.player.ui.MusicViewModel.ShuffleType
import java.io.File

@Composable
internal fun LibraryPage(
    folders: List<SourceFolder>,
    totalTracks: Int,
    settings: LibrarySettings,
    allFilesMode: Boolean,
    onOpenFolders: () -> Unit,
    onSplitArtistsChange: (Boolean) -> Unit,
    onArtistSeparatorsChange: (String) -> Unit,
    onArtistExceptionsChange: (String) -> Unit,
    onSplitGenresChange: (Boolean) -> Unit,
    onGenreSeparatorsChange: (String) -> Unit,
    onAllFilesModeChange: (Boolean) -> Unit,
    onRequestAllFilesPermission: () -> Unit,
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
    onClearFavorites: () -> Unit = {}
) {
    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            "Acesso à biblioteca",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = settingsTextColor(0.55f),
            modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp)
        )

        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Gerenciar todos os arquivos", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "Varre o armazenamento diretamente, inclusive arquivos que o índice não encontra. Requer a permissão especial \"Acesso a todos os arquivos\"; como alternativa, adicione pastas específicas.",
                        fontSize = 13.sp,
                        color = settingsTextColor(0.55f)
                    )
                }
                Switch(
                    checked = allFilesMode,
                    onCheckedChange = { enabled ->
                        if (enabled) onRequestAllFilesPermission()
                        else onAllFilesModeChange(false)
                    }
                )
            }
            if (allFilesMode) {
                Text(
                    "Modo ativo · acesso amplo ao armazenamento",
                    fontSize = 12.sp,
                    color = Color(0xFF81C784),
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            if (!allFilesMode && folders.isEmpty()) {
                Text(
                    "Ative o acesso amplo ou adicione pastas específicas em Organizar biblioteca para carregar a biblioteca.",
                    fontSize = 12.sp,
                    color = settingsTextColor(0.55f),
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        EntryRow(
            SettingsEntry(
                Icons.Rounded.Folder,
                "Organizar biblioteca",
                "Pasta principal, renomear e mover por tags",
                onOpenFolders
            )
        )

        // Ordem alfabética pela primeira letra
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Ordem alfabética pela primeira letra", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "Ignora símbolos no começo de músicas, artistas e álbuns (&, (, ', ♪…) e acentos: \"É\" conta como E. Também ignora kanji, kana e hangul no começo: \"東京 Tokyo\" fica na letra T. Nomes só em escrita asiática ficam no grupo #.",
                        fontSize = 13.sp,
                        color = settingsTextColor(0.55f)
                    )
                }
                Switch(
                    checked = settings.firstLetterOrder,
                    onCheckedChange = onFirstLetterOrderChange
                )
            }
        }


        // Ignorar artigos na organização
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Ignorar artigos na organização", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "Ao organizar músicas, álbuns e artistas, ignora o artigo no começo: \"The Beatles\" fica na letra B. Os nomes exibidos não mudam.",
                        fontSize = 13.sp,
                        color = settingsTextColor(0.55f)
                    )
                }
                Switch(
                    checked = settings.ignoreArticles,
                    onCheckedChange = onIgnoreArticlesChange
                )
            }
            if (settings.ignoreArticles) {
                var articlesText by remember(settings.ignoredArticles) { mutableStateOf(settings.ignoredArticles) }
                OutlinedTextField(
                    value = articlesText,
                    onValueChange = {
                        articlesText = it
                        onIgnoredArticlesChange(it)
                    },
                    label = { Text("Artigos ignorados (separe por vírgula)") },
                    placeholder = { Text(LibrarySettings.DEFAULT_IGNORED_ARTICLES) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = settingsTextColor(),
                        unfocusedTextColor = settingsTextColor().copy(0.9f),
                        focusedBorderColor = Color(0xFF009889),
                        unfocusedBorderColor = settingsDividerColor(0.35f),
                        cursorColor = Color(0xFF009889),
                        focusedLabelColor = Color(0xFF009889),
                        unfocusedLabelColor = settingsMutedColor(0.55f),
                        focusedContainerColor = settingsSurfaceColor(0.06f),
                        unfocusedContainerColor = settingsSurfaceColor(0.04f)
                    )
                )
                TextButton(
                    onClick = {
                        articlesText = LibrarySettings.DEFAULT_IGNORED_ARTICLES
                        onIgnoredArticlesChange(LibrarySettings.DEFAULT_IGNORED_ARTICLES)
                    }
                ) { Text("Restaurar padrão (${LibrarySettings.DEFAULT_IGNORED_ARTICLES})", fontSize = 12.sp) }
            }
        }

        // Ordem inicial na página do artista
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
            Text("Página do artista: ordem inicial", fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(
                "Como álbuns e músicas aparecem ao abrir um artista. Você ainda pode mudar na própria página.",
                fontSize = 13.sp,
                color = settingsTextColor(0.55f),
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
            )
            Text("Organização dos álbuns", fontSize = 13.sp, color = settingsTextColor(0.7f))
            Row(
                Modifier.padding(top = 6.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("year" to "Ano", "name" to "Nome (A–Z)").forEach { (value, label) ->
                    FilterChip(
                        selected = settings.artistAlbumSortDefault == value,
                        onClick = { onArtistAlbumSortDefaultChange(value) },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
            }
            Text("Organização das músicas", fontSize = 13.sp, color = settingsTextColor(0.7f))
            Row(
                Modifier.padding(top = 6.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("title" to "Nome", "album" to "Álbum", "year" to "Ano", "duration" to "Duração").forEach { (value, label) ->
                    FilterChip(
                        selected = settings.artistTrackSortDefault == value,
                        onClick = { onArtistTrackSortDefaultChange(value) },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
            }
        }

        Text(
            "Tags",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = settingsTextColor(0.55f),
            modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 4.dp)
        )

        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
            Text("Busca automática de artistas", fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(
                "Controla a busca de biografias e fotos de artistas. Conteúdo já salvo continua disponível; buscas manuais permanecem acessíveis.",
                fontSize = 13.sp,
                color = settingsTextColor(0.55f),
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ON" to "Ligado", "WIFI_ONLY" to "Somente no Wi-Fi", "OFF" to "Desligado").forEach { (value, label) ->
                    FilterChip(
                        selected = settings.artistAutoFetchMode == value,
                        onClick = { onArtistAutoFetchModeChange(value) },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
            }
        }

        SeparatorOption(
            title = "Separar artistas",
            description = "Trata os separadores da tag de artista como vários artistas",
            enabled = settings.splitArtists,
            separators = settings.artistSeparators,
            onEnabledChange = onSplitArtistsChange,
            onSeparatorsChange = onArtistSeparatorsChange
        )

        if (settings.splitArtists) {
            ArtistExceptionsField(
                value = settings.artistExceptions,
                onValueChange = onArtistExceptionsChange
            )
        }

        SeparatorOption(
            title = "Separar gêneros",
            description = "Trata os separadores da tag de gênero como vários gêneros",
            enabled = settings.splitGenres,
            separators = settings.genreSeparators,
            onEnabledChange = onSplitGenresChange,
            onSeparatorsChange = onGenreSeparatorsChange
        )

        Text(
            "Filtros de biblioteca",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = settingsTextColor(0.55f),
            modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp)
        )

        Column(Modifier.padding(horizontal = 20.dp)) {
            Text("Pastas a ignorar (blacklist)", fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(
                "Escolha pastas pelo seletor do sistema. Faixas cujo caminho contenha o nome da pasta serão excluídas da biblioteca.",
                fontSize = 12.sp,
                color = settingsTextColor(0.5f),
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )
            val ignoredList = settings.ignoredFolders
                .split("\n")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            ignoredList.forEach { folder ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(settingsSurfaceColor(0.08f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = settingsTextColor(0.7f), modifier = Modifier.size(20.dp))
                    Text(folder, Modifier.weight(1f).padding(horizontal = 10.dp), fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    IconButton(onClick = {
                        val next = ignoredList.filter { it != folder }.joinToString("\n")
                        onIgnoredFoldersChange(next)
                    }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remover", tint = Color(0xFFE57373), modifier = Modifier.size(18.dp))
                    }
                }
            }
            OutlinedButton(
                onClick = onPickIgnoredFolder,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Adicionar pasta (gerenciador interno)")
            }
        Spacer(Modifier.height(20.dp))
        Text("Histórico e plays", fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Text(
            "O histórico e as Mais tocadas usam o arquivo playback history.csv em Lyron/.",
            fontSize = 13.sp,
            color = settingsTextColor(0.55f),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        OutlinedButton(
            onClick = onClearPlaybackHistory,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Limpar histórico de plays")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onClearFavorites,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Limpar favoritas")
        }


            Spacer(Modifier.height(16.dp))
            val minSec = settings.minDurationSec
            Text(
                if (minSec <= 0) "Duração mínima: desligada"
                else "Duração mínima: $minSec s (faixas menores são ignoradas)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                "Arraste entre 0-50 segundos. Em 0 (extrema esquerda) o filtro fica desligado.",
                fontSize = 12.sp,
                color = settingsTextColor(0.5f),
                modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
            )
            GlassSlider(
                value = minSec.toFloat(),
                onValueChange = { onMinDurationSecChange(it.toInt()) },
                valueRange = 0f..50f,
                steps = 49,
                thumbColor = settingsAccentColor(),
                activeTrackColor = settingsAccentColor()
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("0 (off)", fontSize = 11.sp, color = settingsTextColor(0.45f))
                Text("2 s", fontSize = 11.sp, color = settingsTextColor(0.45f))
                Text("50 s", fontSize = 11.sp, color = settingsTextColor(0.45f))
            }
        }

        // Faixas escondidas uma a uma (menu do Now Playing → lista negra)
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
            Text("Faixas na lista negra", fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(
                "Faixas escondidas uma a uma pelo menu do Tocando agora. Restaurar faz a faixa voltar para a biblioteca.",
                fontSize = 12.sp,
                color = settingsTextColor(0.5f),
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )
            if (blacklistedTracks.isEmpty()) {
                Text("Nenhuma faixa na lista negra.", fontSize = 13.sp, color = settingsTextColor(0.55f))
            } else {
                blacklistedTracks.forEach { item ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(settingsSurfaceColor(0.08f))
                            .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(item.title.ifBlank { "Sem título" }, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val sub = listOf(item.artist, item.path).filter { it.isNotBlank() }.joinToString(" · ")
                            if (sub.isNotEmpty()) {
                                Text(sub, fontSize = 11.sp, color = settingsTextColor(0.5f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        TextButton(onClick = { onRestoreBlacklistedTrack(item) }) { Text("Restaurar") }
                    }
                }
                var confirmClear by remember { mutableStateOf(false) }
                OutlinedButton(
                    onClick = { confirmClear = true },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) { Text("Restaurar todas (${blacklistedTracks.size})") }
                if (confirmClear) {
                    AlertDialog(
                        onDismissRequest = { confirmClear = false },
                        title = { Text("Restaurar todas as faixas?") },
                        text = { Text("Todas as faixas da lista negra voltarão para a biblioteca.") },
                        confirmButton = {
                            TextButton(onClick = { confirmClear = false; onClearTrackBlacklist() }) { Text("Restaurar") }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirmClear = false }) { Text("Cancelar") }
                        }
                    )
                }
            }
        }

        // Last.fm (somente leitura: histórico e loved — sem scrobbling)
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
            Text(
                "Last.fm",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = settingsTextColor(0.55f),
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                "Usuário (público)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                "Importa histórico recente e faixas amadas para a biblioteca local. Sem scrobbling por enquanto.",
                fontSize = 13.sp,
                color = settingsTextColor(0.55f),
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
            )
            var userText by remember(lastFmUsername) { mutableStateOf(lastFmUsername.orEmpty()) }
            OutlinedTextField(
                value = userText,
                onValueChange = {
                    userText = it
                    onLastFmUsernameChange(it.trim().ifBlank { null })
                },
                label = { Text("Username Last.fm") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = settingsTextColor(),
                    unfocusedTextColor = settingsTextColor().copy(0.9f),
                    focusedBorderColor = Color(0xFF009889),
                    unfocusedBorderColor = settingsDividerColor(0.35f),
                    cursorColor = Color(0xFF009889),
                    focusedLabelColor = Color(0xFF009889),
                    unfocusedLabelColor = settingsMutedColor(0.55f),
                    focusedContainerColor = settingsSurfaceColor(0.06f),
                    unfocusedContainerColor = settingsSurfaceColor(0.04f)
                )
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onSyncLastFm,
                    enabled = !userText.isBlank(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Sincronizar")
                }
                if (!lastFmUsername.isNullOrBlank()) {
                    TextButton(onClick = {
                        userText = ""
                        onLastFmUsernameChange(null)
                    }) {
                        Text("Sair", color = Color(0xFFE57373))
                    }
                }
            }
            if (!lastFmSyncMessage.isNullOrBlank()) {
                Text(
                    lastFmSyncMessage!!,
                    fontSize = 12.sp,
                    color = settingsTextColor(0.65f),
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}


@Composable
internal fun ArtistExceptionsField(
    value: String,
    onValueChange: (String) -> Unit
) {
    var text by remember { mutableStateOf(value) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)) {
        Text(
            "Exceções em artistas",
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            "Um artista por linha. Assim nomes como \"Tyler, the Creator\" não são quebrados.",
            fontSize = 12.sp,
            color = settingsTextColor(0.5f),
            modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
        )
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it
                onValueChange(it)
            },
            placeholder = { Text("AC/DC\nTyler, the Creator\nJoão Mineiro & Marciano", color = settingsTextColor(0.35f)) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            maxLines = 5,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = settingsTextColor(),
                unfocusedTextColor = settingsTextColor().copy(0.9f),
                focusedBorderColor = Color(0xFF009889),
                unfocusedBorderColor = settingsDividerColor(0.35f),
                cursorColor = Color(0xFF009889),
                focusedContainerColor = settingsSurfaceColor(0.06f),
                unfocusedContainerColor = settingsSurfaceColor(0.04f)
            )
        )
    }
}

@Composable
internal fun SeparatorOption(
    title: String,
    description: String,
    enabled: Boolean,
    separators: String,
    onEnabledChange: (Boolean) -> Unit,
    onSeparatorsChange: (String) -> Unit
) {
    // texto local: evita o cursor "pular" ao digitar (o valor vai para o app a cada tecla)
    var text by remember { mutableStateOf(separators) }

    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text(description, fontSize = 13.sp, color = settingsTextColor(0.55f))
            }
            Switch(checked = enabled, onCheckedChange = onEnabledChange)
        }
        if (enabled) {
            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    onSeparatorsChange(it)
                },
                label = { Text("Separadores (separados por espaço)") },
                placeholder = { Text("; / feat. & ft.", color = settingsTextColor(0.35f)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = settingsTextColor(),
                    unfocusedTextColor = settingsTextColor().copy(0.9f),
                    focusedBorderColor = Color(0xFF009889),
                    unfocusedBorderColor = settingsDividerColor(0.35f),
                    cursorColor = Color(0xFF009889),
                    focusedLabelColor = Color(0xFF009889),
                    unfocusedLabelColor = settingsMutedColor(0.55f),
                    focusedContainerColor = settingsSurfaceColor(0.06f),
                    unfocusedContainerColor = settingsSurfaceColor(0.04f)
                )
            )
        }
    }
}


@Composable
internal fun FoldersPage(
    folders: List<SourceFolder>,
    totalTracks: Int,
    isScanning: Boolean,
    scanCount: Int,
    onAddFolder: () -> Unit,
    onRemoveFolder: (String) -> Unit,
    onRefresh: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        if (isScanning) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 8.dp))
            Text("Lendo… $scanCount", fontSize = 13.sp, color = settingsTextColor(0.6f))
        }
        if (folders.isEmpty()) {
            Text(
                "Nenhuma pasta na biblioteca.",
                modifier = Modifier.padding(vertical = 24.dp),
                color = settingsTextColor(0.6f)
            )
        }
        LazyColumn(Modifier.weight(1f)) {
            items(folders, key = { it.uri }) { f ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(f.name, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(f.path, fontSize = 12.sp, color = settingsTextColor(0.5f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            if (f.trackCount == 1) "1 faixa" else "${f.trackCount} faixas",
                            fontSize = 12.sp,
                            color = settingsTextColor(0.45f)
                        )
                    }
                    IconButton(onClick = { onRemoveFolder(f.uri) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remover", tint = settingsTextColor(0.7f))
                    }
                }
            }
        }
        OutlinedButton(
            onClick = onAddFolder,
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Adicionar pasta")
        }
        OutlinedButton(
            onClick = onRefresh,
            enabled = folders.isNotEmpty() && !isScanning,
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Atualizar biblioteca")
        }
    }
}


@Composable
internal fun OrganizeLibraryPage(
    libraryRootPath: String?,
    onPickLibraryRoot: () -> Unit,
    onBulkRenameByTags: () -> Unit,
    onMoveToLibraryRoot: () -> Unit,
    organizeStatus: String? = null
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            "Pasta principal",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = settingsTextColor(0.55f),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            "Usada como destino ao mover músicas na função mover para pasta principal.",
            fontSize = 13.sp,
            color = settingsTextColor(0.55f),
            modifier = Modifier.padding(bottom = 10.dp)
        )
        Text(
            libraryRootPath?.ifBlank { null } ?: "Nenhuma pasta definida",
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = if (libraryRootPath.isNullOrBlank()) settingsMutedColor(0.45f) else settingsTextColor()
        )
        OutlinedButton(
            onClick = onPickLibraryRoot,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 20.dp)
        ) {
            Icon(Icons.Rounded.Folder, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (libraryRootPath.isNullOrBlank()) "Escolher pasta principal" else "Alterar pasta principal")
        }

        Text(
            "Renomear em massa por tags",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = settingsTextColor(0.55f),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            "Escolha uma pasta: todas as músicas nela e nas subpastas serão renomeadas pelo padrão de tags.",
            fontSize = 13.sp,
            color = settingsTextColor(0.55f),
            modifier = Modifier.padding(bottom = 10.dp)
        )
        OutlinedButton(
            onClick = onBulkRenameByTags,
            modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)
        ) {
            Icon(Icons.Rounded.Edit, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Escolher pasta e renomear")
        }

        Text(
            "Mover para pasta principal",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = settingsTextColor(0.55f),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            "Escolha uma pasta de origem. As músicas dessa pasta (e das subpastas) vão para PastaPrincipal/Artista do Álbum/Álbum/. Se a tag de artista do álbum estiver vazia, usa o artista.",
            fontSize = 13.sp,
            color = settingsTextColor(0.55f),
            modifier = Modifier.padding(bottom = 10.dp)
        )
        OutlinedButton(
            onClick = onMoveToLibraryRoot,
            enabled = !libraryRootPath.isNullOrBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Folder, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Escolher pasta e mover")
        }
        if (!organizeStatus.isNullOrBlank()) {
            Text(
                organizeStatus!!,
                fontSize = 12.sp,
                color = settingsTextColor(0.65f),
                modifier = Modifier.padding(top = 12.dp)
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}
