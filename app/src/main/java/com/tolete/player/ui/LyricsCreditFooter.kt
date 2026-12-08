package com.tolete.player.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tolete.player.data.LyricsCredit

/**
 * Crédito da fonte da letra (exigido pelo lrc.red): "Letra: lrc.red", com link para a página da
 * faixa. Não mostra nada se a letra da faixa não veio de uma fonte que peça crédito.
 */
@Composable
internal fun LyricsCreditFooter(trackId: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val version by LyricsCredit.version.collectAsStateWithLifecycle()
    val credit = remember(trackId, version) { LyricsCredit.get(context, trackId) }
    val uriHandler = LocalUriHandler.current
    if (credit != null) {
        Text(
            credit.label,
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 11.sp,
            textDecoration = if (credit.url != null) TextDecoration.Underline else null,
            modifier = modifier
                .then(
                    credit.url?.let { link -> Modifier.clickable { runCatching { uriHandler.openUri(link) } } }
                        ?: Modifier
                )
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
