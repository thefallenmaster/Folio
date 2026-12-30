package com.folio.vault.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.folio.vault.data.local.VaultItemEntity
import com.folio.vault.ui.theme.FolioMotion
import com.folio.vault.ui.theme.FolioShapes
import com.folio.vault.ui.theme.FolioTheme
import com.folio.vault.ui.theme.FolioType
import com.folio.vault.ui.theme.TintedPressIndication

/**
 * Crisp theme-matched translucent surface for top and bottom bars with exact 0.5dp hairlines.
 * Avoids RenderEffect self-blur edge bleed artifacts around bar boundaries on Android 12+.
 */
@Composable
fun FrostedSurface(
    modifier: Modifier = Modifier,
    shape: Shape = androidx.compose.ui.graphics.RectangleShape,
    showTopHairline: Boolean = false,
    showBottomHairline: Boolean = false,
    borderColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = FolioTheme.colors
    val frostedModifier = modifier
        .clip(shape)
        .background(colors.frostedBackground)
        .let { base ->
            if (borderColor != null) {
                base.border(FolioMotion.hairlineThickness, borderColor, shape)
            } else {
                base
            }
        }

    Box(modifier = frostedModifier) {
        if (showTopHairline) {
            HorizontalDivider(
                modifier = Modifier.align(Alignment.TopCenter),
                thickness = FolioMotion.hairlineThickness,
                color = colors.hairline.copy(alpha = 0.65f)
            )
        }
        if (showBottomHairline) {
            HorizontalDivider(
                modifier = Modifier.align(Alignment.BottomCenter),
                thickness = FolioMotion.hairlineThickness,
                color = colors.hairline.copy(alpha = 0.65f)
            )
        }

        content()
    }
}

@Composable
fun FolioTopBar(
    inlineTitle: String,
    showInlineTitle: Boolean = true,
    backLabel: String? = null,
    onBackClick: (() -> Unit)? = null,
    leadingContent: (@Composable RowScope.() -> Unit)? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = FolioTheme.colors

    FrostedSurface(
        modifier = modifier.fillMaxWidth(),
        showBottomHairline = true
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(52.dp)
                .padding(horizontal = 12.dp)
        ) {
            Row(
                modifier = Modifier.align(Alignment.CenterStart),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBackClick != null) {
                    Row(
                        modifier = Modifier
                            .clip(FolioShapes.chip)
                            .clickable(
                                interactionSource = null,
                                indication = TintedPressIndication(colors.pressHighlight),
                                onClick = onBackClick
                            )
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                            contentDescription = "Back",
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        if (!backLabel.isNullOrBlank()) {
                            Text(
                                text = backLabel,
                                style = FolioType.rowTitle,
                                color = colors.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (leadingContent != null) {
                    leadingContent()
                }
            }

            if (showInlineTitle) {
                Text(
                    text = inlineTitle,
                    style = FolioType.inlineHeader.copy(fontWeight = FontWeight.Bold),
                    color = colors.primaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 92.dp)
                )
            }

            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                trailingContent?.invoke(this)
            }
        }
    }
}

@Composable
fun FolioSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "Search",
    searchAllVault: Boolean? = null,
    onToggleScope: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = FolioTheme.colors
    val focusManager = LocalFocusManager.current

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(FolioShapes.searchPill)
                .background(colors.fillSecondary.copy(alpha = if (colors.isDark) 0.9f else 0.72f))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = colors.secondaryLabel,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = FolioType.rowTitle,
                        color = colors.secondaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = FolioType.rowTitle.copy(color = colors.primaryLabel),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn(FolioMotion.standardSpring()),
                exit = fadeOut(FolioMotion.standardSpring())
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(FolioShapes.chip)
                        .background(colors.secondaryLabel.copy(alpha = 0.25f))
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = colors.primaryLabel,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        if (searchAllVault != null && onToggleScope != null && query.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(FolioShapes.searchPill)
                    .background(colors.fillSecondary.copy(alpha = 0.65f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ScopePill(
                    label = "Current Folder",
                    selected = !searchAllVault,
                    onClick = { onToggleScope(false) },
                    modifier = Modifier.weight(1f)
                )
                ScopePill(
                    label = "All Vault",
                    selected = searchAllVault,
                    onClick = { onToggleScope(true) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ScopePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FolioTheme.colors
    Box(
        modifier = modifier
            .height(28.dp)
            .clip(FolioShapes.searchPill)
            .background(if (selected) colors.surface else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = FolioType.rowSubtitle.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) colors.primaryLabel else colors.secondaryLabel
        )
    }
}

@Composable
fun BreadcrumbBar(
    breadcrumbs: List<VaultItemEntity>,
    onRootClick: () -> Unit,
    onCrumbClick: (VaultItemEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FolioTheme.colors
    val scrollState = rememberScrollState()

    LaunchedEffect(breadcrumbs.size) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Vault",
            style = FolioType.rowSubtitle.copy(fontWeight = FontWeight.Medium),
            color = colors.accent,
            modifier = Modifier
                .clip(FolioShapes.chip)
                .clickable(onClick = onRootClick)
                .padding(horizontal = 6.dp, vertical = 4.dp)
        )
        breadcrumbs.forEachIndexed { index, folder ->
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.tertiaryLabel,
                modifier = Modifier.size(16.dp)
            )
            val isLast = index == breadcrumbs.lastIndex
            Text(
                text = folder.name,
                style = FolioType.rowSubtitle.copy(
                    fontWeight = if (isLast) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (isLast) colors.primaryLabel else colors.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(FolioShapes.chip)
                    .clickable(enabled = !isLast) { onCrumbClick(folder) }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun InsetGroupedCard(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 16.dp,
    content: @Composable () -> Unit
) {
    val colors = FolioTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .clip(FolioShapes.groupedCard)
            .background(colors.surface)
            .border(
                width = FolioMotion.hairlineThickness,
                color = colors.hairline.copy(alpha = if (colors.isDark) 0.55f else 0.45f),
                shape = FolioShapes.groupedCard
            )
    ) {
        content()
    }
}

@Composable
fun FolioSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title.uppercase(),
        style = FolioType.sectionHeader,
        color = FolioTheme.colors.secondaryLabel,
        modifier = modifier.padding(horizontal = 28.dp, vertical = 6.dp)
    )
}
