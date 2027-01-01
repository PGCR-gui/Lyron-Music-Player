package com.tolete.player

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import com.tolete.player.data.DsfHeader
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Converte o que o Chromecast não toca (DSF e PCM acima de 96 kHz) para WAV de 24 bits. */
internal object CastTranscoder {
    private const val TAG = "LyronCast"
    private const val MAX_RATE = 96_000

    fun needsConversion(context: Context, uri: Uri): Boolean = isDsf(context, uri) || sampleRate(context, uri) > MAX_RATE

    /** Devolve o WAV pronto (em cache) ou null se falhar ou for cancelado. */
    fun convert(context: Context, uri: Uri, cancelled: () -> Boolean): File? {
        val folder = File(context.cacheDir, "cast").apply { mkdirs() }
        val size = try {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: 0L
        } catch (_: Exception) {
            0L
        }
        val target = File(folder, "${uri.toString().hashCode()}_$size.wav")
        if (target.length() > 44L) return target
        val partial = File(folder, target.name + ".part")
        return try {
            // Guarda só os dois últimos, fora o que vai ser criado: cada um passa de 100 MB.
            folder.listFiles()?.sortedByDescending { it.lastModified() }?.drop(2)?.forEach { it.delete() }
            var rate = 0
            var channels = 0
            BufferedOutputStream(FileOutputStream(partial), 1 shl 16).use { out ->
                out.write(ByteArray(44))
                val format = if (isDsf(context, uri)) dsf(context, uri, out, cancelled)
                    else pcm(context, uri, out, cancelled)
                rate = format.first
                channels = format.second
            }
            if (cancelled() || rate <= 0) {
                partial.delete()
                return null
            }
            writeHeader(partial, rate, channels)
            if (partial.renameTo(target)) target else null
        } catch (e: Throwable) {
            Log.w(TAG, "conversão", e)
            partial.delete()
            null
        }
    }

