package com.tolete.player.data

/** Lê uma legenda ASS/SSA e devolve as linhas da letra, com o karaokê (\k, \K, \kf, \ko) por palavra. */
internal object LyricsAssImporter {
    private val karaokeRegex = Regex("""\\(?:kf|ko|k|K)\s*(\d+)""")
    private val drawingRegex = Regex("""\\p[1-9]""")

    fun parse(content: String): List<LyricLine> {
        var inEvents = false
        var format = listOf(
            "layer", "start", "end", "style", "name", "marginl", "marginr", "marginv", "effect", "text"
        )
        val result = ArrayList<LyricLine>()
        for (raw in content.removePrefix("\uFEFF").lineSequence()) {
            val row = raw.trim()
            if (row.startsWith("[")) {
                inEvents = row.equals("[Events]", ignoreCase = true)
                continue
            }
            if (!inEvents) continue
            if (row.startsWith("Format:", ignoreCase = true)) {
                format = row.substringAfter(':').split(',').map { it.trim().lowercase() }
                continue
            }
            // Linhas "Comment:" (moldes de karaokê, anotações) ficam de fora.
            if (!row.startsWith("Dialogue:", ignoreCase = true)) continue
            // O texto é sempre o último campo e pode conter vírgulas.
            val fields = row.substringAfter(':').trim().split(",", limit = format.size)
            if (fields.size < format.size) continue
            fun field(name: String) = format.indexOf(name).let { if (it >= 0) fields[it].trim() else "" }
            val start = time(field("start")) ?: continue
            val end = time(field("end")) ?: continue
            val text = fields.last()
            if (drawingRegex.containsMatchIn(text)) continue
            val tag = (field("style") + " " + field("name")).lowercase()
            val line = line(start, end, text) ?: continue
            result.add(
                line.copy(
                    isBackground = tag.split(' ').any { it == "bg" || it.startsWith("back") },
                    isTranslation = "trad" in tag || "trans" in tag
                )
            )
        }
        // Camadas de estilo repetem a mesma fala: fica só uma.
        return result
            .distinctBy { Triple(it.timeMs, it.text, it.isTranslation) }
            .sortedWith(compareBy({ it.timeMs }, { if (it.isTranslation) 1 else 0 }))
    }

    private fun line(start: Long, end: Long, source: String): LyricLine? {
        val words = ArrayList<LyricWord>()
        val plain = StringBuilder()
        val segment = StringBuilder()
        var clock = start
        var duration = -1L
        var spaceBefore = true

        fun flush() {
            val piece = segment.toString()
            segment.setLength(0)
            val word = piece.trim()
            val length = duration.coerceAtLeast(0L)
            if (word.isNotEmpty()) {
                val newWord = words.isEmpty() || spaceBefore || piece.first().isWhitespace()
                if (newWord && plain.isNotEmpty()) plain.append(' ')
                plain.append(word)
                if (duration >= 0L) {
                    words.add(
                        LyricWord(
                            timeMs = clock, text = word, isSyllable = !newWord,
                            endMs = if (length > 0L) clock + length else -1L
                        )
                    )
                }
                spaceBefore = piece.last().isWhitespace()
            } else if (piece.isNotEmpty()) {
                spaceBefore = true
            }
            clock += length
            duration = -1L
        }

        var i = 0
        while (i < source.length) {
            val c = source[i]
            val next = source.getOrNull(i + 1)
            when {
                c == '\\' && (next == 'N' || next == 'n' || next == 'h') -> { segment.append(' '); i += 2 }
                c == '\\' && (next == '{' || next == '}' || next == '\\') -> { segment.append(next); i += 2 }
                c == '{' -> {
                    val close = source.indexOf('}', i + 1)
                    if (close < 0) { segment.append(c); i++ } else {
                        val k = karaokeRegex.find(source.substring(i + 1, close))
                        if (k != null) {
                            flush()
                            duration = k.groupValues[1].toLong() * 10L
                        }
                        i = close + 1
                    }
                }
                else -> { segment.append(c); i++ }
            }
        }
        flush()
        if (plain.isEmpty()) return null
        return LyricLine(timeMs = start, text = plain.toString(), words = words, endMs = end)
    }

    /** "H:MM:SS.cc" em milissegundos. */
    private fun time(value: String): Long? {
        val parts = value.split(':')
        if (parts.size != 3) return null
        val hours = parts[0].toLongOrNull() ?: return null
        val minutes = parts[1].toLongOrNull() ?: return null
        val seconds = parts[2].replace(',', '.').toDoubleOrNull() ?: return null
        return hours * 3_600_000L + minutes * 60_000L + (seconds * 1000.0 + 0.5).toLong()
    }
}
