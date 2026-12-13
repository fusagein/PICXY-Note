package com.picxy.note.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.picxy.note.util.ChecklistItem
import com.picxy.note.util.NoteUtils
import org.json.JSONArray
import org.json.JSONObject

data class NoteFolder(
    val id: Long,
    val name: String,
    val createdAt: Long
)

data class NoteEntity(
    val id: Long = 0L,
    val title: String = "",
    val body: String = "",
    val checklist: List<ChecklistItem> = emptyList(),
    val folderId: Long = 1L,
    val tags: List<String> = emptyList(),
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isTrashed: Boolean = false,
    val isLocked: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

class NoteDatabase(context: Context) : SQLiteOpenHelper(context, "picxy_notes.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE folders (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL UNIQUE,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE notes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL DEFAULT '',
                body TEXT NOT NULL DEFAULT '',
                checklist_json TEXT NOT NULL DEFAULT '[]',
                folder_id INTEGER NOT NULL DEFAULT 1,
                tags_csv TEXT NOT NULL DEFAULT '',
                is_pinned INTEGER NOT NULL DEFAULT 0,
                is_archived INTEGER NOT NULL DEFAULT 0,
                is_trashed INTEGER NOT NULL DEFAULT 0,
                is_locked INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        val now = System.currentTimeMillis()
        listOf("Personal", "Work", "Ideas").forEach { name ->
            db.insert("folders", null, ContentValues().apply {
                put("name", name)
                put("created_at", now)
            })
        }

        // Seed one sleek welcome note so first launch immediately demonstrates checklists & markdown
        val welcomeChecklist = NoteUtils.encodeChecklist(
            listOf(
                ChecklistItem(1L, "Tap any note to edit with auto-save & Undo/Redo", true),
                ChecklistItem(2L, "Long-press notes to pin, archive, or move to folders", false),
                ChecklistItem(3L, "Set a 4-digit passcode in Settings to lock private notes", false)
            )
        )
        db.insert("notes", null, ContentValues().apply {
            put("title", "Welcome to PICXY Note")
            put("body", "Minimalist native writing crafted for clarity. Pure OLED black, Inter typography, instant SQLite search, and full JSON backup.")
            put("checklist_json", welcomeChecklist)
            put("folder_id", 1L)
            put("tags_csv", "picxy,guide")
            put("is_pinned", 1)
            put("is_archived", 0)
            put("is_trashed", 0)
            put("is_locked", 0)
            put("created_at", now)
            put("updated_at", now)
        })
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Schema v1
    }

    fun getAllFolders(): List<NoteFolder> {
        val list = mutableListOf<NoteFolder>()
        readableDatabase.rawQuery("SELECT id, name, created_at FROM folders ORDER BY id ASC", null).use { c ->
            while (c.moveToNext()) {
                list.add(NoteFolder(c.getLong(0), c.getString(1), c.getLong(2)))
            }
        }
        return list
    }

    fun createFolder(name: String): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        val cv = ContentValues().apply {
            put("name", trimmed)
            put("created_at", System.currentTimeMillis())
        }
        return writableDatabase.insertWithOnConflict("folders", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun deleteFolder(folderId: Long) {
        if (folderId == 1L) return // Keep Personal default
        writableDatabase.execSQL("UPDATE notes SET folder_id = 1 WHERE folder_id = ?", arrayOf(folderId))
        writableDatabase.delete("folders", "id = ?", arrayOf(folderId.toString()))
    }

    fun getAllNotes(): List<NoteEntity> {
        val list = mutableListOf<NoteEntity>()
        readableDatabase.rawQuery(
            "SELECT id, title, body, checklist_json, folder_id, tags_csv, is_pinned, is_archived, is_trashed, is_locked, created_at, updated_at FROM notes ORDER BY is_pinned DESC, updated_at DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val tagsCsv = c.getString(5) ?: ""
                val tags = if (tagsCsv.isBlank()) emptyList() else tagsCsv.split(",").filter { it.isNotBlank() }
                list.add(
                    NoteEntity(
                        id = c.getLong(0),
                        title = c.getString(1) ?: "",
                        body = c.getString(2) ?: "",
                        checklist = NoteUtils.decodeChecklist(c.getString(3) ?: ""),
                        folderId = c.getLong(4),
                        tags = tags,
                        isPinned = c.getInt(6) == 1,
                        isArchived = c.getInt(7) == 1,
                        isTrashed = c.getInt(8) == 1,
                        isLocked = c.getInt(9) == 1,
                        createdAt = c.getLong(10),
                        updatedAt = c.getLong(11)
                    )
                )
            }
        }
        return list
    }

    fun upsertNote(note: NoteEntity): Long {
        val cv = ContentValues().apply {
            put("title", note.title)
            put("body", note.body)
            put("checklist_json", NoteUtils.encodeChecklist(note.checklist))
            put("folder_id", note.folderId)
            put("tags_csv", note.tags.joinToString(","))
            put("is_pinned", if (note.isPinned) 1 else 0)
            put("is_archived", if (note.isArchived) 1 else 0)
            put("is_trashed", if (note.isTrashed) 1 else 0)
            put("is_locked", if (note.isLocked) 1 else 0)
            put("created_at", note.createdAt)
            put("updated_at", note.updatedAt)
        }
        return if (note.id == 0L) {
            writableDatabase.insert("notes", null, cv)
        } else {
            writableDatabase.update("notes", cv, "id = ?", arrayOf(note.id.toString()))
            note.id
        }
    }

    fun deleteNoteForever(noteId: Long) {
        writableDatabase.delete("notes", "id = ?", arrayOf(noteId.toString()))
    }

    fun emptyTrash() {
        writableDatabase.delete("notes", "is_trashed = 1", null)
    }

    fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("app", "PICXY Note")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val foldersArr = JSONArray()
        getAllFolders().forEach { f ->
            foldersArr.put(JSONObject().apply {
                put("id", f.id)
                put("name", f.name)
                put("createdAt", f.createdAt)
            })
        }
        root.put("folders", foldersArr)

        val notesArr = JSONArray()
        getAllNotes().forEach { n ->
            notesArr.put(JSONObject().apply {
                put("title", n.title)
                put("body", n.body)
                put("checklistJson", NoteUtils.encodeChecklist(n.checklist))
                put("folderId", n.folderId)
                put("tagsCsv", n.tags.joinToString(","))
                put("isPinned", n.isPinned)
                put("isArchived", n.isArchived)
                put("isTrashed", n.isTrashed)
                put("isLocked", n.isLocked)
                put("createdAt", n.createdAt)
                put("updatedAt", n.updatedAt)
            })
        }
        root.put("notes", notesArr)
        return root.toString(2)
    }

    fun importBackupJson(rawJson: String): Int {
        val root = JSONObject(rawJson)
        val foldersArr = root.optJSONArray("folders") ?: JSONArray()
        val folderMap = mutableMapOf<Long, Long>()
        val existingFolders = getAllFolders().associateBy { it.name.lowercase() }

        for (i in 0 until foldersArr.length()) {
            val f = foldersArr.getJSONObject(i)
            val oldId = f.optLong("id", 1L)
            val name = f.optString("name", "").trim()
            if (name.isNotEmpty()) {
                val match = existingFolders[name.lowercase()]
                val newId = match?.id ?: createFolder(name).takeIf { it > 0 } ?: 1L
                folderMap[oldId] = newId
            }
        }

        val notesArr = root.optJSONArray("notes") ?: JSONArray()
        var importedCount = 0
        for (i in 0 until notesArr.length()) {
            val n = notesArr.getJSONObject(i)
            val mappedFolder = folderMap[n.optLong("folderId", 1L)] ?: 1L
            val tagsCsv = n.optString("tagsCsv", "")
            val entity = NoteEntity(
                id = 0L,
                title = n.optString("title", ""),
                body = n.optString("body", ""),
                checklist = NoteUtils.decodeChecklist(n.optString("checklistJson", "[]")),
                folderId = mappedFolder,
                tags = if (tagsCsv.isBlank()) emptyList() else tagsCsv.split(",").filter { it.isNotBlank() },
                isPinned = n.optBoolean("isPinned", false),
                isArchived = n.optBoolean("isArchived", false),
                isTrashed = n.optBoolean("isTrashed", false),
                isLocked = n.optBoolean("isLocked", false),
                createdAt = n.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = n.optLong("updatedAt", System.currentTimeMillis())
            )
            upsertNote(entity)
            importedCount++
        }
        return importedCount
    }
}
