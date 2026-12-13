package com.picxy.note

import com.picxy.note.util.ChecklistItem
import com.picxy.note.util.NoteUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteUtilsTest {

    @Test
    fun checklistCodec_roundTripsCleanly() {
        val items = listOf(
            ChecklistItem(1L, "Buy coffee", true),
            ChecklistItem(2L, "Ship PICXY Note", false)
        )
        val encoded = NoteUtils.encodeChecklist(items)
        val decoded = NoteUtils.decodeChecklist(encoded)
        assertEquals(items, decoded)
    }

    @Test
    fun stats_countsWordsAndReadingTime() {
        val stats = NoteUtils.computeStats(
            title = "PICXY Design",
            body = "Pure black and white minimalist native Android notes.",
            checklist = listOf(ChecklistItem(1L, "Done", true))
        )
        assertEquals(11, stats.words)
        assertEquals(1, stats.readingMinutes)
    }

    @Test
    fun markdownExport_containsHeadingTagsAndTasks() {
        val md = NoteUtils.toMarkdown(
            title = "Roadmap",
            body = "Build PICXY Suite.",
            checklist = listOf(ChecklistItem(1L, "Note app", true), ChecklistItem(2L, "Recorder", false)),
            tags = listOf("picxy", "ios")
        )
        assertTrue(md.contains("# Roadmap"))
        assertTrue(md.contains("#picxy #ios"))
        assertTrue(md.contains("- [x] Note app"))
        assertTrue(md.contains("- [ ] Recorder"))
    }

    @Test
    fun pinHash_isDeterministicAndSalted() {
        val h1 = NoteUtils.hashPin("1234")
        val h2 = NoteUtils.hashPin("1234")
        val h3 = NoteUtils.hashPin("9999")
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
        assertEquals(64, h1.length)
    }

    @Test
    fun sanitizeTag_stripsInvalidChars() {
        assertEquals("work_2026", NoteUtils.sanitizeTag("#work_2026!! "))
    }
}
