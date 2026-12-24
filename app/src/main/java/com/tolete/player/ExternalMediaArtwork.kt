package com.tolete.player

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import java.io.File
import java.io.FileOutputStream

/** Leitura opcional da capa da sessão de mídia ativa de outro aplicativo. */
class MediaArtworkNotificationListener : NotificationListenerService()

internal object ExternalMediaArtwork {
    private const val CACHE_FILE = "external_media_artwork.jpg"
    @Volatile private var cachedKey: String? = null

    fun hasNotificationAccess(context: Context): Boolean {
        val expected = ComponentName(context, MediaArtworkNotificationListener::class.java)
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == expected }
    }

    /** UID do app externo cuja sessão de mídia está realmente em reprodução, se houver. */
    fun currentPlayingUid(context: Context): Int? {
        if (!hasNotificationAccess(context)) return null
        val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? android.media.session.MediaSessionManager
            ?: return null
        val component = ComponentName(context, MediaArtworkNotificationListener::class.java)
        val controller = try {
            manager.getActiveSessions(component).firstOrNull {
                it.packageName != context.packageName && it.playbackState?.state == PlaybackState.STATE_PLAYING
            }
        } catch (_: SecurityException) { null } ?: return null
        return try {
            context.packageManager.getApplicationInfo(controller.packageName, 0).uid
        } catch (_: Throwable) { null }
    }

    /** Retorna o arquivo com a capa externa atualmente tocando; null significa fallback ao Lyron/idle. */
    fun currentArtworkPath(context: Context): String? {
        if (!hasNotificationAccess(context)) {
            cachedKey = null
            return null
        }
        val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? android.media.session.MediaSessionManager
            ?: return null
        val component = ComponentName(context, MediaArtworkNotificationListener::class.java)
        val controller = try {
            manager.getActiveSessions(component)
                .firstOrNull { it.packageName != context.packageName && it.playbackState?.state == PlaybackState.STATE_PLAYING }
        } catch (_: SecurityException) {
            null
        } ?: run { cachedKey = null; return null }

        val metadata = controller.metadata ?: return null
        val artworkUri = metadata.getString(MediaMetadata.METADATA_KEY_ART_URI)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI).orEmpty()
        val key = listOf(
            controller.packageName,
            metadata.getString(MediaMetadata.METADATA_KEY_MEDIA_ID).orEmpty(),
            metadata.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
            artworkUri
        ).joinToString("|")
        val target = File(context.filesDir, CACHE_FILE)
        if (key == cachedKey && target.isFile && target.length() > 0L) return target.absolutePath

        val bitmap = try {
            metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: artworkUri.takeIf { it.isNotBlank() }?.let { uri ->
                    context.contentResolver.openInputStream(android.net.Uri.parse(uri))?.use {
                        android.graphics.BitmapFactory.decodeStream(it)
                    }
                }
        } catch (_: Throwable) { null } ?: return null

        return try {
            val tmp = File(target.path + ".tmp")
            FileOutputStream(tmp).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            cachedKey = key
            target.takeIf { it.isFile && it.length() > 0L }?.absolutePath
        } catch (_: Throwable) {
            null
        }
    }
}
