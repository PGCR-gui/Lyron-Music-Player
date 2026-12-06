package com.tolete.player.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.tolete.player.MainActivity
import com.tolete.player.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.BufferedWriter
import java.io.File
import java.io.FileWriter
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.coroutineContext

/**
 * Histórico local de scrobbles em `/storage/emulated/0/Lyron/scrobbles history.csv`.
 *
 * É a fonte principal do dashboard "Scrobbles" (lista, dados, perfil, retrospectiva) e do info card.
 * Cada scrobble feito no app é acrescentado aqui automaticamente; o Last.fm só é consultado
 * quando o usuário pede para importar/atualizar o histórico (exige conta Pro desde 01/12/2026).
 * Antes de mudanças drásticas (ex.: rebaixar tudo) o arquivo é copiado para `scrobbles history.csv.bak`.
 */
object LastFmHistoryStore {

    private const val CHANNEL_ID = "lyron_lastfm_history_sync"
    private const val NOTIF_ID = 7066
    private const val PREFS = "tolete"
    private const val KEY_LAST_UTS = "lastfm_history_last_uts"
    private const val KEY_LAST_SYNC_MS = "lastfm_history_last_sync_ms"
    private const val KEY_TOTAL = "lastfm_history_total"

    private val CSV_HEADER = "epochMs,artist,track,album"

    const val FILE_NAME = "scrobbles history.csv"
    const val BACKUP_SUFFIX = ".bak"
    /** Nomes usados em versões anteriores; o arquivo é renomeado automaticamente. */
    private val LEGACY_NAMES = listOf("lastfm history.csv", "lastfm_history.csv")
    private val WS = Regex("\\s+")

    /** Sobe a cada alteração do arquivo (novo scrobble, importação) para as telas recarregarem. */
    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version.asStateFlow()

    data class SyncProgress(
        val running: Boolean = false,
        val page: Int = 0,
        val totalPages: Int = 0,
        val imported: Int = 0,
        val message: String = ""
    )

    private val _progress = MutableStateFlow(SyncProgress())
    val progress: StateFlow<SyncProgress> = _progress.asStateFlow()

    private val running = AtomicBoolean(false)

    private fun dir(): File {
        val d = File("/storage/emulated/0/Lyron")
        if (!d.exists()) d.mkdirs()
        return d
    }

    fun csvFile(): File {
        val d = dir()
        val current = File(d, FILE_NAME)
        if (current.exists()) return current
        for (name in LEGACY_NAMES) {
            val legacy = File(d, name)
            if (!legacy.exists()) continue
            // Migra o nome antigo (e o backup antigo, se houver) para o novo.
            try {
                synchronized(this) {
                    if (!current.exists()) {
                        if (!legacy.renameTo(current)) {
                            legacy.copyTo(current, overwrite = false)
                            legacy.delete()
                        }
                    }
                    val oldBak = File(d, name + BACKUP_SUFFIX)
                    val newBak = File(d, FILE_NAME + BACKUP_SUFFIX)
                    if (oldBak.exists() && !newBak.exists()) oldBak.renameTo(newBak)
                }
            } catch (_: Exception) {
                return if (current.exists()) current else legacy
            }
            return if (current.exists()) current else legacy
        }
        return current
    }

    fun backupFile(): File = csvFile().let { File(it.parentFile, it.name + BACKUP_SUFFIX) }

