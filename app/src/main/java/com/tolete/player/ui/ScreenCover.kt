package com.tolete.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import kotlinx.coroutines.delay

/** true enquanto a tela está totalmente escondida por outra (animações devem parar). */
internal val LocalScreenCovered = compositionLocalOf<State<Boolean>> { mutableStateOf(false) }

/** Só vira true depois da animação de entrada da tela de cima; volta a false na hora ao fechar. */
@Composable
internal fun rememberSettled(visible: Boolean): Boolean {
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) {
            delay(500)
            settled = true
        } else settled = false
    }
    return visible && settled
}

/** Não desenha o conteúdo enquanto coberto. O estado (rolagem, campos etc.) continua vivo. */
@Composable
internal fun CoverableLayer(covered: Boolean, content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    val state = rememberUpdatedState(covered)
    CompositionLocalProvider(LocalScreenCovered provides state) {
        Box(Modifier.drawWithContent { if (!state.value) drawContent() }) { content() }
    }
}

/** Fundo animado isolado: cada quadro refaz só este Box, não a tela que o contém. */
@Composable
internal fun FloatingGradientBackground(colors: AppColors, modifier: Modifier) {
    Box(modifier.background(rememberFloatingGradient(colors)))
}
