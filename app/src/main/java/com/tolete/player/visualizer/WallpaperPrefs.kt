package com.tolete.player.visualizer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/**
 * Configuração do papel de parede animado — separada do menu de presets do Tocando agora:
 * tem o próprio modo de troca, intervalo, preset fixo, favoritos e foto padrão.
 *
 * A foto padrão é copiada (reduzida) para dentro do app, então não depende de permissão
 * de leitura da galeria nem do arquivo original continuar existindo.
 */
object WallpaperPrefs {

    enum class Mode { RANDOM, SEQUENTIAL, FIXED }

    data class Config(
        val mode: Mode,
        /** 0 = não troca sozinho. Vale para aleatório e sequencial. */
        val intervalSec: Int,
        val fixedPreset: String?,
        val favoritesOnly: Boolean,
        /** Modo 60 fps (mais fluido, gasta mais bateria); desligado = 30 fps. */
        val fps60: Boolean,
        /** Foto escolhida pelo usuário; null = usa a foto padrão do app ([DEFAULT_ASSET]). */
        val imagePath: String?,
        /** Foto idle independente do wallpaper de capa; null = usa a foto padrão do app. */
        val coverImagePath: String?
    )

    /** Foto padrão que acompanha o app (assets/), usada enquanto o usuário não escolher outra. */
    const val DEFAULT_ASSET = "wallpaper_default.jpg"

    private const val PREFS = "lyron_wallpaper"
    private const val K_MODE = "mode"
    private const val K_INTERVAL = "interval_sec"
    private const val K_FIXED = "fixed_preset"
    private const val K_FAVS_ONLY = "favorites_only"
    private const val K_FPS60 = "fps_60"
    private const val K_LAST = "last_preset"
    private const val IDLE_FILE = "wallpaper_idle.jpg"
    private const val COVER_IDLE_FILE = "wallpaper_cover_idle.jpg"
    private const val MAX_IMAGE_SIDE = 2560

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun idleImageFile(context: Context): File = File(context.applicationContext.filesDir, IDLE_FILE)
    fun coverIdleImageFile(context: Context): File = File(context.applicationContext.filesDir, COVER_IDLE_FILE)

    fun read(context: Context): Config {
        val p = prefs(context)
        val mode = try {
            Mode.valueOf(p.getString(K_MODE, Mode.RANDOM.name) ?: Mode.RANDOM.name)
        } catch (_: Exception) {
            Mode.RANDOM
        }
        val image = idleImageFile(context).takeIf { it.isFile && it.length() > 0L }?.absolutePath
        val coverImage = coverIdleImageFile(context).takeIf { it.isFile && it.length() > 0L }?.absolutePath
        return Config(
            mode = mode,
            intervalSec = p.getInt(K_INTERVAL, 30).coerceIn(0, 600),
            fixedPreset = p.getString(K_FIXED, null)?.takeIf { it.isNotBlank() },
            favoritesOnly = p.getBoolean(K_FAVS_ONLY, false),
            fps60 = p.getBoolean(K_FPS60, false),
            imagePath = image,
            coverImagePath = coverImage
        )
    }

    fun setMode(context: Context, mode: Mode) = prefs(context).edit().putString(K_MODE, mode.name).apply()
    fun setIntervalSec(context: Context, sec: Int) = prefs(context).edit().putInt(K_INTERVAL, sec.coerceIn(0, 600)).apply()
    fun setFixedPreset(context: Context, path: String?) = prefs(context).edit().putString(K_FIXED, path).apply()
    fun setFavoritesOnly(context: Context, enabled: Boolean) = prefs(context).edit().putBoolean(K_FAVS_ONLY, enabled).apply()
    fun setFps60(context: Context, enabled: Boolean) = prefs(context).edit().putBoolean(K_FPS60, enabled).apply()

    /** Último preset exibido no papel de parede (para o modo sequencial continuar de onde parou). */
    fun saveLast(context: Context, path: String?) {
        if (!path.isNullOrBlank()) prefs(context).edit().putString(K_LAST, path).apply()
    }

