package com.folio.vault.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.folio.vault.data.local.FileCategory
import com.folio.vault.data.local.FolderColor
import com.folio.vault.data.local.VaultItemEntity
import com.folio.vault.data.local.fileCategory
import com.folio.vault.ui.theme.FolioMotion
import com.folio.vault.ui.theme.FolioShapes
import com.folio.vault.ui.theme.FolioTheme
import com.folio.vault.ui.theme.FolioType
import com.folio.vault.ui.theme.TintedPressIndication
import com.folio.vault.ui.util.Formatters
import java.io.File

@Composable
fun VaultItemThumbnail(
    item: VaultItemEntity,
    loadThumbnail: suspend (VaultItemEntity) -> File?,
    size: Dp,
    cornerRadius: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    val colors = FolioTheme.colors
    val category = item.fileCategory()
    val thumbFile by produceState<File?>(initialValue = null, key1 = item.id, key2 = item.updatedAt) {
        if (!item.isFolder && category in setOf(FileCategory.IMAGE, FileCategory.PDF, FileCategory.VIDEO)) {
            value = loadThumbnail(item)
        }
    }

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                if (item.isFolder) Color.Transparent
                else colors.fillSecondary.copy(alpha = if (colors.isDark) 0.7f else 0.55f)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (thumbFile != null) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(thumbFile)
                    .crossfade(true)
                    .build(),
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (category == FileCategory.VIDEO) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VideoFile,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        } else {
            val (icon, tint) = iconAndTintForItem(item)
            Icon(
                imageVector = icon,
                contentDescription = item.name,
                tint = tint,
                modifier = Modifier.size(if (item.isFolder) size * 0.86f else size * 0.56f)
            )
        }
    }
}

@Composable
fun iconAndTintForItem(item: VaultItemEntity): Pair<ImageVector, Color> {
    val colors = FolioTheme.colors
    if (item.isFolder) {
        return Icons.Rounded.Folder to colors.folderColor(FolderColor.fromStorage(item.colorTag))
    }
    return when (item.fileCategory()) {
        FileCategory.IMAGE -> Icons.Rounded.Image to colors.accent
        FileCategory.PDF -> Icons.Rounded.PictureAsPdf to colors.destructive
        FileCategory.TEXT -> {
            val ext = item.name.substringAfterLast('.', "").lowercase()
            if (ext in setOf("json", "xml", "kt", "java", "py", "js", "ts", "html", "css", "yaml", "yml", "sh")) {
                Icons.Rounded.Code to Color(0xFF5856D6)
            } else {
                Icons.Rounded.Description to colors.accent
            }
        }
        FileCategory.AUDIO -> Icons.Rounded.AudioFile to Color(0xFFFF2D55)
        FileCategory.VIDEO -> Icons.Rounded.VideoFile to Color(0xFFAF52DE)
        FileCategory.OTHER -> Icons.AutoMirrored.Rounded.InsertDriveFile to colors.secondaryLabel
        FileCategory.FOLDER -> Icons.Rounded.Folder to colors.accent
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VaultGridItem(
    item: VaultItemEntity,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    loadThumbnail: suspend (VaultItemEntity) -> File?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    menuExpanded: Boolean,
    onDismissMenu: () -> Unit,
    menuContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FolioTheme.colors
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = FolioMotion.standardSpring(),
        label = "gridTileScale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) colors.accent else Color.Transparent,
        animationSpec = FolioMotion.standardSpring(),
        label = "gridSelectionBorder"
    )

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(FolioShapes.gridTile)
                .background(if (isSelected) colors.accentMuted else Color.Transparent)
                .border(
                    width = if (isSelected) 1.5.dp else 0.dp,
                    color = borderColor,
                    shape = FolioShapes.gridTile
                )
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = TintedPressIndication(colors.pressHighlight),
                    onClick = onClick,
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                )
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                VaultItemThumbnail(
                    item = item,
                    loadThumbnail = loadThumbnail,
                    size = 76.dp,
                    cornerRadius = 14.dp
                )

                if (item.isFavourite) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(2.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(colors.surface.copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Favourite",
                            tint = colors.warning,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = isSelectionMode,
                    enter = scaleIn(FolioMotion.standardSpring()) + fadeIn(),
                    exit = scaleOut(FolioMotion.standardSpring()) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                ) {
                    SelectionCheckmark(selected = isSelected)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = item.name,
                style = FolioType.gridTitle,
                color = colors.primaryLabel,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = if (item.isFolder) {
                    Formatters.formatCompactDate(item.updatedAt)
                } else {
                    Formatters.formatBytes(item.sizeBytes)
                },
                style = FolioType.caption,
                color = colors.secondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = onDismissMenu,
            shape = FolioShapes.contextMenu,
            containerColor = colors.elevatedSurface,
            tonalElevation = 0.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(FolioMotion.hairlineThickness, colors.hairline.copy(alpha = 0.6f))
        ) {
            menuContent()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun VaultListRow(
    item: VaultItemEntity,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    showDivider: Boolean,
    loadThumbnail: suspend (VaultItemEntity) -> File?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSwipeFavourite: (() -> Unit)? = null,
    onSwipeTrash: (() -> Unit)? = null,
    menuExpanded: Boolean,
    onDismissMenu: () -> Unit,
    menuContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FolioTheme.colors
    val haptics = LocalHapticFeedback.current

    val rowContent: @Composable () -> Unit = {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (isPressed) 0.985f else 1f,
            animationSpec = FolioMotion.standardSpring(),
            label = "rowScale"
        )

        Box(modifier = modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .background(if (isSelected) colors.accentMuted else colors.surface)
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = TintedPressIndication(colors.pressHighlight),
                        onClick = onClick,
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongClick()
                        }
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedVisibility(
                        visible = isSelectionMode,
                        enter = scaleIn(FolioMotion.standardSpring()) + fadeIn(),
                        exit = scaleOut(FolioMotion.standardSpring()) + fadeOut()
                    ) {
                        Row {
                            SelectionCheckmark(selected = isSelected)
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                    }

                    VaultItemThumbnail(
                        item = item,
                        loadThumbnail = loadThumbnail,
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
                        val subtitle = if (item.isFolder) {
                            "Folder • ${Formatters.formatCompactDate(item.updatedAt)}"
                        } else {
                            "${Formatters.formatBytes(item.sizeBytes)} • ${Formatters.formatCompactDate(item.updatedAt)}"
                        }
                        Text(
                            text = subtitle,
                            style = FolioType.rowSubtitle,
                            color = colors.secondaryLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (item.isFavourite) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Favourite",
                            tint = colors.warning,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    if (item.isFolder && !isSelectionMode) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = colors.tertiaryLabel,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (showDivider) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 68.dp),
                        thickness = FolioMotion.hairlineThickness,
                        color = colors.hairline.copy(alpha = 0.55f)
                    )
                }
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = onDismissMenu,
                shape = FolioShapes.contextMenu,
                containerColor = colors.elevatedSurface,
                tonalElevation = 0.dp,
                shadowElevation = 6.dp,
                border = BorderStroke(FolioMotion.hairlineThickness, colors.hairline.copy(alpha = 0.6f))
            ) {
                menuContent()
            }
        }
    }

    if (!isSelectionMode && (onSwipeFavourite != null || onSwipeTrash != null)) {
        val dismissState = rememberSwipeToDismissBoxState()

        LaunchedEffect(dismissState.currentValue) {
            when (dismissState.currentValue) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    if (onSwipeFavourite != null) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSwipeFavourite()
                    }
                    dismissState.reset()
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    if (onSwipeTrash != null) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSwipeTrash()
                    }
                    dismissState.reset()
                }
                SwipeToDismissBoxValue.Settled -> Unit
            }
        }

        SwipeToDismissBox(
            state = dismissState,
            enableDismissFromStartToEnd = onSwipeFavourite != null,
            enableDismissFromEndToStart = onSwipeTrash != null,
            backgroundContent = {
                val direction = dismissState.dismissDirection
                val bgColor = when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> colors.warning
                    SwipeToDismissBoxValue.EndToStart -> colors.destructive
                    SwipeToDismissBoxValue.Settled -> colors.surface
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(bgColor)
                        .padding(horizontal = 20.dp),
                    contentAlignment = if (direction == SwipeToDismissBoxValue.StartToEnd) {
                        Alignment.CenterStart
                    } else {
                        Alignment.CenterEnd
                    }
                ) {
                    if (direction == SwipeToDismissBoxValue.StartToEnd) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Favourite",
                            tint = Color.White
                        )
                    } else if (direction == SwipeToDismissBoxValue.EndToStart) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Move to Trash",
                            tint = Color.White
                        )
                    }
                }
            },
            content = { rowContent() }
        )
    } else {
        rowContent()
    }
}

