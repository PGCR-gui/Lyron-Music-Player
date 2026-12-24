package com.tolete.player.data

import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import org.jaudiotagger.tag.TagOptionSingleton
import java.io.File

/**
 * Grava tags no arquivo de áudio com JAudioTagger.
 * Precisa de path real e permissão de escrita
 * (idealmente “Acesso a todos os arquivos”).
 */
object TagWriter {

    data class Result(val ok: Boolean, val message: String)

    /** Conjunto completo de campos editáveis (versão experimental). */
    data class Fields(
        val title: String = "",
        val artist: String = "",
        val album: String = "",
        val albumArtist: String = "",
        val genre: String = "",
        val year: String = "",
        val track: String = "",
        val trackTotal: String = "",
        val disc: String = "",
        val discTotal: String = "",
        val composer: String = "",
        val lyricist: String = "",
        val comment: String = "",
        val lyrics: String = "",
        /**
         * Só apaga a letra do arquivo quando o usuário esvaziou de propósito um campo que tinha letra.
         * Campo de letra em branco por qualquer outro motivo (leitura falhou, letra em outra tag,
         * etc.) NÃO remove a letra existente.
         */
        val clearLyrics: Boolean = false,
        /**
         * false = o usuário não mexeu na letra (ex.: trocou só a capa): o campo LYRICS do arquivo
         * não é tocado nem verificado. Antes, qualquer diferença de formato na releitura da letra
         * (quebras de linha, outra tag de origem) fazia a gravação inteira falhar por causa da capa.
         */
        val lyricsChanged: Boolean = true,
        val bpm: String = "",
        val isrc: String = "",
        val copyright: String = "",
        val encoder: String = "",
        val publisher: String = "",
        val originalArtist: String = "",
        val originalYear: String = "",
        /** Nova capa (JPEG) a gravar junto com as tags; null = não alterar. */
        val cover: ByteArray? = null
    )

    init {
        try {
            TagOptionSingleton.getInstance().setAndroid(true)
        } catch (_: Throwable) {
        }
    }

    /**
     * Grava apenas os campos informados (não-nulos). Campos omitidos permanecem intactos no arquivo.
     * Útil para edição em lote (Artista / Álbum / Artista do Álbum).
     */
    fun writePartial(
        context: Context,
        track: Track,
        artist: String? = null,
        album: String? = null,
        albumArtist: String? = null,
        genre: String? = null,
        year: String? = null,
        trackTotal: String? = null,
        discTotal: String? = null
    ): Result {
        if (artist == null && album == null && albumArtist == null && genre == null && year == null && trackTotal == null && discTotal == null) {
            return Result(true, "Nada a alterar")
        }
        val file = resolveWritableFile(context, track)
            ?: return Result(
                false,
                "Sem acesso de escrita ao arquivo. Ative “Acesso a todos os arquivos” nas definições do sistema."
            )
        return try {
            val audio = AudioFileIO.read(file)
            val tag = audio.tagOrCreateAndSetDefault
            fun set(key: FieldKey, value: String) {
                val v = value.trim()
                try {
                    if (v.isEmpty()) tag.deleteField(key) else tag.setField(key, v)
                } catch (_: Exception) { }
            }
            artist?.let { set(FieldKey.ARTIST, it) }
            album?.let { set(FieldKey.ALBUM, it) }
            albumArtist?.let { set(FieldKey.ALBUM_ARTIST, it) }
            genre?.let { set(FieldKey.GENRE, it) }
            year?.let { set(FieldKey.YEAR, it) }
            trackTotal?.let { set(FieldKey.TRACK_TOTAL, it) }
            discTotal?.let { set(FieldKey.DISC_TOTAL, it) }
            audio.commit()
            Result(true, "Tags gravadas em ${file.name}")
        } catch (e: Exception) {
            Result(false, e.message?.take(160) ?: "Falha ao gravar tags")
        }
    }

    /**
     * Campos da edição em lote. null = não mexe no campo; "" = apaga a tag; qualquer outro
     * valor substitui. Só inclui campos que fazem sentido para várias faixas ao mesmo tempo.
     */
    data class BatchFields(
        val artist: String? = null,
        val album: String? = null,
        val albumArtist: String? = null,
        val genre: String? = null,
        val year: String? = null,
        val trackTotal: String? = null,
        val disc: String? = null,
        val discTotal: String? = null,
        val composer: String? = null,
        val lyricist: String? = null,
        val comment: String? = null,
        val publisher: String? = null,
        val copyright: String? = null,
        val originalArtist: String? = null,
        val originalYear: String? = null,
        /** Nova capa (JPEG) para todas as faixas; null = manter. */
        val cover: ByteArray? = null
    ) {
        val hasChanges: Boolean
            get() = cover != null || listOf(
                artist, album, albumArtist, genre, year, trackTotal, disc, discTotal, composer,
                lyricist, comment, publisher, copyright, originalArtist, originalYear
            ).any { it != null }
    }

