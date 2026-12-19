package com.tolete.player.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.tolete.player.data.LyricsAutoFetch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tolete.player.data.LyricLine
import com.tolete.player.data.LyricsExtractor
import com.tolete.player.data.Track
import java.io.File
import java.text.Normalizer
import kotlin.random.Random
import android.content.Context
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class AlbumGameRound(
    val key: String,
    val title: String,
    val artPath: String,
    val artist: String = ""
)

private data class LyricsGameRound(
    val track: Track,
    val lines: List<String>
)

/** MENU = lista de jogos; ALBUM / LYRICS = minigames ativos. */
private enum class LibraryGameTab {
    MENU, ALBUM, LYRICS, WORDSEARCH, HANGMAN, MOST_PLAYED, TIMELINE, RIGHT_COVER, MEMORY, PUZZLE, RECORDS
}

/** Quantidade de etapas de pixelização (0 = mais pixelado → último = quase nítido). */
private const val ALBUM_PIXEL_LEVELS = 7

/** Máximo de letras do título reveladas por dica (nunca revela o nome inteiro). */
private const val ALBUM_MAX_LETTER_HINTS = 3

/** Custo, em pontos, da dica final que revela o artista do álbum. */
private const val ALBUM_ARTIST_HINT_COST = 5

private fun albumLetterHintLimit(title: String): Int =
    minOf(ALBUM_MAX_LETTER_HINTS, title.count { !it.isWhitespace() } - 1).coerceAtLeast(0)

