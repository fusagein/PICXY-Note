package com.picxy.note.data

import android.content.Context
import com.picxy.note.util.NoteUtils

enum class NoteFontSizeOption(val label: String, val bodySp: Float, val titleSp: Float) {
    SMALL("Small", 14f, 22f),
    NORMAL("Normal", 16f, 25f),
    LARGE("Large", 18f, 28f),
    XLARGE("XL", 20f, 31f)
}

enum class NoteLineSpacingOption(val label: String, val multiplier: Float) {
    COMPACT("Compact", 1.32f),
    COMFORTABLE("Normal", 1.52f),
    RELAXED("Relaxed", 1.75f)
}

enum class NoteSortOption(val label: String) {
    UPDATED("Modified"),
    CREATED("Created"),
    TITLE("A–Z")
}

enum class NoteAnimSpeedOption(val label: String, val scale: Float) {
    SLOW("Slow", 1.4f),
    NORMAL("Normal", 1.0f),
    SNAPPY("Snappy", 0.65f)
}

data class NoteSettings(
    val isGridView: Boolean = true,
    val sortOption: NoteSortOption = NoteSortOption.UPDATED,
    val fontSize: NoteFontSizeOption = NoteFontSizeOption.NORMAL,
    val lineSpacing: NoteLineSpacingOption = NoteLineSpacingOption.COMFORTABLE,
    val previewMaxLines: Int = 4,
    val moveCheckedToBottom: Boolean = true,
    val showWordStats: Boolean = true,
    val keepScreenOn: Boolean = false,
    val animSpeed: NoteAnimSpeedOption = NoteAnimSpeedOption.NORMAL,
    val hapticsEnabled: Boolean = true,
    val pinHash: String = ""
) {
    val hasPin: Boolean get() = pinHash.isNotBlank()
}

class NoteSettingsStorage(context: Context) {
    private val prefs = context.getSharedPreferences("picxy_note_prefs", Context.MODE_PRIVATE)

    fun load(): NoteSettings {
        return NoteSettings(
            isGridView = prefs.getBoolean("is_grid", true),
            sortOption = runCatching {
                NoteSortOption.valueOf(prefs.getString("sort_opt", NoteSortOption.UPDATED.name)!!)
            }.getOrDefault(NoteSortOption.UPDATED),
            fontSize = runCatching {
                NoteFontSizeOption.valueOf(prefs.getString("font_size", NoteFontSizeOption.NORMAL.name)!!)
            }.getOrDefault(NoteFontSizeOption.NORMAL),
            lineSpacing = runCatching {
                NoteLineSpacingOption.valueOf(prefs.getString("line_spacing", NoteLineSpacingOption.COMFORTABLE.name)!!)
            }.getOrDefault(NoteLineSpacingOption.COMFORTABLE),
            previewMaxLines = prefs.getInt("preview_lines", 4),
            moveCheckedToBottom = prefs.getBoolean("move_checked_bottom", true),
            showWordStats = prefs.getBoolean("show_stats", true),
            keepScreenOn = prefs.getBoolean("keep_screen_on", false),
            animSpeed = runCatching {
                NoteAnimSpeedOption.valueOf(prefs.getString("anim_speed", NoteAnimSpeedOption.NORMAL.name)!!)
            }.getOrDefault(NoteAnimSpeedOption.NORMAL),
            hapticsEnabled = prefs.getBoolean("haptics", true),
            pinHash = prefs.getString("pin_hash", "") ?: ""
        )
    }

    fun save(s: NoteSettings) {
        prefs.edit()
            .putBoolean("is_grid", s.isGridView)
            .putString("sort_opt", s.sortOption.name)
            .putString("font_size", s.fontSize.name)
            .putString("line_spacing", s.lineSpacing.name)
            .putInt("preview_lines", s.previewMaxLines)
            .putBoolean("move_checked_bottom", s.moveCheckedToBottom)
            .putBoolean("show_stats", s.showWordStats)
            .putBoolean("keep_screen_on", s.keepScreenOn)
            .putString("anim_speed", s.animSpeed.name)
            .putBoolean("haptics", s.hapticsEnabled)
            .putString("pin_hash", s.pinHash)
            .apply()
    }

    fun verifyPin(pin: String, hash: String): Boolean {
        return hash.isNotBlank() && NoteUtils.hashPin(pin) == hash
    }
}