    /** Grava só os campos de [f] que não são nulos (com fallback SAF, como as demais edições). */
    fun writeBatch(context: Context, track: Track, f: BatchFields): Result {
        if (!f.hasChanges) return Result(true, "Nada a alterar")
        return editFile(context, track, { name -> "Tags gravadas em $name" }) { audio ->
            val tag = audio.tagOrCreateAndSetDefault
            fun set(key: FieldKey, value: String?) {
                if (value == null) return
                val v = value.trim()
                try {
                    if (v.isEmpty()) tag.deleteField(key) else tag.setField(key, v)
                } catch (_: Exception) { }
            }
            set(FieldKey.ARTIST, f.artist)
            set(FieldKey.ALBUM, f.album)
            set(FieldKey.ALBUM_ARTIST, f.albumArtist)
            set(FieldKey.GENRE, f.genre)
            set(FieldKey.YEAR, f.year)
            set(FieldKey.TRACK_TOTAL, f.trackTotal)
            set(FieldKey.DISC_NO, f.disc)
            set(FieldKey.DISC_TOTAL, f.discTotal)
            set(FieldKey.COMPOSER, f.composer)
            set(FieldKey.LYRICIST, f.lyricist)
            set(FieldKey.COMMENT, f.comment)
            set(FieldKey.RECORD_LABEL, f.publisher)
            set(FieldKey.COPYRIGHT, f.copyright)
            set(FieldKey.ORIGINAL_ARTIST, f.originalArtist)
            set(FieldKey.ORIGINAL_YEAR, f.originalYear)
            f.cover?.let { setCover(tag, it, "image/jpeg") }
        }
    }

    /** Grava apenas o campo de letras (LYRICS), sem alterar outras tags. */
    fun writeLyricsOnly(context: Context, track: Track, lyrics: String): Result =
        editFile(context, track, { name -> "Letras gravadas em $name" }) { audio ->
            val tag = audio.tagOrCreateAndSetDefault
            val v = lyrics.trim()
            if (v.isEmpty()) {
                tag.deleteField(FieldKey.LYRICS)
            } else {
                tag.setField(FieldKey.LYRICS, v)
                val storedLyrics = tag.getFirst(FieldKey.LYRICS).orEmpty().trim()
                if (!sameLyrics(storedLyrics, v)) {
                    throw IllegalStateException("O formato não confirmou a gravação da letra sincronizada")
                }
            }
        }

    /** Compara letras ignorando diferença de quebra de linha (\r\n x \n) e espaços nas pontas. */
    private fun sameLyrics(a: String, b: String): Boolean {
        fun norm(s: String) = s.replace("\r\n", "\n").replace('\r', '\n').trim()
        return norm(a) == norm(b)
    }

    fun write(context: Context, track: Track, fields: Fields): Result =
        editFile(context, track, { name -> "Tags gravadas em $name" }) { audio ->
            val tag = audio.tagOrCreateAndSetDefault

            fun set(key: FieldKey, value: String) {
                val v = value.trim()
                try {
                    if (v.isEmpty()) {
                        tag.deleteField(key)
                    } else {
                        tag.setField(key, v)
                    }
                } catch (_: Exception) {
                    // Campo não suportado neste formato — ignora
                }
            }

            set(FieldKey.TITLE, fields.title)
            set(FieldKey.ARTIST, fields.artist)
            set(FieldKey.ALBUM, fields.album)
            set(FieldKey.ALBUM_ARTIST, fields.albumArtist)
            set(FieldKey.GENRE, fields.genre)
            set(FieldKey.YEAR, fields.year)

            val trackVal = when {
                fields.track.isNotBlank() && fields.trackTotal.isNotBlank() ->
                    "${fields.track.trim()}/${fields.trackTotal.trim()}"
                fields.track.isNotBlank() -> fields.track.trim()
                else -> ""
            }
            set(FieldKey.TRACK, trackVal)
            set(FieldKey.TRACK_TOTAL, fields.trackTotal)

            val discVal = when {
                fields.disc.isNotBlank() && fields.discTotal.isNotBlank() ->
                    "${fields.disc.trim()}/${fields.discTotal.trim()}"
                fields.disc.isNotBlank() -> fields.disc.trim()
                else -> ""
            }
            set(FieldKey.DISC_NO, discVal)
            set(FieldKey.DISC_TOTAL, fields.discTotal)

            set(FieldKey.COMPOSER, fields.composer)
            set(FieldKey.LYRICIST, fields.lyricist)
            set(FieldKey.COMMENT, fields.comment)
            if (fields.lyricsChanged) {
                if (fields.lyrics.isNotBlank()) {
                    val requestedLyrics = fields.lyrics.trim()
                    val previousLyrics = try { tag.getFirst(FieldKey.LYRICS).orEmpty().trim() } catch (_: Exception) { "" }
                    if (!sameLyrics(requestedLyrics, previousLyrics)) {
                        set(FieldKey.LYRICS, requestedLyrics)
                        val storedLyrics = try { tag.getFirst(FieldKey.LYRICS).orEmpty().trim() } catch (_: Exception) { "" }
                        if (!sameLyrics(storedLyrics, requestedLyrics)) {
                            throw IllegalStateException("O formato não confirmou a gravação da letra sincronizada")
                        }
                    }
                } else if (fields.clearLyrics) {
                    try { tag.deleteField(FieldKey.LYRICS) } catch (_: Exception) { }
                }
            }
            set(FieldKey.BPM, fields.bpm)
            set(FieldKey.ISRC, fields.isrc)
            set(FieldKey.COPYRIGHT, fields.copyright)
            set(FieldKey.ENCODER, fields.encoder)
            set(FieldKey.RECORD_LABEL, fields.publisher)
            set(FieldKey.ORIGINAL_ARTIST, fields.originalArtist)
            set(FieldKey.ORIGINAL_YEAR, fields.originalYear)

            fields.cover?.let { setCover(tag, it, "image/jpeg") }
        }

