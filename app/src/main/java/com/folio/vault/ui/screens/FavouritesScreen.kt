package com.folio.vault.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.folio.vault.data.local.VaultItemEntity
import com.folio.vault.data.local.ViewMode
import com.folio.vault.ui.components.FolioSearchBar
import com.folio.vault.ui.components.FolioTopBar
import com.folio.vault.ui.components.FolderColorSheet
import com.folio.vault.ui.components.FolderPickerSheet
import com.folio.vault.ui.components.GetInfoSheet
import com.folio.vault.ui.components.RenameItemDialog
import com.folio.vault.ui.components.VaultGridItem
import com.folio.vault.ui.components.VaultItemContextMenuItems
import com.folio.vault.ui.components.VaultListRow
import com.folio.vault.ui.theme.FolioMotion
import com.folio.vault.ui.theme.FolioShapes
import com.folio.vault.ui.theme.FolioTheme
import com.folio.vault.ui.theme.FolioType
import com.folio.vault.ui.util.ShareHelper
import com.folio.vault.ui.viewmodel.FavouritesViewModel
import com.folio.vault.ui.viewmodel.VaultSharedViewModel
import kotlinx.coroutines.launch

@Composable
fun FavouritesScreen(
    viewModel: FavouritesViewModel,
    sharedViewModel: VaultSharedViewModel,
    onOpenFolder: (String) -> Unit,
    onOpenPreview: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FolioTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showTopMenu by remember { mutableStateOf(false) }
    var activeMenuId by remember { mutableStateOf<String?>(null) }
    var renamingItem by remember { mutableStateOf<VaultItemEntity?>(null) }
    var renameError by remember { mutableStateOf<String?>(null) }
    var colorEditingFolder by remember { mutableStateOf<VaultItemEntity?>(null) }
    var infoItem by remember { mutableStateOf<VaultItemEntity?>(null) }
    var infoPath by remember { mutableStateOf("Folio Vault") }
    var moveIds by remember { mutableStateOf<List<String>?>(null) }
    var copyIds by remember { mutableStateOf<List<String>?>(null) }

    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            FolioTopBar(
                inlineTitle = if (state.isSelectionMode) "${state.selectedIds.size} Selected" else "Favourites",
                showInlineTitle = true,
                leadingContent = if (state.isSelectionMode) {
                    {
                        Text(
                            text = "Select All",
                            style = FolioType.rowTitle,
                            color = colors.accent,
                            modifier = Modifier
                                .clip(FolioShapes.chip)
                                .clickable { viewModel.selectAll() }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                } else null,
                trailingContent = {
                    if (state.isSelectionMode) {
                        Text(
                            text = "Done",
                            style = FolioType.rowTitle.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accent,
                            modifier = Modifier
                                .clip(FolioShapes.chip)
                                .clickable { viewModel.exitSelectionMode() }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    } else {
                        if (state.items.isNotEmpty()) {
                            Text(
                                text = "Select",
                                style = FolioType.rowTitle,
                                color = colors.accent,
                                modifier = Modifier
                                    .clip(FolioShapes.chip)
                                    .clickable { viewModel.enterSelectionMode() }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                        Box {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(FolioShapes.chip)
                                    .background(colors.accentMuted)
                                    .clickable { showTopMenu = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = "Options",
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            SortAndViewMenu(
                                expanded = showTopMenu,
                                viewMode = state.viewMode,
                                sortField = state.sortField,
                                sortDirection = state.sortDirection,
                                onDismiss = { showTopMenu = false },
                                onSetViewMode = viewModel::setViewMode,
                                onSetSort = viewModel::setSort
                            )
                        }
                    }
                }
            )

            AnimatedContent(
                targetState = state.viewMode,
                transitionSpec = {
                    fadeIn(FolioMotion.standardSpring()) togetherWith fadeOut(FolioMotion.standardSpring())
                },
                label = "favViewModeSwitch",
                modifier = Modifier.weight(1f)
            ) { mode ->
                when (mode) {
                    ViewMode.GRID -> {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 112.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item(span = { GridItemSpan(3) }) {
                                FavouritesHeaderBlock(
                                    query = state.searchQuery,
                                    onQueryChange = viewModel::onSearchQueryChange
                                )
                            }

                            if (state.items.isEmpty()) {
                                item(span = { GridItemSpan(3) }) {
                                    EmptyFavouritesState(isSearch = state.searchQuery.isNotBlank())
                                }
                            } else {
                                items(state.items, key = { it.id }) { item ->
                                    VaultGridItem(
                                        item = item,
                                        isSelectionMode = state.isSelectionMode,
                                        isSelected = item.id in state.selectedIds,
                                        loadThumbnail = viewModel::loadThumbnail,
                                        onClick = {
                                            if (state.isSelectionMode) {
                                                viewModel.toggleSelect(item.id)
                                            } else if (item.isFolder) {
                                                onOpenFolder(item.id)
                                            } else {
                                                onOpenPreview(item.id)
                                            }
                                        },
                                        onLongClick = { if (!state.isSelectionMode) activeMenuId = item.id },
                                        menuExpanded = activeMenuId == item.id,
                                        onDismissMenu = { activeMenuId = null },
                                        menuContent = {
                                            VaultItemContextMenuItems(
                                                item = item,
                                                onOpen = {
                                                    activeMenuId = null
                                                    if (item.isFolder) onOpenFolder(item.id) else onOpenPreview(item.id)
                                                },
                                                onRename = {
                                                    activeMenuId = null
                                                    renameError = null
                                                    renamingItem = item
                                                },
                                                onToggleFavourite = {
                                                    activeMenuId = null
                                                    viewModel.toggleFavourite(listOf(item.id))
                                                },
                                                onChangeColor = if (item.isFolder) {
                                                    {
                                                        activeMenuId = null
                                                        colorEditingFolder = item
                                                    }
                                                } else null,
                                                onMove = {
                                                    activeMenuId = null
                                                    moveIds = listOf(item.id)
                                                },
                                                onCopy = {
                                                    activeMenuId = null
                                                    copyIds = listOf(item.id)
                                                },
                                                onGetInfo = {
                                                    activeMenuId = null
                                                    infoItem = item
                                                    scope.launch { infoPath = viewModel.getVirtualPath(item) }
                                                },
                                                onShare = if (!item.isFolder) {
                                                    {
                                                        activeMenuId = null
                                                        scope.launch {
                                                            val uri = sharedViewModel.prepareShareUri(item)
                                                            if (uri != null) {
                                                                ShareHelper.shareExternally(context, uri, item)
                                                            }
                                                        }
                                                    }
                                                } else null,
                                                onDelete = {
                                                    activeMenuId = null
                                                    viewModel.moveToTrash(listOf(item.id)) {
                                                        sharedViewModel.postNotice("Moved \"${item.name}\" to Recently Deleted.")
                                                    }
                                                }
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    ViewMode.LIST -> {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(top = 8.dp, bottom = 112.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item(key = "header") {
                                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    FavouritesHeaderBlock(
                                        query = state.searchQuery,
                                        onQueryChange = viewModel::onSearchQueryChange
                                    )
                                }
                            }

                            if (state.items.isEmpty()) {
                                item(key = "empty") {
                                    EmptyFavouritesState(isSearch = state.searchQuery.isNotBlank())
                                }
                            } else {
                                itemsIndexed(state.items, key = { _, it -> it.id }) { index, item ->
                                    val isFirst = index == 0
                                    val isLast = index == state.items.lastIndex
                                    val rowShape = when {
                                        isFirst && isLast -> FolioShapes.groupedCard
                                        isFirst -> RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
                                        isLast -> RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp)
                                        else -> RoundedCornerShape(0.dp)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                            .clip(rowShape)
                                    ) {
                                        VaultListRow(
                                            item = item,
                                            isSelectionMode = state.isSelectionMode,
                                            isSelected = item.id in state.selectedIds,
                                            showDivider = !isLast,
                                            loadThumbnail = viewModel::loadThumbnail,
                                            onClick = {
                                                if (state.isSelectionMode) {
                                                    viewModel.toggleSelect(item.id)
                                                } else if (item.isFolder) {
                                                    onOpenFolder(item.id)
                                                } else {
                                                    onOpenPreview(item.id)
                                                }
                                            },
                                            onLongClick = { if (!state.isSelectionMode) activeMenuId = item.id },
                                            onSwipeFavourite = { viewModel.toggleFavourite(listOf(item.id)) },
                                            onSwipeTrash = {
                                                viewModel.moveToTrash(listOf(item.id)) {
                                                    sharedViewModel.postNotice("Moved \"${item.name}\" to Recently Deleted.")
                                                }
                                            },
                                            menuExpanded = activeMenuId == item.id,
                                            onDismissMenu = { activeMenuId = null },
                                            menuContent = {
                                                VaultItemContextMenuItems(
                                                    item = item,
                                                    onOpen = {
                                                        activeMenuId = null
                                                        if (item.isFolder) onOpenFolder(item.id) else onOpenPreview(item.id)
                                                    },
                                                    onRename = {
                                                        activeMenuId = null
                                                        renameError = null
                                                        renamingItem = item
                                                    },
                                                    onToggleFavourite = {
                                                        activeMenuId = null
                                                        viewModel.toggleFavourite(listOf(item.id))
                                                    },
                                                    onChangeColor = if (item.isFolder) {
                                                        {
                                                            activeMenuId = null
                                                            colorEditingFolder = item
                                                        }
                                                    } else null,
                                                    onMove = {
                                                        activeMenuId = null
                                                        moveIds = listOf(item.id)
                                                    },
                                                    onCopy = {
                                                        activeMenuId = null
                                                        copyIds = listOf(item.id)
                                                    },
                                                    onGetInfo = {
                                                        activeMenuId = null
                                                        infoItem = item
                                                        scope.launch { infoPath = viewModel.getVirtualPath(item) }
                                                    },
                                                    onShare = if (!item.isFolder) {
                                                        {
                                                            activeMenuId = null
                                                            scope.launch {
                                                                val uri = sharedViewModel.prepareShareUri(item)
                                                                if (uri != null) {
                                                                    ShareHelper.shareExternally(context, uri, item)
                                                                }
                                                            }
                                                        }
                                                    } else null,
                                                    onDelete = {
                                                        activeMenuId = null
                                                        viewModel.moveToTrash(listOf(item.id)) {
                                                            sharedViewModel.postNotice("Moved \"${item.name}\" to Recently Deleted.")
                                                        }
                                                    }
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.isSelectionMode) {
            SelectionActionBar(
                enabled = state.selectedIds.isNotEmpty(),
                onFavourite = {
                    viewModel.toggleFavourite(state.selectedIds.toList(), makeFavourite = false)
                    viewModel.exitSelectionMode()
                },
                onMove = { moveIds = state.selectedIds.toList() },
                onCopy = { copyIds = state.selectedIds.toList() },
                onDelete = {
                    val count = state.selectedIds.size
                    viewModel.moveToTrash(state.selectedIds.toList()) {
                        sharedViewModel.postNotice("Moved $count items to Recently Deleted.")
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    renamingItem?.let { item ->
        RenameItemDialog(
            item = item,
            errorMessage = renameError,
            onDismiss = { renamingItem = null },
            onConfirm = { newName ->
                viewModel.renameItem(item.id, newName) { res ->
                    res.onSuccess {
                        renamingItem = null
                        renameError = null
                    }.onFailure { renameError = it.message ?: "Unable to rename." }
                }
            }
        )
    }

    colorEditingFolder?.let { folder ->
        FolderColorSheet(
            folder = folder,
            onDismiss = { colorEditingFolder = null },
            onSelectColor = { viewModel.updateFolderColor(folder.id, it) }
        )
    }

    infoItem?.let { item ->
        GetInfoSheet(
            item = item,
            virtualPath = infoPath,
            loadThumbnail = viewModel::loadThumbnail,
            onDismiss = { infoItem = null }
        )
    }

    moveIds?.let { ids ->
        FolderPickerSheet(
            title = "Move ${ids.size} item${if (ids.size == 1) "" else "s"}",
            confirmLabel = "Move Here",
            allActiveFolders = state.allActiveFolders,
            blockedFolderIds = ids.toSet(),
            initialParentId = null,
            onDismiss = { moveIds = null },
            onConfirm = { targetId ->
                viewModel.moveItems(ids, targetId) { res ->
                    moveIds = null
                    res.onFailure { sharedViewModel.postNotice(it.message ?: "Unable to move.") }
                        .onSuccess { sharedViewModel.postNotice("Moved successfully.") }
                }
            }
        )
    }

    copyIds?.let { ids ->
        FolderPickerSheet(
            title = "Copy ${ids.size} item${if (ids.size == 1) "" else "s"}",
            confirmLabel = "Copy Here",
            allActiveFolders = state.allActiveFolders,
            blockedFolderIds = ids.toSet(),
            initialParentId = null,
            onDismiss = { copyIds = null },
            onConfirm = { targetId ->
                viewModel.copyItems(ids, targetId) { res ->
                    copyIds = null
                    res.onFailure { sharedViewModel.postNotice(it.message ?: "Unable to copy.") }
                        .onSuccess { sharedViewModel.postNotice("Copied successfully.") }
                }
            }
        )
    }
}

@Composable
private fun FavouritesHeaderBlock(
    query: String,
    onQueryChange: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(6.dp))
        FolioSearchBar(
            query = query,
            onQueryChange = onQueryChange,
            placeholder = "Search favourites"
        )
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun EmptyFavouritesState(isSearch: Boolean) {
    val colors = FolioTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.StarOutline,
            contentDescription = null,
            tint = colors.tertiaryLabel,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = if (isSearch) "No Matching Favourites" else "No Favourites Yet",
            style = FolioType.inlineHeader,
            color = colors.primaryLabel,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isSearch) {
                "Try a different search query."
            } else {
                "Swipe right on any row or long-press an item to star it for quick access."
            },
            style = FolioType.rowSubtitle,
            color = colors.secondaryLabel,
            textAlign = TextAlign.Center
        )
    }
}
