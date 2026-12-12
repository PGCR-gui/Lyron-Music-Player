package com.tolete.player.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.launch

/**
 * Conteúdo de pop-up dividido em PÁGINAS para textos que não cabem na tela.
 *
 * Cada item de [blocks] é indivisível: uma página nunca corta um bloco ao meio (a menos que o
 * bloco sozinho seja maior que a janela). A janela tem no máximo [maxViewportFraction] da altura
 * da tela. Quando há mais de uma página aparecem os botões "‹ Página x de y ›"; também dá para
 * rolar com o dedo, e o indicador acompanha.
 */
@Composable
internal fun PagedDialogContent(
    blocks: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier,
    maxViewportFraction: Float = 0.5f
) {
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    var viewportPx by remember { mutableStateOf(0) }
    // índice do bloco -> (topo, base) em px dentro do conteúdo rolável
    val bounds = remember(blocks.size) { mutableStateMapOf<Int, Pair<Int, Int>>() }

    val pageStarts by remember(blocks.size) {
        derivedStateOf {
            if (viewportPx <= 0 || bounds.size < blocks.size) listOf(0)
            else computePageStarts(bounds, blocks.size, viewportPx)
        }
    }
    val currentPage by remember {
        derivedStateOf { pageStarts.indexOfLast { it <= scroll.value + 2 }.coerceAtLeast(0) }
    }

    Column(modifier) {
        Box(
            Modifier
                .heightIn(max = (screenHeightDp * maxViewportFraction).dp)
                .onSizeChanged { viewportPx = it.height }
        ) {
            Column(Modifier.verticalScroll(scroll)) {
                blocks.forEachIndexed { i, block ->
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { c ->
                                val top = c.positionInParent().y.toInt()
                                val pair = top to (top + c.size.height)
                                if (bounds[i] != pair) bounds[i] = pair
                            }
                    ) { block() }
                }
            }
        }
        if (pageStarts.size > 1) {
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    enabled = currentPage > 0,
                    onClick = { scope.launch { scroll.animateScrollTo(pageStarts[currentPage - 1]) } }
                ) { Text("‹ Anterior") }
                Text(
                    "Página ${currentPage + 1} de ${pageStarts.size}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                TextButton(
                    enabled = currentPage < pageStarts.size - 1,
                    onClick = {
                        scope.launch {
                            scroll.animateScrollTo(pageStarts[currentPage + 1].coerceAtMost(scroll.maxValue))
                        }
                    }
                ) { Text("Próxima ›") }
            }
        }
    }
}

/**
 * Início (em px) de cada página. Uma página termina antes do primeiro bloco que não cabe inteiro;
 * se um único bloco é maior que a janela, ele é dividido pela altura da janela. A última página
 * é ajustada para terminar exatamente no fim do conteúdo (único ponto que a rolagem alcança).
 */
private fun computePageStarts(
    bounds: Map<Int, Pair<Int, Int>>,
    count: Int,
    viewport: Int
): List<Int> {
    val total = (0 until count).maxOfOrNull { bounds[it]?.second ?: 0 } ?: 0
    if (total <= viewport) return listOf(0)
    val starts = mutableListOf(0)
    var start = 0
    while (total - start > viewport) {
        val overflowing = (0 until count).firstOrNull { i ->
            val (top, bottom) = bounds[i] ?: return@firstOrNull false
            top >= start && bottom > start + viewport
        }
        var next = start + viewport
        if (overflowing != null) {
            val top = bounds[overflowing]?.first ?: next
            if (top > start) next = top
        }
        if (next <= start) next = start + viewport
        starts += next
        start = next
    }
    // O fim do conteúdo é o máximo de rolagem: a última página não pode começar depois disso.
    val maxScroll = total - viewport
    val last = starts.lastIndex
    if (starts[last] > maxScroll) {
        starts[last] = maxScroll.coerceAtLeast(starts[last - 1] + 1)
    }
    return starts
}
