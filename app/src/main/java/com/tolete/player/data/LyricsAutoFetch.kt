package com.tolete.player.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Único caminho de carregamento de letras (disco -> letra baixada ainda não gravada -> rede),
 * compartilhado pela tela Tocando agora e pelo popup de letras.
 *
 * Antes cada um tinha a sua própria cópia da busca automática, com parâmetros diferentes
 * (o popup não passava a ordem de fontes/tipos) e sem compartilhar o resultado:
 *  - letra baixada que não podia ser gravada na hora (faixa tocando + destino "tags") ficava só
 *    na memória do popup, e o Now Playing nunca a via;
 *  - se a busca do Now Playing falhasse uma vez, ele nunca tentava de novo, mesmo que o popup
 *    conseguisse a letra 12 s depois;
 *  - as duas telas podiam pesquisar a mesma faixa ao mesmo tempo.
 */
object LyricsAutoFetch {

    private const val TAG = "LyricsAutoFetch"

    /** Intervalo mínimo entre duas buscas na rede para a mesma faixa que não deu resultado. */
    private const val NETWORK_RETRY_MS = 12_000L

    /** Letras baixadas que ainda não foram gravadas no arquivo (id da faixa -> linhas). */
    private val unsaved = ConcurrentHashMap<String, Pair<Track, List<LyricLine>>>()

    private val locks = ConcurrentHashMap<String, Mutex>()
    private val lastNetworkAttempt = ConcurrentHashMap<String, Long>()

    private val _revision = MutableStateFlow(0)

    /**
     * Sobe sempre que uma letra é baixada/gravada. Quem está mostrando uma faixa sem letra
     * observa isto para recarregar.
     */
    val revision: StateFlow<Int> = _revision.asStateFlow()

    fun notifyChanged() {
        _revision.value = _revision.value + 1
    }

    /** Configuração lida das mesmas preferências nas duas telas (não pode divergir). */
    data class Config(
        val autoFetch: Boolean,
        val target: LyricsEmbedder.Target,
        val preferRomanization: Boolean,
        val sourceOrder: List<String>,
        val typeOrder: List<String>
    ) {
        companion object {
            fun fromPrefs(prefs: SharedPreferences): Config = Config(
                autoFetch = prefs.getBoolean("auto_fetch_lyrics", false),
                target = runCatching {
                    LyricsEmbedder.Target.valueOf(prefs.getString("auto_fetch_lyrics_target", null).orEmpty())
                }.getOrDefault(LyricsEmbedder.Target.LRC_FILE),
                preferRomanization = prefs.getBoolean("prefer_netease_romanization", false),
                sourceOrder = LyricsSource.normalizeOrder(
                    prefs.getString("lyrics_source_order", null)?.split('|')?.filter { it.isNotBlank() }
                ),
                typeOrder = prefs.getString("lyrics_type_order", null)
                    ?.split('|')?.filter { it.isNotBlank() }?.ifEmpty { null }
                    ?: listOf("WORD", "SYNCED", "PLAIN")
            )
        }
    }

    /** Disco + letra baixada ainda não gravada. Nunca usa a rede. */
    fun loadLocal(context: Context, track: Track): List<LyricLine> {
        val onDisk = LyricsExtractor.load(context, track)
        if (onDisk.isNotEmpty()) {
            unsaved.remove(track.id) // já está no arquivo: a cópia em memória não vale mais
            return onDisk
        }
        return unsaved[track.id]?.second.orEmpty()
    }

