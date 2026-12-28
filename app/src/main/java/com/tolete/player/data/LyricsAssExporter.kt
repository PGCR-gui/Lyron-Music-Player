package com.tolete.player.data

import java.util.Locale
import kotlin.math.roundToInt

/** Preferências visuais de letra aplicáveis aos formatos de legenda. */
internal data class LyricsSubtitleStyle(
    val fontName: String = "Arial",
    val fontSizeSp: Float = 22f,
    val primaryArgb: Int = 0xFFFFFFFF.toInt(),
    val secondaryArgb: Int = 0x66FFFFFF,
    val outlineArgb: Int = 0xFF000000.toInt(),
    val outlineWidthDp: Float = 0f
)

/** Exporta letras sincronizadas como SRT simples ou ASS com temporização karaoke. */
internal object LyricsSubtitleExporter {
    private data class TimedLine(
        val sourceIndex: Int,
        val line: LyricLine,
        val startMs: Long
    )

    /** SRT: mantém a temporização por linha. A cor é gravada como tag HTML, suportada por vários players. */
    fun toSrt(lines: List<LyricLine>, style: LyricsSubtitleStyle = LyricsSubtitleStyle()): String {
        val timed = timedLines(lines)
        if (timed.isEmpty()) return ""
        val color = htmlColor(style.primaryArgb)
        return buildString {
            timed.forEachIndexed { index, event ->
                val text = displayText(event.line)
                if (text.isNotBlank()) {
                    if (isNotEmpty()) appendLine().appendLine()
                    appendLine((index + 1).toString())
                    append(formatSrtTime(event.startMs))
                    append(" --> ")
                    appendLine(formatSrtTime(eventEndMs(timed, index)))
                    append("<font color=\"").append(color).append("\">")
                    append(escapeSrtHtml(text))
                    append("</font>")
                }
            }
        }
    }

    /**
     * Gera ASS com cores, tamanho e contorno configurados no app. As palavras sincronizadas mantêm
     * o efeito karaoke (\k ou \kf); os efeitos exclusivos do player (animações e stage effects) não são
     * reproduzíveis como estilos de legenda e são omitidos.
     */
    fun toAss(
        lines: List<LyricLine>,
        style: LyricsSubtitleStyle = LyricsSubtitleStyle(),
        /** true = \kf (preenchimento progressivo); false = \k (acende a sílaba de uma vez). */
        progressiveFill: Boolean = true
    ): String {
        val timed = timedLines(lines)
        if (timed.isEmpty()) return ""
        val fontName = style.fontName.substringAfterLast('/').substringAfterLast(':')
            .substringBeforeLast('.').replace(',', ' ').ifBlank { "Arial" }
        val configuredFontSize = style.fontSizeSp.takeIf { it.isFinite() } ?: 22f
        val configuredOutlineWidth = style.outlineWidthDp.takeIf { it.isFinite() } ?: 0f
        val fontSize = (configuredFontSize.coerceIn(8f, 96f) * (54f / 22f)).roundToInt().coerceAtLeast(1)
        val outline = (configuredOutlineWidth.coerceIn(0f, 12f) * (54f / 22f)).coerceIn(0f, 30f)
        return buildString {
            appendLine("[Script Info]")
            appendLine("; Lyron Music Player — legenda de vídeo")
            appendLine("ScriptType: v4.00+")
            appendLine("WrapStyle: 2")
            appendLine("ScaledBorderAndShadow: yes")
            appendLine("PlayResX: 1920")
            appendLine("PlayResY: 1080")
            appendLine()
            appendLine("[V4+ Styles]")
            appendLine("Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding")
            appendLine(
                "Style: Default,$fontName,$fontSize,${assColor(style.primaryArgb)}," +
                    "${assColor(style.secondaryArgb)},${assColor(style.outlineArgb)},&H80000000," +
                    "0,0,0,0,100,100,0,0,1,${formatDecimal(outline)},0,2,60,60,48,1"
            )
            appendLine()
            appendLine("[Events]")
            appendLine("Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text")
            timed.forEachIndexed { index, event ->
                val endMs = eventEndMs(timed, index)
                val hasKaraoke = event.line.words.any { it.timeMs >= 0L && it.text.isNotBlank() }
                val text = if (hasKaraoke) renderKaraokeText(event.line, endMs, if (progressiveFill) "kf" else "k") else escapeAssText(displayText(event.line))
                if (text.isNotBlank()) {
                    append("Dialogue: 0,")
                    append(formatAssTime(event.startMs))
                    append(',')
                    append(formatAssTime(endMs))
                    append(",Default,").append(if (event.line.isBackground) "bg" else "").append(",0,0,0,,")
                    appendLine(text)
                }
            }
        }
    }

