package com.picxy.note

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.picxy.note.data.NoteDatabase
import com.picxy.note.data.NoteEntity
import com.picxy.note.data.NoteSettings
import com.picxy.note.data.NoteSettingsStorage
import com.picxy.note.data.NoteSortOption
import com.picxy.note.ui.components.PinPadSheetContent
import com.picxy.note.ui.components.ProvidePicxyPrefs
import com.picxy.note.ui.screens.NoteEditorScreen
import com.picxy.note.ui.screens.NoteSettingsScreen
import com.picxy.note.ui.screens.NotesHomeScreen
import com.picxy.note.ui.theme.PicxyColors
import com.picxy.note.ui.theme.PicxyNoteTheme
import com.picxy.note.util.NoteUtils

private sealed class NoteRoute {
    data object Home : NoteRoute()
    data class Editor(val note: NoteEntity) : NoteRoute()
    data object Settings : NoteRoute()
}

private enum class PinMode {
    NONE, SET_NEW, UNLOCK_NOTE, LOCK_NOTE_SETUP
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            PicxyNoteTheme {
                PicxyNoteApp(activity = this)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PicxyNoteApp(activity: ComponentActivity) {
    val context = LocalContext.current
    val db = remember { NoteDatabase(context) }
    val settingsStore = remember { NoteSettingsStorage(context) }

    var settings by remember { mutableStateOf(settingsStore.load()) }
    var folders by remember { mutableStateOf(db.getAllFolders()) }
    var notes by remember { mutableStateOf(db.getAllNotes()) }
    var route by remember { mutableStateOf<NoteRoute>(NoteRoute.Home) }
    var settingsStatus by remember { mutableStateOf<String?>(null) }

    // Pending Markdown Export payload
    var pendingMarkdownContent by remember { mutableStateOf("") }

    // PIN state
    var pinMode by remember { mutableStateOf(PinMode.NONE) }
    var pinErrorSignal by remember { mutableIntStateOf(0) }
    var pinErrorText by remember { mutableStateOf<String?>(null) }
    var pendingUnlockNote by remember { mutableStateOf<NoteEntity?>(null) }
    var pendingLockCallback by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }

    fun refreshDb() {
        folders = db.getAllFolders()
        notes = db.getAllNotes()
    }

    fun updateSettings(updated: NoteSettings) {
        settings = updated
        settingsStore.save(updated)
    }

    DisposableEffect(settings.keepScreenOn) {
        if (settings.keepScreenOn) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose { activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    // Export Markdown (.md)
    val exportMdLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(pendingMarkdownContent.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    // Full JSON Backup Export
    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val ok = runCatching {
                val json = db.exportBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }.isSuccess
            settingsStatus = if (ok) "Backup exported successfully." else "Failed to export backup."
        }
    }

    // Full JSON Backup Import
    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val result = runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                db.importBackupJson(raw)
            }
            if (result.isSuccess) {
                refreshDb()
                settingsStatus = "Imported ${result.getOrDefault(0)} notes cleanly."
            } else {
                settingsStatus = "Invalid backup file."
            }
        }
    }

    BackHandler(enabled = route == NoteRoute.Settings) {
        route = NoteRoute.Home
    }

    ProvidePicxyPrefs(haptics = settings.hapticsEnabled, animScale = settings.animSpeed.scale) {
        val dur = (220 * settings.animSpeed.scale).toInt().coerceIn(110, 360)

        AnimatedContent(
            targetState = route,
            transitionSpec = {
                val enteringSub = targetState !is NoteRoute.Home
                val offset = if (enteringSub) 120 else -120
                (slideInHorizontally(tween(dur)) { offset } + fadeIn(tween(dur))) togetherWith
                    (slideOutHorizontally(tween((dur * 0.8f).toInt())) { -offset / 2 } + fadeOut(tween((dur * 0.7f).toInt())))
            },
            label = "picxy_note_nav"
        ) { current ->
            when (current) {
                is NoteRoute.Home -> NotesHomeScreen(
                    notes = notes,
                    folders = folders,
                    settings = settings,
                    onCreateNote = { folderId ->
                        val fresh = NoteEntity(id = 0L, folderId = folderId)
                        route = NoteRoute.Editor(fresh)
                    },
                    onOpenNote = { note ->
                        if (note.isLocked && settings.hasPin) {
                            pendingUnlockNote = note
                            pinErrorText = null
                            pinMode = PinMode.UNLOCK_NOTE
                        } else {
                            route = NoteRoute.Editor(note)
                        }
                    },
                    onToggleGrid = { updateSettings(settings.copy(isGridView = !settings.isGridView)) },
                    onCycleSort = {
                        val nextIdx = (settings.sortOption.ordinal + 1) % NoteSortOption.entries.size
                        updateSettings(settings.copy(sortOption = NoteSortOption.entries[nextIdx]))
                    },
                    onCreateFolder = { name ->
                        db.createFolder(name)
                        refreshDb()
                    },
                    onBatchPin = { ids ->
                        notes.filter { ids.contains(it.id) }.forEach { db.upsertNote(it.copy(isPinned = !it.isPinned)) }
                        refreshDb()
                    },
                    onBatchArchive = { ids ->
                        notes.filter { ids.contains(it.id) }.forEach { db.upsertNote(it.copy(isArchived = !it.isArchived, isPinned = false)) }
                        refreshDb()
                    },
                    onBatchTrash = { ids ->
                        notes.filter { ids.contains(it.id) }.forEach { db.upsertNote(it.copy(isTrashed = true, isPinned = false)) }
                        refreshDb()
                    },
                    onRestoreNote = { note ->
                        db.upsertNote(note.copy(isTrashed = false))
                        refreshDb()
                    },
                    onDeleteForever = { note ->
                        db.deleteNoteForever(note.id)
                        refreshDb()
                    },
                    onEmptyTrash = {
                        db.emptyTrash()
                        refreshDb()
                    },
                    onOpenSettings = {
                        settingsStatus = null
                        route = NoteRoute.Settings
                    }
                )

                is NoteRoute.Editor -> NoteEditorScreen(
                    initialNote = current.note,
                    folders = folders,
                    settings = settings,
                    onAutoSave = { entity ->
                        val savedId = db.upsertNote(entity)
                        val persisted = entity.copy(id = savedId)
                        refreshDb()
                        persisted
                    },
                    onExportMarkdown = { title, markdown ->
                        pendingMarkdownContent = markdown
                        val safeName = title.replace(Regex("[^A-Za-z0-9_-]"), "_").take(36).ifBlank { "picxy_note" }
                        exportMdLauncher.launch("$safeName.md")
                    },
                    onToggleLockRequest = { note, onDone ->
                        if (note.isLocked) {
                            onDone(false)
                        } else if (settings.hasPin) {
                            onDone(true)
                        } else {
                            pendingLockCallback = onDone
                            pinErrorText = null
                            pinMode = PinMode.LOCK_NOTE_SETUP
                        }
                    },
                    onMoveToTrash = { entity ->
                        if (entity.id != 0L) {
                            db.upsertNote(entity.copy(isTrashed = true, isPinned = false))
                            refreshDb()
                        }
                        route = NoteRoute.Home
                    },
                    onBack = { entity ->
                        if (entity.title.isNotBlank() || entity.body.isNotBlank() || entity.checklist.isNotEmpty() || entity.id != 0L) {
                            db.upsertNote(entity)
                            refreshDb()
                        }
                        route = NoteRoute.Home
                    }
                )

                is NoteRoute.Settings -> NoteSettingsScreen(
                    settings = settings,
                    statusMessage = settingsStatus,
                    onUpdateSettings = { updateSettings(it) },
                    onSetupOrChangePin = {
                        pinErrorText = null
                        pinMode = PinMode.SET_NEW
                    },
                    onRemovePin = {
                        updateSettings(settings.copy(pinHash = ""))
                        settingsStatus = "Passcode removed."
                    },
                    onExportBackup = { exportBackupLauncher.launch("picxy-note-backup.json") },
                    onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                    onEmptyTrash = {
                        db.emptyTrash()
                        refreshDb()
                        settingsStatus = "Trash emptied."
                    },
                    onBack = { route = NoteRoute.Home }
                )
            }
        }

        // Tactile 4-Digit PIN Sheet
        if (pinMode != PinMode.NONE) {
            ModalBottomSheet(
                onDismissRequest = { pinMode = PinMode.NONE },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = PicxyColors.SurfaceDark,
                contentColor = PicxyColors.PureWhite,
                scrimColor = PicxyColors.PureBlack.copy(alpha = 0.78f)
            ) {
                PinPadSheetContent(
                    title = when (pinMode) {
                        PinMode.UNLOCK_NOTE -> "Unlock Note"
                        else -> "Set 4-Digit Passcode"
                    },
                    subtitle = when (pinMode) {
                        PinMode.UNLOCK_NOTE -> "Enter your passcode to view this note"
                        else -> "Choose a 4-digit passcode to protect private notes"
                    },
                    errorSignal = pinErrorSignal,
                    errorText = pinErrorText,
                    onPinComplete = { entered ->
                        when (pinMode) {
                            PinMode.UNLOCK_NOTE -> {
                                if (settingsStore.verifyPin(entered, settings.pinHash)) {
                                    val target = pendingUnlockNote
                                    pinMode = PinMode.NONE
                                    pendingUnlockNote = null
                                    if (target != null) route = NoteRoute.Editor(target)
                                } else {
                                    pinErrorText = "Incorrect passcode — try again"
                                    pinErrorSignal++
                                }
                            }
                            PinMode.SET_NEW -> {
                                updateSettings(settings.copy(pinHash = NoteUtils.hashPin(entered)))
                                settingsStatus = "Passcode enabled."
                                pinMode = PinMode.NONE
                            }
                            PinMode.LOCK_NOTE_SETUP -> {
                                updateSettings(settings.copy(pinHash = NoteUtils.hashPin(entered)))
                                pendingLockCallback?.invoke(true)
                                pendingLockCallback = null
                                pinMode = PinMode.NONE
                            }
                            PinMode.NONE -> Unit
                        }
                    },
                    onCancel = {
                        pinMode = PinMode.NONE
                        pendingUnlockNote = null
                        pendingLockCallback = null
                    }
                )
            }
        }
    }
}
