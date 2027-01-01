package com.tolete.player.data

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Cliente da API pública https://artwork.m8tec.top
 *
 * Retorna URLs HLS (.m3u8). Em vez de converter com FFmpegKit (pesado e ausente no app —
 * o FFmpeg do Media3 só decodifica áudio/DSF), gravamos a URL HLS e o ExoPlayer toca direto.
 * Zero MB a mais no APK.
 */
object AnimatedArtworkClient {
    private const val TAG = "AnimatedArtwork"
    const val BASE = "https://artwork.m8tec.top"
    private const val SEARCH = "$BASE/api/v1/artwork/search"

    data class Result(
        val artist: String,
        val album: String,
        val urlSquare: String?,
        val urlTall: String?,
        val isCached: Boolean
    ) {
        val hasAny: Boolean get() = !urlSquare.isNullOrBlank() || !urlTall.isNullOrBlank()
    }

    suspend fun search(
        artist: String,
        album: String,
        title: String? = null
    ): Result? = withContext(Dispatchers.IO) {
        val a = artist.trim()
        val b = album.trim()
        if (a.isBlank() || b.isBlank()) return@withContext null

        val first = searchOnce(a, b, title?.trim()?.ifBlank { null })
        if (first != null && first.hasAny) return@withContext first
        if (!title.isNullOrBlank()) {
            val second = searchOnce(a, b, null)
            if (second != null && second.hasAny) return@withContext second
        }
        first
    }

    private fun searchOnce(artist: String, album: String, title: String?): Result? {
        return try {
            val q = buildString {
                append("artist=").append(URLEncoder.encode(artist, "UTF-8"))
                append("&album=").append(URLEncoder.encode(album, "UTF-8"))
                if (!title.isNullOrBlank()) {
                    append("&title=").append(URLEncoder.encode(title, "UTF-8"))
                }
            }
            val conn = (URL("$SEARCH?$q").openConnection() as HttpURLConnection).apply {
                connectTimeout = 12_000
                readTimeout = 25_000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "LyronMusicPlayer/1.0")
            }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()
            if (code !in 200..299) {
                Log.w(TAG, "search HTTP $code: $body")
                return null
            }
            val json = JSONObject(body)
            if (json.has("message") && !json.has("url") && !json.has("url_tall")) {
                return null
            }
            Result(
                artist = json.optString("artist", artist),
                album = json.optString("album", album),
                urlSquare = json.optString("url").takeIf { it.isNotBlank() },
                urlTall = json.optString("url_tall").takeIf { it.isNotBlank() },
                isCached = json.optBoolean("isCached", false)
            )
        } catch (e: Exception) {
            Log.e(TAG, "search failed", e)
            null
        }
    }

    /**
     * "Salva" a capa animada: grava a URL HLS (ou a variante escolhida).
     * O player (ExoPlayer) reproduz o stream sem conversão local.
     *
     * [maxHeight] fica registrado no sufixo da preferência só como metadado;
     * o HLS adaptativo do Apple Music escolhe a faixa disponível na rede.
     * (Converter offline com FFmpegKit full aumentaria dezenas de MB no APK.)
     */
    suspend fun downloadToCache(
        context: Context,
        m3u8Url: String,
        albumKey: String,
        preferTall: Boolean = false,
        maxHeight: Int? = null
    ): Uri? = withContext(Dispatchers.IO) {
        try {
            if (m3u8Url.isBlank()) return@withContext null
            // Checagem leve: URL parece HLS e responde
            val head = try {
                val c = (URL(m3u8Url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "LyronMusicPlayer/1.0")
                }
                val ok = c.responseCode in 200..399
                c.disconnect()
                ok
            } catch (_: Exception) {
                true // se a checagem falhar, ainda tenta salvar a URL
            }
            if (!head) {
                Log.w(TAG, "HLS não acessível: $m3u8Url")
            }
            // Prefixo artificial para o player reconhecer stream remoto de capa
            // (só a URL real importa para o ExoPlayer)
            Uri.parse(m3u8Url)
        } catch (e: Exception) {
            Log.e(TAG, "save url failed", e)
            null
        }
    }
}
