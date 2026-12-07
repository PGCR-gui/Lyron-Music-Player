package com.tolete.player.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.URL

/**
 * Guarda de onde veio a letra salva de cada faixa (todas as fontes levam o selo com link; o lrc.red
 * exige). Os termos do lrc.red pedem crédito com link "onde quer que seus dados sejam mostrados";
 * como a letra é gravada no .lrc/tags (que não guardam a origem), a origem fica aqui, por id da faixa.
 * Qualquer gravação de letra sem crédito (editor, outra fonte) apaga a marca.
 */
object LyricsCredit {

    data class Credit(val name: String, val url: String)

    private const val PREFS = "lyrics_credit"

    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version.asStateFlow()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun mark(context: Context, trackId: String, url: String) {
        if (trackId.isBlank() || url.isBlank()) return
        prefs(context).edit().putString(trackId, url).apply()
        _version.value = _version.value + 1
    }

    fun clear(context: Context, trackId: String) {
        val p = prefs(context)
        if (!p.contains(trackId)) return
        p.edit().remove(trackId).apply()
        _version.value = _version.value + 1
    }

    fun get(context: Context, trackId: String): Credit? {
        val url = prefs(context).getString(trackId, null)?.takeIf { it.isNotBlank() } ?: return null
        val host = try { URL(url).host.removePrefix("www.").lowercase() } catch (_: Exception) { return null }
        val name = when {
            host.endsWith("lrc.red") -> "lrc.red"
            host.endsWith("lrclib.net") -> "LRCLIB"
            host.endsWith("qq.com") -> "QQ Music"
            host.endsWith("163.com") -> "NetEase"
            host.endsWith("kugou.com") -> "KuGou"
            host.endsWith("github.com") -> "Lyron · GitHub"
            else -> host
        }
        return Credit(name = name, url = url)
    }
}
