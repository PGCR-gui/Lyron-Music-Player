package com.tolete.player.ui

import android.content.Context
import android.net.Uri
import android.media.MediaMetadataRetriever
import android.graphics.Movie
import android.os.SystemClock
import android.view.TextureView
import android.view.View
import android.graphics.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.tolete.player.data.Track
import java.io.File
import java.security.MessageDigest

/** Central registry so additional secret features can be added without coupling unlock storage to UI. */
internal enum class SecretFeature(val id: String, val menuLabel: String) {
    ANIMATED_COVER("animated_cover", "Capa animada"),
    LRC_TO_ASS("lrc_to_ass", "Exportar letra como legenda de vídeo");

    val preferenceKey: String get() = "secret_feature_${id}_unlocked"
}

internal object SecretFeatureRegistry {
    fun unlocked(context: Context): List<SecretFeature> {
        val prefs = context.getSharedPreferences("tolete", Context.MODE_PRIVATE)
        return SecretFeature.values().filter { prefs.getBoolean(it.preferenceKey, false) }
    }

    fun unlock(context: Context, feature: SecretFeature) {
        context.getSharedPreferences("tolete", Context.MODE_PRIVATE)
            .edit().putBoolean(feature.preferenceKey, true).apply()
    }
}

/** Separate, stable preference key for each album (rather than each track or one global cover). */
internal fun animatedCoverPreferenceKey(track: Track): String {
    val albumIdentity = track.albumKey.trim().ifBlank {
        val album = track.album.trim()
        val artist = track.albumArtist.trim().ifBlank { track.artist.trim() }
        if (album.isBlank()) "track:${track.id}" else "$artist\u001f$album"
    }
    val digest = MessageDigest.getInstance("SHA-256").digest(albumIdentity.toByteArray(Charsets.UTF_8))
    val hex = digest.joinToString("") { byte -> "%02x".format(byte) }
    return "secret_animated_cover_album_$hex"
}

internal const val TRACK_COVER_PREFIX = "secret_cover_track_"
internal const val TRACK_COVER_ORIGINAL = "ORIGINAL"

/** Escolha de capa de uma única música, por cima da capa animada do álbum. */
internal fun animatedCoverTrackPreferenceKey(track: Track): String = TRACK_COVER_PREFIX + track.id

internal fun releaseAnimatedCoverPermissionIfUnused(context: Context, uri: Uri) {
    val prefs = context.getSharedPreferences("tolete", Context.MODE_PRIVATE)
    val uriText = uri.toString()
    val stillUsed = prefs.all.values.any { it is String && it == uriText }
    if (!stillUsed) {
        try {
            context.contentResolver.releasePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) { }
    }
}

/** Returns null for supported media; otherwise returns a user-facing validation error. */
internal fun validateAnimatedCover(context: Context, uri: Uri): String? {
    val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()
    return when {
        mime == "image/gif" -> validateGif(context, uri)
        mime.startsWith("video/") -> validateVideo(context, uri)
        else -> "Escolha um vídeo ou GIF animado"
    }
}

private fun validateGif(context: Context, uri: Uri): String? {
    return try {
        val movie = context.contentResolver.openInputStream(uri)?.use { stream -> Movie.decodeStream(stream) }
            ?: return "Não foi possível abrir o GIF"
        if (movie.width() <= 0 || movie.height() <= 0) {
            return "Não foi possível ler as dimensões do GIF"
        }
        // Proporção livre: a exibição centra e corta para 1:1.
        // Duração livre: sem limite de 5 segundos.
        null
    } catch (_: Exception) {
        "Não foi possível ler esse GIF"
    }
}

private fun validateVideo(context: Context, uri: Uri): String? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        var width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        var height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        if (rotation == 90 || rotation == 270) {
            val oldWidth = width
            width = height
            height = oldWidth
        }
        when {
            width <= 0 || height <= 0 -> "Não foi possível ler as dimensões do vídeo"
            duration <= 0L -> "Não foi possível ler a duração do vídeo"
            // Proporção livre: a exibição centra e corta para 1:1.
            // Duração livre: sem limite de 5 segundos.
            else -> null
        }
    } catch (_: Exception) {
        "Não foi possível ler esse vídeo"
    } finally {
        try { retriever.release() } catch (_: Exception) { }
    }
}

