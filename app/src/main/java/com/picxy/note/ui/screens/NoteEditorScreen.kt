package com.picxy.note.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.picxy.note.R
import com.picxy.note.data.NoteEntity
import com.picxy.note.data.NoteFolder
import com.picxy.note.data.NoteSettings
import com.picxy.note.ui.components.PicxyIconButton
import com.picxy.note.ui.components.TablerIcon
import com.picxy.note.ui.theme.InterFontFamily
import com.picxy.note.ui.theme.PicxyColors
import com.picxy.note.util.ChecklistItem
import com.picxy.note.util.NoteUtils
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class EditorSnapshot(
    val title: String,
    val body: String,
    val checklist: List<ChecklistItem>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    initialNote: NoteEntity,
    folders: List<NoteFolder>,
    settings: NoteSettings,
    onAutoSave: (NoteEntity) -> NoteEntity,
    onExportMarkdown: (title: String, markdown: String) -> Unit,
    onToggleLockRequest: (NoteEntity, onUnlockedToggle: (Boolean) -> Unit) -> Unit,
    onMoveToTrash: (NoteEntity) -> Unit,
    onBack: (NoteEntity) -> Unit
) {
    val context = LocalContext.current

    var noteId by remember { mutableLongStateOf(initialNote.id) }
    var title by remember { mutableStateOf(initialNote.title) }
    var body by remember { mutableStateOf(initialNote.body) }
    var checklist by remember { mutableStateOf(initialNote.checklist) }
    var folderId by remember { mutableLongStateOf(initialNote.folderId) }
    var tags by remember { mutableStateOf(initialNote.tags) }
    var isPinned by remember { mutableStateOf(initialNote.isPinned) }
    var isArchived by remember { mutableStateOf(initialNote.isArchived) }
    var isLocked by remember { mutableStateOf(initialNote.isLocked) }
    var updatedAt by remember { mutableLongStateOf(initialNote.updatedAt) }
    var savedBadgeVisible by remember { mutableStateOf(false) }

    // Undo / Redo Stacks
    val undoStack = remember { mutableStateListOf<EditorSnapshot>() }
    val redoStack = remember { mutableStateListOf<EditorSnapshot>() }

    fun pushUndo() {
        val snap = EditorSnapshot(title, body, checklist)
        if (undoStack.lastOrNull() != snap) {
            undoStack.add(snap)
            if (undoStack.size > 60) undoStack.removeAt(0)
            redoStack.clear()
        }
    }

    fun performUndo() {
        if (undoStack.isEmpty()) return
        redoStack.add(EditorSnapshot(title, body, checklist))
        val prev = undoStack.removeAt(undoStack.lastIndex)
        title = prev.title
        body = prev.body
        checklist = prev.checklist
    }

    fun performRedo() {
        if (redoStack.isEmpty()) return
        undoStack.add(EditorSnapshot(title, body, checklist))
        val next = redoStack.removeAt(redoStack.lastIndex)
        title = next.title
        body = next.body
        checklist = next.checklist
    }

    fun buildCurrentEntity(now: Long = System.currentTimeMillis()): NoteEntity {
        return initialNote.copy(
            id = noteId,
            title = title,
            body = body,
            checklist = checklist,
            folderId = folderId,
            tags = tags,
            isPinned = isPinned,
            isArchived = isArchived,
            isLocked = isLocked,
            updatedAt = now
        )
    }

    // Debounced auto-save
    LaunchedEffect(title, body, checklist, folderId, tags, isPinned, isArchived, isLocked) {
        if (title.isBlank() && body.isBlank() && checklist.isEmpty() && noteId == 0L) return@LaunchedEffect
        delay(380L)
        val now = System.currentTimeMillis()
        val persisted = onAutoSave(buildCurrentEntity(now))
        noteId = persisted.id
        updatedAt = persisted.updatedAt
        savedBadgeVisible = true
        delay(1200L)
        savedBadgeVisible = false
    }

    var showFolderSheet by remember { mutableStateOf(false) }
    var showTagDialog by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var newTagInput by remember { mutableStateOf("") }

    BackHandler {
        onBack(buildCurrentEntity())
    }

    val stats = remember(title, body, checklist) { NoteUtils.computeStats(title, body, checklist) }
    val currentFolderName = folders.find { it.id == folderId }?.name ?: "Personal"
    val orderedChecklist = remember(checklist, settings.moveCheckedToBottom) {
        if (settings.moveCheckedToBottom) {
            checklist.filter { !it.checked } + checklist.filter { it.checked }
        } else {
            checklist
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
    ) {
        val glassBackdrop = rememberLayerBackdrop {
            drawRect(PicxyColors.PureBlack)
            drawContent()
        }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .layerBackdrop(glassBackdrop)
            .background(PicxyColors.PureBlack)
            .statusBarsPadding()
    ) {
        // Minimal Top Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PicxyIconButton(onClick = { onBack(buildCurrentEntity()) }, size = 38.dp) { tint ->
                    TablerIcon(R.drawable.ic_tabler_chevron_left, tint = tint, size = 19.dp)
                }

                // Folder Selector Chip
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(PicxyColors.SurfaceElevated)
                        .border(1.dp, PicxyColors.Hairline, CircleShape)
                        .clickable { showFolderSheet = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TablerIcon(R.drawable.ic_tabler_folder, tint = PicxyColors.TextSecondary, size = 14.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(currentFolderName, style = MaterialTheme.typography.labelSmall, color = PicxyColors.PureWhite)
                }

                AnimatedVisibility(visible = savedBadgeVisible, enter = fadeIn(), exit = fadeOut()) {
                    Text("Saved", style = MaterialTheme.typography.labelSmall, color = PicxyColors.TextMuted)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PicxyIconButton(onClick = { performUndo() }, enabled = undoStack.isNotEmpty(), size = 36.dp) { tint ->
                    TablerIcon(R.drawable.ic_tabler_arrow_back_up, tint = tint, size = 17.dp)
                }
                PicxyIconButton(onClick = { performRedo() }, enabled = redoStack.isNotEmpty(), size = 36.dp) { tint ->
                    TablerIcon(R.drawable.ic_tabler_arrow_forward_up, tint = tint, size = 17.dp)
                }
                PicxyIconButton(onClick = { isPinned = !isPinned }, filled = isPinned, size = 36.dp) { tint ->
                    TablerIcon(
                        if (isPinned) R.drawable.ic_tabler_pin else R.drawable.ic_tabler_pin,
                        tint = tint,
                        size = 17.dp
                    )
                }
                PicxyIconButton(onClick = { showMoreSheet = true }, size = 36.dp) { tint ->
                    TablerIcon(R.drawable.ic_tabler_adjustments, tint = tint, size = 17.dp)
                }
            }
        }

        // Scrollable Writing Canvas
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 6.dp)
        ) {
            // Meta & Stats Strip
            if (settings.showWordStats) {
                Text(
                    text = "${NoteUtils.formatRelativeTime(updatedAt)}  ·  ${stats.words} words  ·  ${stats.characters} chars" +
                        if (stats.readingMinutes > 0) "  ·  ${stats.readingMinutes}m read" else "",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = PicxyColors.TextMuted
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Tags Pills Row
            if (tags.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tags.forEach { tag ->
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(PicxyColors.SurfaceElevated)
                                .border(1.dp, PicxyColors.Hairline, CircleShape)
                                .clickable { tags = tags - tag }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("#$tag", style = MaterialTheme.typography.labelSmall, color = PicxyColors.OffWhite)
                            Spacer(modifier = Modifier.width(5.dp))
                            TablerIcon(R.drawable.ic_tabler_x, tint = PicxyColors.TextMuted, size = 11.dp)
                        }
                    }
                }
            }

            // Title Input
            BasicTextField(
                value = title,
                onValueChange = {
                    pushUndo()
                    title = it
                },
                textStyle = TextStyle(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = settings.fontSize.titleSp.sp,
                    lineHeight = (settings.fontSize.titleSp * 1.25f).sp,
                    letterSpacing = (-0.5).sp,
                    color = PicxyColors.PureWhite
                ),
                cursorBrush = SolidColor(PicxyColors.PureWhite),
                decorationBox = { inner ->
                    if (title.isEmpty()) {
                        Text(
                            text = "Title",
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = settings.fontSize.titleSp.sp,
                                color = PicxyColors.TextMuted
                            )
                        )
                    }
                    inner()
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Body Input
            BasicTextField(
                value = body,
                onValueChange = {
                    pushUndo()
                    body = it
                },
                textStyle = TextStyle(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = settings.fontSize.bodySp.sp,
                    lineHeight = (settings.fontSize.bodySp * settings.lineSpacing.multiplier).sp,
                    color = PicxyColors.OffWhite
                ),
                cursorBrush = SolidColor(PicxyColors.PureWhite),
                decorationBox = { inner ->
                    if (body.isEmpty() && checklist.isEmpty()) {
                        Text(
                            text = "Start writing...",
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = settings.fontSize.bodySp.sp,
                                color = PicxyColors.TextMuted
                            )
                        )
                    }
                    inner()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            )

            // Interactive Checklist Section
            if (orderedChecklist.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(PicxyColors.Hairline)
                )
                Spacer(modifier = Modifier.height(14.dp))

                Text("CHECKLIST", style = MaterialTheme.typography.labelSmall, color = PicxyColors.TextMuted)
                Spacer(modifier = Modifier.height(10.dp))

                orderedChecklist.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (item.checked) PicxyColors.PureWhite else PicxyColors.SurfaceElevated)
                                .border(
                                    1.dp,
                                    if (item.checked) PicxyColors.PureWhite else PicxyColors.SubtleBorder,
                                    RoundedCornerShape(7.dp)
                                )
                                .clickable {
                                    pushUndo()
                                    checklist = checklist.map {
                                        if (it.id == item.id) it.copy(checked = !it.checked) else it
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (item.checked) {
                                TablerIcon(R.drawable.ic_tabler_check, tint = PicxyColors.PureBlack, size = 14.dp)
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        BasicTextField(
                            value = item.text,
                            onValueChange = { updatedText ->
                                checklist = checklist.map {
                                    if (it.id == item.id) it.copy(text = updatedText) else it
                                }
                            },
                            textStyle = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = settings.fontSize.bodySp.sp,
                                color = if (item.checked) PicxyColors.TextMuted else PicxyColors.PureWhite,
                                textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            cursorBrush = SolidColor(PicxyColors.PureWhite),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(
                                onNext = {
                                    pushUndo()
                                    checklist = checklist + ChecklistItem(id = System.nanoTime(), text = "", checked = false)
                                }
                            ),
                            decorationBox = { inner ->
                                if (item.text.isEmpty()) {
                                    Text("To-do item...", style = MaterialTheme.typography.bodyLarge, color = PicxyColors.TextMuted)
                                }
                                inner()
                            },
                            modifier = Modifier.weight(1f)
                        )

                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable {
                                    pushUndo()
                                    checklist = checklist.filterNot { it.id == item.id }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            TablerIcon(R.drawable.ic_tabler_x, tint = PicxyColors.TextMuted, size = 14.dp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(PicxyColors.SurfaceElevated)
                        .border(1.dp, PicxyColors.Hairline, CircleShape)
                        .clickable {
                            pushUndo()
                            checklist = checklist + ChecklistItem(id = System.nanoTime(), text = "", checked = false)
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TablerIcon(R.drawable.ic_tabler_plus, tint = PicxyColors.PureWhite, size = 14.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add item", style = MaterialTheme.typography.labelSmall, color = PicxyColors.PureWhite)
                }
            }

            Spacer(modifier = Modifier.height(48.dp))
        }

        // Bottom Keyboard-Aware Formatting & Action Dock (Liquid Glass overlay below)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.BottomCenter)
            .drawBackdrop(
                backdrop = glassBackdrop,
                shape = { RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp) },
                effects = {
                    vibrancy()
                    blur(6f.dp.toPx())
                    lens(14f.dp.toPx(), 26f.dp.toPx())
                },
                onDrawSurface = { drawRect(PicxyColors.PureBlack.copy(alpha = 0.55f)) }
            )
            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToolbarChip(iconRes = R.drawable.ic_tabler_checkbox, label = "Checklist") {
                pushUndo()
                checklist = checklist + ChecklistItem(id = System.nanoTime(), text = "", checked = false)
            }
            ToolbarChip(iconRes = R.drawable.ic_tabler_hash, label = "Heading") {
                pushUndo()
                body = if (body.isEmpty() || body.endsWith("\n")) "$body# " else "$body\n# "
            }
            ToolbarChip(iconRes = R.drawable.ic_tabler_list, label = "Bullet") {
                pushUndo()
                body = if (body.isEmpty() || body.endsWith("\n")) "$body• " else "$body\n• "
            }
            ToolbarChip(iconRes = R.drawable.ic_tabler_quote, label = "Quote") {
                pushUndo()
                body = if (body.isEmpty() || body.endsWith("\n")) "$body> " else "$body\n> "
            }
            ToolbarChip(iconRes = R.drawable.ic_tabler_separator_horizontal, label = "Divider") {
                pushUndo()
                body = "$body\n──────────\n"
            }
            ToolbarChip(iconRes = R.drawable.ic_tabler_clock, label = "Time") {
                pushUndo()
                val stamp = SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.US).format(Date())
                body = if (body.isEmpty()) stamp else "$body\n$stamp"
            }
            ToolbarChip(iconRes = R.drawable.ic_tabler_tag, label = "Tag") {
                showTagDialog = true
            }
        }
    }

    // Folder Picker Sheet
    if (showFolderSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFolderSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = PicxyColors.SurfaceDark,
            contentColor = PicxyColors.PureWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text("Move to Folder", style = MaterialTheme.typography.titleLarge, color = PicxyColors.PureWhite)
                Spacer(modifier = Modifier.height(14.dp))
                folders.forEach { folder ->
                    val selected = folder.id == folderId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) PicxyColors.PureWhite else PicxyColors.SurfaceElevated)
                            .clickable {
                                folderId = folder.id
                                showFolderSheet = false
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TablerIcon(
                                R.drawable.ic_tabler_folder,
                                tint = if (selected) PicxyColors.PureBlack else PicxyColors.PureWhite,
                                size = 18.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) PicxyColors.PureBlack else PicxyColors.PureWhite
                            )
                        }
                        if (selected) {
                            TablerIcon(R.drawable.ic_tabler_check, tint = PicxyColors.PureBlack, size = 18.dp)
                        }
                    }
                }
            }
        }
    }

    // More Note Actions Sheet
    if (showMoreSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = PicxyColors.SurfaceDark,
            contentColor = PicxyColors.PureWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 30.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Note Actions", style = MaterialTheme.typography.titleLarge, color = PicxyColors.PureWhite)
                Spacer(modifier = Modifier.height(6.dp))

                SheetActionRow(
                    iconRes = if (isLocked) R.drawable.ic_tabler_lock_open else R.drawable.ic_tabler_lock,
                    label = if (isLocked) "Remove Note Lock" else "Lock Note with Passcode"
                ) {
                    showMoreSheet = false
                    onToggleLockRequest(buildCurrentEntity()) { newLockState ->
                        isLocked = newLockState
                    }
                }

                SheetActionRow(
                    iconRes = R.drawable.ic_tabler_share,
                    label = "Share as Text"
                ) {
                    showMoreSheet = false
                    val text = NoteUtils.toMarkdown(title, body, checklist, tags)
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "PICXY Note" })
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    context.startActivity(Intent.createChooser(send, "Share Note"))
                }

                SheetActionRow(
                    iconRes = R.drawable.ic_tabler_download,
                    label = "Export Markdown (.md)"
                ) {
                    showMoreSheet = false
                    val md = NoteUtils.toMarkdown(title, body, checklist, tags)
                    onExportMarkdown(title.ifBlank { "picxy-note" }, md)
                }

                SheetActionRow(
                    iconRes = R.drawable.ic_tabler_archive,
                    label = if (isArchived) "Unarchive Note" else "Archive Note"
                ) {
                    isArchived = !isArchived
                    showMoreSheet = false
                    onBack(buildCurrentEntity())
                }

                SheetActionRow(
                    iconRes = R.drawable.ic_tabler_copy,
                    label = "Duplicate Note"
                ) {
                    showMoreSheet = false
                    val now = System.currentTimeMillis()
                    val copy = buildCurrentEntity(now).copy(
                        id = 0L,
                        title = if (title.isBlank()) "Untitled" else "$title (copy)"
                    )
                    onAutoSave(copy)
                    android.widget.Toast
                        .makeText(context, "Note duplicated \u2014 find it in All Notes", android.widget.Toast.LENGTH_SHORT)
                        .show()
                }

                SheetActionRow(
                    iconRes = R.drawable.ic_tabler_trash,
                    label = "Move to Trash"
                ) {
                    showMoreSheet = false
                    onMoveToTrash(buildCurrentEntity())
                }
            }
        }
    }

    // Add Tag Dialog
    if (showTagDialog) {
        AlertDialog(
            onDismissRequest = { showTagDialog = false },
            containerColor = PicxyColors.SurfaceDark,
            titleContentColor = PicxyColors.PureWhite,
            title = { Text("Add Tag", style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = newTagInput,
                    onValueChange = { newTagInput = it },
                    placeholder = { Text("e.g. work, design, urgent", color = PicxyColors.TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PicxyColors.PureWhite,
                        unfocusedBorderColor = PicxyColors.Hairline,
                        focusedTextColor = PicxyColors.PureWhite,
                        unfocusedTextColor = PicxyColors.PureWhite,
                        cursorColor = PicxyColors.PureWhite
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val clean = NoteUtils.sanitizeTag(newTagInput)
                        if (clean.isNotEmpty() && !tags.contains(clean)) {
                            tags = tags + clean
                        }
                        newTagInput = ""
                        showTagDialog = false
                    }
                ) {
                    Text("Add", color = PicxyColors.PureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTagDialog = false }) {
                    Text("Cancel", color = PicxyColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ToolbarChip(iconRes: Int, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(PicxyColors.SurfaceElevated)
            .border(1.dp, PicxyColors.Hairline, CircleShape)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TablerIcon(iconRes, tint = PicxyColors.PureWhite, size = 15.dp)
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = PicxyColors.OffWhite)
    }
}

@Composable
private fun SheetActionRow(iconRes: Int, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(PicxyColors.SurfaceElevated)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TablerIcon(iconRes, tint = PicxyColors.PureWhite, size = 18.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, color = PicxyColors.PureWhite)
    }
}
