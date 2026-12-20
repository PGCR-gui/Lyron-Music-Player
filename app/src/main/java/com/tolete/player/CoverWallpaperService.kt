package com.tolete.player

import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import com.tolete.player.visualizer.WallpaperGlThread

/**
 * Variante de wallpaper baseada na capa: usa a foto configurada/default em repouso e a capa
 * centralizada (center-crop) durante a reprodução. É um componente separado no seletor do sistema.
 */
class CoverWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = CoverEngine()

    private inner class CoverEngine : Engine() {
        private var glThread: WallpaperGlThread? = null
        @Volatile private var visible = false

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            glThread?.shutdown()
            glThread = WallpaperGlThread(applicationContext, holder, coverMode = true).also {
                it.visible = visible
                it.start()
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            glThread?.wake()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            glThread?.shutdown()
            glThread = null
            super.onSurfaceDestroyed(holder)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            this.visible = visible
            glThread?.visible = visible
        }

        override fun onDestroy() {
            glThread?.shutdown()
            glThread = null
            super.onDestroy()
        }
    }
}
