package com.folio.vault.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.folio.vault.data.local.VaultItemEntity
import com.folio.vault.ui.components.FolioTopBar
import com.folio.vault.ui.components.VaultItemThumbnail
import com.folio.vault.ui.theme.FolioMotion
import com.folio.vault.ui.theme.FolioShapes
import com.folio.vault.ui.theme.FolioTheme
import com.folio.vault.ui.theme.FolioType
import com.folio.vault.ui.util.Formatters
import com.folio.vault.ui.viewmodel.TrashViewModel
import com.folio.vault.ui.viewmodel.VaultSharedViewModel

@Composable
fun TrashScreen(
    viewModel: TrashViewModel,
    sharedViewModel: VaultSharedViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FolioTheme.colors
    val listState = rememberLazyListState()

    var confirmEmpty by remember { mutableStateOf(false) }
    var confirmDeleteItem by remember { mutableStateOf<VaultItemEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .navigationBarsPadding()
    ) {
        FolioTopBar(
            inlineTitle = "Recently Deleted",
            showInlineTitle = true,
            backLabel = "Back",
            onBackClick = onBack,
            trailingContent = {
                if (state.trashRoots.isNotEmpty()) {
                    Text(
                        text = "Empty",
                        style = FolioType.rowTitle.copy(fontWeight = FontWeight.Medium),
                        color = colors.destructive,
                        modifier = Modifier
                            .clip(FolioShapes.chip)
                            .clickable { confirmEmpty = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        )

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "trash_header") {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    val summary = if (state.totalItemCount == 0) {
                        "Items moved to Trash stay private until permanently deleted."
                    } else {
                        "${state.totalItemCount} item${if (state.totalItemCount == 1) "" else "s"} • ${Formatters.formatBytes(state.totalBytes)} in vault"
                    }
                    Text(
                        text = summary,
                        style = FolioType.rowSubtitle,
                        color = colors.secondaryLabel
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            if (state.trashRoots.isEmpty()) {
                item(key = "trash_empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = colors.tertiaryLabel,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No Deleted Items",
                            style = FolioType.inlineHeader,
                            color = colors.primaryLabel
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Deleted files and folders appear here so you can restore or permanently erase them.",
                            style = FolioType.rowSubtitle,
                            color = colors.secondaryLabel,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                itemsIndexed(state.trashRoots, key = { _, it -> it.id }) { index, item ->
                    val isFirst = index == 0
                    val isLast = index == state.trashRoots.lastIndex
                    val shape = when {
                        isFirst && isLast -> FolioShapes.groupedCard
                        isFirst -> RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
                        isLast -> RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp)
                        else -> RoundedCornerShape(0.dp)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(shape)
                            .background(colors.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VaultItemThumbnail(
                                item = item,
                                loadThumbnail = viewModel::loadThumbnail,
                                size = 42.dp,
                                cornerRadius = 10.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = FolioType.rowTitle,
                                    color = colors.primaryLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                val deletedWhen = item.trashedAt?.let { Formatters.formatCompactDate(it) } ?: "Recently"
                                val sizeStr = if (item.isFolder) "Folder" else Formatters.formatBytes(item.sizeBytes)
                                Text(
                                    text = "$sizeStr • Deleted $deletedWhen",
                                    style = FolioType.rowSubtitle,
                                    color = colors.secondaryLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(FolioShapes.chip)
                                        .background(colors.accentMuted)
                                        .clickable {
                                            viewModel.restore(listOf(item.id)) {
                                                sharedViewModel.postNotice("Restored \"${item.name}\".")
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestoreFromTrash,
                                        contentDescription = "Restore",
                                        tint = colors.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(FolioShapes.chip)
                                        .background(colors.destructive.copy(alpha = 0.14f))
                                        .clickable { confirmDeleteItem = item },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteForever,
                                        contentDescription = "Delete Permanently",
                                        tint = colors.destructive,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        if (!isLast) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 68.dp),
                                thickness = FolioMotion.hairlineThickness,
                                color = colors.hairline.copy(alpha = 0.55f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
            containerColor = colors.elevatedSurface,
            title = {
                Text("Empty Recently Deleted?", style = FolioType.inlineHeader, color = colors.primaryLabel)
            },
            text = {
                Text(
                    "All ${state.totalItemCount} items (${Formatters.formatBytes(state.totalBytes)}) will be permanently erased from Folio's private storage. This cannot be undone.",
                    style = FolioType.rowSubtitle,
                    color = colors.secondaryLabel
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmEmpty = false
                        viewModel.emptyTrash {
                            sharedViewModel.refreshStorageStats()
                            sharedViewModel.postNotice("Emptied Recently Deleted.")
                        }
                    }
                ) {
                    Text("Empty Trash", color = colors.destructive, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmEmpty = false }) {
                    Text("Cancel", color = colors.secondaryLabel)
                }
            }
        )
    }

    confirmDeleteItem?.let { item ->
        AlertDialog(
            onDismissRequest = { confirmDeleteItem = null },
            containerColor = colors.elevatedSurface,
            title = {
                Text("Delete Permanently?", style = FolioType.inlineHeader, color = colors.primaryLabel)
            },
            text = {
                Text(
                    "\"${item.name}\" and its private stored bytes will be permanently removed from your device.",
                    style = FolioType.rowSubtitle,
                    color = colors.secondaryLabel
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDeleteItem = null
                        viewModel.deletePermanently(listOf(item.id)) {
                            sharedViewModel.refreshStorageStats()
                            sharedViewModel.postNotice("Permanently deleted \"${item.name}\".")
                        }
                    }
                ) {
                    Text("Delete", color = colors.destructive, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteItem = null }) {
                    Text("Cancel", color = colors.secondaryLabel)
                }
            }
        )
    }
}
