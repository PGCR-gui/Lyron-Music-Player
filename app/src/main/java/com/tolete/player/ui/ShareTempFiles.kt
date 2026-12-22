package com.tolete.player.ui

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** Expira apenas anexos temporários que o próprio app gerou dentro de cacheDir. */
object ShareTempFiles {
    const val ACTION_CHOSEN = "com.tolete.player.action.SHARE_TARGET_CHOSEN"
    const val ACTION_EXPIRE = "com.tolete.player.action.EXPIRE_SHARED_FILES"
    const val EXTRA_REQUEST_ID = "share_expiry_request_id"
    const val EXTRA_PATHS = "share_expiry_paths"
    const val TTL_MS = 120_000L

    private val handler = Handler(Looper.getMainLooper())
    private val pending = ConcurrentHashMap<Int, Runnable>()

    /** Abre o chooser e agenda a expiração; o callback da escolha reinicia a janela de 2 minutos. */
    fun launchChooser(context: Context, sendIntent: Intent, title: String, temporaryFiles: List<File> = emptyList()) {
        val app = context.applicationContext
        val files = safeCacheFiles(app, temporaryFiles.map { it.absolutePath })
        val chooser = if (files.isEmpty()) {
            Intent.createChooser(sendIntent, title)
        } else {
            val id = requestId(files)
            schedule(app, id, files)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                val callback = Intent(app, ShareTempCleanupReceiver::class.java).apply {
                    action = ACTION_CHOSEN
                    putExtra(EXTRA_REQUEST_ID, id)
                    putStringArrayListExtra(EXTRA_PATHS, ArrayList(files))
                }
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                val chosen = PendingIntent.getBroadcast(app, id, callback, flags)
                Intent.createChooser(sendIntent, title, chosen.intentSender)
            } else {
                Intent.createChooser(sendIntent, title)
            }
        }
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(chooser)
    }

    internal fun onTargetChosen(context: Context, id: Int, paths: List<String>) {
        val safe = safeCacheFiles(context.applicationContext, paths)
        if (safe.isNotEmpty()) schedule(context.applicationContext, id, safe)
    }

    internal fun expire(context: Context, id: Int, paths: List<String>, onComplete: () -> Unit = {}) {
        pending.remove(id)?.let(handler::removeCallbacks)
        val safe = safeCacheFiles(context.applicationContext, paths)
        Thread {
            try {
                safe.forEach { path ->
                    try { File(path).delete() } catch (_: Exception) { }
                }
            } finally {
                try {
                    alarmManager(context).cancel(alarmPendingIntent(context, id, safe))
                } catch (_: Exception) { }
                onComplete()
            }
        }.start()
    }

    private fun schedule(context: Context, id: Int, paths: List<String>) {
        pending.remove(id)?.let(handler::removeCallbacks)
        val pathSnapshot = ArrayList(paths)
        val runnable = Runnable { expire(context, id, pathSnapshot) }
        pending[id] = runnable
        handler.postDelayed(runnable, TTL_MS)
        try {
            val alarm = alarmManager(context)
            val whenElapsed = SystemClock.elapsedRealtime() + TTL_MS
            val pi = alarmPendingIntent(context, id, paths)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                try {
                    alarm.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, whenElapsed, pi)
                } catch (_: SecurityException) {
                    alarm.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, whenElapsed, pi)
                }
            } else {
                alarm.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, whenElapsed, pi)
            }
        } catch (_: Exception) { }
    }

    private fun alarmManager(context: Context) =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun alarmPendingIntent(context: Context, id: Int, paths: List<String>): PendingIntent {
        val intent = Intent(context, ShareTempCleanupReceiver::class.java).apply {
            action = ACTION_EXPIRE
            putExtra(EXTRA_REQUEST_ID, id)
            putStringArrayListExtra(EXTRA_PATHS, ArrayList(paths))
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        return PendingIntent.getBroadcast(
            context,
            id,
            intent,
            flags
        )
    }

    private fun requestId(paths: List<String>): Int =
        paths.sorted().joinToString("|").hashCode().let { if (it == 0) 1 else it }

    private fun safeCacheFiles(context: Context, paths: List<String>): List<String> {
        val cache = try { context.cacheDir.canonicalPath.trimEnd(File.separatorChar) }
            catch (_: Exception) { return emptyList() }
        return paths.mapNotNull { raw ->
            try {
                val file = File(raw).canonicalFile
                val path = file.path
                if (file.isFile && path.startsWith(cache + File.separator)) path else null
            } catch (_: Exception) { null }
        }.distinct()
    }
}

class ShareTempCleanupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(ShareTempFiles.EXTRA_REQUEST_ID, 0)
        val paths = intent.getStringArrayListExtra(ShareTempFiles.EXTRA_PATHS).orEmpty()
        when (intent.action) {
            ShareTempFiles.ACTION_CHOSEN -> ShareTempFiles.onTargetChosen(context, id, paths)
            ShareTempFiles.ACTION_EXPIRE -> {
                val result = goAsync()
                ShareTempFiles.expire(context, id, paths) { result.finish() }
            }
        }
    }
}