    fun write(
        context: Context,
        track: Track,
        title: String,
        artist: String,
        album: String,
        genre: String,
        year: Int?,
        trackNumber: Int?
    ): Result = write(
        context,
        track,
        Fields(
            title = title,
            artist = artist,
            album = album,
            genre = genre,
            year = year?.takeIf { it > 0 }?.toString().orEmpty(),
            track = trackNumber?.takeIf { it > 0 }?.toString().orEmpty()
        )
    )

    /**
     * Substitui a capa embutida do arquivo pela imagem em [imageBytes] (JPEG/PNG).
     * Também grava uma cópia local em cache para a UI atualizar de imediato.
     * @return Result + caminho da capa em cache (se ok)
     */
    fun writeArtwork(
        context: Context,
        track: Track,
        imageBytes: ByteArray,
        mimeType: String = "image/jpeg"
    ): Pair<Result, String?> {
        val res = editFile(context, track, { name -> "Capa atualizada em $name" }) { audio ->
            setCover(audio.tagOrCreateAndSetDefault, imageBytes, mimeType)
        }
        if (!res.ok) return res to null
        return res to saveCoverPreview(context, imageBytes, mimeType)
    }

    /** Salva uma cópia da capa em filesDir/art (mesma pasta das capas da biblioteca; nome único, para o Coil não reutilizar a imagem antiga). */
    fun saveCoverPreview(context: Context, imageBytes: ByteArray, mimeType: String = "image/jpeg"): String {
        val cacheDir = File(context.filesDir, "art").apply { mkdirs() }
        val ext = when {
            mimeType.contains("png", ignoreCase = true) -> "png"
            mimeType.contains("webp", ignoreCase = true) -> "webp"
            mimeType.contains("gif", ignoreCase = true) -> "gif"
            else -> "jpg"
        }
        val out = File(cacheDir, "cover_${System.currentTimeMillis()}_${System.nanoTime()}.$ext")
        out.writeBytes(imageBytes)
        return out.absolutePath
    }

    private fun setCover(tag: org.jaudiotagger.tag.Tag, bytes: ByteArray, mime: String) {
        try { tag.deleteArtworkField() } catch (_: Exception) {}
        val artwork = org.jaudiotagger.tag.images.ArtworkFactory.getNew()
        artwork.binaryData = bytes
        artwork.mimeType = mime
        artwork.pictureType = 3 // front cover
        tag.setField(withImageSize(artwork, bytes))
    }

    /**
     * A versão Android do jaudiotagger lança UnsupportedOperationException em setImageFromData(),
     * que FLAC/Vorbis chamam ao criar o campo da capa. Aqui as dimensões vêm do BitmapFactory;
     * o resto é repassado ao objeto original.
     */
    private fun withImageSize(
        real: org.jaudiotagger.tag.images.Artwork,
        bytes: ByteArray
    ): org.jaudiotagger.tag.images.Artwork {
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val type = org.jaudiotagger.tag.images.Artwork::class.java
        return java.lang.reflect.Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { _, method, args ->
            when (method.name) {
                "setImageFromData" -> bounds.outWidth > 0 && bounds.outHeight > 0
                "getWidth" -> bounds.outWidth.coerceAtLeast(0)
                "getHeight" -> bounds.outHeight.coerceAtLeast(0)
                else -> method.invoke(real, *(args ?: emptyArray<Any>()))
            }
        } as org.jaudiotagger.tag.images.Artwork
    }

