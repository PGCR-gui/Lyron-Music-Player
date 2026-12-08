package com.tolete.player

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.tolete.player.ui.LibraryGamesScreen
import com.tolete.player.ui.MusicViewModel

/**
 * Atalho dedicado: abre direto o minigame "Adivinhe a música pela letra".
 * Pode ser lançado por outro app via intent explícita:
 *   component = com.tolete.player/.GameLyricsActivity
 */
class GameLyricsActivity : ComponentActivity() {
    private val viewModel: MusicViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val tracks by viewModel.tracks.collectAsState()
            val dark = isSystemInDarkTheme()
            val themeId by viewModel.themeId.collectAsState()
            val dynDefault by viewModel.dynamicDefaultColor.collectAsState()
            val dynFloat by viewModel.dynamicFloatColors.collectAsState()
            MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                LibraryGamesScreen(
                    tracks = tracks,
                    onBack = { finish() },
                    appColors = com.tolete.player.ui.rememberAppColors(
                        themeId, null, false, dynDefault, dynFloat
                    ),
                    initialGame = "lyrics",
                    playCountOf = { id -> viewModel.playCountOf(id) },
                    artistNamesOf = { track -> viewModel.artistNamesOf(track) }
                )
            }
        }
    }
}
