package com.tolete.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/** Cores usadas pelo renderizador (vêm do tema do pop-up). */
internal class MdColors(
    val text: Color,
    val muted: Color,
    val accent: Color,
    val codeBackground: Color
)

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class Item(val indent: Int, val marker: String, val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class Code(val text: String) : MdBlock
    data class Table(val cells: List<String>) : MdBlock
    data class Image(val url: String, val alt: String) : MdBlock
    data class Media(val url: String) : MdBlock
    data object Rule : MdBlock
}

// ----------------------------------------------------------------------------------------------
// API
// ----------------------------------------------------------------------------------------------

/**
 * Converte as notas de versão do GitHub (Markdown + um pouco de HTML) em blocos de tela, prontos
 * para o [PagedDialogContent]. Suporta títulos, negrito/itálico/tachado, código, listas (inclusive
 * de tarefas), citações, tabelas simples, links e imagens. Vídeos e outras mídias viram um botão
 * "Abrir mídia" (nenhum link cru de mídia aparece no texto).
 */
internal fun githubNotesBlocks(
    notes: String,
    colors: MdColors,
    onOpenUrl: (String) -> Unit
): List<@Composable () -> Unit> =
    parseGithubMarkdown(notes).map { block -> @Composable { RenderBlock(block, colors, onOpenUrl) } }

// ----------------------------------------------------------------------------------------------
// Parser de blocos
// ----------------------------------------------------------------------------------------------

