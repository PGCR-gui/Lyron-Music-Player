package com.tolete.player.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties

/**
 * Aviso sobre a mudança na API do Last.fm (01/12/2026). Mostrado uma vez e fixo nas configurações.
 * Tem duas versões com as mesmas 4 páginas: a padrão, sem palavrões, e o texto "sincero" original
 * (+12), que o usuário escolhe ver pelo botão.
 */
object LastFmNotice {
    const val PREFS = "tolete"
    const val PREF_SEEN = "lastfm_pro_notice_seen_v1"

    /** Texto original, sem censura. */
    val honestPages: List<String> = listOf(
        "O Last.fm é uma cachorra, e desde 1º de dezembro de 2026 eles mudaram a api pra que quase TUDO " +
            "que for feito na api exija uma conta pro de 5 dólares por mês, o que impacta diretamente no modo " +
            "retrospectiva do app que é uma das funções que eu mais tava mais alegre de incluir no app e usar.",
        "Como o app é usado só por mim e mais dois candango eu não vou assinar essa merda (além de que por ser " +
            "vibe coding, não sei como incluir a api secret no app sem deixá-lo vulnerável), então pra poder ter " +
            "o acesso aos scrobbles mais antigos a única solução é o usuário assinar um único mês pra Baixar o " +
            "histórico completo (e imediatamente cancelar esse assalto).",
        "Enquanto isso vou tentando fazer o app depender mais primariamente do arquivo csv e fazer backups dele " +
            "sempre antes de fazer uma mudança drástica (como rebaixar completamente) e ir incrementando arquivo " +
            "conforme faz scrobble.",
        "Também vou ver se há opções menos safadas pra usar de scrobble simultâneamente ou como alternativa standalone."
    )

    /** Versão sem palavrões (padrão). */
    val cleanPages: List<String> = listOf(
        "O Last.fm mudou as regras: desde 1º de dezembro de 2026, quase tudo o que é feito na API deles " +
            "passou a exigir uma conta Pro de 5 dólares por mês. Isso afeta diretamente o modo retrospectiva " +
            "do app, uma das funções que eu mais estava animado para incluir e usar.",
        "Como o app é usado só por mim e mais dois candangos, eu não vou assinar o Pro (além disso, por ser " +
            "vibe coding, não sei como incluir a API secret no app sem deixá-lo vulnerável). Então, para ter " +
            "acesso aos scrobbles mais antigos, a única solução é o usuário assinar um único mês para baixar o " +
            "histórico completo (e cancelar logo em seguida).",
        "Enquanto isso, vou tentando fazer o app depender mais primariamente do arquivo CSV e fazer backups " +
            "dele sempre antes de uma mudança drástica (como rebaixar completamente), além de ir incrementando " +
            "o arquivo conforme você faz scrobble.",
        "Também vou ver se há opções menos abusivas para usar de scrobble simultaneamente ou como " +
            "alternativa standalone."
    )

    const val TITLE_CLEAN = "Aviso importante: mudança na API do Last.fm"
    const val BUTTON_SHOW_HONEST = "Mostrar texto sincero (+12)"
    const val BUTTON_SHOW_CLEAN = "Mostrar versão sem palavrões"

    fun pages(honest: Boolean): List<String> = if (honest) honestPages else cleanPages

    fun fullText(honest: Boolean): String = pages(honest).joinToString("\n\n")
}

/** Botão discreto que alterna entre a versão sem palavrões e o texto sincero. */
@Composable
private fun NoticeToggleButton(honest: Boolean, onToggle: () -> Unit) {
    TextButton(onClick = onToggle) {
        Text(
            if (honest) LastFmNotice.BUTTON_SHOW_CLEAN else LastFmNotice.BUTTON_SHOW_HONEST,
            color = Color(0xFFFFB74D),
            fontSize = 13.sp
        )
    }
}

/** Caixa de aviso fixa no topo das configurações de scrobble. */
@Composable
fun LastFmNoticeBox(modifier: Modifier = Modifier) {
    val amber = Color(0xFFFFB74D)
    var honest by rememberSaveable { mutableStateOf(false) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = amber.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, amber.copy(alpha = 0.55f))
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                "Aviso importante: mudança na API do Last.fm",
                color = amber,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                LastFmNotice.fullText(honest),
                color = settingsTextColor(alpha = 0.85f),
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
            NoticeToggleButton(honest) { honest = !honest }
        }
    }
}

/** Pop-up de aviso importante, em páginas. [onFinished] é chamado ao concluir ou fechar. */
@Composable
fun LastFmNoticeDialog(onFinished: () -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    var honest by rememberSaveable { mutableStateOf(false) }
    val pages = LastFmNotice.pages(honest)
    val last = page == pages.lastIndex
    AlertDialog(
        onDismissRequest = onFinished,
        properties = DialogProperties(dismissOnClickOutside = false),
        containerColor = Color(0xFF1A1A22),
        title = {
            Text(
                "Aviso importante (${page + 1}/${pages.size})",
                color = Color(0xFFFFB74D),
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    pages[page],
                    color = settingsTextColor(alpha = 0.88f),
                    fontSize = 15.sp,
                    lineHeight = 21.sp
                )
                NoticeToggleButton(honest) { honest = !honest }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (last) onFinished() else page++ }) {
                Text(if (last) "Entendi" else "Próximo")
            }
        },
        dismissButton = {
            if (page > 0) {
                TextButton(onClick = { page-- }) { Text("Voltar") }
            }
        }
    )
}
