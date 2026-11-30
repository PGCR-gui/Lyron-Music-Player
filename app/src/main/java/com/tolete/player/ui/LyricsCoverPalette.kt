package com.tolete.player.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.tolete.player.LyricsPopupOverlay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Cores da letra tiradas da capa ([artPath]) quando o tema dinâmico está ligado; null enquanto calcula,
 * sem capa ou desligado (aí valem as cores escolhidas pelo usuário).
 */
@Composable
internal fun rememberLyricsCoverPalette(artPath: String?, enabled: Boolean): LyricsPopupOverlay.CoverColors? {
    val palette by produceState<LyricsPopupOverlay.CoverColors?>(null, artPath, enabled) {
        value = if (!enabled || artPath.isNullOrBlank()) null
        else withContext(Dispatchers.IO) { LyricsPopupOverlay.coverColorsFor(artPath) }
    }
    return palette
}