private val htmlComment = Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL)
private val htmlBreak = Regex("<br\\s*/?>", RegexOption.IGNORE_CASE)
private val htmlImg = Regex("<img\\b[^>]*?>", RegexOption.IGNORE_CASE)
private val htmlImgSrc = Regex("src\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
private val htmlImgAlt = Regex("alt\\s*=\\s*[\"']([^\"']*)[\"']", RegexOption.IGNORE_CASE)
private val htmlAnchor = Regex("<a\\b[^>]*?href\\s*=\\s*[\"']([^\"']+)[\"'][^>]*>(.*?)</a>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
private val htmlHeading = Regex("<h([1-6])[^>]*>(.*?)</h\\1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
private val htmlAnyTag = Regex("</?[a-zA-Z][^>]*>")

private val headingLine = Regex("^\\s{0,3}(#{1,6})\\s+(.*?)\\s*#*\\s*$")
private val ruleLine = Regex("^\\s{0,3}([-*_])(?:\\s*\\1){2,}\\s*$")
private val quoteLine = Regex("^\\s{0,3}>\\s?(.*)$")
private val itemLine = Regex("^(\\s*)([-*+]|\\d{1,3}[.)])\\s+(.*)$")
private val tableLine = Regex("^\\s*\\|.*\\|\\s*$")
private val tableSeparator = Regex("^[\\s|:\\-]+$")
private val imageOnLine = Regex("!\\[([^\\]]*)\\]\\(([^)\\s]+)(?:\\s+\"[^\"]*\")?\\)")
private val bareUrl = Regex("^\\s*<?(https?://\\S+?)>?\\s*$")
private val mediaExtension = Regex("\\.(mp4|mov|webm|mkv|avi|gif|m4v)(\\?.*)?$", RegexOption.IGNORE_CASE)
private val imageExtension = Regex("\\.(png|jpe?g|webp|bmp)(\\?.*)?$", RegexOption.IGNORE_CASE)

private fun isGithubAsset(url: String): Boolean =
    url.contains("github.com/user-attachments/") || url.contains("user-images.githubusercontent.com") ||
        url.contains("github.com/") && url.contains("/assets/")

private fun isVideoLike(url: String): Boolean = mediaExtension.containsMatchIn(url)

private fun normalizeHtml(raw: String): String {
    var s = raw.replace("\r\n", "\n").replace('\r', '\n')
    s = htmlComment.replace(s, "")
    s = htmlBreak.replace(s, "\n")
    s = htmlImg.replace(s) { m ->
        val tag = m.value
        val src = htmlImgSrc.find(tag)?.groupValues?.get(1)
        val alt = htmlImgAlt.find(tag)?.groupValues?.get(1).orEmpty()
        if (src == null) "" else "\n![${alt}]($src)\n"
    }
    s = htmlAnchor.replace(s) { m -> "[${m.groupValues[2].trim()}](${m.groupValues[1]})" }
    s = htmlHeading.replace(s) { m -> "\n" + "#".repeat(m.groupValues[1].toInt()) + " " + m.groupValues[2].trim() + "\n" }
    s = htmlAnyTag.replace(s, "")
    return s
}

private fun parseGithubMarkdown(notes: String): List<MdBlock> {
    val blocks = mutableListOf<MdBlock>()
    val lines = normalizeHtml(notes).lines()
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()
        when {
            trimmed.isEmpty() -> i++
            trimmed.startsWith("```") || trimmed.startsWith("~~~") -> {
                val fence = trimmed.take(3)
                val code = StringBuilder()
                i++
                while (i < lines.size && !lines[i].trim().startsWith(fence)) {
                    if (code.isNotEmpty()) code.append('\n')
                    code.append(lines[i])
                    i++
                }
                i++ // fecha a cerca
                if (code.isNotBlank()) blocks += MdBlock.Code(code.toString())
            }
            headingLine.matches(line) -> {
                val m = headingLine.find(line)!!
                blocks += MdBlock.Heading(m.groupValues[1].length, m.groupValues[2])
                i++
            }
            ruleLine.matches(line) -> {
                blocks += MdBlock.Rule
                i++
            }
            quoteLine.matches(line) -> {
                blocks += MdBlock.Quote(quoteLine.find(line)!!.groupValues[1])
                i++
            }
            tableLine.matches(line) -> {
                if (!tableSeparator.matches(trimmed)) {
                    val cells = trimmed.trim('|').split('|').map { it.trim() }.filter { it.isNotEmpty() }
                    if (cells.isNotEmpty()) blocks += MdBlock.Table(cells)
                }
                i++
            }
            itemLine.matches(line) -> {
                val m = itemLine.find(line)!!
                val indent = m.groupValues[1].replace("\t", "    ").length / 2
                var marker = m.groupValues[2].let { if (it[0].isDigit()) it else "•" }
                var text = m.groupValues[3]
                when {
                    text.startsWith("[ ] ") -> { marker = "☐"; text = text.removePrefix("[ ] ") }
                    text.startsWith("[x] ", ignoreCase = true) -> { marker = "☑"; text = text.drop(4) }
                }
                addTextOrMedia(blocks, text) { t -> MdBlock.Item(indent.coerceAtMost(4), marker, t) }
                i++
            }
            else -> {
                addTextOrMedia(blocks, trimmed) { t -> MdBlock.Paragraph(t) }
                i++
            }
        }
    }
    return blocks
}

/**
 * Uma linha pode conter imagens e/ou ser só um link de mídia: as imagens viram blocos próprios,
 * links de vídeo/asset viram "Abrir mídia", e o texto que sobrar vira o bloco normal.
 */
private fun addTextOrMedia(blocks: MutableList<MdBlock>, rawText: String, make: (String) -> MdBlock) {
    var text = rawText
    val images = imageOnLine.findAll(text).toList()
    if (images.isNotEmpty()) {
        val after = mutableListOf<MdBlock>()
        for (m in images) {
            val url = m.groupValues[2]
            after += if (isVideoLike(url)) MdBlock.Media(url) else MdBlock.Image(url, m.groupValues[1])
        }
        text = imageOnLine.replace(text, "").trim()
        if (text.isNotEmpty()) blocks += make(text)
        blocks += after
        return
    }
    val bare = bareUrl.find(text)
    if (bare != null) {
        val url = bare.groupValues[1]
        when {
            isVideoLike(url) -> { blocks += MdBlock.Media(url); return }
            imageExtension.containsMatchIn(url) -> { blocks += MdBlock.Image(url, ""); return }
            isGithubAsset(url) -> { blocks += MdBlock.Media(url); return }
        }
    }
    if (text.isNotBlank()) blocks += make(text)
}

// ----------------------------------------------------------------------------------------------
// Inline (negrito, itálico, código, links…)
// ----------------------------------------------------------------------------------------------

private const val URL_TAG = "URL"

private fun shortUrlLabel(url: String): String {
    if (isGithubAsset(url) || isVideoLike(url)) return "mídia"
    val noScheme = url.removePrefix("https://").removePrefix("http://").removePrefix("www.")
    return if (noScheme.length > 38) noScheme.take(36) + "…" else noScheme
}

private fun buildInline(src: String, colors: MdColors, baseStyle: SpanStyle = SpanStyle()): AnnotatedString =
    buildAnnotatedString { appendInline(this, src, colors, baseStyle) }

private fun appendInline(b: AnnotatedString.Builder, s: String, colors: MdColors, style: SpanStyle) {
    var i = 0
    val plain = StringBuilder()
    fun flush() {
        if (plain.isNotEmpty()) {
            b.withStyle(style) { append(plain.toString()) }
            plain.clear()
        }
    }
    while (i < s.length) {
        val c = s[i]
        // imagem inline: não mostra nada (nem o link)
        if (c == '!' && s.startsWith("![", i)) {
            val close = s.indexOf("](", i)
            val end = if (close >= 0) s.indexOf(')', close) else -1
            if (end > 0) { i = end + 1; continue }
        }
        // [texto](url)
        if (c == '[') {
            val close = s.indexOf("](", i)
            val end = if (close >= 0) s.indexOf(')', close) else -1
            if (close > i && end > close) {
                flush()
                val label = s.substring(i + 1, close)
                val url = s.substring(close + 2, end).trim().substringBefore(' ')
                b.pushStringAnnotation(URL_TAG, url)
                val linkStyle = style.merge(SpanStyle(color = colors.accent, textDecoration = TextDecoration.Underline))
                appendInline(b, if (isGithubAsset(url) && label.isBlank()) "mídia" else label, colors, linkStyle)
                b.pop()
                i = end + 1
                continue
            }
        }
        // `código`
        if (c == '`') {
            val end = s.indexOf('`', i + 1)
            if (end > i) {
                flush()
                b.withStyle(style.merge(SpanStyle(fontFamily = FontFamily.Monospace, background = colors.codeBackground))) {
                    append(s.substring(i + 1, end))
                }
                i = end + 1
                continue
            }
        }
        // **negrito** / __negrito__
        if ((c == '*' || c == '_') && s.startsWith("$c$c", i)) {
            val end = s.indexOf("$c$c", i + 2)
            if (end > i + 2) {
                flush()
                appendInline(b, s.substring(i + 2, end), colors, style.merge(SpanStyle(fontWeight = FontWeight.Bold)))
                i = end + 2
                continue
            }
        }
        // ~~tachado~~
        if (c == '~' && s.startsWith("~~", i)) {
            val end = s.indexOf("~~", i + 2)
            if (end > i + 2) {
                flush()
                appendInline(b, s.substring(i + 2, end), colors, style.merge(SpanStyle(textDecoration = TextDecoration.LineThrough)))
                i = end + 2
                continue
            }
        }
        // *itálico* / _itálico_ (o "_" só vale na borda de palavra, para não quebrar snake_case)
        if ((c == '*' || c == '_') && i + 1 < s.length && !s[i + 1].isWhitespace() && s[i + 1] != c) {
            val boundaryOk = c == '*' || i == 0 || !s[i - 1].isLetterOrDigit()
            val end = if (boundaryOk) s.indexOf(c, i + 1) else -1
            if (end > i + 1 && !s[end - 1].isWhitespace() && (c == '*' || end + 1 >= s.length || !s[end + 1].isLetterOrDigit())) {
                flush()
                appendInline(b, s.substring(i + 1, end), colors, style.merge(SpanStyle(fontStyle = FontStyle.Italic)))
                i = end + 1
                continue
            }
        }
        // link solto: https://…
        if (c == 'h' && (s.startsWith("https://", i) || s.startsWith("http://", i))) {
            var end = i
            while (end < s.length && !s[end].isWhitespace() && s[end] != ')' && s[end] != '>') end++
            while (end > i && s[end - 1] in ".,;:!?") end--
            val url = s.substring(i, end)
            if (url.length > 8) {
                flush()
                b.pushStringAnnotation(URL_TAG, url)
                b.withStyle(style.merge(SpanStyle(color = colors.accent, textDecoration = TextDecoration.Underline))) {
                    append(shortUrlLabel(url))
                }
                b.pop()
                i = end
                continue
            }
        }
        plain.append(c)
        i++
    }
    flush()
}

// ----------------------------------------------------------------------------------------------
// Desenho
// ----------------------------------------------------------------------------------------------

@Composable
private fun MdText(
    text: AnnotatedString,
    colors: MdColors,
    onOpenUrl: (String) -> Unit,
    fontSize: Int = 13,
    modifier: Modifier = Modifier
) {
    ClickableText(
        text = text,
        modifier = modifier,
        style = TextStyle(color = colors.text, fontSize = fontSize.sp, lineHeight = (fontSize + 5).sp),
        onClick = { offset ->
            text.getStringAnnotations(URL_TAG, offset, offset).firstOrNull()?.let { onOpenUrl(it.item) }
        }
    )
}

@Composable
private fun RenderBlock(block: MdBlock, colors: MdColors, onOpenUrl: (String) -> Unit) {
    val gap = Modifier.padding(bottom = 6.dp)
    when (block) {
        is MdBlock.Heading -> {
            val size = when (block.level) { 1 -> 18; 2 -> 16; 3 -> 15; else -> 14 }
            MdText(
                buildInline(block.text, colors, SpanStyle(fontWeight = FontWeight.Bold)),
                colors, onOpenUrl, size,
                Modifier.padding(top = 6.dp, bottom = 6.dp)
            )
        }
        is MdBlock.Paragraph -> MdText(buildInline(block.text, colors), colors, onOpenUrl, 13, gap)
        is MdBlock.Item -> Row(gap.padding(start = (block.indent * 14).dp)) {
            Text(block.marker + "  ", color = colors.muted, fontSize = 13.sp)
            MdText(buildInline(block.text, colors), colors, onOpenUrl, 13, Modifier)
        }
        is MdBlock.Quote -> Row(gap) {
            Box(Modifier.padding(end = 8.dp).height(18.dp).background(colors.muted.copy(alpha = 0.5f)).padding(horizontal = 1.5.dp))
            MdText(buildInline(block.text, colors, SpanStyle(fontStyle = FontStyle.Italic, color = colors.muted)), colors, onOpenUrl, 13, Modifier)
        }
        is MdBlock.Code -> Box(
            gap.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(colors.codeBackground).padding(10.dp)
        ) {
            Text(block.text, color = colors.text, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }
        is MdBlock.Table -> MdText(
            buildInline(block.cells.joinToString("   │   "), colors),
            colors, onOpenUrl, 12, gap
        )
        is MdBlock.Image -> AsyncImage(
            model = block.url,
            contentDescription = block.alt.ifBlank { null },
            contentScale = ContentScale.Fit,
            modifier = gap.fillMaxWidth().heightIn(max = 220.dp).clip(RoundedCornerShape(8.dp))
        )
        is MdBlock.Media -> Text(
            "▶  Abrir mídia",
            color = colors.accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            textDecoration = TextDecoration.Underline,
            modifier = gap.clickable { onOpenUrl(block.url) }
        )
        MdBlock.Rule -> Box(
            Modifier.padding(vertical = 8.dp).fillMaxWidth().height(1.dp).background(colors.muted.copy(alpha = 0.4f))
        )
    }
}
