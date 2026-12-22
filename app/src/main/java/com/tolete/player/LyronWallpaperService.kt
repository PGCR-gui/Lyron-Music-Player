package com.tolete.player

import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import com.tolete.player.visualizer.WallpaperGlThread

/**
 * Papel de parede animado do Lyron.
 *
 * - Tocando música: mostra os presets do visualizador (projectM), com troca aleatória, sequencial
 *   ou um preset fixo, conforme [com.tolete.player.visualizer.WallpaperPrefs].
 * - Sem tocar: mostra a foto padrão escolhida pelo usuário.
 *
 * A configuração e o temporizador de troca são independentes do menu de presets do Tocando agora.
 * Toda a renderização fica em [WallpaperGlThread] (EGL próprio, na thread dele).
 */
class LyronWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = LyronEngine()

    private inner class LyronEngine : Engine() {
        private var glThread: WallpaperGlThread? = null
        @Volatile private var visible = false
        /** Quanto desta engine já foi contado em [ExternalAudioCapture] (para nunca vazar o contador). */
        private var countedVisible = false

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            glThread?.shutdown()
            glThread = WallpaperGlThread(applicationContext, holder).also {
                it.visible = visible
                it.start()
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            glThread?.wake()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            // A superfície some quando este método retorna: a thread precisa parar antes.
            glThread?.shutdown()
            glThread = null
            super.onSurfaceDestroyed(holder)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            this.visible = visible
            glThread?.visible = visible
            if (visible != countedVisible) {
                countedVisible = visible
                ExternalAudioCapture.onWallpaperVisibility(visible)
            }
        }

        override fun onDestroy() {
            if (countedVisible) {
                countedVisible = false
                ExternalAudioCapture.onWallpaperVisibility(false)
            }
            glThread?.shutdown()
            glThread = null
            super.onDestroy()
        }
    }
}