    private fun timedLines(lines: List<LyricLine>): List<TimedLine> = lines.mapIndexedNotNull { index, line ->
        if (line.isTranslation) return@mapIndexedNotNull null
        val firstTimedWord = line.words.firstOrNull { it.timeMs >= 0L && it.text.isNotBlank() }
        val start = firstTimedWord?.timeMs ?: line.timeMs.takeIf { it >= 0L } ?: return@mapIndexedNotNull null
        if (displayText(line).isBlank()) null else TimedLine(index, line, start)
    }.sortedWith(compareBy<TimedLine> { it.startMs }.thenBy { it.sourceIndex })

    private fun displayText(line: LyricLine): String {
        val raw = line.text.ifBlank {
            buildString {
                line.words.forEachIndexed { index, word ->
                    if (index > 0 && !word.isSyllable) append(' ')
                    append(word.text)
                }
            }
        }
        return stripLyronTags(raw).trim()
    }

    private fun eventEndMs(events: List<TimedLine>, index: Int): Long {
        val event = events[index]
        val start = event.startMs
        val nextLineStart = events.drop(index + 1).firstOrNull { it.startMs > start }?.startMs
        val lastWordEnd = event.line.words.mapNotNull { it.endMs.takeIf { end -> end > start } }.maxOrNull()
        val explicitEnd = event.line.endMs.takeIf { it > start }
        val naturalEnd = listOfNotNull(explicitEnd, lastWordEnd).maxOrNull()
        return (naturalEnd ?: nextLineStart ?: (start + 2_500L)).coerceAtLeast(start + 10L)
    }

    private fun renderKaraokeText(line: LyricLine, eventEndMs: Long, tag: String): String = buildString {
        val words = line.words.filter { it.text.isNotBlank() }
        words.forEachIndexed { index, word ->
            val text = escapeAssText(stripLyronTags(word.text))
            if (text.isBlank()) return@forEachIndexed
            if (index > 0 && !word.isSyllable) append(' ')
            if (word.timeMs >= 0L) {
                val nextTimedStart = words.drop(index + 1).firstOrNull { it.timeMs > word.timeMs }?.timeMs
                val end = nextTimedStart ?: word.endMs.takeIf { it > word.timeMs } ?: eventEndMs
                val durationCs = (toCentiseconds(end) - toCentiseconds(word.timeMs)).coerceAtLeast(0L)
                append("{\\").append(tag).append(durationCs).append('}')
            }
            append(text)
        }
    }

    private fun escapeAssText(value: String): String = value
        .replace("\\", "\\\\")
        .replace("\r\n", "\n")
        .replace('\r', '\n')
        .replace("\n", "\\N")
        .replace("{", "\\{")
        .replace("}", "\\}")
        .trim()

    private fun escapeSrtHtml(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

    /** Remove tags Lyron como {shd} sem regex; Android ICU rejeita algumas formas de `}` literal. */
    private fun stripLyronTags(value: String): String = buildString(value.length) {
        var index = 0
        while (index < value.length) {
            if (value[index] == '{') {
                val close = value.indexOf('}', startIndex = index + 1)
                if (close >= 0) {
                    index = close + 1
                    continue
                }
            }
            append(value[index])
            index++
        }
    }

    private fun htmlColor(argb: Int): String = String.format(Locale.US, "#%06X", argb and 0x00FFFFFF)

    /** ASS usa &HAABBGGRR; o canal alfa do Android é convertido para transparência ASS. */
    private fun assColor(argb: Int): String {
        val alpha = (argb ushr 24) and 0xFF
        val transparency = 0xFF - alpha
        val red = (argb ushr 16) and 0xFF
        val green = (argb ushr 8) and 0xFF
        val blue = argb and 0xFF
        return String.format(Locale.US, "&H%02X%02X%02X%02X", transparency, blue, green, red)
    }

    private fun toCentiseconds(ms: Long): Long = (ms.coerceAtLeast(0L) + 5L) / 10L

    private fun formatAssTime(ms: Long): String {
        val centiseconds = toCentiseconds(ms)
        val hours = centiseconds / 360_000L
        val minutes = (centiseconds / 6_000L) % 60L
        val seconds = (centiseconds / 100L) % 60L
        val fraction = centiseconds % 100L
        return String.format(Locale.US, "%d:%02d:%02d.%02d", hours, minutes, seconds, fraction)
    }

    private fun formatSrtTime(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val hours = safe / 3_600_000L
        val minutes = (safe / 60_000L) % 60L
        val seconds = (safe / 1_000L) % 60L
        val millis = safe % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, minutes, seconds, millis)
    }

    private fun formatDecimal(value: Float): String = String.format(Locale.US, "%.1f", value)
}
