package com.tolete.player.ui

import android.content.Context

/** Identificador de cada minijogo (a chave é usada no armazenamento; não renomeie). */
internal enum class GameId(val key: String, val title: String, val unit: String) {
    ALBUM("album", "Adivinhe o álbum pela capa", "pontos"),
    LYRICS("lyrics", "Adivinhe a música pela letra", "pontos"),
    WORDSEARCH("wordsearch", "Caça-palavras", "pontos"),
    HANGMAN("hangman", "Forca", "pontos"),
    MOST_PLAYED("most_played", "Qual a mais ouvida?", "acertos seguidos"),
    TIMELINE("timeline", "Linha do tempo", "pontos"),
    RIGHT_COVER("right_cover", "Capa certa", "pontos"),
    MEMORY("memory", "Jogo da memória", "pontos"),
    PUZZLE("puzzle", "Quebra-cabeça", "pontos")
}

internal data class GameRecord(val best: Int, val played: Int, val wins: Int)

/**
 * Pontuação e recordes dos minijogos, guardados localmente (SharedPreferences).
 * Cada partida concluída chama [submit]; o recorde é a maior pontuação de uma partida.
 */
internal object GameScores {
    private const val PREFS = "lyron_game_scores"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun get(context: Context, id: GameId): GameRecord {
        val p = prefs(context)
        return GameRecord(
            best = p.getInt("${id.key}_best", 0),
            played = p.getInt("${id.key}_played", 0),
            wins = p.getInt("${id.key}_wins", 0)
        )
    }

    /** Registra uma partida. Devolve true se [score] é um novo recorde (e maior que zero). */
    fun submit(context: Context, id: GameId, score: Int, won: Boolean): Boolean {
        val old = get(context, id)
        val isNewBest = score > old.best && score > 0
        prefs(context).edit()
            .putInt("${id.key}_best", if (isNewBest) score else old.best)
            .putInt("${id.key}_played", old.played + 1)
            .putInt("${id.key}_wins", old.wins + if (won) 1 else 0)
            .apply()
        return isNewBest
    }

    fun resetAll(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
