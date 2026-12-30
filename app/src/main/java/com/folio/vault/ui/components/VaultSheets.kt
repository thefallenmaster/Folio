package com.folio.vault.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.folio.vault.data.local.FolderColor
import com.folio.vault.data.local.VaultItemEntity
import com.folio.vault.data.repository.ImportProgress
import com.folio.vault.ui.theme.FolioMotion
import com.folio.vault.ui.theme.FolioShapes
import com.folio.vault.ui.theme.FolioTheme
import com.folio.vault.ui.theme.FolioType
import com.folio.vault.ui.util.Formatters
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddActionSheet(
    currentFolderName: String,
    onDismiss: () -> Unit,
    onUploadFiles: () -> Unit,
    onNewFolder: () -> Unit,
    onQuickNote: () -> Unit
) {
    val colors = FolioTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = FolioShapes.sheet,
        containerColor = colors.elevatedSurface,
        dragHandle = { SheetGrabHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Add to $currentFolderName",
                style = FolioType.inlineHeader.copy(fontWeight = FontWeight.Bold),
                color = colors.primaryLabel
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "All items stay encrypted-sandboxed inside Folio",
                style = FolioType.rowSubtitle,
                color = colors.secondaryLabel
            )

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(FolioShapes.groupedCard)
                    .background(colors.surface)
                    .border(FolioMotion.hairlineThickness, colors.hairline.copy(alpha = 0.45f), FolioShapes.groupedCard)
            ) {
                AddActionRow(
                    icon = Icons.Rounded.UploadFile,
                    iconTint = colors.accent,
                    title = "Upload Files",
                    subtitle = "Import photos, PDFs, or documents from device",
                    onClick = {
                        onDismiss()
                        onUploadFiles()
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 60.dp),
                    thickness = FolioMotion.hairlineThickness,
                    color = colors.hairline.copy(alpha = 0.5f)
                )
                AddActionRow(
                    icon = Icons.Rounded.CreateNewFolder,
                    iconTint = colors.warning,
                    title = "New Folder",
                    subtitle = "Create a nested folder with optional colour tag",
                    onClick = {
                        onDismiss()
                        onNewFolder()
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 60.dp),
                    thickness = FolioMotion.hairlineThickness,
                    color = colors.hairline.copy(alpha = 0.5f)
                )
                AddActionRow(
                    icon = Icons.Rounded.EditNote,
                    iconTint = colors.success,
                    title = "Quick Note",
                    subtitle = "Write and save a private .txt note here",
                    onClick = {
                        onDismiss()
                        onQuickNote()
                    }
                )
            }
        }
    }
}

