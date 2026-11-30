package com.example

import com.example.data.local.NoteTagsCodec
import com.example.ui.screens.NoteHighlightColor
import com.example.ui.screens.NoteMarkdownEditor
import com.example.ui.screens.buildNoteMarkdownPreview
import com.example.ui.screens.formatNoteEditedDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class NotesLogicTest {

    private val zone = ZoneId.of("UTC")
    private val now = ZonedDateTime.of(2026, 11, 29, 15, 30, 0, 0, zone)

    @Test
    fun tagsCodecRoundTripCleansAndDeduplicates() {
        val encoded = NoteTagsCodec.encode(listOf("calculus", " ", "Calculus", "derivatives", "finals"))
        val decoded = NoteTagsCodec.decode(encoded)
        assertEquals(listOf("calculus", "Calculus", "derivatives", "finals"), decoded)
        assertEquals(emptyList<String>(), NoteTagsCodec.decode("[]"))
    }

    @Test
    fun markdownWrapSelectionAppliesAndTogglesBoldAndItalic() {
        val initial = "Hello world"
        val bolded = NoteMarkdownEditor.wrapSelection(initial, 6, 11, "**", "**")
        assertEquals("Hello **world**", bolded.text)
        assertEquals(8, bolded.selectionStart)
        assertEquals(13, bolded.selectionEnd)

        val unbolded = NoteMarkdownEditor.wrapSelection(bolded.text, bolded.selectionStart, bolded.selectionEnd, "**", "**")
        assertEquals("Hello world", unbolded.text)
        assertEquals(6, unbolded.selectionStart)
        assertEquals(11, unbolded.selectionEnd)

        val emptyBold = NoteMarkdownEditor.wrapSelection("Hi ", 3, 3, "**", "**", emptyPlaceholder = "bold")
        assertEquals("Hi **bold**", emptyBold.text)
        assertEquals(5, emptyBold.selectionStart)
        assertEquals(9, emptyBold.selectionEnd)
    }

    @Test
    fun markdownHighlightSupportsFourPastelColors() {
        val text = "Key formula"
        val mint = NoteMarkdownEditor.applyHighlight(text, 4, 11, NoteHighlightColor.MINT)
        assertEquals("Key ==mint:formula==", mint.text)

        val rose = NoteMarkdownEditor.applyHighlight("Note", 0, 4, NoteHighlightColor.ROSE)
        assertEquals("==rose:Note==", rose.text)
        assertEquals(4, NoteHighlightColor.entries.size)
    }

    @Test
    fun markdownLinePrefixesAndQaInsertionWorkCorrectly() {
        val h = NoteMarkdownEditor.toggleLinePrefix("Limits", 6, 6, "# ")
        assertEquals("# Limits", h.text)

        val toggledOff = NoteMarkdownEditor.toggleLinePrefix(h.text, 2, 2, "# ")
        assertEquals("Limits", toggledOff.text)

        val checkbox = NoteMarkdownEditor.toggleLinePrefix("Review chapter 3", 0, 0, "- [ ] ")
        assertEquals("- [ ] Review chapter 3", checkbox.text)

        val numbered = NoteMarkdownEditor.toggleLinePrefix("First\nSecond", 0, 12, "1. ")
        assertEquals("1. First\n2. Second", numbered.text)

        val qa = NoteMarkdownEditor.insertQaPair("Summary", 7, 7)
        assertEquals("Summary\nQ: \nA: ", qa.text)
        assertEquals(11, qa.selectionStart)
        assertEquals(11, qa.selectionEnd)

        val qaSelected = NoteMarkdownEditor.insertQaPair("What is a derivative?", 0, 21)
        assertEquals("Q: What is a derivative?\nA: ", qaSelected.text)
    }

    @Test
    fun previewStripsMarkdownAndEditedDateFormatsRelativeDays() {
        val raw = """
            # Calculus Review
            **Chain rule** and ==mint:product rule==
            - [ ] Practice problems
            - [x] Read notes
            - Formula sheet
        """.trimIndent()

        val preview = buildNoteMarkdownPreview(raw)
        assertTrue(preview.contains("Calculus Review"))
        assertTrue(preview.contains("Chain rule and product rule"))
        assertTrue(preview.contains("☐ Practice problems"))
        assertTrue(preview.contains("☑ Read notes"))
        assertTrue(preview.contains("• Formula sheet"))

        val todayMillis = now.minusHours(2).toInstant().toEpochMilli()
        val yesterdayMillis = now.minusDays(1).toInstant().toEpochMilli()
        val earlierYearMillis = now.minusYears(1).toInstant().toEpochMilli()

        assertTrue(formatNoteEditedDate(todayMillis, now).contains(":"))
        assertEquals("Yesterday", formatNoteEditedDate(yesterdayMillis, now))
        assertTrue(formatNoteEditedDate(earlierYearMillis, now).contains("2025"))
    }
}