    /**
     * Copia o CSV atual para `<nome>.bak` ao lado dele. Nunca troca um backup existente por um
     * arquivo vazio (só cabeçalho). Retorna true se o backup foi gravado.
     */
    fun backup(): Boolean = synchronized(this) {
        try {
            val src = csvFile()
            if (!src.exists() || scrobbleCount() == 0) return false
            val dst = File(src.parentFile, src.name + BACKUP_SUFFIX)
            val tmp = File(src.parentFile, dst.name + ".tmp")
            src.copyTo(tmp, overwrite = true)
            if (!tmp.renameTo(dst)) {
                tmp.copyTo(dst, overwrite = true)
                tmp.delete()
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun norm(s: String): String =
        Normalizer.normalize(s.trim().replace(WS, " "), Normalizer.Form.NFC)
            .lowercase(Locale.ROOT)
            .filter { it.isLetterOrDigit() || it.isWhitespace() }
            .replace(WS, " ")
            .trim()

    fun normalizeKey(artist: String, track: String): String = norm(artist) + "\u0000" + norm(track)

    // Chave "frouxa": ignora o que o Last.fm costuma corrigir/cortar (feat., texto entre parênteses/colchetes
    // e artistas extras). Só entra como alternativa quando a chave exata não acha nada.
    private val BRACKETED = Regex("\\s*[\\(\\[\\{][^\\)\\]\\}]*[\\)\\]\\}]")
    private val FEAT = Regex("(?i)\\s+(feat\\.?|ft\\.?|featuring)\\s+.*$")
    private val ARTIST_SPLIT = Regex("\\s*(;|,|/|&|\\sx\\s|\\s×\\s)\\s*")

    private fun looseArtist(artist: String): String =
        norm(artist.replace(BRACKETED, "").replace(FEAT, "").split(ARTIST_SPLIT).first())

    fun looseKey(artist: String, track: String): String =
        looseArtist(artist) + "\u0000" + norm(track.replace(BRACKETED, "").replace(FEAT, ""))

    // ---------------------------------------------------------------------------------------
    // Índice em memória + estatísticas calculadas só a partir do CSV
    // ---------------------------------------------------------------------------------------

    class Entry(val ts: Long, val artist: String, val track: String, val album: String) {
        val artistKey: String = norm(artist)
        val trackKey: String = normalizeKey(artist, track)
        val albumKey: String = if (album.isBlank()) "" else normalizeKey(artist, album)
    }

    private class Index(val stamp: Long, val size: Long, val entries: List<Entry>)

    @Volatile private var index: Index? = null

    /** Todos os scrobbles do CSV, mais recentes primeiro. Cacheado até o arquivo mudar. */
    fun entries(): List<Entry> {
        val file = csvFile()
        if (!file.exists() || file.length() == 0L) return emptyList()
        val stamp = file.lastModified()
        val size = file.length()
        index?.let { if (it.stamp == stamp && it.size == size) return it.entries }
        val parsed = synchronized(this) {
            readAllQuads(file).map { Entry(it.ts, it.artist, it.track, it.album) }
                .sortedByDescending { it.ts }
        }
        index = Index(stamp, size, parsed)
        return parsed
    }

    /** Scrobbles com [fromSec] <= tempo < [toSec] (epoch segundos). */
    fun countBetween(fromSec: Long, toSec: Long): Int {
        val f = fromSec * 1000L
        val t = toSec * 1000L
        var c = 0
        for (e in entries()) if (e.ts >= f && e.ts < t) c++
        return c
    }

    /** Ranking no intervalo [fromSec, toSec) — ambos null = histórico inteiro. */
    fun chart(
        kind: LastFmClient.ChartKind,
        fromSec: Long?,
        toSec: Long?,
        limit: Int = 0
    ): List<LastFmClient.ChartItem> {
        val f = fromSec?.times(1000L) ?: Long.MIN_VALUE
        val t = toSec?.times(1000L) ?: Long.MAX_VALUE
        class Acc(val name: String, val artist: String, var plays: Int)
        val map = HashMap<String, Acc>()
        for (e in entries()) {
            if (e.ts < f || e.ts >= t) continue
            val (key, name, artist) = when (kind) {
                LastFmClient.ChartKind.ARTISTS -> Triple(e.artistKey, e.artist, "")
                LastFmClient.ChartKind.TRACKS -> Triple(e.trackKey, e.track, e.artist)
                LastFmClient.ChartKind.ALBUMS -> Triple(e.albumKey, e.album, e.artist)
            }
            if (key.isEmpty() || name.isBlank()) continue
            val acc = map[key]
            if (acc == null) map[key] = Acc(name, artist, 1) else acc.plays++
        }
        val sorted = map.values
            .sortedWith(compareByDescending<Acc> { it.plays }.thenBy { it.name.lowercase(Locale.ROOT) })
            .map { LastFmClient.ChartItem(it.name, it.artist, it.plays) }
        return if (limit > 0) sorted.take(limit) else sorted
    }

    data class Summary(
        val plays: Long,
        val artists: Long,
        val albums: Long,
        val tracks: Long,
        val firstMs: Long?
    )

    fun summary(): Summary {
        val all = entries()
        val artists = HashSet<String>()
        val albums = HashSet<String>()
        val tracks = HashSet<String>()
        var first: Long? = null
        for (e in all) {
            if (e.artistKey.isNotEmpty()) artists.add(e.artistKey)
            if (e.albumKey.isNotEmpty()) albums.add(e.albumKey)
            tracks.add(e.trackKey)
            if (e.ts > 0L && (first == null || e.ts < first!!)) first = e.ts
        }
        return Summary(all.size.toLong(), artists.size.toLong(), albums.size.toLong(), tracks.size.toLong(), first)
    }

    fun trackPlays(artist: String, track: String): Int = timesFor(artist, track).size

    fun artistPlays(artist: String): Int {
        val key = norm(artist)
        if (key.isEmpty()) return 0
        val all = entries()
        val exact = all.count { it.artistKey == key }
        if (exact > 0) return exact
        val loose = looseArtist(artist)
        return if (loose.isEmpty()) 0 else all.count { looseArtist(it.artist) == loose }
    }

    fun albumPlays(artist: String, album: String): Int {
        if (album.isBlank()) return 0
        val key = normalizeKey(artist, album)
        val all = entries()
        val exact = all.count { it.albumKey == key }
        if (exact > 0) return exact
        val loose = looseKey(artist, album)
        return all.count { it.album.isNotBlank() && looseKey(it.artist, it.album) == loose }
    }

    /**
     * Timestamps (ms) de uma faixa, mais recentes primeiro. Tenta a chave exata e, se nada casar
     * (o Last.fm autocorrige nomes: feat., parênteses, artistas extras), a chave frouxa.
     */
    private fun timesFor(artist: String, track: String): List<Long> {
        val key = normalizeKey(artist, track)
        if (key == "\u0000") return emptyList()
        val all = entries()
        if (all.isEmpty()) return emptyList()
        val exact = all.filter { it.trackKey == key }
        if (exact.isNotEmpty()) return exact.map { it.ts }
        val loose = looseKey(artist, track)
        if (loose == "\u0000") return emptyList()
        return all.filter { looseKey(it.artist, it.track) == loose }.map { it.ts }
    }

    suspend fun playTimes(artist: String, track: String): List<Long> =
        withContext(Dispatchers.IO) { timesFor(artist, track) }

    /** Timestamps (ms) de todas as faixas de um artista, mais recentes primeiro (mesma lógica de [artistPlays]). */
    fun artistTimes(artist: String): List<Long> {
        val key = norm(artist)
        if (key.isEmpty()) return emptyList()
        val all = entries()
        val exact = all.filter { it.artistKey == key }
        if (exact.isNotEmpty()) return exact.map { it.ts }
        val loose = looseArtist(artist)
        return if (loose.isEmpty()) emptyList() else all.filter { looseArtist(it.artist) == loose }.map { it.ts }
    }

    /** Timestamps (ms) de todas as faixas de um álbum, mais recentes primeiro (mesma lógica de [albumPlays]). */
    fun albumTimes(artist: String, album: String): List<Long> {
        if (album.isBlank()) return emptyList()
        val key = normalizeKey(artist, album)
        val all = entries()
        val exact = all.filter { it.albumKey == key }
        if (exact.isNotEmpty()) return exact.map { it.ts }
        val loose = looseKey(artist, album)
        return all.filter { it.album.isNotBlank() && looseKey(it.artist, it.album) == loose }.map { it.ts }
    }

    /** Quantidade de scrobbles no CSV local (linhas sem o cabeçalho). */
    fun scrobbleCount(): Int {
        val file = csvFile()
        if (!file.exists() || file.length() == 0L) return 0
        return try {
            file.bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.drop(1).count { it.isNotBlank() }
            }
        } catch (_: Exception) { 0 }
    }

    /**
     * Fatia do CSV local: [limit] scrobbles a partir de [offset] (0 = mais recente).
     * O arquivo guarda os mais recentes primeiro.
     */
    fun scrobblePage(offset: Int, limit: Int): List<LastFmClient.ScrobbleItem> {
        val file = csvFile()
        if (limit <= 0 || !file.exists() || file.length() == 0L) return emptyList()
        val out = ArrayList<LastFmClient.ScrobbleItem>(limit)
        try {
            file.bufferedReader(Charsets.UTF_8).useLines { lines ->
                var idx = 0
                for (line in lines.drop(1)) {
                    if (line.isBlank()) continue
                    if (idx++ < offset) continue
                    if (out.size >= limit) break
                    val cells = parseCsv(line)
                    if (cells.size < 3) continue
                    val ts = cells[0].toLongOrNull() ?: continue
                    out.add(
                        LastFmClient.ScrobbleItem(
                            title = cells[2],
                            artist = cells[1],
                            album = cells.getOrNull(3)?.takeIf { it.isNotBlank() },
                            dateMs = ts,
                            nowPlaying = false
                        )
                    )
                }
            }
        } catch (_: Exception) { }
        return out
    }

    fun recentScrobbles(limit: Int): List<LastFmClient.ScrobbleItem> = scrobblePage(0, limit)

    fun firstAndLast(artist: String, track: String): Pair<Long?, Long?> {
        val times = timesFor(artist, track)
        return times.minOrNull() to times.maxOrNull()
    }

    fun appendScrobble(context: Context, artist: String, track: String, album: String?, epochMs: Long) {
        if (artist.isBlank() || track.isBlank() || epochMs <= 0L) return
        try {
            val file = csvFile()
            synchronized(this) {
                val line = listOf(
                    epochMs.toString(),
                    artist,
                    track,
                    album.orEmpty()
                ).joinToString(",") { csvEscape(it) }
                if (!file.exists() || file.length() == 0L) {
                    file.writeText(CSV_HEADER + "\n" + line + "\n", Charsets.UTF_8)
                } else {
                    // O arquivo é "mais recente primeiro": o novo scrobble entra logo após o cabeçalho.
                    val tmp = File(file.parentFile, file.name + ".tmp")
                    tmp.bufferedWriter(Charsets.UTF_8).use { w ->
                        w.append(CSV_HEADER).append('\n')
                        w.append(line).append('\n')
                        file.bufferedReader(Charsets.UTF_8).useLines { ls ->
                            for (l in ls.drop(1)) if (l.isNotBlank()) w.append(l).append('\n')
                        }
                    }
                    if (!tmp.renameTo(file)) {
                        tmp.copyTo(file, overwrite = true)
                        tmp.delete()
                    }
                }
            }
            // Não avança KEY_LAST_UTS: o cursor só anda no sync com a API, senão scrobbles feitos
            // em outros dispositivos antes deste ficariam de fora do download incremental.
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            p.edit().putInt(KEY_TOTAL, p.getInt(KEY_TOTAL, 0) + 1).apply()
            _version.value = _version.value + 1
        } catch (_: Exception) { }
    }

    fun stats(context: Context): Pair<Long, Int> {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return p.getLong(KEY_LAST_SYNC_MS, 0L) to p.getInt(KEY_TOTAL, 0)
    }

    /**
     * Baixa o histórico (completo ou incremental desde o último uts).
     * [full] = true ignora o cursor e reescreve o arquivo.
     */
    suspend fun sync(context: Context, user: String, full: Boolean = false): Boolean {
        if (user.isBlank()) return false
        if (!running.compareAndSet(false, true)) return false
        val app = context.applicationContext
        ensureChannel(app)
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        try {
            val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val csvMissing = csvFile().let { !it.exists() || it.length() == 0L }
            val fromUts = if (full || csvMissing) null else prefs.getLong(KEY_LAST_UTS, 0L).takeIf { it > 0L }
            _progress.value = SyncProgress(true, 0, 0, 0, "Iniciando…")
            notify(nm, app, "Sincronizando Last.fm…", "Preparando", 0, 0, ongoing = true)

            val collected = ArrayList<Quad>(4096)
            var page = 1
            var totalPages = 1
            var newestUts = fromUts ?: 0L
            var imported = 0

            while (coroutineContext.isActive) {
                val r = LastFmClient.getScrobblePage(
                    user = user,
                    page = page,
                    limit = 200,
                    fromSec = fromUts?.let { it + 1 }
                )
                if (r == null) {
                    // Não grava nada: um CSV parcial/vazio por cima do histórico bom seria pior que falhar.
                    val reason = LastFmClient.lastError ?: "sem resposta do Last.fm"
                    val pageInfo = if (page > 1) " (na página $page)" else ""
                    _progress.value = SyncProgress(false, page, totalPages, imported, "Erro: $reason$pageInfo")
                    notify(nm, app, "Falha no sync Last.fm", "$reason$pageInfo", 0, 0, ongoing = false)
                    return false
                }
                totalPages = r.totalPages.coerceAtLeast(1)
                for (item in r.items) {
                    if (item.nowPlaying) continue
                    val ts = item.dateMs ?: continue
                    val uts = ts / 1000L
                    if (uts > newestUts) newestUts = uts
                    collected.add(Quad(ts, item.artist, item.title, item.album.orEmpty()))
                    imported++
                }
                _progress.value = SyncProgress(
                    true, page, totalPages, imported,
                    "Página $page de $totalPages"
                )
                notify(
                    nm, app,
                    "Sincronizando Last.fm…",
                    "Página $page/$totalPages · $imported scrobbles",
                    page, totalPages,
                    ongoing = true
                )
                if (page >= totalPages) break
                page++
                // Pausa leve para não estourar rate limit
                kotlinx.coroutines.delay(120)
            }

            if (!coroutineContext.isActive) {
                _progress.value = SyncProgress(false, message = "Cancelado")
                nm.cancel(NOTIF_ID)
                return false
            }

            withContext(Dispatchers.IO) {
                synchronized(this@LastFmHistoryStore) {
                    val file = csvFile()
                    if (!full && collected.isEmpty()) {
                        // Nada novo no Last.fm: não reescreve o arquivo à toa.
                        prefs.edit().putLong(KEY_LAST_SYNC_MS, System.currentTimeMillis()).apply()
                        return@synchronized
                    }
                    val existing = readAllQuads(file)
                    // Mudança drástica (rebaixar tudo): guarda uma cópia .bak antes de reescrever.
                    if (full && existing.isNotEmpty()) backup()
                    // União sem duplicados (inclusive os que o scrobbler gravou localmente), mais recente
                    // primeiro. Nunca descarta o que já está no arquivo: o Last.fm pode devolver menos.
                    val seen = HashSet<String>()
                    val merged = ArrayList<Quad>(collected.size + existing.size)
                    for (q in collected) if (seen.add(dedupKey(q))) merged.add(q)
                    for (q in existing) if (seen.add(dedupKey(q))) merged.add(q)
                    merged.sortByDescending { it.ts }
                    // Escrita atômica: arquivo temporário + rename, para uma falha no meio não corromper o CSV.
                    val tmp = File(file.parentFile, file.name + ".tmp")
                    tmp.bufferedWriter(Charsets.UTF_8).use { w ->
                        w.append(CSV_HEADER).append('\n')
                        for (q in merged) w.append(csvLine(q)).append('\n')
                    }
                    if (!tmp.renameTo(file)) {
                        tmp.copyTo(file, overwrite = true)
                        tmp.delete()
                    }
                    prefs.edit()
                        .putLong(KEY_LAST_UTS, maxOf(newestUts, prefs.getLong(KEY_LAST_UTS, 0L)))
                        .putLong(KEY_LAST_SYNC_MS, System.currentTimeMillis())
                        .putInt(KEY_TOTAL, merged.size)
                        .apply()
                }
            }
            _version.value = _version.value + 1

            _progress.value = SyncProgress(false, totalPages, totalPages, imported, "Concluído · $imported novos")
            notify(nm, app, "Histórico Last.fm atualizado", "$imported scrobbles processados", 0, 0, ongoing = false)
            return true
        } catch (e: Exception) {
            _progress.value = SyncProgress(false, message = "Erro: ${e.message}")
            notify(nm, app, "Falha no sync Last.fm", e.message ?: "erro", 0, 0, ongoing = false)
            return false
        } finally {
            running.set(false)
        }
    }

    private fun dedupKey(q: Quad) = "${q.ts / 1000L}|${normalizeKey(q.artist, q.track)}"

    private fun readAllQuads(file: File): List<Quad> {
        if (!file.exists() || file.length() == 0L) return emptyList()
        val out = ArrayList<Quad>(4096)
        file.bufferedReader(Charsets.UTF_8).useLines { lines ->
            for (line in lines.drop(1)) {
                if (line.isBlank()) continue
                val c = parseCsv(line)
                if (c.size < 3) continue
                val ts = c[0].toLongOrNull() ?: continue
                out.add(Quad(ts, c[1], c[2], c.getOrNull(3).orEmpty()))
            }
        }
        return out
    }

    /** Roda o sync incremental; se já houver um em andamento, espera ele terminar. */
    suspend fun syncOrAwait(context: Context, user: String): Boolean {
        if (running.get()) {
            _progress.first { !it.running }
            return true
        }
        return sync(context, user, full = false)
    }

    private data class Quad(val ts: Long, val artist: String, val track: String, val album: String)

    private fun csvLine(q: Quad) =
        listOf(q.ts.toString(), q.artist, q.track, q.album).joinToString(",") { csvEscape(it) }

    private fun csvEscape(s: String): String {
        val needs = s.contains(',') || s.contains('"') || s.contains('\n')
        return if (!needs) s else "\"" + s.replace("\"", "\"\"") + "\""
    }

    private fun parseCsv(line: String): List<String> {
        val out = ArrayList<String>(4)
        val sb = StringBuilder()
        var i = 0
        var inQ = false
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' -> {
                    if (inQ && i + 1 < line.length && line[i + 1] == '"') {
                        sb.append('"'); i++
                    } else inQ = !inQ
                }
                c == ',' && !inQ -> {
                    out.add(sb.toString()); sb.clear()
                }
                else -> sb.append(c)
            }
            i++
        }
        out.add(sb.toString())
        return out
    }

    private fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Histórico Last.fm",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Progresso do download do histórico de scrobbles"
                setShowBadge(false)
            }
        )
    }

    private fun notify(
        nm: NotificationManager,
        ctx: Context,
        title: String,
        text: String,
        progress: Int,
        max: Int,
        ongoing: Boolean
    ) {
        val pi = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        )
        val b = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pi)
            .setOnlyAlertOnce(true)
            .setOngoing(ongoing)
            .setPriority(NotificationCompat.PRIORITY_LOW)
        if (ongoing && max > 0) {
            b.setProgress(max, progress.coerceIn(0, max), false)
        } else if (ongoing) {
            b.setProgress(0, 0, true)
        }
        nm.notify(NOTIF_ID, b.build())
        if (!ongoing) {
            // deixa a notificação de conclusão sumir sozinha depois
        }
    }
}