    /**
     * Carrega a letra da faixa. Com [allowNetwork] e busca automática ligada, baixa quando não
     * há nada salvo. [playingTrackId] diz qual faixa o player está tocando agora: gravar tags
     * numa faixa em reprodução (principalmente .m4a) desloca o áudio no arquivo e causa
     * ERROR_CODE_DECODING_FAILED, então nesse caso a gravação fica pendente (ver [flushPending]).
     */
    suspend fun resolve(
        context: Context,
        track: Track,
        config: Config,
        allowNetwork: Boolean = true,
        playingTrackId: () -> String? = { null }
    ): List<LyricLine> {
        loadLocal(context, track).let { if (it.isNotEmpty()) return it }
        if (!allowNetwork || !config.autoFetch) return emptyList()

        val mutex = locks.getOrPut(track.id) { Mutex() }
        return mutex.withLock {
            // Outra tela pode ter terminado a busca enquanto esperávamos o lock.
            loadLocal(context, track).let { if (it.isNotEmpty()) return@withLock it }

            val now = System.currentTimeMillis()
            val last = lastNetworkAttempt[track.id] ?: 0L
            if (now - last < NETWORK_RETRY_MS) return@withLock emptyList()
            lastNetworkAttempt[track.id] = now

            try {
                fetchAndStore(context, track, config, playingTrackId)
            } catch (e: kotlinx.coroutines.CancellationException) {
                lastNetworkAttempt.remove(track.id) // cancelada: não conta como tentativa
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "falha ao buscar letra de ${track.title}: ${e.message}")
                emptyList()
            }
        }
    }

    private suspend fun fetchAndStore(
        context: Context,
        track: Track,
        config: Config,
        playingTrackId: () -> String?
    ): List<LyricLine> {
        // ISRC da tag (se houver): o lrc.red busca direto por ele, sem depender do nome.
        val isrc = withContext(Dispatchers.IO) { runCatching { TagReader.read(context, track)?.isrc }.getOrNull() }
        val results = LyricsSearch.search(
            track.title,
            track.artist,
            config.preferRomanization,
            sourceOrder = config.sourceOrder,
            typeOrder = config.typeOrder,
            isrc = isrc
        )
        if (results.isEmpty()) return emptyList()

        // Busca automática rígida: título e artista normalizados devem ser iguais.
        fun norm(s: String) = java.text.Normalizer
            .normalize(s.trim().replace(Regex("\\s+"), " "), java.text.Normalizer.Form.NFC)
            .lowercase(java.util.Locale.ROOT)
            .filter { it.isLetterOrDigit() || it.isWhitespace() }
            .replace(Regex("\\s+"), " ")
            .trim()

        val wantTitle = norm(track.title)
        val wantArtist = norm(track.artist)
        val exact = results.filter { norm(it.trackName) == wantTitle && norm(it.artistName) == wantArtist }
        if (exact.isEmpty()) return emptyList()

        val typeRank = config.typeOrder.withIndex().associate { it.value to it.index }
        val sourceRank = config.sourceOrder.withIndex().associate { it.value to it.index }
        val best = exact.minWithOrNull(
            compareBy<LyricsSearchResult> {
                if (it.source != LyricsSource.NETEASE || it.variant == null) 0
                else if ((it.variant == LyricsVariant.ROMANIZED) == config.preferRomanization) 0 else 1
            }.thenBy { typeRank[it.type.name] ?: 99 }
                .thenBy { sourceRank[it.source.name] ?: 99 }
        ) ?: return emptyList()

        val lines = best.lines
        if (lines.isEmpty()) return emptyList()

        val isPlaying = playingTrackId() == track.id
        val deferEmbed = isPlaying && config.target == LyricsEmbedder.Target.EMBEDDED
        val outcome = if (deferEmbed) {
            // Só confere se alguém já gravou uma letra; a gravação nas tags espera a faixa sair.
            if (LyricsEmbedder.hasStoredLyrics(context, track)) LyricsEmbedder.SaveResult.ALREADY_STORED
            else LyricsEmbedder.SaveResult.FAILED
        } else {
            LyricsEmbedder.saveIfAbsent(context, track, lines, config.target, credit = best.creditValue())
        }

        return when (outcome) {
            LyricsEmbedder.SaveResult.ALREADY_STORED -> {
                // Vale a letra que já estava salva, não a baixada.
                val stored = LyricsExtractor.load(context, track)
                notifyChanged()
                stored
            }
            LyricsEmbedder.SaveResult.SAVED -> {
                unsaved.remove(track.id)
                notifyChanged()
                lines
            }
            LyricsEmbedder.SaveResult.FAILED -> {
                // Não deu para gravar agora (faixa tocando com destino "tags", ou sem permissão
                // de escrita no .lrc). A letra fica disponível para as DUAS telas em memória e a
                // gravação é tentada de novo quando a faixa deixar de tocar.
                unsaved[track.id] = track to lines
                best.creditValue()?.let { LyricsCredit.mark(context, track.id, it) }
                notifyChanged()
                lines
            }
        }
    }

    /**
     * Grava nas tags as letras que ficaram pendentes de faixas que já não estão tocando.
     * Chamado periodicamente pelo PlaybackService.
     */
    fun flushPending(context: Context, playingTrackId: String?) {
        if (unsaved.isEmpty()) return
        for ((id, entry) in unsaved.entries.toList()) {
            if (id == playingTrackId) continue
            val (track, lines) = entry
            try {
                // O usuário pode ter salvo uma letra nesse meio-tempo: saveIfAbsent respeita isso.
                val result = LyricsEmbedder.saveIfAbsent(
                    context, track, lines, LyricsEmbedder.Target.EMBEDDED,
                    credit = LyricsCredit.raw(context, track.id)
                )
                if (result != LyricsEmbedder.SaveResult.FAILED) {
                    unsaved.remove(id)
                    notifyChanged()
                } else {
                    // Sem como gravar (ex.: formato sem suporte a tag): descarta para não tentar
                    // para sempre; a letra continua sendo buscada na próxima vez que tocar.
                    unsaved.remove(id)
                }
            } catch (_: Exception) {
                unsaved.remove(id)
            }
        }
    }

    /** Esquece o que estava em memória (ex.: o usuário apagou/regravou a letra no editor). */
    fun forget(trackId: String) {
        unsaved.remove(trackId)
        lastNetworkAttempt.remove(trackId)
        notifyChanged()
    }
}
