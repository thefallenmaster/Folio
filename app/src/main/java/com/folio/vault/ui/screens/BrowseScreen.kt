package com.folio.vault.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.folio.vault.data.local.SortDirection
import com.folio.vault.data.local.SortField
import com.folio.vault.data.local.VaultItemEntity
import com.folio.vault.data.local.ViewMode
import com.folio.vault.ui.components.BreadcrumbBar
import com.folio.vault.ui.components.FolioSearchBar
import com.folio.vault.ui.components.FolioTopBar
import com.folio.vault.ui.components.FolderColorSheet
import com.folio.vault.ui.components.FolderPickerSheet
import com.folio.vault.ui.components.FrostedSurface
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
import com.folio.vault.ui.viewmodel.BrowseViewModel
import com.folio.vault.ui.viewmodel.VaultSharedViewModel
import kotlinx.coroutines.launch

@Composable
fun BrowseScreen(
    viewModel: BrowseViewModel,
    sharedViewModel: VaultSharedViewModel,
    onOpenFolder: (String) -> Unit,
    onNavigateBack: () -> Unit,
    onBreadcrumbRoot: () -> Unit,
    onBreadcrumbFolder: (String) -> Unit,
    onOpenPreview: (String) -> Unit,
    onOpenTrash: () -> Unit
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

    val title = state.currentFolder?.name ?: "Folio"
    val backLabel = if (state.folderId != null) {
        state.breadcrumbs.dropLast(1).lastOrNull()?.name ?: "Folio"
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            FolioTopBar(
                inlineTitle = if (state.isSelectionMode) {
                    "${state.selectedIds.size} Selected"
                } else {
                    title
                },
                showInlineTitle = true,
                backLabel = if (!state.isSelectionMode) backLabel else null,
                onBackClick = if (!state.isSelectionMode && state.folderId != null) onNavigateBack else null,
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
                                trashCount = state.trashCount,
                                onDismiss = { showTopMenu = false },
                                onSetViewMode = { viewModel.setViewMode(it) },
                                onSetSort = { f, d -> viewModel.setSort(f, d) },
                                onOpenTrash = onOpenTrash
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
                label = "browseViewModeSwitch",
                modifier = Modifier.weight(1f)
            ) { mode ->
                when (mode) {
                    ViewMode.GRID -> {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(
                                start = 14.dp,
                                end = 14.dp,
                                top = 8.dp,
                                bottom = 112.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item(span = { GridItemSpan(3) }) {
                                BrowseHeaderBlock(
                                    breadcrumbs = state.breadcrumbs,
                                    showBreadcrumbs = state.folderId != null,
                                    searchQuery = state.searchQuery,
                                    searchAllVault = state.searchAllVault,
                                    onSearchQueryChange = viewModel::onSearchQueryChange,
                                    onToggleSearchScope = viewModel::onToggleSearchScope,
                                    onBreadcrumbRoot = onBreadcrumbRoot,
                                    onBreadcrumbFolder = { onBreadcrumbFolder(it.id) }
                                )
                            }

                            if (state.items.isEmpty()) {
                                item(span = { GridItemSpan(3) }) {
                                    EmptyVaultState(isSearch = state.searchQuery.isNotBlank())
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
                                        onLongClick = {
                                            if (!state.isSelectionMode) activeMenuId = item.id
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
                                                    scope.launch {
                                                        infoPath = viewModel.getVirtualPath(item)
                                                    }
                                                },
                                                onShare = if (!item.isFolder) {
                                                    {
                                                        activeMenuId = null
                                                        scope.launch {
                                                            val uri = sharedViewModel.prepareShareUri(item)
                                                            if (uri != null) {
                                                                ShareHelper.shareExternally(context, uri, item)
                                                            } else {
                                                                sharedViewModel.postNotice("Unable to share missing file.")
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
                            modifier = Modifier
                                .fillMaxSize()
                                .animateContentSize(FolioMotion.standardSpring())
                        ) {
                            item(key = "header") {
                                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    BrowseHeaderBlock(
                                        breadcrumbs = state.breadcrumbs,
                                        showBreadcrumbs = state.folderId != null,
                                        searchQuery = state.searchQuery,
                                        searchAllVault = state.searchAllVault,
                                        onSearchQueryChange = viewModel::onSearchQueryChange,
                                        onToggleSearchScope = viewModel::onToggleSearchScope,
                                        onBreadcrumbRoot = onBreadcrumbRoot,
                                        onBreadcrumbFolder = { onBreadcrumbFolder(it.id) }
                                    )
                                }
                            }

                            if (state.items.isEmpty()) {
                                item(key = "empty") {
                                    EmptyVaultState(isSearch = state.searchQuery.isNotBlank())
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
                                            onLongClick = {
                                                if (!state.isSelectionMode) activeMenuId = item.id
                                            },
                                            onSwipeFavourite = {
                                                viewModel.toggleFavourite(listOf(item.id))
                                            },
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
                                                        scope.launch {
                                                            infoPath = viewModel.getVirtualPath(item)
                                                        }
                                                    },
                                                    onShare = if (!item.isFolder) {
                                                        {
                                                            activeMenuId = null
                                                            scope.launch {
                                                                val uri = sharedViewModel.prepareShareUri(item)
                                                                if (uri != null) {
                                                                    ShareHelper.shareExternally(context, uri, item)
                                                                } else {
                                                                    sharedViewModel.postNotice("Unable to share missing file.")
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
                    viewModel.toggleFavourite(state.selectedIds.toList(), makeFavourite = true)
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
                viewModel.renameItem(item.id, newName) { result ->
                    result.onSuccess {
                        renamingItem = null
                        renameError = null
                    }.onFailure { err ->
                        renameError = err.message ?: "Unable to rename."
                    }
                }
            }
        )
    }

    colorEditingFolder?.let { folder ->
        FolderColorSheet(
            folder = folder,
            onDismiss = { colorEditingFolder = null },
            onSelectColor = { newColor ->
                viewModel.updateFolderColor(folder.id, newColor)
            }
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
            initialParentId = state.folderId,
            onDismiss = { moveIds = null },
            onConfirm = { targetId ->
                viewModel.moveItems(ids, targetId) { result ->
                    moveIds = null
                    result.onFailure {
                        sharedViewModel.postNotice(it.message ?: "Unable to move items.")
                    }.onSuccess {
                        sharedViewModel.postNotice("Moved successfully.")
                    }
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
            initialParentId = state.folderId,
            onDismiss = { copyIds = null },
            onConfirm = { targetId ->
                viewModel.copyItems(ids, targetId) { result ->
                    copyIds = null
                    result.onFailure {
                        sharedViewModel.postNotice(it.message ?: "Unable to copy items.")
                    }.onSuccess {
                        sharedViewModel.postNotice("Copied successfully.")
                    }
                }
            }
        )
    }
}

@Composable
private fun BrowseHeaderBlock(
    breadcrumbs: List<VaultItemEntity>,
    showBreadcrumbs: Boolean,
    searchQuery: String,
    searchAllVault: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onToggleSearchScope: (Boolean) -> Unit,
    onBreadcrumbRoot: () -> Unit,
    onBreadcrumbFolder: (VaultItemEntity) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (showBreadcrumbs && breadcrumbs.isNotEmpty()) {
            BreadcrumbBar(
                breadcrumbs = breadcrumbs,
                onRootClick = onBreadcrumbRoot,
                onCrumbClick = onBreadcrumbFolder,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        FolioSearchBar(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = "Search vault",
            searchAllVault = searchAllVault,
            onToggleScope = onToggleSearchScope
        )
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
fun EmptyVaultState(
    isSearch: Boolean,
    title: String = if (isSearch) "No Results" else "Folder is Empty",
    subtitle: String = if (isSearch) {
        "Try a different filename or switch search scope."
    } else {
        "Tap + below to import files, create a folder, or write a quick note."
    }
) {
    val colors = FolioTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.FolderOpen,
            contentDescription = null,
            tint = colors.tertiaryLabel,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = FolioType.inlineHeader,
            color = colors.primaryLabel,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = FolioType.rowSubtitle,
            color = colors.secondaryLabel,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun SortAndViewMenu(
    expanded: Boolean,
    viewMode: ViewMode,
    sortField: SortField,
    sortDirection: SortDirection,
    trashCount: Int? = null,
    onDismiss: () -> Unit,
    onSetViewMode: (ViewMode) -> Unit,
    onSetSort: (SortField, SortDirection) -> Unit,
    onOpenTrash: (() -> Unit)? = null
) {
    val colors = FolioTheme.colors
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = FolioShapes.contextMenu,
        containerColor = colors.elevatedSurface,
        tonalElevation = 0.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(FolioMotion.hairlineThickness, colors.hairline.copy(alpha = 0.6f))
    ) {
        DropdownMenuItem(
            text = { Text("Icons", style = FolioType.rowTitle, color = colors.primaryLabel) },
            leadingIcon = {
                Icon(Icons.Rounded.GridView, contentDescription = null, tint = colors.primaryLabel)
            },
            trailingIcon = {
                if (viewMode == ViewMode.GRID) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.accent)
                }
            },
            onClick = {
                onSetViewMode(ViewMode.GRID)
                onDismiss()
            }
        )
        DropdownMenuItem(
            text = { Text("List", style = FolioType.rowTitle, color = colors.primaryLabel) },
            leadingIcon = {
                Icon(Icons.AutoMirrored.Rounded.ViewList, contentDescription = null, tint = colors.primaryLabel)
            },
            trailingIcon = {
                if (viewMode == ViewMode.LIST) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.accent)
                }
            },
            onClick = {
                onSetViewMode(ViewMode.LIST)
                onDismiss()
            }
        )
        HorizontalDivider(thickness = FolioMotion.hairlineThickness, color = colors.hairline.copy(alpha = 0.5f))

        SortField.entries.forEach { field ->
            val selected = field == sortField
            DropdownMenuItem(
                text = { Text(field.label, style = FolioType.rowTitle, color = colors.primaryLabel) },
                trailingIcon = {
                    if (selected) {
                        Icon(
                            imageVector = if (sortDirection == SortDirection.ASCENDING) {
                                Icons.Rounded.ArrowUpward
                            } else {
                                Icons.Rounded.ArrowDownward
                            },
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                },
                onClick = {
                    val nextDir = if (selected) {
                        if (sortDirection == SortDirection.ASCENDING) {
                            SortDirection.DESCENDING
                        } else {
                            SortDirection.ASCENDING
                        }
                    } else {
                        SortDirection.ASCENDING
                    }
                    onSetSort(field, nextDir)
                    onDismiss()
                }
            )
        }

        if (onOpenTrash != null) {
            HorizontalDivider(thickness = FolioMotion.hairlineThickness, color = colors.hairline.copy(alpha = 0.5f))
            DropdownMenuItem(
                text = {
                    val suffix = if (trashCount != null && trashCount > 0) " ($trashCount)" else ""
                    Text("Recently Deleted$suffix", style = FolioType.rowTitle, color = colors.primaryLabel)
                },
                leadingIcon = {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.destructive)
                },
                onClick = {
                    onDismiss()
                    onOpenTrash()
                }
            )
        }
    }
}

@Composable
fun SelectionActionBar(
    enabled: Boolean,
    onFavourite: () -> Unit,
    onMove: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FolioTheme.colors
    FrostedSurface(
        modifier = modifier.fillMaxWidth(),
        showTopHairline = true
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(64.dp)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SelectionActionButton(
                label = "Favourite",
                icon = Icons.Rounded.Star,
                tint = if (enabled) colors.warning else colors.tertiaryLabel,
                enabled = enabled,
                onClick = onFavourite
            )
            SelectionActionButton(
                label = "Move",
                icon = Icons.AutoMirrored.Rounded.DriveFileMove,
                tint = if (enabled) colors.accent else colors.tertiaryLabel,
                enabled = enabled,
                onClick = onMove
            )
            SelectionActionButton(
                label = "Copy",
                icon = Icons.Rounded.ContentCopy,
                tint = if (enabled) colors.accent else colors.tertiaryLabel,
                enabled = enabled,
                onClick = onCopy
            )
            SelectionActionButton(
                label = "Delete",
                icon = Icons.Rounded.DeleteOutline,
                tint = if (enabled) colors.destructive else colors.tertiaryLabel,
                enabled = enabled,
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun SelectionActionButton(
    label: String,
    icon: ImageVector,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(FolioShapes.groupedCard)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = label, style = FolioType.caption, color = tint)
    }
}
