package com.tolete.player.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Cor de cada waveform: a do tema ([DEFAULT]), uma escolhida ("#AARRGGBB") ou [MULTI]. */
object WaveColors {
    const val DEFAULT = "DEFAULT"
    const val MULTI = "MULTI"
    const val SEEK = "seek_wave_color"
    const val PCM = "pcm_wave_color"
    const val CLIP = "clip_wave_color"

    /** Estilos que antes já vinham multicoloridos: quem os usava continua assim. */
    private val oldMultiThemes =
        setOf("MULTICOLOR", "IMPACT_CAPS", "DOT_MATRIX", "AURORA", "NEON", "LIQUID_RGB", "MESH_RGB")
    private val state = mutableStateMapOf<String, String>()

    fun get(context: Context, key: String): String {
        state[key]?.let { return it }
        val prefs = context.applicationContext.getSharedPreferences("tolete", Context.MODE_PRIVATE)
        prefs.getString(key, null)?.let { return it }
        val themeKey = when (key) {
            SEEK -> "seek_bar_waveform_theme"
            PCM -> "pcm_waveform_theme"
            else -> "waveform_theme"
        }
        val migrated = if (prefs.getString(themeKey, null) in oldMultiThemes) MULTI else DEFAULT
        prefs.edit().putString(key, migrated).apply()
        return migrated
    }

    fun set(context: Context, key: String, value: String) {
        context.applicationContext.getSharedPreferences("tolete", Context.MODE_PRIVATE)
            .edit().putString(key, value).apply()
        state[key] = value
    }

    /** Carrega para o estado observável (para quem desenha sem ter um Context). */
    fun load(context: Context, key: String) {
        state[key] = get(context, key)
    }

    fun cached(key: String): String = state[key] ?: DEFAULT

    fun customArgb(value: String): Int? =
        if (value.startsWith("#")) try { android.graphics.Color.parseColor(value) } catch (_: Exception) { null }
        else null

    /** Cor sólida a usar: a escolhida, ou a do tema. */
    fun solid(value: String, themeAccent: Color): Color = customArgb(value)?.let { Color(it) } ?: themeAccent
}

private val swatches = listOf(
    0xFFFF5252, 0xFFFF9100, 0xFFFFD740, 0xFFB2FF59, 0xFF00E676, 0xFF1DE9B6,
    0xFF00E5FF, 0xFF448AFF, 0xFF7C4DFF, 0xFFE040FB, 0xFFFF4081, 0xFFFFFFFF
)

/** Seletor "Tema / Escolher / Multicolor" de uma waveform. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun WaveColorSelector(key: String, themeAccent: Color) {
    val context = LocalContext.current
    val value = WaveColors.get(context, key)
    val custom = WaveColors.customArgb(value)
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text("Cor da waveform", fontSize = 14.sp, color = settingsTextColor())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = value == WaveColors.DEFAULT,
                onClick = { WaveColors.set(context, key, WaveColors.DEFAULT) },
                label = { Text("Tema", color = settingsTextColor()) }
            )
            FilterChip(
                selected = custom != null,
                onClick = {
                    if (custom == null) WaveColors.set(context, key, "#%08X".format(themeAccent.toArgb()))
                },
                label = { Text("Escolher", color = settingsTextColor()) }
            )
            FilterChip(
                selected = value == WaveColors.MULTI,
                onClick = { WaveColors.set(context, key, WaveColors.MULTI) },
                label = { Text("Multicolor", color = settingsTextColor()) }
            )
        }
        if (custom != null) {
            swatches.chunked(6).forEach { line ->
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    line.forEach { argb ->
                        val color = Color(argb)
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    if (custom == color.toArgb()) 3.dp else 1.dp,
                                    settingsTextColor(if (custom == color.toArgb()) 1f else 0.25f),
                                    CircleShape
                                )
                                .clickable { WaveColors.set(context, key, "#%08X".format(color.toArgb())) }
                        )
                    }
                }
            }
        }
    }
}