@Composable
fun SelectionCheckmark(
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = FolioTheme.colors
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (selected) colors.accent else colors.surface.copy(alpha = 0.85f))
            .border(
                width = if (selected) 0.dp else 1.5.dp,
                color = if (selected) Color.Transparent else colors.secondaryLabel,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun VaultItemContextMenuItems(
    item: VaultItemEntity,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onToggleFavourite: () -> Unit,
    onChangeColor: (() -> Unit)?,
    onMove: () -> Unit,
    onCopy: () -> Unit,
    onGetInfo: () -> Unit,
    onShare: (() -> Unit)?,
    onDelete: () -> Unit
) {
    val colors = FolioTheme.colors
    VaultMenuItem(
        label = if (item.isFolder) "Open" else "Preview",
        onClick = onOpen
    )
    VaultMenuItem(
        label = "Rename",
        onClick = onRename
    )
    VaultMenuItem(
        label = if (item.isFavourite) "Remove from Favourites" else "Favourite",
        onClick = onToggleFavourite
    )
    if (item.isFolder && onChangeColor != null) {
        VaultMenuItem(
            label = "Folder Tag Colour",
            onClick = onChangeColor
        )
    }
    VaultMenuItem(
        label = "Move",
        onClick = onMove
    )
    VaultMenuItem(
        label = "Copy",
        onClick = onCopy
    )
    VaultMenuItem(
        label = "Get Info",
        onClick = onGetInfo
    )
    if (!item.isFolder && onShare != null) {
        VaultMenuItem(
            label = "Share / Open With",
            onClick = onShare
        )
    }
    HorizontalDivider(
        thickness = FolioMotion.hairlineThickness,
        color = colors.hairline.copy(alpha = 0.5f)
    )
    DropdownMenuItem(
        text = {
            Text(
                text = "Move to Trash",
                style = FolioType.rowTitle.copy(fontWeight = FontWeight.Medium),
                color = colors.destructive
            )
        },
        onClick = onDelete
    )
}

@Composable
private fun VaultMenuItem(
    label: String,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                style = FolioType.rowTitle,
                color = FolioTheme.colors.primaryLabel
            )
        },
        onClick = onClick
    )
}
