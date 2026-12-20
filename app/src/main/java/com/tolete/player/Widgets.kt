package com.tolete.player

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.RemoteViews
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.tolete.player.visualizer.MilkPresetStore
import com.tolete.player.visualizer.WallpaperPrefs
import java.io.File

/** Atalhos do wallpaper: avançar preset ou fixar o preset atual. */
class WallpaperWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_wallpaper)
            views.setOnClickPendingIntent(R.id.wallpaper_next, broadcast(context, "wallpaper.next", id))
            views.setOnClickPendingIntent(R.id.wallpaper_lock, broadcast(context, "wallpaper.lock", id))
            manager.updateAppWidget(id, views)
        }
    }
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val cfg = WallpaperPrefs.read(context)
        val current = cfg.fixedPreset ?: context.getSharedPreferences("lyron_wallpaper", Context.MODE_PRIVATE).getString("last_preset", null)
        if (intent.action == "wallpaper.next") {
            val next = WallpaperPrefs.pickNext(context, MilkPresetStore.list(context), cfg.copy(mode = WallpaperPrefs.Mode.SEQUENTIAL, intervalSec = 0), current)
            if (next != null) {
                WallpaperPrefs.setFixedPreset(context, next)
                WallpaperPrefs.setMode(context, WallpaperPrefs.Mode.FIXED)
            }
        } else if (intent.action == "wallpaper.lock" && current != null) {
            WallpaperPrefs.setFixedPreset(context, current)
            WallpaperPrefs.setMode(context, WallpaperPrefs.Mode.FIXED)
        }
    }
    private fun broadcast(c: Context, action: String, id: Int) = PendingIntent.getBroadcast(c, id + action.hashCode(), Intent(c, WallpaperWidgetProvider::class.java).setAction(action), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
}

/** Widget de mídia: consulta a sessão existente e acompanha transições sem manter controllers órfãos. */
class MusicWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { render(context, manager, it, null, null, false) }
        updateFromSession(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action
        if (action == ACTION_REFRESH) {
            updateFromSession(context)
            return
        }
        if (action !in setOf(ACTION_PREVIOUS, ACTION_TOGGLE, ACTION_NEXT)) return
        val pending = goAsync()
        connect(context) { controller ->
            try {
                if (controller != null) {
                    when (action) {
                        ACTION_PREVIOUS -> if (controller.isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)) controller.seekToPreviousMediaItem()
                        ACTION_NEXT -> if (controller.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)) controller.seekToNextMediaItem()
                        ACTION_TOGGLE -> if (controller.isCommandAvailable(Player.COMMAND_PLAY_PAUSE)) {
                            if (controller.isPlaying) controller.pause() else controller.play()
                        }
                    }
                    refresh(context, controller)
                } else {
                    refresh(context, null)
                }
            } catch (e: RuntimeException) {
                android.util.Log.e("MusicWidget", "Não foi possível executar o controle de mídia", e)
                refresh(context, null)
            } finally {
                controller?.release()
                pending.finish()
            }
        }
    }

    private fun updateFromSession(context: Context) {
        val pending = goAsync()
        connect(context) { controller ->
            try { refresh(context, controller) }
            catch (e: Exception) { android.util.Log.w("MusicWidget", "Falha ao atualizar metadados", e) }
            finally { controller?.release(); pending.finish() }
        }
    }

    private fun connect(context: Context, result: (MediaController?) -> Unit) {
        try {
            val token = SessionToken(context.applicationContext, ComponentName(context, PlaybackService::class.java))
            val future = MediaController.Builder(context.applicationContext, token).buildAsync()
            future.addListener({
                val controller = try { future.get() } catch (e: Exception) {
                    android.util.Log.w("MusicWidget", "MediaSession indisponível", e)
                    null
                }
                result(controller)
            }, androidx.core.content.ContextCompat.getMainExecutor(context))
        } catch (e: Exception) {
            android.util.Log.e("MusicWidget", "Falha ao conectar à MediaSession", e)
            result(null)
        }
    }

    private fun refresh(context: Context, controller: MediaController?) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, MusicWidgetProvider::class.java))
        val metadata = controller?.mediaMetadata
        val bitmap: Bitmap? = try {
            val uri = metadata?.artworkUri
            if (uri != null) context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = 8 })
            } else metadata?.artworkData?.let { bytes ->
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = 8 })
            }
        } catch (e: Exception) {
            android.util.Log.w("MusicWidget", "Não foi possível carregar a capa", e)
            null
        }
        ids.forEach { render(context, manager, it, metadata?.title?.toString(), metadata?.artist?.toString(), controller?.isPlaying == true, bitmap) }
    }

    private fun render(context: Context, manager: AppWidgetManager, id: Int, title: String?, artist: String?, playing: Boolean, art: Bitmap? = null) {
        val v = RemoteViews(context.packageName, R.layout.widget_music)
        v.setTextViewText(R.id.music_title, title?.takeIf { it.isNotBlank() } ?: "Nenhuma música")
        v.setTextViewText(R.id.music_artist, artist ?: "Abra o Lyron para reproduzir")
        val splashId = context.resources.getIdentifier("app_icon_splash", "drawable", context.packageName)
        v.setImageViewResource(R.id.music_cover, if (splashId != 0) splashId else R.drawable.ic_dashboard_foreground)
        if (art != null) v.setImageViewBitmap(R.id.music_cover, art)
        v.setImageViewResource(R.id.music_toggle, if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play)
        v.setOnClickPendingIntent(R.id.music_previous, action(context, ACTION_PREVIOUS, id))
        v.setOnClickPendingIntent(R.id.music_toggle, action(context, ACTION_TOGGLE, id))
        v.setOnClickPendingIntent(R.id.music_next, action(context, ACTION_NEXT, id))
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        if (launch != null) v.setOnClickPendingIntent(R.id.music_cover, PendingIntent.getActivity(context, id + 30, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        manager.updateAppWidget(id, v)
    }

    private fun action(c: Context, action: String, id: Int) = PendingIntent.getBroadcast(c, id + action.hashCode(), Intent(c, MusicWidgetProvider::class.java).setAction(action), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    companion object {
        const val ACTION_PREVIOUS = "com.tolete.player.widget.PREVIOUS"
        const val ACTION_TOGGLE = "com.tolete.player.widget.TOGGLE"
        const val ACTION_NEXT = "com.tolete.player.widget.NEXT"
        const val ACTION_REFRESH = "com.tolete.player.widget.REFRESH"
    }
}
