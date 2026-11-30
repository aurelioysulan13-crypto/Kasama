package com.example.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class NoteHighlightColor(
    val key: String,
    val label: String,
    val pastelColor: Color
) {
    AMBER("amber", "Sun", Color(0xFFFFD86B)),
    MINT("mint", "Mint", Color(0xFF7BE3B5)),
    SKY("sky", "Sky", Color(0xFF7FC8FF)),
    ROSE("rose", "Rose", Color(0xFFFF9FC4));

    companion object {
        fun fromKey(key: String?): NoteHighlightColor =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: AMBER
    }
}

data class MarkdownEditResult(
    val text: String,
    val selectionStart: Int,
    val selectionEnd: Int
)

object NoteMarkdownEditor {

    fun wrapSelection(
        text: String,
        selectionStart: Int,
        selectionEnd: Int,
        prefix: String,
        suffix: String = prefix,
        emptyPlaceholder: String = ""
    ): MarkdownEditResult {
        val start = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        val end = maxOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        val selected = text.substring(start, end)

        if (selected.isEmpty()) {
            val inserted = prefix + emptyPlaceholder + suffix
            val nextText = text.replaceRange(start, end, inserted)
            val cursorStart = start + prefix.length
            val cursorEnd = cursorStart + emptyPlaceholder.length
            return MarkdownEditResult(nextText, cursorStart, cursorEnd)
        }

        // Toggle off if already wrapped
        val beforeHasPrefix = start >= prefix.length &&
            text.substring(start - prefix.length, start) == prefix
        val afterHasSuffix = end + suffix.length <= text.length &&
            text.substring(end, end + suffix.length) == suffix

        if (beforeHasPrefix && afterHasSuffix) {
            val nextText = text.removeRange(end, end + suffix.length)
                .removeRange(start - prefix.length, start)
            val newStart = start - prefix.length
            val newEnd = end - prefix.length
            return MarkdownEditResult(nextText, newStart, newEnd)
        }

        val wrapped = prefix + selected + suffix
        val nextText = text.replaceRange(start, end, wrapped)
        return MarkdownEditResult(
            text = nextText,
            selectionStart = start + prefix.length,
            selectionEnd = start + prefix.length + selected.length
        )
    }

    fun applyHighlight(
        text: String,
        selectionStart: Int,
        selectionEnd: Int,
        color: NoteHighlightColor
    ): MarkdownEditResult {
        val prefix = "==${color.key}:"
        val suffix = "=="
        return wrapSelection(
            text = text,
            selectionStart = selectionStart,
            selectionEnd = selectionEnd,
            prefix = prefix,
            suffix = suffix,
            emptyPlaceholder = "highlight"
        )
    }

    fun toggleLinePrefix(
        text: String,
        selectionStart: Int,
        selectionEnd: Int,
        prefix: String
    ): MarkdownEditResult {
        val start = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        val end = maxOf(selectionStart, selectionEnd).coerceIn(0, text.length)

        val lineStart = text.lastIndexOf('\n', (start - 1).coerceAtLeast(0)).let { idx ->
            if (start == 0) 0 else if (idx == -1) 0 else idx + 1
        }
        val lineEnd = text.indexOf('\n', end).let { idx ->
            if (idx == -1) text.length else idx
        }

        val block = text.substring(lineStart, lineEnd)
        val lines = block.split('\n')

        val allAlreadyHavePrefix = lines.all { it.startsWith(prefix) }
        val knownPrefixes = listOf("# ", "## ", "- [ ] ", "- [x] ", "- ")

        val updatedLines = lines.mapIndexed { index, line ->
            when {
                allAlreadyHavePrefix -> line.removePrefix(prefix)
                prefix == "1. " -> {
                    val stripped = stripKnownPrefix(line, knownPrefixes)
                    if (Regex("^\\d+\\.\\s").containsMatchIn(line)) {
                        line.replaceFirst(Regex("^\\d+\\.\\s"), "")
                    } else {
                        "${index + 1}. $stripped"
                    }
                }
                else -> {
                    val stripped = stripKnownPrefix(line, knownPrefixes)
                    prefix + stripped
                }
            }
        }

        val replacement = updatedLines.joinToString("\n")
        val nextText = text.replaceRange(lineStart, lineEnd, replacement)
        val newCursor = (lineStart + replacement.length).coerceIn(0, nextText.length)
        return MarkdownEditResult(nextText, newCursor, newCursor)
    }

    fun insertQaPair(
        text: String,
        selectionStart: Int,
        selectionEnd: Int
    ): MarkdownEditResult {
        val start = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        val end = maxOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        val selected = text.substring(start, end).trim()

        val needsLeadingNewline = start > 0 && text[start - 1] != '\n'
        val leading = if (needsLeadingNewline) "\n" else ""
        val qaBlock = if (selected.isNotEmpty()) {
            "${leading}Q: $selected\nA: "
        } else {
            "${leading}Q: \nA: "
        }
        val nextText = text.replaceRange(start, end, qaBlock)
        val cursor = if (selected.isNotEmpty()) {
            start + qaBlock.length
        } else {
            start + leading.length + 3 // right after "Q: "
        }
        return MarkdownEditResult(nextText, cursor, cursor)
    }

    private fun stripKnownPrefix(line: String, prefixes: List<String>): String {
        for (p in prefixes) {
            if (line.startsWith(p)) return line.removePrefix(p)
        }
        return line.replaceFirst(Regex("^\\d+\\.\\s"), "")
    }
}

