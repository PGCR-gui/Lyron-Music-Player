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
 *
 * O valor guardado é um link (fonte online) ou um crédito em texto ("Letra sincronizada por X no
 * Lyron."), com link opcional: veja [textCredit] e [userCredit].
 */
object LyricsCredit {

    /** [text] preenchido = crédito em texto pronto; senão mostra "Letra: [name]". [url] = link (opcional). */
    data class Credit(val name: String, val url: String?, val text: String? = null) {
        val label: String get() = text ?: "Letra: $name"
    }

    private const val PREFS = "lyrics_credit"
    private const val TEXT_PREFIX = "text:"
    private const val SEP = '\u0001'

    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version.asStateFlow()

    /** Crédito em texto, com link opcional. */
    fun textCredit(text: String, url: String? = null): String =
        TEXT_PREFIX + text.trim() + (url?.takeIf { it.isNotBlank() }?.let { "$SEP$it" } ?: "")

    /** Marca d'água do próprio usuário: "Letra sincronizada por {nome} no Lyron." */
    fun userCredit(name: String, url: String? = null): String =
        textCredit("Letra sincronizada por ${name.trim()} no Lyron.", url)

    private const val EDITED_BY = " · Editado por "

    /**
     * Crédito a gravar depois de editar no app. A marca d'água que a letra já tem nunca é trocada:
     * com um nome, só acrescenta (ou atualiza) "Editado por {nome}". Letra sem marca ganha a do usuário.
     */
    fun forEdit(context: Context, trackId: String, editorName: String?): String? {
        val name = editorName?.trim().orEmpty()
        val existing = raw(context, trackId)
        val credit = existing?.let { parse(it) } ?: return name.takeIf { it.isNotEmpty() }?.let { userCredit(it) }
        if (name.isEmpty()) return existing
        val base = credit.label.substringBefore(EDITED_BY)
        // A própria pessoa que sincronizou não precisa aparecer duas vezes.
        if (base.equals("$USER_CREDIT_START $name no Lyron.", ignoreCase = true)) return existing
        return textCredit(base + EDITED_BY + name, credit.url)
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** [value] = link da fonte ou crédito em texto ([textCredit]/[userCredit]). */
    fun mark(context: Context, trackId: String, value: String) {
        if (trackId.isBlank() || value.isBlank()) return
        prefs(context).edit().putString(trackId, value).apply()
        _version.value = _version.value + 1
    }

    fun clear(context: Context, trackId: String) {
        val p = prefs(context)
        if (!p.contains(trackId)) return
        p.edit().remove(trackId).apply()
        _version.value = _version.value + 1
    }

    /** Valor bruto guardado (para regravar a letra mantendo o mesmo crédito). */
    fun raw(context: Context, trackId: String): String? =
        prefs(context).getString(trackId, null)?.takeIf { it.isNotBlank() }

    fun get(context: Context, trackId: String): Credit? {
        val raw = raw(context, trackId) ?: return null
        return parse(raw)
    }

    private val urlRegex = Regex("https?://\\S+")
    private const val USER_CREDIT_START = "Letra sincronizada por"

    /**
     * Linha de cabeçalho LRC com o crédito, gravada no topo do .lrc e das letras embutidas:
     * "[by:Letra: lrc.red https://…]" ou "[by:Letra sincronizada por X no Lyron. https://…]".
     * Assim o crédito acompanha a letra (outro aparelho, arquivo copiado, dados do app limpos).
     */
    fun headerLine(raw: String): String? {
        val credit = parse(raw) ?: return null
        val label = credit.label.replace('\n', ' ').replace(']', ')').trim()
        val url = credit.url?.replace(" ", "")?.replace("]", "%5D")
        return "[by:" + listOfNotNull(label.takeIf { it.isNotEmpty() }, url).joinToString(" ") + "]"
    }

    /**
     * Lê o crédito de um cabeçalho [headerLine] no começo do texto da letra e devolve o valor
     * bruto para [mark]; null se não houver, ou se o "[by:…]" for de outra ferramenta.
     */
    fun fromContent(text: String): String? {
        val head = text.removePrefix("\uFEFF").take(800)
        for (line in head.lineSequence()) {
            val t = line.trim()
            if (!t.startsWith("[by:", ignoreCase = true) || !t.endsWith("]")) continue
            val body = t.substring(4, t.length - 1).trim()
            val url = urlRegex.find(body)?.value?.replace("%5D", "]")
            val label = body.replace(urlRegex, "").trim().trim('-', '—', ' ').trim()
            return when {
                label.startsWith(USER_CREDIT_START, ignoreCase = true) || EDITED_BY in label -> textCredit(label, url)
                url != null -> url
                else -> null
            }
        }
        return null
    }

    private fun parse(raw: String): Credit? {
        if (raw.startsWith(TEXT_PREFIX)) {
            val body = raw.removePrefix(TEXT_PREFIX)
            val i = body.indexOf(SEP)
            val text = (if (i >= 0) body.substring(0, i) else body).takeIf { it.isNotBlank() } ?: return null
            val url = if (i >= 0) body.substring(i + 1).takeIf { it.isNotBlank() } else null
            return Credit(name = "Lyron", url = url, text = text)
        }
        val host = try { URL(raw).host.removePrefix("www.").lowercase() } catch (_: Exception) { return null }
        val name = when {
            host.endsWith("lrc.red") -> "lrc.red"
            host.endsWith("lrclib.net") -> "LRCLIB"
            host.endsWith("qq.com") -> "QQ Music"
            host.endsWith("163.com") -> "NetEase"
            host.endsWith("kugou.com") -> "KuGou"
            host.endsWith("github.com") -> "Lyron · GitHub"
            else -> host
        }
        return Credit(name = name, url = raw)
    }
}

/**
 * Tags de cabeçalho LRC gravadas pelo editor do Lyron quando a letra é sincronizada no app:
 *  - "[lyron:0.44.3]" = versão do Lyron usada para sincronizar (efeitos/recursos da letra);
 *  - "[length:03:25]" = duração da música (tag padrão do LRC), para comparar com o arquivo de áudio.
 * Ficam só dentro do .lrc/letra embutida; o index.json do repositório não precisa mudar.
 */
object LyronSyncTags {
    private val versionRegex = Regex("""^\[lyron:\s*([^\]]+?)\s*]$""", RegexOption.IGNORE_CASE)
    private val lengthRegex = Regex("""^\[length:\s*(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?\s*]$""", RegexOption.IGNORE_CASE)

    data class Parsed(val version: String?, val lengthSec: Int)

    fun versionLine(version: String): String? {
        val v = version.replace('\n', ' ').replace(']', ')').trim()
        return if (v.isEmpty() || v == "0") null else "[lyron:$v]"
    }

    fun lengthLine(durationMs: Long): String? {
        if (durationMs <= 0L) return null
        val total = (durationMs + 500L) / 1000L
        return "[length:%02d:%02d]".format(total / 60, total % 60)
    }

    /** Lê as tags no começo do texto da letra (até 800 caracteres, como o crédito). */
    fun parse(text: String): Parsed {
        var version: String? = null
        var length = 0
        for (line in text.removePrefix("\uFEFF").take(800).lineSequence()) {
            val t = line.trim()
            if (version == null) versionRegex.find(t)?.let { version = it.groupValues[1] }
            if (length == 0) lengthRegex.find(t)?.let {
                val sec = it.groupValues[1].toInt() * 60 + it.groupValues[2].toInt()
                val frac = it.groupValues[3]
                length = if (frac.isNotEmpty() && frac.padEnd(3, '0').take(3).toInt() >= 500) sec + 1 else sec
            }
        }
        return Parsed(version, length)
    }
}

/**
 * Crédito a gravar junto com a letra desta fonte. Letras do repositório do Lyron no GitHub com autor
 * (sync_by) saem como "Letra sincronizada por {autor} no Lyron."; as demais, com o link da fonte.
 */
fun LyricsSearchResult.creditValue(): String? {
    val by = syncedBy?.trim().orEmpty()
    return if (source == LyricsSource.LYRON_REPOSITORY && by.isNotEmpty())
        LyricsCredit.userCredit(by, sourceUrl)
    else sourceUrl
}
