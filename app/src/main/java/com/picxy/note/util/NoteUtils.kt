package com.picxy.note.util

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

data class ChecklistItem(
    val id: Long,
    val text: String,
    val checked: Boolean = false
)

data class NoteStats(
    val words: Int,
    val characters: Int,
    val readingMinutes: Int
)

object NoteUtils {

    fun encodeChecklist(items: List<ChecklistItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("text", item.text)
                    put("checked", item.checked)
                }
            )
        }
        return arr.toString()
    }

    fun decodeChecklist(raw: String): List<ChecklistItem> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        ChecklistItem(
                            id = obj.optLong("id", i.toLong() + 1L),
                            text = obj.optString("text", ""),
                            checked = obj.optBoolean("checked", false)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun computeStats(title: String, body: String, checklist: List<ChecklistItem>): NoteStats {
        val full = buildString {
            if (title.isNotBlank()) append(title).append(' ')
            if (body.isNotBlank()) append(body).append(' ')
            checklist.forEach { if (it.text.isNotBlank()) append(it.text).append(' ') }
        }.trim()
        if (full.isEmpty()) return NoteStats(0, 0, 0)
        val words = full.split(Regex("\\s+")).count { it.isNotBlank() }
        val chars = full.length
        val readMin = ceil(words / 200.0).toInt().coerceAtLeast(1)
        return NoteStats(words = words, characters = chars, readingMinutes = readMin)
    }

    fun toMarkdown(
        title: String,
        body: String,
        checklist: List<ChecklistItem>,
        tags: List<String>
    ): String {
        return buildString {
            if (title.isNotBlank()) {
                append("# ").append(title.trim()).append("\n\n")
            }
            if (tags.isNotEmpty()) {
                append(tags.joinToString(" ") { "#$it" }).append("\n\n")
            }
            if (body.isNotBlank()) {
                append(body.trim()).append("\n")
            }
            if (checklist.isNotEmpty()) {
                if (body.isNotBlank()) append("\n")
                checklist.forEach { item ->
                    val box = if (item.checked) "[x]" else "[ ]"
                    append("- ").append(box).append(" ").append(item.text).append("\n")
                }
            }
        }.trim()
    }

    fun formatRelativeTime(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val diff = (nowMs - timestampMs).coerceAtLeast(0L)
        val minutes = diff / 60_000L
        val hours = diff / 3_600_000L
        val days = diff / 86_400_000L
        return when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days < 7 -> "${days}d ago"
            else -> SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(timestampMs))
        }
    }

    fun hashPin(pin: String): String {
        val salted = "picxy_note_salt_v1:$pin"
        val digest = MessageDigest.getInstance("SHA-256").digest(salted.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun sanitizeTag(raw: String): String {
        return raw.trim().removePrefix("#").replace(Regex("[^A-Za-z0-9_-]"), "").take(20)
    }
}