@Composable
private fun AddActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = FolioTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = FolioType.rowTitle.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primaryLabel
            )
            Text(
                text = subtitle,
                style = FolioType.rowSubtitle,
                color = colors.secondaryLabel
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.tertiaryLabel,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun SheetGrabHandle() {
    Box(
        modifier = Modifier
            .padding(vertical = 10.dp)
            .width(38.dp)
            .height(4.dp)
            .clip(FolioShapes.chip)
            .background(FolioTheme.colors.tertiaryLabel.copy(alpha = 0.6f))
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewFolderSheet(
    existingNames: List<String>,
    onDismiss: () -> Unit,
    onCreate: (name: String, color: FolderColor) -> Unit
) {
    val colors = FolioTheme.colors
    var name by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(FolderColor.BLUE) }

    val trimmed = name.trim()
    val illegalError = remember(name) {
        when {
            name.isEmpty() -> null
            trimmed.isEmpty() -> "Folder name cannot be blank."
            trimmed == "." || trimmed == ".." -> "Name cannot be '.' or '..'."
            trimmed.any { it == '/' || it == '\\' || it == '\u0000' } ->
                "Cannot contain '/', '\\', or control characters."
            else -> null
        }
    }
    val hasDuplicate = remember(trimmed, existingNames) {
        trimmed.isNotEmpty() && existingNames.any { it.equals(trimmed, ignoreCase = true) }
    }
    val suggestedName = remember(trimmed, existingNames, hasDuplicate) {
        if (!hasDuplicate) null
        else {
            var idx = 2
            while (existingNames.any { it.equals("$trimmed $idx", ignoreCase = true) }) idx++
            "$trimmed $idx"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = FolioShapes.sheet,
        containerColor = colors.elevatedSurface,
        dragHandle = { SheetGrabHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "New Folder",
                style = FolioType.inlineHeader.copy(fontWeight = FontWeight.Bold),
                color = colors.primaryLabel
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text("Folder Name") },
                isError = illegalError != null || hasDuplicate,
                colors = folioTextFieldColors(),
                shape = FolioShapes.groupedCard,
                modifier = Modifier.fillMaxWidth()
            )

            if (illegalError != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = illegalError,
                    style = FolioType.rowSubtitle,
                    color = colors.destructive
                )
            } else if (hasDuplicate && suggestedName != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Already exists.",
                        style = FolioType.rowSubtitle,
                        color = colors.destructive
                    )
                    Text(
                        text = "Use \"$suggestedName\"",
                        style = FolioType.rowSubtitle.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accent,
                        modifier = Modifier
                            .clip(FolioShapes.chip)
                            .background(colors.accentMuted)
                            .clickable { name = suggestedName }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Colour Tag",
                style = FolioType.rowSubtitle.copy(fontWeight = FontWeight.Medium),
                color = colors.secondaryLabel
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FolderColor.entries.forEach { tag ->
                    FolderColorDot(
                        colorTag = tag,
                        selected = selectedColor == tag,
                        onClick = { selectedColor = tag }
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel", color = colors.secondaryLabel)
                }
                Button(
                    onClick = { onCreate(trimmed, selectedColor) },
                    enabled = trimmed.isNotEmpty() && illegalError == null && !hasDuplicate,
                    shape = FolioShapes.groupedCard,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Create", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun FolderColorDot(
    colorTag: FolderColor,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = FolioTheme.colors
    val dotColor = colors.folderColor(colorTag)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(dotColor)
                .border(
                    width = if (selected) 2.5.dp else 0.dp,
                    color = if (selected) colors.primaryLabel else Color.Transparent,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = colorTag.displayName,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = colorTag.displayName,
            style = FolioType.caption,
            color = if (selected) colors.primaryLabel else colors.secondaryLabel
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickNoteSheet(
    onDismiss: () -> Unit,
    onSave: (title: String, content: String) -> Unit
) {
    val colors = FolioTheme.colors
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    val trimmedTitle = title.trim()
    val hasIllegalChars = trimmedTitle.any { it == '/' || it == '\\' || it == '\u0000' } ||
        trimmedTitle == "." || trimmedTitle == ".."

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = FolioShapes.sheet,
        containerColor = colors.elevatedSurface,
        dragHandle = { SheetGrabHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Quick Note",
                style = FolioType.inlineHeader.copy(fontWeight = FontWeight.Bold),
                color = colors.primaryLabel
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                label = { Text("Filename (e.g. Meeting Notes)") },
                isError = hasIllegalChars,
                colors = folioTextFieldColors(),
                shape = FolioShapes.groupedCard,
                modifier = Modifier.fillMaxWidth()
            )
            if (hasIllegalChars) {
                Text(
                    text = "Filename contains unsupported characters.",
                    style = FolioType.rowSubtitle,
                    color = colors.destructive,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("Note Content") },
                minLines = 5,
                maxLines = 10,
                colors = folioTextFieldColors(),
                shape = FolioShapes.groupedCard,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Cancel", color = colors.secondaryLabel)
                }
                Button(
                    onClick = { onSave(title.ifBlank { "Quick Note" }, body) },
                    enabled = !hasIllegalChars,
                    shape = FolioShapes.groupedCard,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save .txt", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun RenameItemDialog(
    item: VaultItemEntity,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val colors = FolioTheme.colors
    var text by remember(item.id) { mutableStateOf(item.name) }
    val trimmed = text.trim()
    val localError = when {
        trimmed.isEmpty() -> "Name cannot be empty."
        trimmed == "." || trimmed == ".." -> "Name cannot be '.' or '..'."
        trimmed.any { it == '/' || it == '\\' || it == '\u0000' } -> "Invalid characters."
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedSurface,
        title = {
            Text(
                text = if (item.isFolder) "Rename Folder" else "Rename File",
                style = FolioType.inlineHeader,
                color = colors.primaryLabel
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    colors = folioTextFieldColors(),
                    shape = FolioShapes.groupedCard,
                    isError = localError != null || errorMessage != null,
                    modifier = Modifier.fillMaxWidth()
                )
                val msg = localError ?: errorMessage
                if (msg != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = msg,
                        style = FolioType.rowSubtitle,
                        color = colors.destructive
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(trimmed) },
                enabled = localError == null
            ) {
                Text("Save", color = if (localError == null) colors.accent else colors.tertiaryLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.secondaryLabel)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderColorSheet(
    folder: VaultItemEntity,
    onDismiss: () -> Unit,
    onSelectColor: (FolderColor) -> Unit
) {
    val colors = FolioTheme.colors
    val current = FolderColor.fromStorage(folder.colorTag) ?: FolderColor.BLUE
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = FolioShapes.sheet,
        containerColor = colors.elevatedSurface,
        dragHandle = { SheetGrabHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Tag Colour for \"${folder.name}\"",
                style = FolioType.inlineHeader.copy(fontWeight = FontWeight.Bold),
                color = colors.primaryLabel
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FolderColor.entries.forEach { tag ->
                    FolderColorDot(
                        colorTag = tag,
                        selected = tag == current,
                        onClick = {
                            onSelectColor(tag)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GetInfoSheet(
    item: VaultItemEntity,
    virtualPath: String,
    loadThumbnail: suspend (VaultItemEntity) -> File?,
    onDismiss: () -> Unit
) {
    val colors = FolioTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = FolioShapes.sheet,
        containerColor = colors.elevatedSurface,
        dragHandle = { SheetGrabHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            VaultItemThumbnail(
                item = item,
                loadThumbnail = loadThumbnail,
                size = 68.dp,
                cornerRadius = 16.dp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = item.name,
                style = FolioType.inlineHeader.copy(fontWeight = FontWeight.Bold),
                color = colors.primaryLabel,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = Formatters.describeFileKind(item),
                style = FolioType.rowSubtitle,
                color = colors.secondaryLabel
            )

            Spacer(modifier = Modifier.height(18.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(FolioShapes.groupedCard)
                    .background(colors.surface)
                    .border(FolioMotion.hairlineThickness, colors.hairline.copy(alpha = 0.45f), FolioShapes.groupedCard)
            ) {
                InfoRow("Size", if (item.isFolder) "Folder" else Formatters.formatBytes(item.sizeBytes))
                InfoDivider()
                InfoRow("Location", virtualPath)
                InfoDivider()
                InfoRow("Created", Formatters.formatFullDateTime(item.createdAt))
                InfoDivider()
                InfoRow("Modified", Formatters.formatFullDateTime(item.updatedAt))
                InfoDivider()
                InfoRow("Favourite", if (item.isFavourite) "Yes" else "No")
                InfoDivider()
                InfoRow("Visibility", "Private App Sandbox Only")
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val colors = FolioTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = FolioType.rowSubtitle,
            color = colors.secondaryLabel
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = value,
            style = FolioType.rowSubtitle.copy(fontWeight = FontWeight.Medium),
            color = colors.primaryLabel,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun InfoDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 16.dp),
        thickness = FolioMotion.hairlineThickness,
        color = FolioTheme.colors.hairline.copy(alpha = 0.5f)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderPickerSheet(
    title: String,
    confirmLabel: String,
    allActiveFolders: List<VaultItemEntity>,
    blockedFolderIds: Set<String>,
    initialParentId: String?,
    onDismiss: () -> Unit,
    onConfirm: (targetParentId: String?) -> Unit
) {
    val colors = FolioTheme.colors
    var browsingParentId by remember { mutableStateOf(initialParentId) }

    // Compute blocked subtree so circular moves are visually disabled in picker
    val effectivelyBlocked = remember(allActiveFolders, blockedFolderIds) {
        val result = blockedFolderIds.toMutableSet()
        var added = true
        while (added) {
            added = false
            allActiveFolders.forEach { folder ->
                if (folder.parentId in result && result.add(folder.id)) {
                    added = true
                }
            }
        }
        result
    }

    val currentFolder = allActiveFolders.firstOrNull { it.id == browsingParentId }
    val childFolders = remember(allActiveFolders, browsingParentId) {
        allActiveFolders
            .filter { it.parentId == browsingParentId }
            .sortedBy { it.name.lowercase() }
    }
    val canConfirmCurrent = browsingParentId == null || browsingParentId !in effectivelyBlocked

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = FolioShapes.sheet,
        containerColor = colors.elevatedSurface,
        dragHandle = { SheetGrabHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (browsingParentId != null) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Up",
                            tint = colors.accent,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { browsingParentId = currentFolder?.parentId }
                                .padding(4.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Column {
                        Text(
                            text = title,
                            style = FolioType.inlineHeader.copy(fontWeight = FontWeight.Bold),
                            color = colors.primaryLabel
                        )
                        Text(
                            text = currentFolder?.name ?: "Folio Vault (Root)",
                            style = FolioType.rowSubtitle,
                            color = colors.secondaryLabel
                        )
                    }
                }

                Button(
                    onClick = { onConfirm(browsingParentId) },
                    enabled = canConfirmCurrent,
                    shape = FolioShapes.chip,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                ) {
                    Text(confirmLabel, color = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp, max = 340.dp)
                    .clip(FolioShapes.groupedCard)
                    .background(colors.surface)
                    .border(FolioMotion.hairlineThickness, colors.hairline.copy(alpha = 0.45f), FolioShapes.groupedCard)
            ) {
                if (childFolders.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No subfolders here",
                            style = FolioType.rowSubtitle,
                            color = colors.secondaryLabel
                        )
                    }
                } else {
                    LazyColumn {
                        items(childFolders, key = { it.id }) { folder ->
                            val isBlocked = folder.id in effectivelyBlocked
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isBlocked) { browsingParentId = folder.id }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = if (isBlocked) colors.tertiaryLabel else colors.folderColor(
                                        FolderColor.fromStorage(folder.colorTag)
                                    ),
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folder.name,
                                        style = FolioType.rowTitle,
                                        color = if (isBlocked) colors.tertiaryLabel else colors.primaryLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isBlocked) {
                                        Text(
                                            text = "Cannot move into itself or subfolder",
                                            style = FolioType.caption,
                                            color = colors.destructive
                                        )
                                    }
                                }
                                if (!isBlocked) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = colors.tertiaryLabel
                                    )
                                }
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 54.dp),
                                thickness = FolioMotion.hairlineThickness,
                                color = colors.hairline.copy(alpha = 0.45f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ImportProgressDialog(
    progress: ImportProgress,
    onCancel: () -> Unit
) {
    val colors = FolioTheme.colors
    val fraction = progress.currentFileTotalBytes?.takeIf { it > 0L }?.let { total ->
        (progress.currentFileBytesCopied.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }

    AlertDialog(
        onDismissRequest = {},
        containerColor = colors.elevatedSurface,
        title = {
            Text(
                text = "Importing to Vault (${progress.completedCount + 1} of ${progress.totalCount})",
                style = FolioType.inlineHeader,
                color = colors.primaryLabel
            )
        },
        text = {
            Column {
                Text(
                    text = progress.currentFileName,
                    style = FolioType.rowSubtitle,
                    color = colors.secondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (fraction != null) {
                    LinearProgressIndicator(
                        progress = { fraction },
                        color = colors.accent,
                        trackColor = colors.fillSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(FolioShapes.chip)
                    )
                } else {
                    LinearProgressIndicator(
                        color = colors.accent,
                        trackColor = colors.fillSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(FolioShapes.chip)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${Formatters.formatBytes(progress.currentFileBytesCopied)} copied privately",
                    style = FolioType.caption,
                    color = colors.secondaryLabel
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onCancel) {
                Text("Cancel", color = colors.destructive)
            }
        }
    )
}

@Composable
fun folioTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = FolioTheme.colors.accent,
    unfocusedBorderColor = FolioTheme.colors.hairline,
    focusedLabelColor = FolioTheme.colors.accent,
    unfocusedLabelColor = FolioTheme.colors.secondaryLabel,
    focusedTextColor = FolioTheme.colors.primaryLabel,
    unfocusedTextColor = FolioTheme.colors.primaryLabel,
    cursorColor = FolioTheme.colors.accent
)
