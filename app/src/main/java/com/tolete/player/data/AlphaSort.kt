package com.tolete.player.data

import java.text.Normalizer
import java.util.Locale

/**
 * Chaves usadas para organizar músicas, artistas e álbuns em ordem alfabética
 * (listas, grupos e o índice lateral A–Z).
 *
 * Com `firstLetterOrder` ativo — opção "Ordem alfabética pela primeira letra" em
 * Configurações › Biblioteca — textos que começam com caracteres que não são letras
 * nem números (`&`, `(`, `'`, `-`, `♪`…) são organizados pela primeira letra, e as
 * letras acentuadas valem pela letra base ("Ébola" conta como E, "Ñ" como N).
 * Números não mudam: um texto que começa por dígito continua ordenado pelo dígito.
 *
 * Também são ignorados, no começo, os caracteres de escrita asiática (kanji/hanzi, hiragana,
 * katakana, hangul, bopomofo): "東京 Tokyo" é organizado como "Tokyo". Se o texto inteiro for em
 * escrita asiática, ele mantém os caracteres (ordem entre si) e cai no grupo `#` do índice.
 *
 * Desligado, vale o texto como está (só minúsculas), exatamente como antes.
 */
object AlphaSort {

    /** Artigos a ignorar no começo (já normalizados, minúsculos). Vazio = desligado. */
    @Volatile private var articles: List<String> = emptyList()

    /**
     * Liga/desliga a opção "Ignorar artigos" (Configurações › Biblioteca). [csv] é a lista
     * separada por vírgula (ex.: "O, A, OS, AS, The").
     */
    fun configureArticles(enabled: Boolean, csv: String) {
        articles = if (!enabled) emptyList() else csv.split(',')
            .map { normalize(it.trim()) }
            .filter { it.isNotEmpty() }
            .distinct()
            .sortedByDescending { it.length }
    }

    /** Remove um artigo inicial seguido de espaço ("the beatles" → "beatles"). */
    private fun stripArticle(k: String): String {
        val list = articles
        if (list.isEmpty()) return k
        for (a in list) {
            if (k.length > a.length + 1 && k.startsWith(a) && k[a.length].isWhitespace()) {
                val rest = k.substring(a.length + 1).trimStart()
                if (rest.isNotEmpty()) return rest
            }
        }
        return k
    }

    /** Diacríticos que sobram depois de decompor (NFD): acentos, cedilha, til… */
    private val marks = Regex("\\p{M}")

    /** Escritas do Leste Asiático ignoradas no começo do texto quando a opção está ligada. */
    private fun isEastAsianScript(cp: Int): Boolean {
        // "ー" (barra de vogal longa do katakana) tem escrita "comum", mas só aparece junto de kana.
        if (cp == 0x30FC || cp == 0xFF70) return true
        return when (Character.UnicodeScript.of(cp)) {
            Character.UnicodeScript.HAN,
            Character.UnicodeScript.HIRAGANA,
            Character.UnicodeScript.KATAKANA,
            Character.UnicodeScript.HANGUL,
            Character.UnicodeScript.BOPOMOFO -> true
            else -> false
        }
    }

    /** Minúsculas sem acentos/diacríticos. */
    fun normalize(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(marks, "")
            .lowercase(Locale.ROOT)

    /**
     * Chave de ordenação de [text]. Sempre minúscula; com [firstLetterOrder] ativo,
     * desconsidera os caracteres iniciais que não são letras nem números.
     */
    fun key(text: String?, firstLetterOrder: Boolean): String {
        val raw = text?.trim().orEmpty()
        if (raw.isEmpty()) return raw
        if (!firstLetterOrder) return stripArticle(raw.lowercase(Locale.ROOT))
        val norm = normalize(raw)
        // 1) só símbolos/pontuação (comportamento original)
        var start = 0
        while (start < norm.length && !norm[start].isLetterOrDigit()) start++
        // 2) além disso, kanji/kana/hangul no começo (por code point: kanji raros são pares substitutos)
        var asianStart = 0
        while (asianStart < norm.length) {
            val cp = norm.codePointAt(asianStart)
            if (Character.isLetterOrDigit(cp) && !isEastAsianScript(cp)) break
            asianStart += Character.charCount(cp)
        }
        // Nada restou depois de pular a escrita asiática (nome todo em kanji/kana): mantém os
        // caracteres para os nomes ainda se ordenarem entre si, em vez de virarem uma chave vazia.
        val from = if (asianStart < norm.length) asianStart else start
        return stripArticle(if (from == 0) norm else norm.substring(from))
    }

    /**
     * Letra do índice lateral (A–Z; qualquer outra coisa vira `#`) da posição [position]
     * da chave de [text]. Usado pelo trilho de letras e pelo trilho de prefixos (DA, DB…).
     */
    fun indexLetter(text: String?, position: Int, firstLetterOrder: Boolean): Char {
        val c = key(text, firstLetterOrder).getOrNull(position) ?: return '#'
        // "É" vale como E no índice também quando a opção está desligada (como sempre foi).
        val base = normalize(c.toString()).firstOrNull() ?: return '#'
        return if (base in 'a'..'z') base.uppercaseChar() else '#'
    }
}