/** Tela autônoma de jogos musicais; não inicia reprodução nem consulta serviços de rede. */
@Composable
internal fun LibraryGamesScreen(
    tracks: List<Track>,
    onBack: () -> Unit,
    /** Se não-nulo, abre direto nesse jogo (atalhos de activity). */
    initialGame: String? = null,
    /** Quantas vezes cada faixa foi ouvida (usado pelo jogo "Qual a mais ouvida?"). */
    playCountOf: (String) -> Int = { 0 },
    /** Nomes de artista da faixa, respeitando o separador de artistas do app. */
    artistNamesOf: (Track) -> List<String> = { listOf(it.artist) },
    /** Cores do tema do app; sem isso a tela caía no esquema claro padrão (fundo branco). */
    appColors: AppColors? = null
) {
    val themeColors = appColors ?: rememberAppColors(MusicViewModel.AppThemeId.DEFAULT, null, false)
    val onBg = if (themeColors.isLight) Color(0xFF111111) else Color.White
    val gameScheme = if (themeColors.isLight) {
        lightColorScheme(
            primary = themeColors.accent,
            onPrimary = Color.White,
            primaryContainer = themeColors.accent.copy(alpha = 0.28f),
            onPrimaryContainer = onBg,
            background = Color.Transparent,
            onBackground = onBg,
            surface = themeColors.surface,
            onSurface = onBg,
            surfaceVariant = themeColors.surface.copy(alpha = 0.7f),
            onSurfaceVariant = onBg.copy(alpha = 0.72f),
            outline = onBg.copy(alpha = 0.35f)
        )
    } else {
        darkColorScheme(
            primary = themeColors.accent,
            onPrimary = Color.Black,
            primaryContainer = themeColors.accent.copy(alpha = 0.30f),
            onPrimaryContainer = Color.White,
            background = Color.Transparent,
            onBackground = Color.White,
            surface = themeColors.surface,
            onSurface = Color.White,
            surfaceVariant = Color.White.copy(alpha = 0.10f),
            onSurfaceVariant = Color.White.copy(alpha = 0.72f),
            outline = Color.White.copy(alpha = 0.35f)
        )
    }
    val gameGradient = rememberFloatingGradient(themeColors)
    MaterialTheme(colorScheme = gameScheme, typography = MaterialTheme.typography) {
    CompositionLocalProvider(LocalContentColor provides onBg) {
    val context = LocalContext.current
    // Pontuação e recordes: a versão sobe a cada partida registrada e força a releitura.
    var gameScoreVersion by remember { mutableStateOf(0) }
    fun reportScore(id: GameId, score: Int, won: Boolean): Boolean {
        val isNewBest = GameScores.submit(context, id, score, won)
        gameScoreVersion++
        return isNewBest
    }
    fun bestOf(id: GameId): Int {
        gameScoreVersion // lido para que a tela atualize quando um recorde mudar
        return GameScores.get(context, id).best
    }
    fun recordLine(id: GameId): String {
        gameScoreVersion
        val rec = GameScores.get(context, id)
        return if (rec.played == 0) "" else "\nRecorde: ${rec.best} ${id.unit} · ${rec.played} partida(s)"
    }
    var selectedTab by remember {
        mutableStateOf(
            when (initialGame?.lowercase()) {
                "album", "album_cover" -> LibraryGameTab.ALBUM
                "lyrics", "letra" -> LibraryGameTab.LYRICS
                "wordsearch", "cacapalavras" -> LibraryGameTab.WORDSEARCH
                "hangman", "forca" -> LibraryGameTab.HANGMAN
                "mostplayed", "maisouvida" -> LibraryGameTab.MOST_PLAYED
                "timeline", "linhadotempo" -> LibraryGameTab.TIMELINE
                "rightcover", "capacerta" -> LibraryGameTab.RIGHT_COVER
                "memory", "memoria" -> LibraryGameTab.MEMORY
                "puzzle", "quebracabeca" -> LibraryGameTab.PUZZLE
                "records", "recordes" -> LibraryGameTab.RECORDS
                else -> LibraryGameTab.MENU
            }
        )
    }
    val albumRounds = remember(tracks) { buildAlbumRounds(tracks) }
    val bitmapCache = remember { mutableStateMapOf<String, ImageBitmap>() }

    var albumRound by remember { mutableStateOf<AlbumGameRound?>(null) }
    var albumGuess by remember { mutableStateOf("") }
    var albumScore by remember { mutableStateOf(20) }
    var albumImageLevel by remember { mutableStateOf(0) }
    var albumHints by remember { mutableStateOf(emptySet<Int>()) }
    var albumArtistRevealed by remember { mutableStateOf(false) }
    var albumFinished by remember { mutableStateOf(false) }
    var albumWon by remember { mutableStateOf(false) }
    var albumFeedback by remember { mutableStateOf<String?>(null) }

    fun newAlbumRound() {
        val choices = albumRounds.filter { it.key != albumRound?.key }.ifEmpty { albumRounds }
        albumRound = choices.randomOrNull()
        albumGuess = ""
        albumScore = 20
        albumImageLevel = 0
        albumHints = emptySet()
        albumArtistRevealed = false
        albumFinished = false
        albumWon = false
        albumFeedback = null
    }

    LaunchedEffect(albumRounds, selectedTab) {
        if (selectedTab == LibraryGameTab.ALBUM && albumRound == null && albumRounds.isNotEmpty()) {
            newAlbumRound()
        }
    }

    var lyricsLoading by remember { mutableStateOf(false) }
    var lyricsRound by remember { mutableStateOf<LyricsGameRound?>(null) }
    var lyricsGuess by remember { mutableStateOf("") }
    var lyricsErrors by remember { mutableStateOf(0) }
    var lyricsVisibleLines by remember { mutableStateOf(1) }
    var lyricsFinished by remember { mutableStateOf(false) }
    var lyricsWon by remember { mutableStateOf(false) }
    var lyricsFeedback by remember { mutableStateOf<String?>(null) }
    var lyricsAttempts by remember { mutableStateOf(0) }

    /** Progresso da busca (fase 1 = leitura rápida, fase 2 = leitura completa das tags). */
    var lyricsScanPhase by remember { mutableStateOf(1) }
    var lyricsScanDone by remember { mutableStateOf(0) }
    var lyricsScanTotal by remember { mutableStateOf(0) }

    /**
     * Procura uma música com letra. Antes era uma varredura sequencial com limite de 30 s, e cada
     * faixa SEM letra passava pelo JAudioTagger + MediaMetadataRetriever (centenas de ms, leem a
     * capa inteira): em bibliotecas grandes o tempo acabava antes de achar qualquer letra.
     * Agora: (0) faixas já conhecidas com letra, (1) leitura rápida em paralelo (.lrc/.elrc/.ttml
     * + cabeçalho ID3/FLAC/OGG), (2) leitura completa das tags em paralelo (M4A etc.), sem limite
     * de tempo — termina na primeira letra achada.
     */
    suspend fun pickRandomLyricsRound(excludeId: String? = null): LyricsGameRound? {
        if (tracks.isEmpty()) return null
        lyricsScanPhase = 1
        lyricsScanDone = 0
        lyricsScanTotal = tracks.size
        val onProgress: (Int, Int, Int) -> Unit = { phase, done, total ->
            lyricsScanPhase = phase
            lyricsScanDone = done
            lyricsScanTotal = total
        }
        // Fora do sorteio: a música atual e as jogadas recentemente.
        val recent = LyricsGameCache.recentIds()
        var round = findLyricsRound(
            context,
            tracks.filter { it.id != excludeId && it.id !in recent }.shuffled(),
            onProgress
        )
        if (round == null && recent.isNotEmpty()) {
            // Já jogou todas as que têm letra: zera o histórico e recomeça o ciclo.
            LyricsGameCache.clearRecent()
            round = findLyricsRound(
                context,
                tracks.filter { it.id != excludeId }.ifEmpty { tracks }.shuffled(),
                onProgress
            )
        }
        round?.let { LyricsGameCache.rememberPlayed(it.track.id) }
        return round
    }

    fun resetLyricsState() {
        lyricsGuess = ""
        lyricsErrors = 0
        lyricsVisibleLines = 1
        lyricsFinished = false
        lyricsWon = false
        lyricsFeedback = null
    }

    fun newLyricsRound() {
        lyricsLoading = true
        lyricsRound = null
        resetLyricsState()
    }

    LaunchedEffect(selectedTab, lyricsAttempts, tracks.isEmpty()) {
        if (selectedTab != LibraryGameTab.LYRICS) return@LaunchedEffect
        if (lyricsRound != null && !lyricsLoading) return@LaunchedEffect
        lyricsLoading = true
        val picked = pickRandomLyricsRound(excludeId = lyricsRound?.track?.id)
        lyricsRound = picked
        resetLyricsState()
        lyricsLoading = false
        if (picked == null) {
            lyricsFeedback = "Não achei nenhuma música com letra na biblioteca. " + LyricsGameCache.diagnostic()
        }
    }

    fun submitAlbumGuess() {
        val round = albumRound ?: return
        val guess = albumGuess.trim()
        if (albumFinished || guess.isEmpty()) return
        albumGuess = ""
        if (normalizeGameAnswer(guess) == normalizeGameAnswer(round.title)) {
            albumFinished = true
            albumWon = true
            reportScore(GameId.ALBUM, albumScore, true)
            albumFeedback = "Acertou! Álbum: ${round.title}."
        } else {
            albumScore = (albumScore - 1).coerceAtLeast(0)
            albumFeedback = "Ainda não. Tente outra vez."
        }
    }

    fun submitLyricsGuess() {
        val round = lyricsRound ?: return
        val guess = lyricsGuess.trim()
        if (lyricsFinished || guess.isEmpty() || lyricsErrors >= 5) return
        lyricsGuess = ""
        if (normalizeGameAnswer(guess) == normalizeGameAnswer(round.track.title)) {
            lyricsFinished = true
            lyricsWon = true
            reportScore(GameId.LYRICS, 5 - lyricsErrors, true)
            lyricsFeedback = "Acertou: ${round.track.title} — ${round.track.artist}."
        } else {
            lyricsErrors = (lyricsErrors + 1).coerceAtMost(5)
            lyricsVisibleLines = (lyricsVisibleLines + 1).coerceAtMost(minOf(3, round.lines.size))
            lyricsFeedback = if (lyricsErrors >= 5) {
                "Fim de jogo. A música era ${round.track.title} — ${round.track.artist}."
            } else {
                "Palpite incorreto. Mais uma linha foi revelada."
            }
            if (lyricsErrors >= 5) {
                lyricsFinished = true
                reportScore(GameId.LYRICS, 0, false)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gameGradient)
    ) {
        // Fundo flutuante no mesmo padrão das outras telas do app.
        FloatingIconsBackground(kind = "games")

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        when (selectedTab) {
                            LibraryGameTab.MENU -> onBack()
                            else -> {
                                selectedTab = LibraryGameTab.MENU
                                // limpa estado dos jogos ao voltar ao menu
                                albumRound = null
                                lyricsRound = null
                            }
                        }
                    }
                ) {
                    Text(
                        when (selectedTab) {
                            LibraryGameTab.MENU -> "‹  Voltar"
                            else -> "‹  Jogos"
                        }
                    )
                }
                Text(
                    text = when (selectedTab) {
                        LibraryGameTab.MENU -> "Jogos de música"
                        LibraryGameTab.ALBUM -> "Adivinhe o álbum"
                        LibraryGameTab.LYRICS -> "Adivinhe pela letra"
                        LibraryGameTab.WORDSEARCH -> "Caça-palavras"
                        LibraryGameTab.HANGMAN -> "Forca"
                        LibraryGameTab.MOST_PLAYED -> "Qual a mais ouvida?"
                        LibraryGameTab.TIMELINE -> "Linha do tempo"
                        LibraryGameTab.RIGHT_COVER -> "Capa certa"
                        LibraryGameTab.MEMORY -> "Jogo da memória"
                        LibraryGameTab.PUZZLE -> "Quebra-cabeça"
                        LibraryGameTab.RECORDS -> "Pontuação e recordes"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            when (selectedTab) {
                LibraryGameTab.MENU -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Escolha um minigame",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        GameMenuCard(
                            title = "Adivinhe o álbum pela capa",
                            subtitle = "A capa começa bem pixelada e você pode revelar níveis aos poucos." + recordLine(GameId.ALBUM),
                            onClick = {
                                selectedTab = LibraryGameTab.ALBUM
                                albumRound = null
                            }
                        )
                        GameMenuCard(
                            title = "Adivinhe a música pela letra",
                            subtitle = "Linhas da letra vão sendo reveladas a cada erro. Até 5 tentativas." + recordLine(GameId.LYRICS),
                            onClick = {
                                selectedTab = LibraryGameTab.LYRICS
                                lyricsRound = null
                                lyricsAttempts++
                            }
                        )
                        GameMenuCard(
                            title = "Caça-palavras",
                            subtitle = "Palavras dos títulos de um álbum ou artista que você escolher. Sem dicas." + recordLine(GameId.WORDSEARCH),
                            onClick = { selectedTab = LibraryGameTab.WORDSEARCH }
                        )
                        GameMenuCard(
                            title = "Forca",
                            subtitle = "Títulos de músicas, álbuns ou artistas. A única dica é a categoria." + recordLine(GameId.HANGMAN),
                            onClick = { selectedTab = LibraryGameTab.HANGMAN }
                        )
                        GameMenuCard(
                            title = "Qual a mais ouvida?",
                            subtitle = "Dois itens do seu histórico: qual tem mais plays? Vale até errar." + recordLine(GameId.MOST_PLAYED),
                            onClick = { selectedTab = LibraryGameTab.MOST_PLAYED }
                        )
                        GameMenuCard(
                            title = "Linha do tempo",
                            subtitle = "Ordene álbuns pelo ano de lançamento, do mais antigo ao mais novo." + recordLine(GameId.TIMELINE),
                            onClick = { selectedTab = LibraryGameTab.TIMELINE }
                        )
                        GameMenuCard(
                            title = "Capa certa",
                            subtitle = "Vê o título do álbum e escolhe a capa certa entre quatro." + recordLine(GameId.RIGHT_COVER),
                            onClick = { selectedTab = LibraryGameTab.RIGHT_COVER }
                        )
                        GameMenuCard(
                            title = "Jogo da memória",
                            subtitle = "Encontre os pares iguais virando cartas com capas da sua biblioteca." + recordLine(GameId.MEMORY),
                            onClick = { selectedTab = LibraryGameTab.MEMORY }
                        )
                        GameMenuCard(
                            title = "Quebra-cabeça",
                            subtitle = "Arraste as peças para completar a capa. Escolha 16, 36 ou 49 peças." + recordLine(GameId.PUZZLE),
                            onClick = { selectedTab = LibraryGameTab.PUZZLE }
                        )
                        GameMenuCard(
                            title = "Pontuação e recordes",
                            subtitle = "Seus melhores resultados em cada minigame.",
                            onClick = { selectedTab = LibraryGameTab.RECORDS }
                        )
                    }
                }

                LibraryGameTab.WORDSEARCH -> GameScrollColumn(Modifier.weight(1f)) {
                    WordSearchGame(tracks, artistNamesOf, bestOf(GameId.WORDSEARCH)) { score, won ->
                        reportScore(GameId.WORDSEARCH, score, won)
                    }
                }
                LibraryGameTab.HANGMAN -> GameScrollColumn(Modifier.weight(1f)) {
                    HangmanGame(tracks, artistNamesOf, bestOf(GameId.HANGMAN)) { score, won ->
                        reportScore(GameId.HANGMAN, score, won)
                    }
                }
                LibraryGameTab.MOST_PLAYED -> GameScrollColumn(Modifier.weight(1f)) {
                    MostPlayedGame(tracks, playCountOf, artistNamesOf, bestOf(GameId.MOST_PLAYED)) { score, won ->
                        reportScore(GameId.MOST_PLAYED, score, won)
                    }
                }
                LibraryGameTab.TIMELINE -> GameScrollColumn(Modifier.weight(1f)) {
                    TimelineGame(tracks, bestOf(GameId.TIMELINE)) { score, won ->
                        reportScore(GameId.TIMELINE, score, won)
                    }
                }
                LibraryGameTab.RIGHT_COVER -> GameScrollColumn(Modifier.weight(1f)) {
                    CoverQuizGame(tracks, bestOf(GameId.RIGHT_COVER)) { score, won ->
                        reportScore(GameId.RIGHT_COVER, score, won)
                    }
                }
                LibraryGameTab.MEMORY -> GameScrollColumn(Modifier.weight(1f)) {
                    MemoryGame(tracks, bestOf(GameId.MEMORY)) { score, won ->
                        reportScore(GameId.MEMORY, score, won)
                    }
                }
                LibraryGameTab.PUZZLE -> GameScrollColumn(Modifier.weight(1f)) {
                    CoverPuzzleGame(tracks, bestOf(GameId.PUZZLE)) { score, won ->
                        reportScore(GameId.PUZZLE, score, won)
                    }
                }
                LibraryGameTab.RECORDS -> GameScrollColumn(Modifier.weight(1f)) {
                    RecordsPanel(gameScoreVersion) { gameScoreVersion++ }
                }

                LibraryGameTab.ALBUM -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val round = albumRound
                        if (albumRounds.isEmpty()) {
                            EmptyGameCard(
                                title = "Nenhum álbum com capa encontrado",
                                detail = "Adicione à biblioteca faixas com nome de álbum e uma capa local para jogar."
                            )
                        } else if (round == null) {
                            LoadingGameCard("Preparando o álbum…")
                        } else {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    AlbumCoverImage(
                                        path = round.artPath,
                                        level = albumImageLevel,
                                        cache = bitmapCache,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(260.dp)
                                    )
                                    Text(
                                        text = "Nível de imagem ${albumImageLevel + 1} de $ALBUM_PIXEL_LEVELS",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = buildAlbumMask(round.title, albumHints),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center
                                    )
                                    if (albumArtistRevealed && round.artist.isNotBlank()) {
                                        Text(
                                            text = "Artista: ${round.artist}",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    Text(
                                        text = "Pontos: $albumScore",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (albumFeedback != null) {
                                        Text(
                                            albumFeedback!!,
                                            color = if (albumWon) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (!albumFinished) {
                                        OutlinedTextField(
                                            value = albumGuess,
                                            onValueChange = { albumGuess = it },
                                            label = { Text("Nome do álbum") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                            keyboardActions = KeyboardActions(onDone = { submitAlbumGuess() })
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Button(
                                                onClick = { submitAlbumGuess() },
                                                modifier = Modifier.weight(1f),
                                                enabled = albumGuess.isNotBlank()
                                            ) { Text("Chutar") }
                                            OutlinedButton(
                                                onClick = {
                                                    if (albumImageLevel < ALBUM_PIXEL_LEVELS - 1) {
                                                        albumImageLevel++
                                                        albumScore = (albumScore - 2).coerceAtLeast(0)
                                                    }
                                                },
                                                enabled = albumImageLevel < ALBUM_PIXEL_LEVELS - 1,
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Revelar capa (−2)") }
                                        }
                                        val letterHintLimit = albumLetterHintLimit(round.title)
                                        OutlinedButton(
                                            onClick = {
                                                val hidden = round.title.indices
                                                    .filter { i ->
                                                        !round.title[i].isWhitespace() && i !in albumHints
                                                    }
                                                if (hidden.isNotEmpty() && albumHints.size < letterHintLimit) {
                                                    albumHints = albumHints + hidden.random()
                                                    albumScore = (albumScore - 1).coerceAtLeast(0)
                                                }
                                            },
                                            enabled = albumHints.size < letterHintLimit,
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text("Revelar letra (−1) · ${albumHints.size}/$letterHintLimit") }
                                        if (round.artist.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = {
                                                    if (!albumArtistRevealed) {
                                                        albumArtistRevealed = true
                                                        albumScore = (albumScore - ALBUM_ARTIST_HINT_COST).coerceAtLeast(0)
                                                    }
                                                },
                                                enabled = !albumArtistRevealed,
                                                modifier = Modifier.fillMaxWidth()
                                            ) { Text("Revelar artista (−$ALBUM_ARTIST_HINT_COST)") }
                                        }
                                    } else {
                                        Button(
                                            onClick = { newAlbumRound() },
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text("Próximo álbum") }
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryGameTab.LYRICS -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when {
                            lyricsLoading -> LoadingGameCard(
                                if (lyricsScanTotal > 0 && lyricsScanDone > 0) {
                                    (if (lyricsScanPhase == 1) "Procurando uma música com letra…"
                                    else "Procurando nas tags dos arquivos…") +
                                        "\n$lyricsScanDone de $lyricsScanTotal faixas verificadas"
                                } else {
                                    "Procurando uma música com letra…"
                                }
                            )
                            lyricsRound == null -> EmptyGameCard(
                                title = "Nenhuma letra encontrada",
                                detail = lyricsFeedback
                                    ?: "Não há músicas com letra sincronizada ou embutida o bastante para jogar."
                            )
                            else -> {
                                val round = lyricsRound!!
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            "Erros: $lyricsErrors / 5",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        round.lines.take(lyricsVisibleLines).forEachIndexed { i, line ->
                                            Text(
                                                "“$line”",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = if (i == 0) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        }
                                        if (lyricsFeedback != null) {
                                            Text(
                                                lyricsFeedback!!,
                                                color = if (lyricsWon) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (!lyricsFinished) {
                                            OutlinedTextField(
                                                value = lyricsGuess,
                                                onValueChange = { lyricsGuess = it },
                                                label = { Text("Nome da música") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth(),
                                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                                keyboardActions = KeyboardActions(onDone = { submitLyricsGuess() })
                                            )
                                            Button(
                                                onClick = { submitLyricsGuess() },
                                                enabled = lyricsGuess.isNotBlank(),
                                                modifier = Modifier.fillMaxWidth()
                                            ) { Text("Chutar") }
                                        } else {
                                            Button(
                                                onClick = {
                                                    lyricsRound = null
                                                    lyricsAttempts++
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) { Text("Próxima música") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
    }
}

/** Coluna rolável padrão dos minijogos novos. */
@Composable
private fun GameScrollColumn(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content
    )
}

@Composable
private fun GameMenuCard(title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GameTabCard(
    title: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Text(
            title,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun EmptyGameCard(title: String, detail: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LoadingGameCard(message: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun AlbumCoverImage(
    path: String,
    level: Int,
    cache: MutableMap<String, ImageBitmap>,
    modifier: Modifier = Modifier
) {
    val cacheKey = "$path#$level"
    var bitmap by remember(cacheKey) { mutableStateOf(cache[cacheKey]) }
    LaunchedEffect(cacheKey) {
        if (bitmap == null) {
            val decoded = withContext(Dispatchers.IO) { decodePixelatedCover(path, level) }
            if (decoded != null) {
                cache[cacheKey] = decoded
                bitmap = decoded
            }
        }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!,
                contentDescription = "Capa do álbum pixelada",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        } else {
            Text(
                "Capa indisponível",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun buildAlbumRounds(tracks: List<Track>): List<AlbumGameRound> =
    tracks.asSequence()
        .filter { it.album.isNotBlank() && !it.artPath.isNullOrBlank() }
        .groupBy { track ->
            val albumId = track.albumKey.trim()
            if (albumId.isNotEmpty()) "id:$albumId"
            else "meta:${track.albumArtist.ifBlank { track.artist }.trim().lowercase()}|${track.album.trim().lowercase()}"
        }
        .mapNotNull { (key, group) ->
            val representative = group.firstOrNull { !it.artPath.isNullOrBlank() && File(it.artPath).isFile } ?: return@mapNotNull null
            AlbumGameRound(
                key = key,
                title = group.firstOrNull { it.album.isNotBlank() }?.album?.trim().orEmpty(),
                artPath = representative.artPath.orEmpty(),
                artist = group.firstOrNull { it.albumArtist.isNotBlank() }?.albumArtist?.trim()
                    ?: group.firstOrNull { it.artist.isNotBlank() }?.artist?.trim().orEmpty()
            ).takeIf { it.title.isNotBlank() }
        }

// Regex compiladas uma vez e com TODOS os metacaracteres escapados: o motor de regex do Android (ICU)
// é mais rígido que o da JVM com "}" e "]" soltos, e um PatternSyntaxException aqui (engolido pelo
// catch da busca) fazia TODA faixa parecer "sem letra".
private val GAME_METADATA_LINE = Regex(
    "^\\s*\\[(?:ti|ar|al|by|offset|length|re|ve|au|id):.*\\]\\s*$",
    RegexOption.IGNORE_CASE
)
private val GAME_ATTRIBUTION_LINE = Regex(
    "^\\s*(?:lyrics?\\s+by|written\\s+by|produced\\s+by|instrumental|letra\\s+por)\\b.*$",
    RegexOption.IGNORE_CASE
)
private val GAME_LINE_MARKER = Regex("^\\s*\\{(?:tr|bg)\\}\\s*", RegexOption.IGNORE_CASE)

private fun List<LyricLine>.asGameLyrics(trackTitle: String): List<String> {
    val lines = asSequence()
        .filterNot { it.isTranslation || it.isBackground }
        .map { GAME_LINE_MARKER.replace(it.text.trim(), "") }
        .filter {
            it.isNotBlank() &&
                !GAME_METADATA_LINE.matches(it) &&
                !GAME_ATTRIBUTION_LINE.matches(it)
        }
        .distinctBy { normalizeGameAnswer(it) }
        .toList()
    val title = normalizeGameAnswer(trackTitle)
    return lines.filterNot { normalizeGameAnswer(it) == title }.ifEmpty { lines }
}

/** Quantas faixas são lidas ao mesmo tempo na busca de letras do minigame. */
private const val LYRICS_SCAN_WORKERS = 4

/** Formatos cujo cabeçalho [LyricsExtractor.loadQuick] já cobre; os demais só o leitor completo lê. */
private val QUICK_LYRICS_FORMATS = setOf("mp3", "flac", "ogg", "opus", "oga")

/** Memória da sessão: evita refazer a varredura inteira a cada rodada. */
private object LyricsGameCache {
    private const val NEGATIVE_TTL_MS = 10 * 60_000L

    /** Faixas que já se mostraram com letra (revalidadas antes de usar). */
    val positives: MutableSet<String> = ConcurrentHashMap.newKeySet<String>()
    private val negatives = ConcurrentHashMap<String, Long>()

    /** Últimas músicas jogadas: ficam fora do sorteio para não repetir. */
    private val recent = ArrayDeque<String>()

    @Synchronized fun recentIds(): Set<String> = recent.toHashSet()

    @Synchronized fun rememberPlayed(id: String) {
        recent.remove(id)
        recent.addLast(id)
        while (recent.size > LYRICS_RECENT_LIMIT) recent.removeFirst()
    }

    @Synchronized fun clearRecent() = recent.clear()

    /** Diagnóstico da última busca (mostrado quando nada é encontrado). */
    val rawWithLyrics = AtomicInteger(0)
    val errors = AtomicInteger(0)
    @Volatile var lastError: String? = null

    fun resetDiagnostics() {
        rawWithLyrics.set(0)
        errors.set(0)
        lastError = null
    }

    fun diagnostic(): String =
        "Diagnóstico: ${rawWithLyrics.get()} faixa(s) com letra lida, ${errors.get()} erro(s)" +
            (lastError?.let { ". Último erro: $it" } ?: "") + "."

    fun markNegative(key: String) {
        negatives[key] = System.currentTimeMillis()
    }

    /** "Sem letra" expira: a pessoa pode ter baixado/editado a letra desde então. */
    fun isNegative(key: String): Boolean {
        val at = negatives[key] ?: return false
        if (System.currentTimeMillis() - at > NEGATIVE_TTL_MS) {
            negatives.remove(key)
            return false
        }
        return true
    }
}

/** Com pelo menos isto de faixas já conhecidas (e válidas), não varre a biblioteca de novo. */
private const val LYRICS_KNOWN_ENOUGH = 8

/** Quantas faixas novas com letra cada varredura tenta achar (alimenta o sorteio). */
private const val LYRICS_NEW_PER_SCAN = 3

/** Quantas músicas jogadas por último ficam de fora do sorteio. */
private const val LYRICS_RECENT_LIMIT = 40

/** Começa de um ponto aleatório da letra (senão toda rodada abre na 1ª linha, e a letra "repete"). */
private fun List<String>.randomWindow(): List<String> =
    if (size <= 3) this else drop(Random.nextInt(size - 2))

private suspend fun findLyricsRound(
    context: Context,
    pool: List<Track>,
    onProgress: (phase: Int, done: Int, total: Int) -> Unit
): LyricsGameRound? {
    val appContext = context.applicationContext
    LyricsGameCache.resetDiagnostics()

    fun attempt(track: Track, quick: Boolean): LyricsGameRound? = try {
        val raw = if (quick) LyricsExtractor.loadQuick(appContext, track)
        else LyricsAutoFetch.loadLocal(appContext, track)
        if (raw.isNotEmpty()) LyricsGameCache.rawWithLyrics.incrementAndGet()
        val lines = raw.asGameLyrics(track.title).randomWindow()
        if (lines.isNotEmpty()) LyricsGameRound(track, lines) else null
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (e: Throwable) {
        LyricsGameCache.errors.incrementAndGet()
        LyricsGameCache.lastError = "${e.javaClass.simpleName}: ${e.message}".take(160)
        android.util.Log.w("LyricsGame", "falha ao ler letra de ${track.title}", e)
        null
    }

    val candidates = ArrayList<LyricsGameRound>()

    // 0) Faixas já conhecidas com letra (o pool vem embaralhado): valida até ter o bastante.
    for (track in pool) {
        if (track.id !in LyricsGameCache.positives) continue
        val round = withContext(Dispatchers.IO) { attempt(track, quick = false) }
        if (round != null) candidates += round else LyricsGameCache.positives.remove(track.id)
        if (candidates.size >= LYRICS_KNOWN_ENOUGH) break
    }

    // 1) Poucas conhecidas: descobre faixas novas, e o sorteio final é entre TODAS (não só a 1ª achada).
    if (candidates.size < LYRICS_KNOWN_ENOUGH) {
        val unknown = pool.filter { it.id !in LyricsGameCache.positives }

        // 1a) Leitura rápida em paralelo (.lrc/.elrc/.ttml + cabeçalho ID3/FLAC/OGG).
        val fresh = ArrayList<LyricsGameRound>()
        fresh += scanLyricsPhase(unknown, "q:", LYRICS_NEW_PER_SCAN, { attempt(it, quick = true) }) { done, total ->
            onProgress(1, done, total)
        }

        // 1b) Faltou: leitura completa das tags (M4A, WAV, DSF…); formatos que a rápida não cobre primeiro.
        if (fresh.size < LYRICS_NEW_PER_SCAN) {
            val foundIds = fresh.mapTo(HashSet()) { it.track.id }
            val fullOrder = unknown
                .filter { it.id !in foundIds }
                .sortedBy { track ->
                    if (track.path.substringAfterLast('.', "").lowercase() in QUICK_LYRICS_FORMATS) 1 else 0
                }
            fresh += scanLyricsPhase(fullOrder, "f:", LYRICS_NEW_PER_SCAN - fresh.size, { attempt(it, quick = false) }) { done, total ->
                onProgress(2, done, total)
            }
        }
        candidates += fresh
    }

    return candidates.randomOrNull()
}

/** Lê [candidates] com vários trabalhadores até achar [wanted] rodadas (ou acabar a lista). */
private suspend fun scanLyricsPhase(
    candidates: List<Track>,
    cachePrefix: String,
    wanted: Int,
    attempt: (Track) -> LyricsGameRound?,
    onProgress: (done: Int, total: Int) -> Unit
): List<LyricsGameRound> = coroutineScope {
    val todo = candidates.filterNot { LyricsGameCache.isNegative(cachePrefix + it.id) }
    if (todo.isEmpty() || wanted <= 0) return@coroutineScope emptyList<LyricsGameRound>()
    onProgress(0, todo.size)
    val next = AtomicInteger(0)
    val done = AtomicInteger(0)
    val found = java.util.concurrent.CopyOnWriteArrayList<LyricsGameRound>()
    val workers = List(LYRICS_SCAN_WORKERS) {
        launch(Dispatchers.IO) {
            while (isActive && found.size < wanted) {
                val index = next.getAndIncrement()
                if (index >= todo.size) break
                val track = todo[index]
                val round = attempt(track)
                if (round != null) {
                    LyricsGameCache.positives.add(track.id)
                    found.add(round)
                } else {
                    LyricsGameCache.markNegative(cachePrefix + track.id)
                }
                val count = done.incrementAndGet()
                if (count % 8 == 0 || count == todo.size) onProgress(count, todo.size)
            }
        }
    }
    workers.joinAll()
    found.toList()
}

private fun buildAlbumMask(title: String, revealedIndices: Set<Int>): String = buildString {
    title.forEachIndexed { index, character ->
        append(
            when {
                character.isWhitespace() -> character
                index in revealedIndices -> character
                else -> '＿'
            }
        )
    }
}

/**
 * Normaliza respostas: só letras, números e espaços (remove pontuação e acentos).
 * Assim "Love, Death & Robots" e "love death robots" batem.
 */
internal fun normalizeGameAnswer(value: String): String {
    val withoutAccents = Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
    return withoutAccents.lowercase()
        .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
}

/**
 * Pixelização em [ALBUM_PIXEL_LEVELS] etapas.
 * Níveis iniciais bem mais agressivos; os últimos ainda ficam legivelmente “bloco”, não nítidos.
 */
private fun decodePixelatedCover(path: String, level: Int): ImageBitmap? {
    if (path.isBlank()) return null
    return try {
        val file = File(path)
        if (!file.isFile) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val width = bounds.outWidth
        val height = bounds.outHeight
        if (width <= 0 || height <= 0) return null

        // 7 etapas: bem pixelado → ainda bloco (nunca 512 px de amostra).
        val pixelTargets = intArrayOf(8, 12, 18, 28, 42, 64, 96)
        val target = pixelTargets[level.coerceIn(0, pixelTargets.lastIndex)]
        var sampleSize = 1
        val longest = maxOf(width, height)
        while (longest / (sampleSize * 2) >= target * 2) sampleSize *= 2

        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val full = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
        val aspect = full.width.toFloat() / full.height.toFloat()
        val smallW: Int
        val smallH: Int
        if (aspect >= 1f) {
            smallW = target
            smallH = (target / aspect).toInt().coerceAtLeast(1)
        } else {
            smallH = target
            smallW = (target * aspect).toInt().coerceAtLeast(1)
        }
        val small = Bitmap.createScaledBitmap(full, smallW, smallH, false)
        if (small !== full) full.recycle()

        val displayWidth = 512
        val displayHeight = (512f / aspect).toInt().coerceAtLeast(1).coerceAtMost(512)
        // nearest-neighbor para manter os blocos
        val pixelated = Bitmap.createScaledBitmap(small, displayWidth, displayHeight, false)
        if (pixelated !== small) small.recycle()
        pixelated.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}
