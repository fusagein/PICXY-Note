package com.picxy.note.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picxy.note.R
import com.picxy.note.data.NoteEntity
import com.picxy.note.data.NoteFolder
import com.picxy.note.data.NoteSettings
import com.picxy.note.data.NoteSortOption
import com.picxy.note.ui.components.PicxyIconButton
import com.picxy.note.ui.components.PicxyPillButton
import com.picxy.note.ui.components.TablerIcon
import com.picxy.note.ui.theme.InterFontFamily
import com.picxy.note.ui.theme.PicxyColors
import com.picxy.note.util.NoteUtils

enum class NoteSectionFilter {
    ALL, ARCHIVE, TRASH
}

@Composable
fun NotesHomeScreen(
    notes: List<NoteEntity>,
    folders: List<NoteFolder>,
    settings: NoteSettings,
    onCreateNote: (folderId: Long) -> Unit,
    onOpenNote: (NoteEntity) -> Unit,
    onToggleGrid: () -> Unit,
    onCycleSort: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onBatchPin: (Set<Long>) -> Unit,
    onBatchArchive: (Set<Long>) -> Unit,
    onBatchTrash: (Set<Long>) -> Unit,
    onRestoreNote: (NoteEntity) -> Unit,
    onDeleteForever: (NoteEntity) -> Unit,
    onEmptyTrash: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var section by remember { mutableStateOf(NoteSectionFilter.ALL) }
    var selectedFolderId by remember { mutableLongStateOf(-1L) } // -1 = All active folders
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }

    val inSelectionMode = selectedIds.isNotEmpty()

    val filteredNotes = remember(notes, searchQuery, section, selectedFolderId, settings.sortOption) {
        val base = when (section) {
            NoteSectionFilter.ALL -> notes.filter { !it.isArchived && !it.isTrashed }
                .let { list -> if (selectedFolderId > 0L) list.filter { it.folderId == selectedFolderId } else list }
            NoteSectionFilter.ARCHIVE -> notes.filter { it.isArchived && !it.isTrashed }
            NoteSectionFilter.TRASH -> notes.filter { it.isTrashed }
        }

        val searched = if (searchQuery.isBlank()) {
            base
        } else {
            val q = searchQuery.trim().lowercase()
            base.filter { n ->
                if (n.isLocked) {
                    n.title.lowercase().contains(q)
                } else {
                    n.title.lowercase().contains(q) ||
                        n.body.lowercase().contains(q) ||
                        n.tags.any { it.lowercase().contains(q) } ||
                        n.checklist.any { it.text.lowercase().contains(q) }
                }
            }
        }

        when (settings.sortOption) {
            NoteSortOption.UPDATED -> searched.sortedWith(compareByDescending<NoteEntity> { it.isPinned }.thenByDescending { it.updatedAt })
            NoteSortOption.CREATED -> searched.sortedWith(compareByDescending<NoteEntity> { it.isPinned }.thenByDescending { it.createdAt })
            NoteSortOption.TITLE -> searched.sortedWith(compareByDescending<NoteEntity> { it.isPinned }.thenBy { it.title.lowercase() })
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PicxyColors.PureBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header or Multi-Select Action Bar
            if (inSelectionMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PicxyIconButton(onClick = { selectedIds = emptySet() }, size = 36.dp) { tint ->
                            TablerIcon(R.drawable.ic_tabler_x, tint = tint, size = 17.dp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "${selectedIds.size} selected",
                            style = MaterialTheme.typography.titleMedium,
                            color = PicxyColors.PureWhite
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PicxyIconButton(
                            onClick = {
                                onBatchPin(selectedIds)
                                selectedIds = emptySet()
                            },
                            size = 36.dp
                        ) { tint ->
                            TablerIcon(R.drawable.ic_tabler_pin, tint = tint, size = 17.dp)
                        }
                        PicxyIconButton(
                            onClick = {
                                onBatchArchive(selectedIds)
                                selectedIds = emptySet()
                            },
                            size = 36.dp
                        ) { tint ->
                            TablerIcon(R.drawable.ic_tabler_archive, tint = tint, size = 17.dp)
                        }
                        PicxyIconButton(
                            onClick = {
                                onBatchTrash(selectedIds)
                                selectedIds = emptySet()
                            },
                            filled = true,
                            size = 36.dp
                        ) { tint ->
                            TablerIcon(R.drawable.ic_tabler_trash, tint = tint, size = 17.dp)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("PICXY NOTE", style = MaterialTheme.typography.labelMedium, color = PicxyColors.TextSecondary)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = when (section) {
                                NoteSectionFilter.ALL -> if (selectedFolderId > 0L) {
                                    folders.find { it.id == selectedFolderId }?.name ?: "Notes"
                                } else "All Notes"
                                NoteSectionFilter.ARCHIVE -> "Archive"
                                NoteSectionFilter.TRASH -> "Trash"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = PicxyColors.PureWhite
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        PicxyIconButton(onClick = onCycleSort, size = 36.dp) { tint ->
                            TablerIcon(R.drawable.ic_tabler_arrows_sort, tint = tint, size = 17.dp)
                        }
                        PicxyIconButton(onClick = onToggleGrid, size = 36.dp) { tint ->
                            TablerIcon(
                                if (settings.isGridView) R.drawable.ic_tabler_layout_list else R.drawable.ic_tabler_layout_grid,
                                tint = tint,
                                size = 17.dp
                            )
                        }
                        PicxyIconButton(onClick = onOpenSettings, size = 36.dp) { tint ->
                            TablerIcon(R.drawable.ic_tabler_settings, tint = tint, size = 18.dp)
                        }
                    }
                }
            }

            // Minimalist Search Input
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(PicxyColors.SurfaceDark)
                    .border(1.dp, PicxyColors.Hairline, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TablerIcon(R.drawable.ic_tabler_search, tint = PicxyColors.TextMuted, size = 17.dp)
                Spacer(modifier = Modifier.width(10.dp))
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        color = PicxyColors.PureWhite
                    ),
                    cursorBrush = SolidColor(PicxyColors.PureWhite),
                    decorationBox = { inner ->
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search notes, checklists, #tags...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PicxyColors.TextMuted
                            )
                        }
                        inner()
                    },
                    modifier = Modifier.weight(1f)
                )
                if (searchQuery.isNotEmpty()) {
                    TablerIcon(
                        R.drawable.ic_tabler_x,
                        tint = PicxyColors.TextSecondary,
                        size = 16.dp,
                        modifier = Modifier.clickable { searchQuery = "" }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Horizontal Folders & Views Filter Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val activeCount = notes.count { !it.isArchived && !it.isTrashed }
                FilterPill(
                    label = "All ($activeCount)",
                    selected = section == NoteSectionFilter.ALL && selectedFolderId == -1L
                ) {
                    section = NoteSectionFilter.ALL
                    selectedFolderId = -1L
                }

                folders.forEach { folder ->
                    val count = notes.count { !it.isArchived && !it.isTrashed && it.folderId == folder.id }
                    FilterPill(
                        label = "${folder.name} ($count)",
                        selected = section == NoteSectionFilter.ALL && selectedFolderId == folder.id
                    ) {
                        section = NoteSectionFilter.ALL
                        selectedFolderId = folder.id
                    }
                }

                // + Folder chip
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(PicxyColors.SurfaceDark)
                        .border(1.dp, PicxyColors.Hairline, CircleShape)
                        .clickable { showNewFolderDialog = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TablerIcon(R.drawable.ic_tabler_folder_plus, tint = PicxyColors.TextSecondary, size = 14.dp)
                }

                FilterPill(
                    label = "Archive",
                    selected = section == NoteSectionFilter.ARCHIVE
                ) {
                    section = NoteSectionFilter.ARCHIVE
                    selectedFolderId = -1L
                }

                val trashCount = notes.count { it.isTrashed }
                FilterPill(
                    label = if (trashCount > 0) "Trash ($trashCount)" else "Trash",
                    selected = section == NoteSectionFilter.TRASH
                ) {
                    section = NoteSectionFilter.TRASH
                    selectedFolderId = -1L
                }
            }

            // Trash Action Bar
            AnimatedVisibility(visible = section == NoteSectionFilter.TRASH && filteredNotes.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(PicxyColors.SurfaceElevated)
                        .border(1.dp, PicxyColors.Hairline, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Deleted notes", style = MaterialTheme.typography.bodyMedium, color = PicxyColors.TextSecondary)
                    Text(
                        text = "Empty Trash",
                        style = MaterialTheme.typography.labelLarge,
                        color = PicxyColors.PureWhite,
                        modifier = Modifier.clickable { onEmptyTrash() }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Notes Grid / List or Empty State
            if (filteredNotes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        TablerIcon(
                            resId = when (section) {
                                NoteSectionFilter.TRASH -> R.drawable.ic_tabler_trash
                                NoteSectionFilter.ARCHIVE -> R.drawable.ic_tabler_archive
                                else -> R.drawable.ic_tabler_notes
                            },
                            tint = PicxyColors.TextMuted,
                            size = 34.dp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) "No matching notes" else "Nothing here yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = PicxyColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (section == NoteSectionFilter.ALL) "Tap New Note to start writing" else "Items moved here will appear cleanly",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PicxyColors.TextMuted
                        )
                    }
                }
            } else if (settings.isGridView) {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalItemSpacing = 10.dp
                ) {
                    items(filteredNotes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            maxPreviewLines = settings.previewMaxLines,
                            isSelected = selectedIds.contains(note.id),
                            isTrash = section == NoteSectionFilter.TRASH,
                            onClick = {
                                if (inSelectionMode) {
                                    selectedIds = if (selectedIds.contains(note.id)) selectedIds - note.id else selectedIds + note.id
                                } else if (section != NoteSectionFilter.TRASH) {
                                    onOpenNote(note)
                                }
                            },
                            onLongClick = {
                                if (section != NoteSectionFilter.TRASH) {
                                    selectedIds = selectedIds + note.id
                                }
                            },
                            onRestore = { onRestoreNote(note) },
                            onDeleteForever = { onDeleteForever(note) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredNotes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            maxPreviewLines = settings.previewMaxLines,
                            isSelected = selectedIds.contains(note.id),
                            isTrash = section == NoteSectionFilter.TRASH,
                            onClick = {
                                if (inSelectionMode) {
                                    selectedIds = if (selectedIds.contains(note.id)) selectedIds - note.id else selectedIds + note.id
                                } else if (section != NoteSectionFilter.TRASH) {
                                    onOpenNote(note)
                                }
                            },
                            onLongClick = {
                                if (section != NoteSectionFilter.TRASH) {
                                    selectedIds = selectedIds + note.id
                                }
                            },
                            onRestore = { onRestoreNote(note) },
                            onDeleteForever = { onDeleteForever(note) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }

        // Floating Minimalist Pure-White New Note Pill
        if (section != NoteSectionFilter.TRASH && !inSelectionMode) {
            PicxyPillButton(
                text = "New Note",
                iconRes = R.drawable.ic_tabler_plus,
                onClick = { onCreateNote(if (selectedFolderId > 0L) selectedFolderId else 1L) },
                primary = true,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = 20.dp)
            )
        }
    }

    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = PicxyColors.SurfaceDark,
            titleContentColor = PicxyColors.PureWhite,
            title = { Text("New Folder", style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { if (it.length <= 24) newFolderName = it },
                    placeholder = { Text("Folder name", color = PicxyColors.TextMuted) },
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
                        if (newFolderName.isNotBlank()) {
                            onCreateFolder(newFolderName.trim())
                        }
                        newFolderName = ""
                        showNewFolderDialog = false
                    }
                ) {
                    Text("Create", color = PicxyColors.PureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) {
                    Text("Cancel", color = PicxyColors.TextSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteCard(
    note: NoteEntity,
    maxPreviewLines: Int,
    isSelected: Boolean,
    isTrash: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (isSelected) PicxyColors.SurfaceElevated else PicxyColors.SurfaceDark)
            .border(
                width = if (isSelected) 1.6.dp else 1.dp,
                color = if (isSelected) PicxyColors.PureWhite else PicxyColors.Hairline,
                shape = RoundedCornerShape(20.dp)
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(16.dp)
    ) {
        // Header icons row (Pin / Lock / Date)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = NoteUtils.formatRelativeTime(note.updatedAt),
                style = MaterialTheme.typography.labelSmall,
                color = PicxyColors.TextMuted
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (note.isLocked) {
                    TablerIcon(R.drawable.ic_tabler_lock, tint = PicxyColors.PureWhite, size = 13.dp)
                }
                if (note.isPinned) {
                    TablerIcon(R.drawable.ic_tabler_pin, tint = PicxyColors.PureWhite, size = 13.dp)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (note.title.isNotBlank()) {
            Text(
                text = note.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = PicxyColors.PureWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        if (note.isLocked) {
            Text(
                text = "Locked note · Tap to unlock",
                style = MaterialTheme.typography.bodyMedium,
                color = PicxyColors.TextMuted
            )
        } else {
            if (note.body.isNotBlank()) {
                Text(
                    text = note.body.trim(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = PicxyColors.TextSecondary,
                    maxLines = maxPreviewLines,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (note.checklist.isNotEmpty()) {
                if (note.body.isNotBlank()) Spacer(modifier = Modifier.height(8.dp))
                val doneCount = note.checklist.count { it.checked }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TablerIcon(R.drawable.ic_tabler_checks, tint = PicxyColors.TextSecondary, size = 14.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$doneCount / ${note.checklist.size} completed",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = PicxyColors.TextSecondary
                    )
                }
            }

            if (note.tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    note.tags.take(3).forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(PicxyColors.SurfaceElevated)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text("#$tag", style = MaterialTheme.typography.labelSmall, color = PicxyColors.TextSecondary)
                        }
                    }
                }
            }
        }

        if (isTrash) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(PicxyColors.PureWhite)
                        .clickable { onRestore() }
                        .padding(vertical = 7.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TablerIcon(R.drawable.ic_tabler_restore, tint = PicxyColors.PureBlack, size = 13.dp)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Restore", style = MaterialTheme.typography.labelSmall, color = PicxyColors.PureBlack)
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(PicxyColors.SurfaceElevated)
                        .border(1.dp, PicxyColors.Hairline, CircleShape)
                        .clickable { onDeleteForever() }
                        .padding(vertical = 7.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TablerIcon(R.drawable.ic_tabler_trash, tint = PicxyColors.PureWhite, size = 13.dp)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Delete", style = MaterialTheme.typography.labelSmall, color = PicxyColors.PureWhite)
                }
            }
        }
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) PicxyColors.PureWhite else PicxyColors.SurfaceDark)
            .border(1.dp, if (selected) PicxyColors.PureWhite else PicxyColors.Hairline, CircleShape)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) PicxyColors.PureBlack else PicxyColors.TextSecondary
        )
    }
}
