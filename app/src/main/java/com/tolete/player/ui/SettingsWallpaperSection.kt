package com.tolete.player.ui

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tolete.player.ExternalAudioCapture
import com.tolete.player.LyronWallpaperService
import com.tolete.player.visualizer.MilkPresetStore
import com.tolete.player.visualizer.WallpaperPrefs
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Configuração do papel de parede animado (página do visualizador). Tem as próprias preferências
 * ([WallpaperPrefs]), separadas do menu de presets do Tocando agora.
 */
@Composable
internal fun WallpaperSettingsSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cfg by remember { mutableStateOf(WallpaperPrefs.read(context)) }
    var imageVersion by remember { mutableStateOf(0) }
    var showPresetPicker by remember { mutableStateOf(false) }
    var showFpsWarning by remember { mutableStateOf(false) }
    val presets = remember { MilkPresetStore.list(context) }

    fun refresh() { cfg = WallpaperPrefs.read(context) }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { WallpaperPrefs.importIdleImage(context, uri) }
                if (ok) {
                    imageVersion++
                    refresh()
                } else {
                    Toast.makeText(context, "Não foi possível usar essa imagem.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val pickCoverImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    WallpaperPrefs.importIdleImage(context, uri, coverMode = true)
                }
                if (ok) {
                    imageVersion++
                    refresh()
                } else {
                    Toast.makeText(context, "Não foi possível usar essa imagem.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val preview by produceState<ImageBitmap?>(null, imageVersion, cfg.imagePath) {
        val path = cfg.imagePath
        value = withContext(Dispatchers.IO) {
            // Sem foto do usuário, mostra a foto padrão que vem dentro do app.
            fun open() = try {
                if (path == null) context.assets.open(WallpaperPrefs.DEFAULT_ASSET) else File(path).inputStream()
            } catch (_: Exception) {
                null
            }
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= 320 && bounds.outHeight / (sample * 2) >= 320) sample *= 2
                open()?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
                }?.asImageBitmap()
            } catch (_: Throwable) {
                null
            }
        }
    }

    Spacer(Modifier.height(28.dp))
    Text("Papel de parede animado", color = settingsTextColor(), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(4.dp))
    Text(
        "Com música tocando, o papel de parede mostra os presets do visualizador. Sem tocar nada, mostra a foto padrão. " +
            "A troca de presets aqui é independente da do Tocando agora e o tempo corre mesmo com o papel de parede escondido.",
        color = settingsTextColor(alpha = 0.65f), fontSize = 13.sp, lineHeight = 18.sp
    )

    Spacer(Modifier.height(16.dp))
    Text("Wallpaper com capa: imagem idle", color = settingsTextColor(), fontSize = 15.sp)
    Text("Esta foto é independente da imagem do wallpaper Milk.", color = settingsTextColor(alpha = 0.6f), fontSize = 12.sp)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { pickCoverImage.launch("image/*") }) {
            Text(if (cfg.coverImagePath == null) "Escolher foto idle" else "Trocar foto idle")
        }
        if (cfg.coverImagePath != null) {
            TextButton(onClick = {
                WallpaperPrefs.clearCoverIdleImage(context)
                imageVersion++
                refresh()
            }) { Text("Usar padrão") }
        }
    }
    Text(
        cfg.coverImagePath?.let { "Foto própria configurada: ${File(it).name}" } ?: "Usando a imagem padrão do app.",
        color = settingsTextColor(alpha = 0.55f), fontSize = 12.sp
    )

    Spacer(Modifier.height(16.dp))
    Text("Mídia de outros aplicativos", color = settingsTextColor(), fontSize = 15.sp)
    Text(
        "Permita acesso às notificações para o wallpaper com capa consultar a sessão de mídia ativa. " +
            "O acesso é opcional e pode ser revogado nas configurações do Android.",
        color = settingsTextColor(alpha = 0.6f), fontSize = 12.sp, lineHeight = 17.sp
    )
    OutlinedButton(onClick = {
        try {
            context.startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } catch (_: Exception) {
            Toast.makeText(context, "Abra as configurações de acesso às notificações do Android.", Toast.LENGTH_LONG).show()
        }
    }) { Text("Configurar acesso às notificações") }

    // ---- foto padrão ----
    Spacer(Modifier.height(16.dp))
    Text("Foto (quando nada está tocando)", color = settingsTextColor(), fontSize = 15.sp)
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val bmp = preview
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(width = 72.dp, height = 112.dp).clip(RoundedCornerShape(10.dp))
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { pickImage.launch("image/*") }) {
                Text(if (cfg.imagePath == null) "Escolher outra foto" else "Trocar foto")
            }
            if (cfg.imagePath != null) {
                OutlinedButton(onClick = {
                    WallpaperPrefs.clearIdleImage(context)
                    imageVersion++
                    refresh()
                }) { Text("Voltar à foto padrão") }
            } else {
                Text("Usando a foto padrão do Lyron.", color = settingsTextColor(alpha = 0.6f), fontSize = 12.sp)
            }
        }
    }

    // ---- modo de troca ----
    Spacer(Modifier.height(20.dp))
    Text("Troca de presets", color = settingsTextColor(), fontSize = 15.sp)
    listOf(
        WallpaperPrefs.Mode.RANDOM to "Aleatória",
        WallpaperPrefs.Mode.SEQUENTIAL to "Sequencial (ordem alfabética)",
        WallpaperPrefs.Mode.FIXED to "Um preset fixo"
    ).forEach { (mode, label) ->
        Row(
            Modifier.fillMaxWidth().clickable {
                WallpaperPrefs.setMode(context, mode)
                refresh()
            },
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = cfg.mode == mode, onClick = {
                WallpaperPrefs.setMode(context, mode)
                refresh()
            })
            Text(label, color = settingsTextColor(), fontSize = 14.sp)
        }
    }

    if (cfg.mode == WallpaperPrefs.Mode.FIXED) {
        val name = cfg.fixedPreset?.let { File(it).nameWithoutExtension } ?: "Nenhum escolhido (sorteia um)"
        Spacer(Modifier.height(6.dp))
        OutlinedButton(onClick = { showPresetPicker = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Preset: $name", maxLines = 1)
        }
    } else {
        Spacer(Modifier.height(8.dp))
        val label = if (cfg.intervalSec <= 0) "Não trocar sozinho" else "Trocar a cada ${cfg.intervalSec} s"
        Text(label, color = settingsTextColor(), fontSize = 14.sp)
        GlassSlider(
            value = cfg.intervalSec.toFloat(),
            onValueChange = { WallpaperPrefs.setIntervalSec(context, (it / 5f).toInt() * 5); refresh() },
            valueRange = 0f..120f
        )
        Row(
            Modifier.fillMaxWidth().padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Só presets favoritos", color = settingsTextColor(), fontSize = 14.sp)
            Switch(checked = cfg.favoritesOnly, onCheckedChange = {
                WallpaperPrefs.setFavoritesOnly(context, it)
                refresh()
            })
        }
    }

    // ---- fluidez ----
    Spacer(Modifier.height(12.dp))
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text("Modo 60 fps", color = settingsTextColor(), fontSize = 14.sp)
            Text(
                "Animação mais fluida, porém usa mais bateria. O padrão é 30 fps.",
                color = settingsTextColor(alpha = 0.55f), fontSize = 12.sp
            )
        }
        Switch(checked = cfg.fps60, onCheckedChange = { enable ->
            if (enable) {
                showFpsWarning = true
            } else {
                WallpaperPrefs.setFps60(context, false)
                refresh()
            }
        })
    }

    // ---- áudio de outros apps ----
    Spacer(Modifier.height(12.dp))
    ExternalAudioSetting()

    Spacer(Modifier.height(20.dp))
    Button(onClick = { openWallpaperChooser(context) }, modifier = Modifier.fillMaxWidth()) {
        Text("Definir como papel de parede")
    }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(onClick = { openCoverWallpaperChooser(context) }, modifier = Modifier.fillMaxWidth()) {
        Text("Escolher wallpaper com capa da música")
    }
    Text(
        "O Android normalmente mantém um wallpaper animado ativo por vez. Usar esta variante pode substituir a outra; definir um wallpaper diferente na tela inicial e no bloqueio depende do suporte do aparelho/launcher.",
        color = settingsTextColor(alpha = 0.58f), fontSize = 12.sp, lineHeight = 16.sp
    )
    Spacer(Modifier.height(24.dp))

    if (showFpsWarning) {
        AppAlertDialog(
            onDismissRequest = { showFpsWarning = false },
            title = { Text("Usar 60 fps?") },
            text = {
                Text(
                    "O papel de parede passa a desenhar o dobro de quadros por segundo enquanto a música toca. " +
                        "Isso deixa a animação mais suave, mas aumenta o uso de CPU e GPU, esquenta mais o aparelho " +
                        "e gasta mais bateria. Você pode voltar para 30 fps quando quiser."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    WallpaperPrefs.setFps60(context, true)
                    refresh()
                    showFpsWarning = false
                }) { Text("Ativar 60 fps") }
            },
            dismissButton = { TextButton(onClick = { showFpsWarning = false }) { Text("Cancelar") } }
        )
    }

    if (showPresetPicker) {
        var query by remember { mutableStateOf("") }
        val shown = remember(query, presets) {
            val q = query.trim().lowercase()
            presets.filter { q.isEmpty() || File(it).nameWithoutExtension.lowercase().contains(q) }
                .sortedBy { File(it).nameWithoutExtension.lowercase() }
        }
        AppAlertDialog(
            onDismissRequest = { showPresetPicker = false },
            title = { Text("Escolher preset fixo") },
            text = {
                Column {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        label = { Text("Buscar") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(Modifier.height(320.dp)) {
                        items(shown) { path ->
                            Text(
                                File(path).nameWithoutExtension,
                                modifier = Modifier.fillMaxWidth().clickable {
                                    WallpaperPrefs.setFixedPreset(context, path)
                                    refresh()
                                    showPresetPicker = false
                                }.padding(vertical = 10.dp),
                                fontSize = 14.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPresetPicker = false }) { Text("Fechar") } }
        )
    }
}

/** Abre a tela do sistema para definir o papel de parede animado do Lyron. */
private fun openWallpaperChooser(context: Context) {
    val component = ComponentName(context, LyronWallpaperService::class.java)
    try {
        context.startActivity(
            Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: Exception) {
        try {
            context.startActivity(
                Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
            Toast.makeText(context, "Este aparelho não oferece papel de parede animado.", Toast.LENGTH_LONG).show()
        }
    }
}

private fun openCoverWallpaperChooser(context: Context) {
    val component = ComponentName(context, com.tolete.player.CoverWallpaperService::class.java)
    try {
        context.startActivity(
            Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: Exception) {
        try {
            context.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            Toast.makeText(context, "Este aparelho não oferece papel de parede animado.", Toast.LENGTH_LONG).show()
        }
    }
}


/**
 * "Reagir ao áudio de outros apps": liga a captura de áudio do sistema (AudioPlaybackCapture) para o
 * visual do papel de parede também dançar com YouTube, Spotify, jogos etc. Exige Android 10+.
 */
@Composable
private fun ExternalAudioSetting() {
    val context = LocalContext.current
    val supported = ExternalAudioCapture.isSupported()
    val status by produceState<Triple<Boolean, Boolean, String?>>(
        Triple(ExternalAudioCapture.isEnabled(context), ExternalAudioCapture.serviceRunning, ExternalAudioCapture.lastError)
    ) {
        while (true) {
            value = Triple(ExternalAudioCapture.isEnabled(context), ExternalAudioCapture.serviceRunning, ExternalAudioCapture.lastError)
            delay(700)
        }
    }
    val (enabled, running, error) = status

    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text("Reagir ao áudio de outros apps", color = settingsTextColor(), fontSize = 14.sp)
            Text(
                when {
                    !supported -> "Requer Android 10 ou superior."
                    enabled && running -> "Ativo: o visual reage quando outro app toca som."
                    enabled -> "Pausado pelo sistema (reinício do aparelho ou captura revogada). Reative abaixo."
                    else -> "O visual também anima com o som de outros apps (vídeos, streaming, jogos)."
                },
                color = settingsTextColor(alpha = 0.55f), fontSize = 12.sp, lineHeight = 16.sp
            )
        }
        Switch(
            checked = enabled,
            enabled = supported,
            onCheckedChange = { on ->
                if (on) ExternalAudioCapture.requestEnable(context) else ExternalAudioCapture.disable(context)
            }
        )
    }
    if (enabled && !running && supported) {
        TextButton(onClick = { ExternalAudioCapture.requestEnable(context) }) { Text("Reativar captura") }
    }
    if (!error.isNullOrBlank() && !enabled) {
        Text(error, color = settingsTextColor(alpha = 0.7f), fontSize = 12.sp, lineHeight = 16.sp)
    }
    Text(
        "Para funcionar, o Android pede a permissão de microfone e mostra o aviso de captura de tela, " +
            "mas só o áudio que sai do aparelho é lido; nenhuma imagem é gravada e nada é salvo. " +
            "Apps que proíbem a captura (alguns serviços com DRM) e chamadas não aparecem. " +
            "A leitura só roda com o papel de parede visível e o Lyron parado, mas ainda gasta um pouco de bateria. " +
            "Depois de reiniciar o aparelho é preciso reativar.",
        color = settingsTextColor(alpha = 0.5f), fontSize = 11.sp, lineHeight = 15.sp,
        modifier = Modifier.padding(top = 4.dp)
    )
}
