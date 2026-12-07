package com.tolete.player.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Letras do lrc.red (https://lrc.red/api): API gratuita, sem chave, com duas condições nos termos:
 *  1. Identificar o app: User-Agent com nome, link e e-mail de contato (senão o IP pode ser bloqueado).
 *  2. Creditar e linkar o lrc.red onde quer que os dados apareçam (ver [LyricsCredit]).
 *
 * Endpoints usados:
 *  - GET /search.json?q=...        → { "hits": [ { isrc, title, artist, album, year, duration, ... } ], "next": ... }
 *  - GET /s/{isrc}.json            → metadados da faixa
 *  - GET /s/{isrc}.ttml            → TTML com tempo por linha/palavra/sílaba, vozes e backing vocals
 * A chave de tudo é o ISRC. Se a faixa tiver ISRC nas tags, vai direto nela; senão busca por texto.
 */
internal object LrcRedClient {

    const val SITE = "https://lrc.red"

    /** Exigido pelos termos de uso: nome do app, link e e-mail para contato. */
    private const val CLIENT_ID = "LyronMusicPlayer/1.0 (https://linktr.ee/pgcrgui; pgcrgui@gmail.com)"

    private val jsonHeaders = mapOf("User-Agent" to CLIENT_ID)
    private val ttmlHeaders = mapOf("User-Agent" to CLIENT_ID, "Accept" to "application/ttml+xml, application/xml, text/xml, */*")

    private data class Hit(
        val isrc: String,
        val title: String,
        val artist: String,
        val album: String,
        val durationSec: Int
    )

    /** Página pública da faixa (o link do crédito). */
    fun pageUrl(isrc: String): String = "$SITE/s/$isrc"

    /**
     * Procura a faixa e devolve as letras (TTML já convertido) dos melhores [limit] resultados.
     * [isrc], quando conhecido (tag da faixa), pula a busca por texto.
     */
    suspend fun search(
        title: String,
        artist: String,
        limit: Int,
        isrc: String? = null
    ): List<LyricsSearchResult> = coroutineScope {
        findHits(title, artist, limit, isrc)
            .map { hit -> async(Dispatchers.IO) { fetchLyrics(hit) } }
            .awaitAll()
            .filterNotNull()
    }

    // ---------- Busca ----------

    private fun findHits(title: String, artist: String, limit: Int, isrc: String?): List<Hit> {
        cleanIsrc(isrc)?.let { code ->
            trackMeta(code)?.let { return listOf(it) }
        }
        val queries = buildList {
            if (artist.isNotBlank()) add("$title $artist")
            add(title)
        }
        for (q in queries) {
            val ranked = rank(searchHits(q), title, artist).take(limit)
            if (ranked.isNotEmpty()) return ranked
        }
        return emptyList()
    }

    private fun searchHits(query: String): List<Hit> {
        val body = LyricsHttp.get("$SITE/search.json?q=${LyricsFormat.enc(query)}", jsonHeaders) ?: return emptyList()
        val arr = try { JSONObject(body).optJSONArray("hits") } catch (_: Exception) { null } ?: return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.toHit() }
    }

    private fun trackMeta(isrc: String): Hit? {
        val body = LyricsHttp.get("$SITE/s/$isrc.json", jsonHeaders) ?: return null
        return try { JSONObject(body).toHit() } catch (_: Exception) { null }
    }

    private fun JSONObject.toHit(): Hit? {
        val code = optString("isrc").trim()
        if (code.isBlank()) return null
        return Hit(
            isrc = code,
            title = optString("title"),
            artist = optString("artist"),
            album = optString("album"),
            durationSec = optDouble("duration", 0.0).roundToInt()
        )
    }

    /** Só mantém quem tem o título parecido; entre eles, título igual e artista igual vêm primeiro. */
    private fun rank(hits: List<Hit>, title: String, artist: String): List<Hit> {
        val nt = norm(title)
        val na = norm(artist)
        fun titleRank(h: Hit): Int {
            val ht = norm(h.title)
            return when {
                ht == nt -> 0
                ht.isNotEmpty() && nt.isNotEmpty() && (ht.contains(nt) || nt.contains(ht)) -> 1
                else -> 2
            }
        }
        fun artistRank(h: Hit): Int {
            val ha = norm(h.artist)
            return if (na.isEmpty() || ha.contains(na) || (ha.isNotEmpty() && na.contains(ha))) 0 else 1
        }
        return hits.filter { titleRank(it) < 2 }
            .sortedBy { titleRank(it) * 2 + artistRank(it) }
    }

    // ---------- Letra ----------

    private fun fetchLyrics(hit: Hit): LyricsSearchResult? {
        val ttml = LyricsHttp.get("$SITE/s/${hit.isrc}.ttml", ttmlHeaders)?.takeIf { it.isNotBlank() } ?: return null
        val lines = LyricsExtractor.parseTtml(ttml)
        if (lines.isEmpty()) return null
        val result = LyricsFormat.build(
            source = LyricsSource.LRC_RED,
            id = hit.isrc,
            trackName = hit.title,
            artistName = hit.artist,
            albumName = hit.album,
            durationSec = hit.durationSec,
            rawLines = lines
        ) ?: return null
        return result.copy(sourceUrl = pageUrl(hit.isrc))
    }

    // ---------- Utilidades ----------

    /** ISRC = 12 caracteres alfanuméricos (CC-XXX-YY-NNNNN, com ou sem hífens). */
    private fun cleanIsrc(raw: String?): String? {
        val s = raw?.filter { it.isLetterOrDigit() }?.uppercase(Locale.ROOT) ?: return null
        return s.takeIf { it.length == 12 }
    }

    private fun norm(s: String): String = s.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }
}