@Composable
internal fun AnimatedCoverMedia(uri: Uri, isPlaying: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val isGif = remember(uri) {
        context.contentResolver.getType(uri)?.equals("image/gif", ignoreCase = true) == true ||
            uri.lastPathSegment?.substringBefore('?')?.endsWith(".gif", ignoreCase = true) == true
    }
    val isStillImage = remember(uri) {
        !isGif && context.contentResolver.getType(uri)?.startsWith("image/", ignoreCase = true) == true
    }
    if (isStillImage) {
        coil.compose.AsyncImage(
            model = uri,
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = modifier.fillMaxSize()
        )
    } else if (isGif) {
        AndroidView(
            factory = { viewContext -> LoopingGifView(viewContext, uri, isPlaying) },
            update = { view -> view.setPlaying(isPlaying) },
            modifier = modifier.fillMaxSize(),
            onRelease = { it.release() }
        )
    } else {
        val player = remember(uri) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(uri))
                repeatMode = Player.REPEAT_MODE_ONE
                volume = 0f
                playWhenReady = isPlaying
                prepare()
            }
        }
        val attachedPlayer = remember { arrayOfNulls<ExoPlayer>(1) }
        DisposableEffect(player) {
            onDispose { player.release() }
        }
        AndroidView(
            factory = { viewContext ->
                TextureView(viewContext).also { texture ->
                    attachedPlayer[0] = player
                    player.setVideoTextureView(texture)
                }
            },
            update = { texture ->
                if (attachedPlayer[0] !== player) {
                    attachedPlayer[0] = player
                    player.setVideoTextureView(texture)
                }
                if (player.playWhenReady != isPlaying) player.playWhenReady = isPlaying
            },
            modifier = modifier.fillMaxSize()
        )
    }
}

private class LoopingGifView(
    context: Context,
    uri: Uri,
    initialIsPlaying: Boolean
) : View(context) {
    private val movie: Movie? = try {
        context.contentResolver.openInputStream(uri)?.use { stream -> Movie.decodeStream(stream) }
    } catch (_: Exception) {
        null
    }
    private var playing = initialIsPlaying
    private var startedAtMs = SystemClock.uptimeMillis()
    private var pausedElapsedMs = 0L
    private var released = false

    init {
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
    }

    fun setPlaying(value: Boolean) {
        if (playing == value || released) return
        val now = SystemClock.uptimeMillis()
        if (value) startedAtMs = now - pausedElapsedMs
        else pausedElapsedMs = (now - startedAtMs).coerceAtLeast(0L)
        playing = value
        invalidate()
    }

    fun release() {
        released = true
        playing = false
        movie?.setTime(0)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val animation = movie ?: return
        val frameDuration = animation.duration().coerceAtLeast(1)
        val elapsed = if (playing) (SystemClock.uptimeMillis() - startedAtMs).coerceAtLeast(0L) else pausedElapsedMs
        animation.setTime((elapsed % frameDuration).toInt())
        val sourceWidth = animation.width().toFloat().coerceAtLeast(1f)
        val sourceHeight = animation.height().toFloat().coerceAtLeast(1f)
        val scale = maxOf(width / sourceWidth, height / sourceHeight)
        val left = (width - sourceWidth * scale) / 2f
        val top = (height - sourceHeight * scale) / 2f
        canvas.save()
        canvas.translate(left, top)
        canvas.scale(scale, scale)
        animation.draw(canvas, 0f, 0f)
        canvas.restore()
        if (playing && !released) postInvalidateOnAnimation()
    }
}


/** Pasta pública de capas animadas: Lyron/Animated Covers */
internal fun animatedCoversDir(): File = com.tolete.player.data.LyronStorage.animatedCovers

/**
 * Procura um arquivo de capa animada na pasta Lyron/Animated Covers
 * por nome de artista/álbum (vários padrões aceitos pelo baixador externo).
 */
internal fun findAnimatedCoverInFolder(track: com.tolete.player.data.Track): File? {
    val dir = animatedCoversDir()
    if (!dir.isDirectory) return null
    val artist = track.albumArtist.trim().ifBlank { track.artist.trim() }
    val album = track.album.trim()
    val safeArtist = com.tolete.player.data.LyronStorage.sanitizeFileName(artist)
    val safeAlbum = com.tolete.player.data.LyronStorage.sanitizeFileName(album)
    val candidates = listOf(
        "$safeArtist - $safeAlbum",
        "$safeAlbum - $safeArtist",
        safeAlbum,
        "${safeArtist}_$safeAlbum",
    )
    val files = dir.listFiles() ?: return null
    val media = files.filter {
        it.isFile && it.extension.lowercase() in setOf("mp4", "webm", "gif", "mkv", "mov", "webp")
    }
    for (base in candidates) {
        val hit = media.firstOrNull { f ->
            val n = f.nameWithoutExtension
            n.equals(base, ignoreCase = true) || n.startsWith(base, ignoreCase = true)
        }
        if (hit != null) return hit
    }
    // fallback: contém artista e álbum no nome
    if (safeArtist.isNotBlank() && safeAlbum.isNotBlank()) {
        return media.firstOrNull { f ->
            val n = f.nameWithoutExtension.lowercase()
            n.contains(safeArtist.lowercase()) && n.contains(safeAlbum.lowercase())
        }
    }
    return null
}

/** Intent para o app baixador externo (FFmpegKit completo). */
internal const val ACTION_FETCH_ANIMATED_COVER = "com.tolete.player.action.FETCH_ANIMATED_COVER"