    private fun isDsf(context: Context, uri: Uri): Boolean = try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val magic = ByteArray(4)
            input.read(magic) == 4 && String(magic) == "DSD "
        } ?: false
    } catch (_: Exception) {
        false
    }

    private fun sampleRate(context: Context, uri: Uri): Int {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(context, uri, null)
            val format = extractor.getTrackFormat(0)
            if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) format.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 0
        } catch (_: Exception) {
            0
        } finally {
            extractor.release()
        }
    }

    /** Passa-baixa (sinc com janela de Blackman), ganho 1. [cutoff] em fração da taxa de entrada. */
    private fun lowPass(taps: Int, cutoff: Double): FloatArray {
        val middle = (taps - 1) / 2.0
        val h = DoubleArray(taps) { n ->
            val x = n - middle
            val sinc = if (x == 0.0) 2 * cutoff else sin(2 * PI * cutoff * x) / (PI * x)
            val window = 0.42 - 0.5 * cos(2 * PI * n / (taps - 1)) + 0.08 * cos(4 * PI * n / (taps - 1))
            sinc * window
        }
        val sum = h.sum()
        return FloatArray(taps) { (h[it] / sum).toFloat() }
    }

    private fun put24(buffer: ByteArray, at: Int, sample: Float) {
        val v = (sample.coerceIn(-1f, 1f) * 8_388_607f).roundToInt()
        buffer[at] = v.toByte()
        buffer[at + 1] = (v shr 8).toByte()
        buffer[at + 2] = (v shr 16).toByte()
    }

    /** Filtra e reduz a taxa por um número inteiro (192 → 96, 176,4 → 88,2). */
    private class Decimator(private val channels: Int, private val factor: Int, private val out: OutputStream) {
        private val taps = lowPass(64 * factor, 0.45 / factor)
        private val history = Array(channels) { FloatArray(taps.size) }
        private var position = 0
        private var phase = 0
        private val frame = ByteArray(channels * 3)

        fun push(samples: FloatArray) {
            for (c in 0 until channels) history[c][position] = samples[c]
            position = (position + 1) % taps.size
            if (++phase < factor) return
            phase = 0
            for (c in 0 until channels) {
                val line = history[c]
                var sum = 0f
                var index = position
                for (t in taps.indices) {
                    sum += line[index] * taps[t]
                    if (++index == line.size) index = 0
                }
                put24(frame, c * 3, sum)
            }
            out.write(frame)
        }
    }

    private fun pcm(context: Context, uri: Uri, out: OutputStream, cancelled: () -> Boolean): Pair<Int, Int> {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            val input = extractor.getTrackFormat(0)
            extractor.selectTrack(0)
            val inputRate = input.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val channels = input.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            var factor = 1
            while (inputRate / factor > MAX_RATE) factor++
            // Pede 32 bits em ponto flutuante para não perder a resolução de arquivos 24 bits.
            input.setInteger(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_FLOAT)
            val decoder = MediaCodec.createDecoderByType(input.getString(MediaFormat.KEY_MIME)!!)
            codec = decoder
            decoder.configure(input, null, null, 0)
            decoder.start()
            val decimator = Decimator(channels, factor, out)
            val samples = FloatArray(channels)
            val info = MediaCodec.BufferInfo()
            var encoding = AudioFormat.ENCODING_PCM_16BIT
            var fed = false
            var idle = 0
            while (!cancelled()) {
                if (!fed) {
                    val index = decoder.dequeueInputBuffer(10_000)
                    if (index >= 0) {
                        val read = extractor.readSampleData(decoder.getInputBuffer(index)!!, 0)
                        if (read < 0) {
                            decoder.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            fed = true
                        } else {
                            decoder.queueInputBuffer(index, 0, read, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val index = decoder.dequeueOutputBuffer(info, 10_000)
                if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val format = decoder.outputFormat
                    encoding = if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                        format.getInteger(MediaFormat.KEY_PCM_ENCODING)
                    } else AudioFormat.ENCODING_PCM_16BIT
                } else if (index >= 0) {
                    idle = 0
                    val buffer: ByteBuffer = decoder.getOutputBuffer(index)!!.order(ByteOrder.nativeOrder())
                    buffer.position(info.offset)
                    buffer.limit(info.offset + info.size)
                    val width = if (encoding == AudioFormat.ENCODING_PCM_FLOAT) 4 else 2
                    while (buffer.remaining() >= width * channels) {
                        for (c in 0 until channels) {
                            samples[c] = if (width == 4) buffer.float else buffer.short / 32768f
                        }
                        decimator.push(samples)
                    }
                    decoder.releaseOutputBuffer(index, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                } else if (fed && ++idle > 500) {
                    break
                }
            }
            return inputRate / factor to channels
        } finally {
            try { codec?.release() } catch (_: Exception) { }
            extractor.release()
        }
    }

    /**
     * DSD → PCM: filtro passa-baixa sobre os bits (±1) seguido de redução de taxa. O filtro é
     * pré-calculado por byte, então cada amostra custa uma consulta a cada 8 bits.
     */
    private fun dsf(context: Context, uri: Uri, out: OutputStream, cancelled: () -> Boolean): Pair<Int, Int> {
        val stream = context.contentResolver.openInputStream(uri) ?: return 0 to 0
        DataInputStream(stream.buffered(1 shl 16)).use { input ->
            val raw = ByteArray(DsfHeader.HEADER_SIZE)
            input.readFully(raw)
            val header = DsfHeader.parse(raw) ?: return 0 to 0
            val channels = header.channelCount
            // Bytes de DSD por amostra de saída: DSD64 (2,8 MHz) / 32 = 88,2 kHz.
            var step = 1
            while (header.dsdSampleRateHz / (8 * step) > MAX_RATE) step++
            val bytesPerTaps = 8 * step
            val taps = lowPass(bytesPerTaps * 8, 0.42 / (8 * step))
            val table = Array(bytesPerTaps) { b ->
                FloatArray(256) { value ->
                    var sum = 0f
                    // No DSF o primeiro bit no tempo é o menos significativo.
                    for (bit in 0 until 8) sum += if ((value shr bit) and 1 == 1) taps[b * 8 + bit] else -taps[b * 8 + bit]
                    sum
                }
            }
            val history = Array(channels) { IntArray(bytesPerTaps) { 0x69 } } // 0x69 = silêncio em DSD
            var position = 0
            var phase = 0
            val block = header.blockSizePerChannel
            val data = Array(channels) { ByteArray(block) }
            val frame = ByteArray(channels * 3)
            var left = header.bytesPerChannel
            while (left > 0 && !cancelled()) {
                for (c in 0 until channels) input.readFully(data[c])
                val count = minOf(left, block.toLong()).toInt()
                for (i in 0 until count) {
                    for (c in 0 until channels) history[c][position] = data[c][i].toInt() and 0xFF
                    position = (position + 1) % bytesPerTaps
                    if (++phase < step) continue
                    phase = 0
                    for (c in 0 until channels) {
                        var sum = 0f
                        var index = position
                        for (b in 0 until bytesPerTaps) {
                            sum += table[b][history[c][index]]
                            if (++index == bytesPerTaps) index = 0
                        }
                        put24(frame, c * 3, sum)
                    }
                    out.write(frame)
                }
                left -= count
            }
            return header.dsdSampleRateHz / (8 * step) to channels
        }
    }

    private fun writeHeader(file: File, rate: Int, channels: Int) {
        val data = file.length() - 44L
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray()).putInt((data + 36L).toInt()).put("WAVE".toByteArray())
        header.put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(channels.toShort())
        header.putInt(rate).putInt(rate * channels * 3).putShort((channels * 3).toShort()).putShort(24)
        header.put("data".toByteArray()).putInt(data.toInt())
        RandomAccessFile(file, "rw").use { it.write(header.array()) }
    }
}
