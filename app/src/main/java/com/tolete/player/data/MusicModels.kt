package com.tolete.player.data

import android.net.Uri

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumArtist: String = "",
    val genre: String,
    val duration: Long,          // em milissegundos
    val uri: Uri,
    val path: String,
    val folder: String,
    val year: Int? = null,
    val trackNumber: Int? = null,
    val discNumber: Int? = null,
    val composer: String = "",
    val artPath: String? = null,
    val sourceTree: String = "",
    val codec: String? = null,
    val bitrate: Int = 0,
    val sampleRate: Int = 0,
    val channels: Int = 0,
    val fileSize: Long = 0L,
    val lastModified: Long = 0L,
    val bitDepth: Int = 0,       // 16, 24, 32 (0 = desconhecido)
    /** Identidade estável do álbum (MediaStore, pasta SAF ou tags), não do artista da faixa. */
    val albumKey: String = ""
) {
    val isHiRes: Boolean get() = sampleRate >= 96_000
}

data class Artist(
    val name: String,
    val trackCount: Int,
    val artPath: String? = null,
    val totalDuration: Long = 0L
)

data class Album(
    val name: String,
    val artist: String,
    val trackCount: Int,
    val year: Int? = null,
    val artPath: String? = null,
    val totalDuration: Long = 0L,
    /** Chave interna para diferenciar álbuns homônimos na navegação. */
    val key: String = name
)

data class Genre(
    val name: String,
    val trackCount: Int,
    val artPath: String? = null,
    val totalDuration: Long = 0L
)

data class Folder(
    val name: String,
    val path: String,
    val trackCount: Int
)

data class SourceFolder(
    val uri: String,
    val name: String,
    val path: String,
    val trackCount: Int
)

data class Playlist(
    val id: String,
    val name: String,
    val trackIds: List<String>,
    val isFavorites: Boolean = false
) {
    companion object {
        const val FAVORITES_ID = "favorites"
        fun favorites(trackIds: List<String> = emptyList()) =
            Playlist(FAVORITES_ID, "Favoritos", trackIds, isFavorites = true)
    }
}

enum class LyricAnimation {
    NONE, GLO, POP, DES, DED,
    /** Eco / ghost atrasado. */
    ECO,
    /** Zoom out: começa grande e encolhe. */
    ZOU,
    /** Zoom in: começa pequeno e cresce. */
    ZIN,
    /** Cai de fora do topo da tela até o lugar da palavra. */
    SLI,
    /** Máquina de escrever (letras em sequência). */
    TYP,
    /** Flash curto de brilho. */
    FLA,
    /** Tremor suave. */
    VIB,
    /** Cor em ciclo arco-íris. */
    RNB,
    /** Congela em destaque até o fim da linha. */
    FRZ,
    /** Sombra longa de impacto. */
    SHD,
    /** Onda senoidal vertical. */
    WAV,
    /** Aperta na horizontal e estica na vertical. */
    STT,
    /** Aperta na vertical e estica na horizontal. */
    SQH,
    /** Sangrar: gotas vermelhas escorrendo da palavra. */
    BLE,
    /** Queimar: chamas e brasa na palavra. */
    BUR,
    /** Alterna continuamente entre esticar vertical ({stt}) e horizontal ({sqh}). */
    ALT,
    /** Queda: quando a palavra termina de ser cantada, ela cai para fora da tela. */
    FAL,
    /** Ascensão: quando a palavra termina de ser cantada, ela sobe para fora da tela. */
    ASC,
    /** Quebrar: quando a palavra termina de ser cantada, ela quebra no meio. */
    CRC,
    /** Ascensão divina: sobe como {asc}, com auréola (e asas, se o render permitir). */
    DIV,
    /** Glitch só na palavra: tremida digital, divisão RGB e blocos corrompidos. */
    BUG,
    /** Água escorrendo da palavra, como uma torneira ou cachoeira. */
    WAT,
    /** Corações flutuantes que sobem a partir da palavra. */
    LOV,
    /** Explosão contida de partículas quando a palavra surge. */
    BURST,
    /** A palavra derrete: o topo afunda, escorre em gotas e forma uma poça. */
    MELT,
    /** A palavra infla como um balão, flutua com uma cordinha e estoura. */
    BALLOON
}

/**
 * Efeito de linha (tela cheia) para o modo letras expressivas.
 * Substitui o texto da linha por partículas/animações espalhadas pela tela.
 * Marcadores LRC: {fwk} {fir} {trl} {spk} {mix} {rai} {sno} {pet} {brk} {ceu} {glc} {bkg} {dnd}
 */
enum class LyricStageEffect {
    NONE,
    /** Fogos de artifício. */
    FIREWORKS,
    /** Chamas / fogo. */
    FIRE,
    /** Rastros de luz. */
    TRAILS,
    /** Faíscas / estrelas. */
    SPARKS,
    /** Alterna aleatoriamente entre todos. */
    MIX,
    /** Chuva. */
    RAIN,
    /** Neve. */
    SNOW,
    /** Pétalas ao vento. */
    PETALS,
    /** Tela quebrada: vidro rachado em tela cheia. */
    CRACKED,
    /** Celestial: raios de luz divinos do topo (e nuvens, se o render permitir). */
    CELESTIAL,
    /** Interferência digital com faixas RGB e saltos horizontais em tela cheia. */
    GLITCH,
    /** Tela quebrada e, 3 s depois, glitch por cima das rachaduras. */
    BROKEN_GLITCH,
    /** Dentes-de-leão no canto de baixo soltando sementes ao vento. */
    DANDELION
}

data class LyricWord(
    val timeMs: Long,
    val text: String,
    val endMs: Long = -1L,
    /** True se esta palavra é sílaba da anterior (marcador {sil}). */
    val isSyllable: Boolean = false,
    /** Efeito visual ativado ao chegar o timestamp desta palavra. */
    val animation: LyricAnimation = LyricAnimation.NONE
)

data class LyricLine(
    val timeMs: Long,
    val text: String,
    val words: List<LyricWord> = emptyList(),
    /** Fim da linha (ms). -1 se desconhecido. */
    val endMs: Long = -1L,
    /** Agente/voz TTML (ex.: "v1", "v2", "bg"). */
    val agent: String? = null,
    /** True para backing vocals / harmonia / coro. */
    val isBackground: Boolean = false,
    /** True para linha de tradução (marcador {tr}). */
    val isTranslation: Boolean = false,
    /**
     * Efeito de linha em tela cheia (modo letras expressivas).
     * Quando diferente de NONE, o texto da linha é omitido e o efeito ocupa a tela.
     */
    val stageEffect: LyricStageEffect = LyricStageEffect.NONE
) {
    val hasSyllableSync: Boolean get() = words.isNotEmpty()
}