fun buildNoteMarkdownPreview(content: String): String {
    if (content.isBlank()) return ""
    val lines = content.lineSequence()
        .map { raw ->
            var line = raw.trimEnd()
            line = line.replace(Regex("^#{1,3}\\s+"), "")
            line = line.replace(Regex("^- \\[ ]\\s*"), "☐ ")
            line = line.replace(Regex("^- \\[[xX]]\\s*"), "☑ ")
            line = line.replace(Regex("^\\s*-\\s+"), "• ")
            line = line.replace(Regex("==(?:amber|mint|sky|rose):(.*?)=="), "$1")
            line = line.replace(Regex("==(.*?)=="), "$1")
            line = line.replace(Regex("\\*\\*(.*?)\\*\\*"), "$1")
            line = line.replace(Regex("\\*(.*?)\\*"), "$1")
            line.trim()
        }
        .filter { it.isNotEmpty() }
        .take(6)
        .toList()
    return lines.joinToString("\n")
}

fun formatNoteEditedDate(
    updatedAtMillis: Long,
    now: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault())
): String {
    val updatedZdt = Instant.ofEpochMilli(updatedAtMillis).atZone(now.zone)
    val updatedDate = updatedZdt.toLocalDate()
    val today = now.toLocalDate()
    return when {
        updatedDate == today -> updatedZdt.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
        updatedDate == today.minusDays(1) -> "Yesterday"
        updatedDate.year == today.year -> updatedDate.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
        else -> updatedDate.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))
    }
}

class NoteMarkdownVisualTransformation(
    private val primaryTextColor: Color,
    private val syntaxTintColor: Color,
    private val accentColor: Color,
    private val dark: Boolean
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val builder = AnnotatedString.Builder(raw)

        // Headings (# ...)
        Regex("(?m)^(#{1,3}\\s+)(.+)$").findAll(raw).forEach { match ->
            val markerRange = match.groups[1]?.range
            val contentRange = match.groups[2]?.range
            if (markerRange != null) {
                builder.addStyle(
                    SpanStyle(color = syntaxTintColor, fontWeight = FontWeight.Normal),
                    markerRange.first,
                    markerRange.last + 1
                )
            }
            if (contentRange != null) {
                builder.addStyle(
                    SpanStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = primaryTextColor),
                    contentRange.first,
                    contentRange.last + 1
                )
            }
        }

        // Bold (**...**)
        Regex("\\*\\*([^*\n]+)\\*\\*").findAll(raw).forEach { match ->
            val start = match.range.first
            val end = match.range.last + 1
            builder.addStyle(SpanStyle(color = syntaxTintColor), start, start + 2)
            builder.addStyle(SpanStyle(color = syntaxTintColor), end - 2, end)
            builder.addStyle(SpanStyle(fontWeight = FontWeight.Bold), start + 2, end - 2)
        }

        // Italic (*...*) avoiding **...**
        Regex("(?<!\\*)\\*([^*\n]+)\\*(?!\\*)").findAll(raw).forEach { match ->
            val start = match.range.first
            val end = match.range.last + 1
            builder.addStyle(SpanStyle(color = syntaxTintColor), start, start + 1)
            builder.addStyle(SpanStyle(color = syntaxTintColor), end - 1, end)
            builder.addStyle(SpanStyle(fontStyle = FontStyle.Italic), start + 1, end - 1)
        }

        // Pastel glass highlights (==color:...== or ==...==)
        Regex("==(?:(amber|mint|sky|rose):)?([^=\n]+)==").findAll(raw).forEach { match ->
            val colorKey = match.groups[1]?.value
            val contentGroup = match.groups[2] ?: return@forEach
            val highlight = NoteHighlightColor.fromKey(colorKey)
            val bgAlpha = if (dark) 0.34f else 0.42f
            val fullStart = match.range.first
            val fullEnd = match.range.last + 1
            val contentStart = contentGroup.range.first
            val contentEnd = contentGroup.range.last + 1

            builder.addStyle(SpanStyle(color = syntaxTintColor, fontSize = 11.sp), fullStart, contentStart)
            builder.addStyle(SpanStyle(color = syntaxTintColor, fontSize = 11.sp), contentEnd, fullEnd)
            builder.addStyle(
                SpanStyle(
                    background = highlight.pastelColor.copy(alpha = bgAlpha),
                    color = primaryTextColor
                ),
                contentStart,
                contentEnd
            )
        }

        // Checked checkbox lines (- [x] ...)
        Regex("(?m)^(- \\[[xX]]\\s*)(.+)$").findAll(raw).forEach { match ->
            val markerRange = match.groups[1]?.range
            val contentRange = match.groups[2]?.range
            if (markerRange != null) {
                builder.addStyle(
                    SpanStyle(color = accentColor, fontWeight = FontWeight.SemiBold),
                    markerRange.first,
                    markerRange.last + 1
                )
            }
            if (contentRange != null) {
                builder.addStyle(
                    SpanStyle(
                        color = syntaxTintColor,
                        textDecoration = TextDecoration.LineThrough
                    ),
                    contentRange.first,
                    contentRange.last + 1
                )
            }
        }

        // Unchecked checkbox & bullets
        Regex("(?m)^(- \\[ ]\\s*|-\\s+|\\d+\\.\\s+)").findAll(raw).forEach { match ->
            builder.addStyle(
                SpanStyle(color = accentColor, fontWeight = FontWeight.SemiBold),
                match.range.first,
                match.range.last + 1
            )
        }

        // Q: and A: flashcard markers
        Regex("(?m)^(Q:|A:)").findAll(raw).forEach { match ->
            builder.addStyle(
                SpanStyle(color = accentColor, fontWeight = FontWeight.Bold),
                match.range.first,
                match.range.last + 1
            )
        }

        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }
}
