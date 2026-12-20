package com.tolete.player.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.tolete.player.data.LyricLine
import com.tolete.player.data.LyricsEmbedder
import com.tolete.player.data.Track
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object TrackShareHelper {
    fun shareAudio(context: Context, track: Track, zip: Boolean) {
        Thread {
            try {
                val resolver = context.contentResolver
                val source = track.uri
                val fileName = File(track.path).name.takeIf { it.contains('.') }
                    ?: "${safe(track.artist)} - ${safe(track.title)}.audio"
                val uri: Uri
                val mime: String
                if (zip) {
                    val dir = File(context.cacheDir, "share").apply { mkdirs() }
                    val out = File(dir, "${safe(track.artist)} - ${safe(track.title)}.zip")
                    resolver.openInputStream(source)?.use { input ->
                        ZipOutputStream(out.outputStream().buffered()).use { zos ->
                            zos.putNextEntry(ZipEntry(fileName))
                            input.copyTo(zos, 64 * 1024)
                            zos.closeEntry()
                        }
                    } ?: throw IllegalStateException("Não foi possível ler o arquivo de áudio")
                    uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", out)
                    mime = "application/zip"
                } else {
                    uri = if (source.scheme == "file") {
                        FileProvider.getUriForFile(context, "${context.packageName}.updates", File(source.path!!))
                    } else source
                    mime = resolver.getType(source) ?: "audio/*"
                }
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = mime
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "${track.title} — ${track.artist}")
                    clipData = ClipData.newUri(resolver, track.title, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(share, if (zip) "Compartilhar música em ZIP" else "Compartilhar música")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e: Exception) {
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    Toast.makeText(context, "Não foi possível compartilhar: ${e.localizedMessage ?: "erro de arquivo"}", Toast.LENGTH_LONG).show()
                }
                android.util.Log.e("TrackShare", "Erro ao compartilhar áudio", e)
            }
        }.start()
    }

    /** Empacota todas as faixas num único anexo ZIP, preservando o nome de cada arquivo. */
    fun shareAudioZip(context: Context, tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val appContext = context.applicationContext
        Thread {
            try {
                val dir = File(appContext.cacheDir, "share").apply { mkdirs() }
                val out = File(dir, "Músicas - ${tracks.size} faixas - ${System.currentTimeMillis()}.zip")
                val usedNames = mutableSetOf<String>()
                ZipOutputStream(out.outputStream().buffered()).use { zos ->
                    tracks.forEach { track ->
                        val sourceName = File(track.path).name.takeIf { it.contains('.') }
                            ?: "${safe(track.artist)} - ${safe(track.title)}.audio"
                        val baseName = safe(sourceName)
                        var entryName = baseName
                        var suffix = 2
                        while (!usedNames.add(entryName.lowercase())) {
                            val dot = baseName.lastIndexOf('.')
                            entryName = if (dot > 0) "${baseName.substring(0, dot)} ($suffix)${baseName.substring(dot)}"
                            else "$baseName ($suffix)"
                            suffix++
                        }
                        val input = appContext.contentResolver.openInputStream(track.uri)
                            ?: throw IllegalStateException("Não foi possível ler ${track.title}")
                        input.use {
                            zos.putNextEntry(ZipEntry(entryName))
                            it.copyTo(zos, 64 * 1024)
                            zos.closeEntry()
                        }
                    }
                }
                val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.updates", out)
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "application/zip"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "${tracks.size} músicas")
                    clipData = ClipData.newUri(appContext.contentResolver, "Músicas em ZIP", uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                appContext.startActivity(Intent.createChooser(share, "Compartilhar músicas em ZIP")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e: Exception) {
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    Toast.makeText(appContext, "Não foi possível preparar o ZIP: ${e.localizedMessage ?: "erro de arquivo"}", Toast.LENGTH_LONG).show()
                }
                android.util.Log.e("TrackShare", "Erro ao gerar ZIP de músicas", e)
            }
        }.start()
    }

    fun shareLyricsZip(context: Context, track: Track, lines: List<LyricLine>) {
        Thread {
            try {
                val clean = lines.filter { it.text.isNotBlank() || it.words.any { w -> w.text.isNotBlank() } }
                if (clean.isEmpty()) throw IllegalStateException("Nenhuma letra disponível")
                val base = "${safe(track.artist)} - ${safe(track.title)}"
                val lrc = LyricsEmbedder.linesToLrcText(clean)
                val txt = clean.joinToString("\n") { line -> line.text.ifBlank { line.words.joinToString("") { it.text } } }
                val out = File(File(context.cacheDir, "share").apply { mkdirs() }, "$base - letra.zip")
                ZipOutputStream(out.outputStream().buffered()).use { zip ->
                    zip.putNextEntry(ZipEntry("$base.lrc")); zip.write(lrc.toByteArray(Charsets.UTF_8)); zip.closeEntry()
                    zip.putNextEntry(ZipEntry("$base.txt")); zip.write(txt.toByteArray(Charsets.UTF_8)); zip.closeEntry()
                }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", out)
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "application/zip"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "Letra completa — ${track.title}")
                    clipData = ClipData.newUri(context.contentResolver, "ZIP da letra", uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(send, "Compartilhar letra completa (.lrc + .txt)")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e: Exception) {
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    Toast.makeText(context, "Não foi possível preparar o ZIP da letra", Toast.LENGTH_LONG).show()
                }
                android.util.Log.e("TrackShare", "Erro ao gerar ZIP da letra", e)
            }
        }.start()
    }

    private fun safe(value: String) = value.trim().replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").take(80).ifBlank { "Desconhecido" }
}
