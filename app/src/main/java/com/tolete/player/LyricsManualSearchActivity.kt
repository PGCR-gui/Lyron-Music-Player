package com.tolete.player

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tolete.player.data.LibraryCache
import com.tolete.player.data.LyricsEmbedder
import com.tolete.player.data.LyricsSearch
import com.tolete.player.data.LyricsSearchResult
import com.tolete.player.data.UpdateManager
import com.tolete.player.data.creditValue
import com.tolete.player.data.durationLabel
import com.tolete.player.data.isFromNewerLyron
import com.tolete.player.data.newerLyronWarning
import com.tolete.player.data.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Busca manual de letras em POP-UP: aberta pela notificação "Sem letra exata". Não abre o app: é uma
 * janela flutuante com título/artista, resultados de todas as fontes e, ao tocar num resultado, grava a
 * letra na música que estava tocando (o popup de letras aparece sozinho em seguida).
 */
class LyricsManualSearchActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("tolete", MODE_PRIVATE)
        val app = applicationContext
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                val scope = rememberCoroutineScope()
                // Faixa a que a notificação se refere (gravada pelo serviço) ou a que está tocando agora.
                val track by produceState<Track?>(null) {
                    val id = prefs.getString("lyrics_popup_current_id", null)
                        ?: PlaybackService.exoPlayerRef?.currentMediaItem?.mediaId
                    value = if (id == null) null
                    else withContext(Dispatchers.IO) { LibraryCache(app).load()?.firstOrNull { it.id == id } }
                }
                var title by remember { mutableStateOf("") }
                var artist by remember { mutableStateOf("") }
                var filled by remember { mutableStateOf(false) }
                if (!filled && track != null) {
                    title = track!!.title
                    artist = track!!.artist
                    filled = true
                }
                var searching by remember { mutableStateOf(false) }
                var searched by remember { mutableStateOf(false) }
                var applying by remember { mutableStateOf(false) }
                var results by remember { mutableStateOf<List<LyricsSearchResult>>(emptyList()) }
                var error by remember { mutableStateOf<String?>(null) }

                fun runSearch() {
                    if (title.isBlank() || searching) return
                    searching = true
                    error = null
                    scope.launch {
                        val found = withContext(Dispatchers.IO) {
                            try {
                                val typeOrder = prefs.getString("lyrics_type_order", null)
                                    ?.split('|')?.filter { it.isNotBlank() }
                                val sourceOrder = prefs.getString("lyrics_source_order", null)
                                    ?.split('|')?.filter { it.isNotBlank() }
                                LyricsSearch.search(
                                    title, artist,
                                    prefs.getBoolean("prefer_netease_romanization", false),
                                    sourceOrder, typeOrder
                                )
                            } catch (e: Exception) {
                                null
                            }
                        }
                        if (found == null) error = "Não foi possível buscar. Verifique a conexão."
                        results = found.orEmpty()
                        searched = true
                        searching = false
                    }
                }

                fun apply(r: LyricsSearchResult) {
                    val t = track
                    if (t == null) {
                        error = "Música não encontrada na biblioteca."
                        return
                    }
                    if (applying) return
                    applying = true
                    error = null
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) {
                            val target = runCatching {
                                LyricsEmbedder.Target.valueOf(
                                    prefs.getString("auto_fetch_lyrics_target", "LRC_FILE") ?: "LRC_FILE"
                                )
                            }.getOrDefault(LyricsEmbedder.Target.LRC_FILE)
                            var saved = LyricsEmbedder.save(app, t, r.lines, target, credit = r.creditValue())
                            if (!saved && target != LyricsEmbedder.Target.LRC_FILE) {
                                saved = LyricsEmbedder.save(app, t, r.lines, LyricsEmbedder.Target.LRC_FILE, credit = r.creditValue())
                            }
                            saved
                        }
                        applying = false
                        if (ok) {
                            // Libera o popup para esta música e some com a notificação de "sem letra".
                            prefs.edit().remove("lyrics_popup_skip_track_id").apply()
                            LyricsPopupNotifier.cancel(app)
                            Toast.makeText(app, "Letra aplicada", Toast.LENGTH_SHORT).show()
                            finish()
                        } else {
                            error = "Não foi possível gravar a letra" +
                                (LyricsEmbedder.lastError?.let { ": $it" } ?: ".")
                        }
                    }
                }

                // Fundo escurecido: tocar fora fecha.
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(0.45f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { finish() }
                        .imePadding(),
                    contentAlignment = Alignment.Center
                ) {
                    val shape = RoundedCornerShape(26.dp)
                    Column(
                        Modifier
                            .padding(16.dp)
                            .widthIn(max = 560.dp)
                            .fillMaxWidth()
                            .heightIn(max = 620.dp)
                            .clip(shape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF2A2A33).copy(0.97f), Color(0xFF1B1B22).copy(0.97f))
                                )
                            )
                            .border(
                                1.dp,
                                Brush.verticalGradient(listOf(Color.White.copy(0.35f), Color.White.copy(0.08f))),
                                shape
                            )
                            // Evita que toques dentro do cartão fechem a janela.
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { }
                            .padding(18.dp)
                    ) {
                        Text("Busca manual de letras", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Música") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = artist,
                            onValueChange = { artist = it },
                            label = { Text("Artista") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { runSearch() })
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { finish() }) { Text("Fechar", color = Color.White.copy(0.7f)) }
                            Spacer(Modifier.weight(1f))
                            if (searching || applying) {
                                CircularProgressIndicator(Modifier.padding(end = 12.dp).height(22.dp), strokeWidth = 2.dp)
                            }
                            TextButton(onClick = { runSearch() }, enabled = title.isNotBlank() && !searching && !applying) {
                                Text("Buscar")
                            }
                        }
                        error?.let {
                            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                            Spacer(Modifier.height(6.dp))
                        }
                        if (searched && results.isEmpty() && !searching) {
                            Text("Nenhum resultado.", color = Color.White.copy(0.6f), fontSize = 13.sp)
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(results, key = { it.id + it.source.name + it.type.name + it.variant?.name }) { r ->
                                val rowShape = RoundedCornerShape(16.dp)
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(rowShape)
                                        .background(Color.White.copy(0.07f))
                                        .border(1.dp, Color.White.copy(0.12f), rowShape)
                                        .clickable(enabled = !applying) { apply(r) }
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        r.trackName,
                                        color = Color.White,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        r.artistName,
                                        color = Color.White.copy(0.7f),
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val tags = buildList {
                                        add(r.source.label)
                                        add(r.type.label)
                                        r.variant?.let { add(it.label) }
                                        r.durationLabel(track?.duration ?: 0L)?.let { add(it) }
                                    }
                                    Text(tags.joinToString(" · "), color = Color(0xFF80CBC4), fontSize = 11.sp)
                                    if (r.isFromNewerLyron(UpdateManager.installedVersion(app))) {
                                        Text("⚠ " + r.newerLyronWarning(), color = Color(0xFFFFB74D), fontSize = 11.sp)
                                    }
                                    val preview = r.lines
                                        .filter { !it.isTranslation && !it.isBackground && it.text.isNotBlank() }
                                        .take(2)
                                        .joinToString("\n") { it.text.trim() }
                                    if (preview.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            preview,
                                            color = Color.White.copy(0.55f),
                                            fontSize = 12.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
