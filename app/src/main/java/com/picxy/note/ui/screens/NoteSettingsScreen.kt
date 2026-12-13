package com.picxy.note.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.picxy.note.R
import com.picxy.note.data.NoteAnimSpeedOption
import com.picxy.note.data.NoteFontSizeOption
import com.picxy.note.data.NoteLineSpacingOption
import com.picxy.note.data.NoteSettings
import com.picxy.note.data.NoteSortOption
import com.picxy.note.ui.components.PicxyIconButton
import com.picxy.note.ui.components.PicxyToggle
import com.picxy.note.ui.components.TablerIcon
import com.picxy.note.ui.theme.PicxyColors

@Composable
fun NoteSettingsScreen(
    settings: NoteSettings,
    statusMessage: String?,
    onUpdateSettings: (NoteSettings) -> Unit,
    onSetupOrChangePin: () -> Unit,
    onRemovePin: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onEmptyTrash: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PicxyColors.PureBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PicxyIconButton(onClick = onBack, size = 38.dp) { tint ->
                    TablerIcon(R.drawable.ic_tabler_chevron_left, tint = tint, size = 19.dp)
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text("SETTINGS", style = MaterialTheme.typography.labelMedium, color = PicxyColors.TextSecondary)
                    Text("PICXY Note Control", style = MaterialTheme.typography.titleLarge, color = PicxyColors.PureWhite)
                }
            }
            Text("v1.0.0", style = MaterialTheme.typography.labelSmall, color = PicxyColors.TextMuted)
        }

        if (statusMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(PicxyColors.SurfaceElevated)
                    .border(1.dp, PicxyColors.SubtleBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(statusMessage, style = MaterialTheme.typography.bodyMedium, color = PicxyColors.PureWhite)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. TYPOGRAPHY & EDITOR
            item {
                SectionLabel(R.drawable.ic_tabler_file_text, "EDITOR & TYPOGRAPHY")
                Spacer(modifier = Modifier.height(10.dp))
                SettingsCard {
                    OptionChipsRow(
                        iconRes = R.drawable.ic_tabler_file_text,
                        title = "Editor Font Size",
                        options = NoteFontSizeOption.entries.map { it.label },
                        selectedIndex = settings.fontSize.ordinal,
                        onSelect = { onUpdateSettings(settings.copy(fontSize = NoteFontSizeOption.entries[it])) }
                    )
                    DividerLine()
                    OptionChipsRow(
                        iconRes = R.drawable.ic_tabler_adjustments,
                        title = "Line Spacing",
                        options = NoteLineSpacingOption.entries.map { it.label },
                        selectedIndex = settings.lineSpacing.ordinal,
                        onSelect = { onUpdateSettings(settings.copy(lineSpacing = NoteLineSpacingOption.entries[it])) }
                    )
                    DividerLine()
                    val previewOpts = listOf(2, 3, 4, 6)
                    OptionChipsRow(
                        iconRes = R.drawable.ic_tabler_eye,
                        title = "Card Preview Lines",
                        options = previewOpts.map { "$it lines" },
                        selectedIndex = previewOpts.indexOf(settings.previewMaxLines).coerceAtLeast(0),
                        onSelect = { onUpdateSettings(settings.copy(previewMaxLines = previewOpts[it])) }
                    )
                    DividerLine()
                    SwitchRow(
                        iconRes = R.drawable.ic_tabler_checks,
                        title = "Move Checked Items to Bottom",
                        subtitle = "Automatically sink completed tasks in checklists",
                        checked = settings.moveCheckedToBottom,
                        onCheckedChange = { onUpdateSettings(settings.copy(moveCheckedToBottom = it)) }
                    )
                    DividerLine()
                    SwitchRow(
                        iconRes = R.drawable.ic_tabler_hash,
                        title = "Show Word & Reading Stats",
                        subtitle = "Live word count, characters, and reading time",
                        checked = settings.showWordStats,
                        onCheckedChange = { onUpdateSettings(settings.copy(showWordStats = it)) }
                    )
                    DividerLine()
                    SwitchRow(
                        iconRes = R.drawable.ic_tabler_sun,
                        title = "Keep Screen On",
                        subtitle = "Prevent screen dim while reading or writing",
                        checked = settings.keepScreenOn,
                        onCheckedChange = { onUpdateSettings(settings.copy(keepScreenOn = it)) }
                    )
                }
            }

            // 2. LAYOUT, ANIMATIONS & HAPTICS
            item {
                SectionLabel(R.drawable.ic_tabler_sparkles, "LAYOUT, ANIMATIONS & HAPTICS")
                Spacer(modifier = Modifier.height(10.dp))
                SettingsCard {
                    OptionChipsRow(
                        iconRes = R.drawable.ic_tabler_arrows_sort,
                        title = "Default Sort Order",
                        options = NoteSortOption.entries.map { it.label },
                        selectedIndex = settings.sortOption.ordinal,
                        onSelect = { onUpdateSettings(settings.copy(sortOption = NoteSortOption.entries[it])) }
                    )
                    DividerLine()
                    OptionChipsRow(
                        iconRes = R.drawable.ic_tabler_sparkles,
                        title = "Animation Speed",
                        options = NoteAnimSpeedOption.entries.map { it.label },
                        selectedIndex = settings.animSpeed.ordinal,
                        onSelect = { onUpdateSettings(settings.copy(animSpeed = NoteAnimSpeedOption.entries[it])) }
                    )
                    DividerLine()
                    SwitchRow(
                        iconRes = R.drawable.ic_tabler_device_mobile_vibration,
                        title = "Haptic Feedback",
                        subtitle = "Subtle tactile response on buttons & PIN pad",
                        checked = settings.hapticsEnabled,
                        onCheckedChange = { onUpdateSettings(settings.copy(hapticsEnabled = it)) }
                    )
                }
            }

            // 3. SECURITY
            item {
                SectionLabel(R.drawable.ic_tabler_shield_lock, "PRIVACY & NOTE LOCK")
                Spacer(modifier = Modifier.height(10.dp))
                SettingsCard {
                    ActionRow(
                        iconRes = R.drawable.ic_tabler_lock,
                        title = if (settings.hasPin) "Change 4-Digit Passcode" else "Set 4-Digit Passcode",
                        subtitle = if (settings.hasPin) "Active · Protects locked notes" else "Lock private notes with a passcode",
                        onClick = onSetupOrChangePin
                    )
                    if (settings.hasPin) {
                        DividerLine()
                        ActionRow(
                            iconRes = R.drawable.ic_tabler_lock_open,
                            title = "Remove Passcode",
                            subtitle = "Disable passcode lock for notes",
                            onClick = onRemovePin
                        )
                    }
                }
            }

            // 4. DATA & BACKUP
            item {
                SectionLabel(R.drawable.ic_tabler_download, "DATA & BACKUP")
                Spacer(modifier = Modifier.height(10.dp))
                SettingsCard {
                    ActionRow(
                        iconRes = R.drawable.ic_tabler_download,
                        title = "Export Full Backup (.json)",
                        subtitle = "Save all notes, folders, checklists & tags",
                        onClick = onExportBackup
                    )
                    DividerLine()
                    ActionRow(
                        iconRes = R.drawable.ic_tabler_upload,
                        title = "Import / Restore Backup (.json)",
                        subtitle = "Restore notes from a PICXY Note JSON file",
                        onClick = onImportBackup
                    )
                    DividerLine()
                    ActionRow(
                        iconRes = R.drawable.ic_tabler_trash,
                        title = "Empty Trash",
                        subtitle = "Permanently remove trashed notes",
                        onClick = onEmptyTrash
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun SectionLabel(@DrawableRes iconRes: Int, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TablerIcon(iconRes, tint = PicxyColors.TextSecondary, size = 15.dp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.labelMedium, color = PicxyColors.TextSecondary)
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(PicxyColors.SurfaceDark)
            .border(1.dp, PicxyColors.Hairline, RoundedCornerShape(22.dp))
    ) { content() }
}

@Composable
private fun DividerLine() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .height(1.dp)
            .background(PicxyColors.Hairline)
    )
}

@Composable
private fun SwitchRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            TablerIcon(iconRes, tint = PicxyColors.TextSecondary, size = 18.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = PicxyColors.PureWhite)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = PicxyColors.TextSecondary)
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        PicxyToggle(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ActionRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            TablerIcon(iconRes, tint = PicxyColors.TextSecondary, size = 18.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = PicxyColors.PureWhite)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = PicxyColors.TextSecondary)
            }
        }
        TablerIcon(R.drawable.ic_tabler_chevron_right, tint = PicxyColors.TextMuted, size = 18.dp)
    }
}

@Composable
private fun OptionChipsRow(
    @DrawableRes iconRes: Int,
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TablerIcon(iconRes, tint = PicxyColors.TextSecondary, size = 18.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = PicxyColors.PureWhite)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (selected) PicxyColors.PureWhite else PicxyColors.SurfaceElevated)
                        .border(1.dp, if (selected) PicxyColors.PureWhite else PicxyColors.Hairline, CircleShape)
                        .clickable { onSelect(idx) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) PicxyColors.PureBlack else PicxyColors.TextSecondary
                    )
                }
            }
        }
    }
}