    private fun last(context: Context): String? = prefs(context).getString(K_LAST, null)

    /** Nomes de arquivo dos presets favoritos (os mesmos marcados no menu de presets do app). */
    private fun favoriteFileNames(context: Context): Set<String> =
        context.applicationContext.getSharedPreferences("tolete", Context.MODE_PRIVATE)
            .getStringSet("milk_preset_favs", emptySet())?.toSet() ?: emptySet()

    private fun pool(context: Context, all: List<String>, cfg: Config): List<String> {
        if (!cfg.favoritesOnly) return all
        val favs = favoriteFileNames(context)
        return all.filter { File(it).name in favs }.ifEmpty { all }
    }

    private fun alphabetical(list: List<String>): List<String> =
        list.sortedBy { File(it).nameWithoutExtension.lowercase(Locale.ROOT) }

    /** Preset com que o papel de parede começa a exibir. */
    fun pickFirst(context: Context, all: List<String>, cfg: Config): String? {
        val fixed = cfg.fixedPreset?.takeIf { File(it).exists() }
        if (all.isEmpty()) return fixed
        return when (cfg.mode) {
            Mode.FIXED -> fixed ?: all.random()
            Mode.SEQUENTIAL -> pickNext(context, all, cfg, last(context))
            Mode.RANDOM -> pool(context, all, cfg).random()
        }
    }

    /** Próximo preset da troca automática (aleatório, sequencial ou o fixo). */
    fun pickNext(context: Context, all: List<String>, cfg: Config, current: String?): String? {
        if (cfg.mode == Mode.FIXED) return cfg.fixedPreset?.takeIf { File(it).exists() } ?: current
        val pool = pool(context, all, cfg)
        if (pool.isEmpty()) return null
        return when (cfg.mode) {
            Mode.SEQUENTIAL -> {
                val ordered = alphabetical(pool)
                val i = current?.let { c ->
                    ordered.indexOf(c).takeIf { it >= 0 }
                        ?: ordered.indexOfFirst { File(it).name == File(c).name }
                } ?: -1
                if (i < 0) ordered.first() else ordered[(i + 1) % ordered.size]
            }
            else -> pool.filterNot { it == current }.ifEmpty { pool }.random()
        }
    }

    /** Copia [uri] como foto padrão (reduzida a no máximo 2560 px e com a rotação do EXIF aplicada). */
    fun importIdleImage(context: Context, uri: Uri, coverMode: Boolean = false): Boolean = try {
        val resolver = context.applicationContext.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            false
        } else {
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_IMAGE_SIDE) sample *= 2
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }
            if (decoded == null) {
                false
            } else {
                val degrees = try {
                    resolver.openInputStream(uri)?.use { s ->
                        when (android.media.ExifInterface(s).getAttributeInt(
                            android.media.ExifInterface.TAG_ORIENTATION,
                            android.media.ExifInterface.ORIENTATION_NORMAL
                        )) {
                            android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                            android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                            android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                            else -> 0f
                        }
                    } ?: 0f
                } catch (_: Throwable) {
                    0f
                }
                val bitmap = if (degrees != 0f) {
                    Bitmap.createBitmap(
                        decoded, 0, 0, decoded.width, decoded.height,
                        Matrix().apply { postRotate(degrees) }, true
                    )
                } else decoded
                val target = if (coverMode) coverIdleImageFile(context) else idleImageFile(context)
                val tmp = File(target.path + ".tmp")
                FileOutputStream(tmp).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                val ok = tmp.length() > 0L && (tmp.renameTo(target) || run {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                    true
                })
                if (bitmap !== decoded) bitmap.recycle()
                decoded.recycle()
                ok
            }
        }
    } catch (_: Throwable) {
        false
    }

    fun clearIdleImage(context: Context) {
        try { idleImageFile(context).delete() } catch (_: Exception) { }
    }

    fun clearCoverIdleImage(context: Context) {
        try { coverIdleImageFile(context).delete() } catch (_: Exception) { }
    }
}
