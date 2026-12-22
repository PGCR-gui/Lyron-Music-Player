package com.tolete.player

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.media3.common.C
import androidx.media3.common.MediaMetadata
import java.util.concurrent.Executors

/**
 * Widget "Disco giratório" (2x2 compacto / 4x4 completo).
 *
 * Um widget não pode rodar animações próprias; o truque é entregar ao launcher um ViewFlipper com
 * [DiskFrames.FRAME_COUNT] quadros do disco já girados e deixar o `autoStart` do próprio flipper
 * trocá-los (~1,2 s por volta). Nenhum código nosso roda enquanto o disco gira. Pausado, o widget
 * mostra só o primeiro quadro e o braço da agulha levantado.
 *
 * Os botões reaproveitam as ações do [MusicWidgetProvider]; quando o player muda de estado o
 * PlaybackService manda [ACTION_REFRESH] para cá também.
 */
class DiskWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        refreshAll(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle?) {
        super.onAppWidgetOptionsChanged(context, manager, id, newOptions)
        refreshAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) refreshAll(context)
    }

    override fun onDisabled(context: Context) {
        handler.removeCallbacks(tick)
        DiskFrames.clear()
    }

    /** Foto do estado do player. Lida na thread principal (onde o receiver roda). */
    private class State(
        val title: String?,
        val artist: String?,
        val playing: Boolean,
        val positionMs: Long,
        val durationMs: Long,
        val artKey: String,
        val metadata: MediaMetadata?
    )

    private fun readState(): State {
        val player = PlaybackService.exoPlayerRef
        val item = player?.currentMediaItem
        val md = player?.mediaMetadata
        val duration = player?.duration?.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
        return State(
            title = if (item != null) md?.title?.toString() else null,
            artist = if (item != null) md?.artist?.toString() else null,
            playing = PlaybackService.isPlayingNow,
            positionMs = if (item != null) (player?.currentPosition?.coerceAtLeast(0L) ?: 0L) else 0L,
            durationMs = duration,
            artKey = md?.artworkUri?.toString() ?: "${md?.title}|${md?.artist}|${md?.artworkData?.size}",
            metadata = md
        )
    }

    private fun refreshAll(context: Context) {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        val ids = manager.getAppWidgetIds(ComponentName(app, DiskWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val state = readState()
        val sizes = ids.associateWith { id ->
            val minHeight = manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
            minHeight >= LARGE_MIN_HEIGHT_DP
        }
        val pending = goAsync()
        worker.execute {
            try {
                // A capa e os quadros são pesados: ficam fora da thread principal (e só são
                // gerados quando a faixa muda; fora disso vêm do cache).
                sizes.forEach { (id, large) ->
                    val px = if (large) FRAME_PX_LARGE else FRAME_PX_SMALL
                    val frames = DiskFrames.get(state.artKey, px, state.playing) { DiskFrames.loadArt(app, state.metadata) }
                    manager.updateAppWidget(id, build(app, id, large, state, frames))
                }
            } catch (t: Throwable) {
                android.util.Log.w(TAG, "Falha ao atualizar o widget do disco", t)
            } finally {
                pending.finish()
            }
        }
        if (state.playing) scheduleTick(app) else handler.removeCallbacks(tick)
    }

    private fun build(context: Context, id: Int, large: Boolean, s: State, frames: DiskFrames.Entry): RemoteViews {
        val pkg = context.packageName
        val v = RemoteViews(pkg, if (large) R.layout.widget_disk else R.layout.widget_disk_small)
        v.setImageViewBitmap(R.id.disk_static, frames.base)
        if (s.playing) {
            frames.spin.forEach { frame ->
                val child = RemoteViews(pkg, R.layout.widget_disk_frame)
                child.setImageViewBitmap(R.id.disk_frame_image, frame)
                v.addView(R.id.disk_flipper, child)
            }
        }
        v.setImageViewResource(R.id.disk_arm, if (s.playing) R.drawable.widget_disk_arm_playing else R.drawable.widget_disk_arm_idle)
        v.setTextViewText(R.id.disk_title, s.title?.takeIf { it.isNotBlank() } ?: "Nenhuma música")
        if (large) {
            v.setTextViewText(R.id.disk_artist, s.artist?.takeIf { it.isNotBlank() } ?: "Abra o Lyron para reproduzir")
            v.setProgressBar(R.id.disk_progress, PROGRESS_MAX, progressOf(s.positionMs, s.durationMs), false)
            // O Chronometer conta sozinho no launcher enquanto toca; pausado, mostra o valor parado.
            v.setChronometer(R.id.disk_elapsed, SystemClock.elapsedRealtime() - s.positionMs, null, s.playing)
            v.setTextViewText(R.id.disk_duration, formatMs(s.durationMs))
            v.setImageViewResource(R.id.disk_toggle, if (s.playing) R.drawable.ic_disk_pause else R.drawable.ic_disk_play)
            v.setOnClickPendingIntent(R.id.disk_toggle, control(context, MusicWidgetProvider.ACTION_TOGGLE))
            v.setOnClickPendingIntent(R.id.disk_title, openApp(context, id))
            v.setOnClickPendingIntent(R.id.disk_artist, openApp(context, id))
        }
        v.setOnClickPendingIntent(R.id.disk_previous, control(context, MusicWidgetProvider.ACTION_PREVIOUS))
        v.setOnClickPendingIntent(R.id.disk_next, control(context, MusicWidgetProvider.ACTION_NEXT))
        // Tocar no disco liga/desliga a música, como num toca-discos de verdade.
        v.setOnClickPendingIntent(R.id.disk_area, control(context, MusicWidgetProvider.ACTION_TOGGLE))
        return v
    }

    private fun control(context: Context, action: String): PendingIntent = PendingIntent.getBroadcast(
        context, 9_000 + action.hashCode(),
        Intent(context, MusicWidgetProvider::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun openApp(context: Context, id: Int): PendingIntent {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent()
        return PendingIntent.getActivity(context, id + 60, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        const val ACTION_REFRESH = "com.tolete.player.widget.DISK_REFRESH"
        private const val TAG = "DiskWidget"
        private const val LARGE_MIN_HEIGHT_DP = 180
        private const val FRAME_PX_LARGE = 256
        private const val FRAME_PX_SMALL = 176
        private const val PROGRESS_MAX = 1000
        private const val TICK_MS = 4_000L

        private val worker = Executors.newSingleThreadExecutor()
        private val handler = Handler(Looper.getMainLooper())
        private var appContext: Context? = null

        private fun progressOf(position: Long, duration: Long): Int =
            if (duration <= 0L) 0 else (position * PROGRESS_MAX / duration).toInt().coerceIn(0, PROGRESS_MAX)

        private fun formatMs(ms: Long): String {
            if (ms <= 0L) return "0:00"
            val total = ms / 1000
            return "%d:%02d".format(total / 60, total % 60)
        }

        /**
         * Enquanto toca, atualiza só a barra de progresso (atualização parcial: não reinicia o
         * flipper). Roda na thread principal, que é onde o player pode ser consultado.
         */
        private val tick = object : Runnable {
            override fun run() {
                val ctx = appContext ?: return
                if (!PlaybackService.isPlayingNow) return
                val manager = AppWidgetManager.getInstance(ctx)
                val ids = manager.getAppWidgetIds(ComponentName(ctx, DiskWidgetProvider::class.java))
                if (ids.isEmpty()) return
                val player = PlaybackService.exoPlayerRef
                val duration = player?.duration?.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
                val position = player?.currentPosition?.coerceAtLeast(0L) ?: 0L
                val views = RemoteViews(ctx.packageName, R.layout.widget_disk)
                views.setProgressBar(R.id.disk_progress, PROGRESS_MAX, progressOf(position, duration), false)
                try { manager.partiallyUpdateAppWidget(ids, views) } catch (_: Throwable) { }
                handler.postDelayed(this, TICK_MS)
            }
        }

        private fun scheduleTick(context: Context) {
            appContext = context.applicationContext
            handler.removeCallbacks(tick)
            handler.postDelayed(tick, TICK_MS)
        }
    }
}

/**
 * Desenha o disco de vinil (sulcos + capa no rótulo) e seus quadros girados.
 * O disco ocupa ~84% do lado do quadrado, deixando a margem onde o braço da agulha fica
 * (o braço é um drawable de mesmo viewport quadrado, então os dois se alinham em qualquer tamanho).
 */
internal object DiskFrames {

    const val FRAME_COUNT = 18

    class Entry(val base: Bitmap) {
        @Volatile var frames: List<Bitmap>? = null
        val spin: List<Bitmap> get() = frames ?: listOf(base)
    }

    private val cache = object : LinkedHashMap<String, Entry>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>?): Boolean = size > 2
    }

    @Synchronized
    fun clear() = cache.clear()

    @Synchronized
    fun get(artKey: String, size: Int, needSpin: Boolean, loadArt: () -> Bitmap?): Entry {
        val key = "$artKey|$size"
        val entry = cache.getOrPut(key) {
            val art = loadArt()
            try { Entry(renderDisc(art, size)) } finally { art?.recycle() }
        }
        if (needSpin && entry.frames == null) {
            entry.frames = List(FRAME_COUNT) { i ->
                val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                canvas.rotate(i * 360f / FRAME_COUNT, size / 2f, size / 2f)
                canvas.drawBitmap(entry.base, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
                bmp
            }
        }
        return entry
    }

    /** Capa da faixa atual, reduzida (lado ~256 px). Pode devolver null: aí o rótulo fica liso. */
    fun loadArt(context: Context, md: MediaMetadata?): Bitmap? = try {
        val uri = md?.artworkUri
        val data = md?.artworkData
        fun decode(open: () -> java.io.InputStream?): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 256 && bounds.outHeight / (sample * 2) >= 256) sample *= 2
            return open()?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
        }
        when {
            uri != null -> decode { context.contentResolver.openInputStream(uri) }
            data != null -> BitmapFactory.decodeByteArray(data, 0, data.size, BitmapFactory.Options().apply { inSampleSize = 2 })
            else -> null
        }
    } catch (_: Throwable) {
        null
    }

    private fun renderDisc(art: Bitmap?, size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f
        val r = size * 0.42f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // vinil
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#0E0E11")
        c.drawCircle(cx, cy, r, paint)

        // sulcos (anéis finos) e aro externo
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = maxOf(1f, size / 360f)
        var ring = r * 0.64f
        var shade = 0
        while (ring < r * 0.97f) {
            paint.color = Color.argb(if (shade % 3 == 0) 26 else 13, 255, 255, 255)
            c.drawCircle(cx, cy, ring, paint)
            ring += r * 0.035f
            shade++
        }
        paint.strokeWidth = maxOf(1.5f, size / 200f)
        paint.color = Color.parseColor("#2B2B31")
        c.drawCircle(cx, cy, r - paint.strokeWidth / 2f, paint)

        // rótulo com a capa
        val labelR = r * 0.60f
        val clip = Path().apply { addCircle(cx, cy, labelR, Path.Direction.CW) }
        c.save()
        c.clipPath(clip)
        if (art != null && art.width > 0 && art.height > 0) {
            val side = minOf(art.width, art.height)
            val src = android.graphics.Rect((art.width - side) / 2, (art.height - side) / 2, (art.width + side) / 2, (art.height + side) / 2)
            c.drawBitmap(art, src, RectF(cx - labelR, cy - labelR, cx + labelR, cy + labelR), paint)
        } else {
            paint.style = Paint.Style.FILL
            paint.shader = RadialGradient(cx, cy, labelR, Color.parseColor("#7A5C9E"), Color.parseColor("#34305C"), Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, labelR, paint)
            paint.shader = null
        }
        c.restore()
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = maxOf(1.5f, size / 220f)
        paint.color = Color.parseColor("#17171B")
        c.drawCircle(cx, cy, labelR, paint)

        // furo central
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#17171B")
        c.drawCircle(cx, cy, r * 0.055f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = maxOf(1f, size / 300f)
        paint.color = Color.argb(150, 255, 255, 255)
        c.drawCircle(cx, cy, r * 0.055f, paint)
        return bmp
    }
}