    /**
     * Edita o arquivo de áudio: primeiro direto pelo caminho real; se não houver acesso,
     * copia via ContentResolver (SAF/MediaStore) para um temporário, edita e grava de volta.
     */
    private fun editFile(
        context: Context,
        track: Track,
        okMsg: (String) -> String,
        edit: (org.jaudiotagger.audio.AudioFile) -> Unit
    ): Result {
        val direct = resolveWritableFile(context, track)
        var directError: String? = null
        if (direct != null) {
            try {
                val audio = AudioFileIO.read(direct)
                edit(audio)
                audio.commit()
                return Result(true, okMsg(direct.name))
            } catch (e: Exception) {
                android.util.Log.e("TagWriter", "Falha ao editar diretamente ${direct.absolutePath}", e)
                directError = e.message?.take(160) ?: "Falha ao gravar"
            }
        }
        if (track.uri.scheme == "content") {
            var tmp: File? = null
            try {
                val cr = context.contentResolver
                val name = displayName(context, track)
                val ext = name.substringAfterLast('.', "").ifBlank { "mp3" }
                val dir = File(context.cacheDir, "tagedit").apply { mkdirs() }
                tmp = File(dir, "edit_${System.nanoTime()}.$ext")
                val input = cr.openInputStream(track.uri)
                    ?: return Result(false, directError ?: "Não foi possível abrir o arquivo")
                input.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
                val audio = AudioFileIO.read(tmp)
                edit(audio)
                audio.commit()
                val out = cr.openOutputStream(track.uri, "wt") ?: run {
                    android.util.Log.e("TagWriter", "openOutputStream retornou null (authority=${track.uri.authority}, uri=${track.uri})")
                    return Result(false, "O provedor de arquivos não liberou escrita neste arquivo. Selecione a mídia por um local com permissão de edição.")
                }
                out.use { o -> tmp.inputStream().use { i -> i.copyTo(o) } }
                return Result(true, okMsg(name))
            } catch (e: SecurityException) {
                android.util.Log.e(
                    "TagWriter",
                    "Android negou escrita via content URI (authority=${track.uri.authority}, uri=${track.uri})",
                    e
                )
                return Result(
                    false,
                    "O Android recusou a escrita deste arquivo. Conceda permissão para editar a mídia/arquivo escolhido e tente novamente."
                )
            } catch (e: Exception) {
                android.util.Log.e(
                    "TagWriter",
                    "Falha no fallback SAF/MediaStore (authority=${track.uri.authority}, uri=${track.uri})",
                    e
                )
                return Result(false, e.message?.take(160) ?: directError ?: "Falha ao gravar")
            } finally {
                try { tmp?.delete() } catch (_: Exception) {}
            }
        }
        return Result(
            false,
            directError
                ?: "Sem acesso de escrita ao arquivo. Escolha novamente o arquivo por um seletor que permita edição, ou conceda acesso a todos os arquivos nas definições do sistema."
        )
    }

    private fun displayName(context: Context, track: Track): String {
        val fromPath = track.path.substringAfterLast('/')
        if (fromPath.contains('.')) return fromPath
        return try {
            context.contentResolver.query(
                track.uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null
            )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (_: Exception) { null } ?: fromPath
    }

    private fun resolveWritableFile(context: Context, track: Track): File? {
        val candidates = ArrayList<File>()
        if (track.path.startsWith("/")) candidates.add(File(track.path))
        track.uri.path?.takeIf { it.startsWith("/") }?.let { candidates.add(File(it)) }
        if (track.uri.scheme == "file") track.uri.path?.let { candidates.add(File(it)) }
        if (track.uri.scheme == "content") {
            resolveMediaStorePath(context, track.uri)?.let { candidates.add(File(it)) }
        }
        for (f in candidates.distinctBy { it.absolutePath }) {
            if (!f.isFile) continue
            if (f.canWrite()) return f
            if (hasAllFilesAccess() && f.parentFile?.exists() == true) return f
            if (f.parentFile?.canWrite() == true) return f
        }
        return null
    }

    private fun resolveMediaStorePath(context: Context, uri: android.net.Uri): String? {
        return try {
            context.contentResolver.query(
                uri, arrayOf(MediaStore.MediaColumns.DATA), null, null, null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(MediaStore.MediaColumns.DATA)
                    if (idx >= 0) c.getString(idx)?.takeIf { it.startsWith("/") } else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun hasAllFilesAccess(): Boolean =
        if (Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager() else true
}
