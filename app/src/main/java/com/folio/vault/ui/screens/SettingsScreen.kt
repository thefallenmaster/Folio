package com.folio.vault.ui.screens

import androidx.biometric.BiometricManager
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.folio.vault.data.local.ThemeMode
import com.folio.vault.data.local.ViewMode
import com.folio.vault.ui.components.FolioSectionHeader
import com.folio.vault.ui.components.FolioTopBar
import com.folio.vault.ui.components.InsetGroupedCard
import com.folio.vault.ui.theme.FolioMotion
import com.folio.vault.ui.theme.FolioShapes
import com.folio.vault.ui.theme.FolioTheme
import com.folio.vault.ui.theme.FolioType
import com.folio.vault.ui.util.Formatters
import com.folio.vault.ui.viewmodel.VaultSharedViewModel

@Composable
fun SettingsScreen(
    sharedViewModel: VaultSharedViewModel,
    onOpenTrash: () -> Unit
) {
    val settings by sharedViewModel.appSettings.collectAsStateWithLifecycle()
    val stats by sharedViewModel.storageStats.collectAsStateWithLifecycle()
    val syncStatus by sharedViewModel.syncStatus.collectAsStateWithLifecycle()
    val colors = FolioTheme.colors
    val context = LocalContext.current

    val listState = rememberLazyListState()

    var showDrivePreviewSheet by remember { mutableStateOf(false) }

    val biometricReady = remember(context) {
        val manager = BiometricManager.from(context)
        val result = manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        result == BiometricManager.BIOMETRIC_SUCCESS
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        FolioTopBar(
            inlineTitle = "Settings",
            showInlineTitle = true
        )

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 12.dp, bottom = 112.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. Cloud Sync
            item(key = "cloud_sync") {
                FolioSectionHeader("Cloud Sync")
                InsetGroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDrivePreviewSheet = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(
                            icon = Icons.Rounded.CloudQueue,
                            tint = colors.accent
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Google Drive Sync",
                                    style = FolioType.rowTitle.copy(fontWeight = FontWeight.Medium),
                                    color = colors.primaryLabel
                                )
                                ComingSoonBadge()
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Sync private backups to Google Drive",
                                style = FolioType.rowSubtitle,
                                color = colors.secondaryLabel
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = colors.tertiaryLabel
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            // 2. Appearance
            item(key = "appearance") {
                FolioSectionHeader("Appearance")
                InsetGroupedCard {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(
                            text = "Theme",
                            style = FolioType.rowTitle,
                            color = colors.primaryLabel
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SegmentedOptionBar(
                            options = ThemeMode.entries,
                            selected = settings.themeMode,
                            labelFor = { it.label },
                            onSelect = sharedViewModel::setThemeMode
                        )
                    }
                    SettingsDivider()
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(
                            text = "Default Layout",
                            style = FolioType.rowTitle,
                            color = colors.primaryLabel
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SegmentedOptionBar(
                            options = ViewMode.entries,
                            selected = settings.defaultViewMode,
                            labelFor = { it.label },
                            onSelect = sharedViewModel::setDefaultViewMode
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            // 3. Privacy & Security
            item(key = "privacy") {
                FolioSectionHeader("Privacy & Security")
                InsetGroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(
                            icon = Icons.Rounded.Lock,
                            tint = colors.success
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Private Sandbox Storage",
                                style = FolioType.rowTitle,
                                color = colors.primaryLabel
                            )
                            Text(
                                text = "Hidden from file managers & gallery apps",
                                style = FolioType.rowSubtitle,
                                color = colors.secondaryLabel
                            )
                        }
                        Text(
                            text = Formatters.formatBytes(stats.vaultSizeBytes),
                            style = FolioType.rowSubtitle.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.primaryLabel
                        )
                    }
                    SettingsDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(
                            icon = Icons.Rounded.VisibilityOff,
                            tint = Color(0xFF5856D6)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hide Content in App Switcher",
                                style = FolioType.rowTitle,
                                color = colors.primaryLabel
                            )
                            Text(
                                text = "Blanks Folio previews in Recents (FLAG_SECURE)",
                                style = FolioType.rowSubtitle,
                                color = colors.secondaryLabel
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = settings.hideInAppSwitcher,
                            onCheckedChange = sharedViewModel::setHideInAppSwitcher,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = colors.accent
                            )
                        )
                    }
                    SettingsDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(
                            icon = Icons.Rounded.Fingerprint,
                            tint = colors.accent
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "App Lock (Biometric / PIN)",
                                style = FolioType.rowTitle,
                                color = if (biometricReady) colors.primaryLabel else colors.secondaryLabel
                            )
                            Text(
                                text = if (biometricReady) {
                                    "Require authentication when opening Folio"
                                } else {
                                    "Set a screen lock or biometric in Android Settings to enable"
                                },
                                style = FolioType.rowSubtitle,
                                color = colors.secondaryLabel
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = settings.appLockEnabled && biometricReady,
                            onCheckedChange = { sharedViewModel.setAppLockEnabled(it) },
                            enabled = biometricReady,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = colors.accent
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            // 4. Storage
            item(key = "storage") {
                FolioSectionHeader("Storage")
                InsetGroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenTrash)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(
                            icon = Icons.Rounded.DeleteOutline,
                            tint = colors.destructive
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Recently Deleted",
                                style = FolioType.rowTitle,
                                color = colors.primaryLabel
                            )
                            Text(
                                text = if (stats.trashCount == 0) {
                                    "Empty"
                                } else {
                                    "${stats.trashCount} items • ${Formatters.formatBytes(stats.trashSizeBytes)}"
                                },
                                style = FolioType.rowSubtitle,
                                color = colors.secondaryLabel
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = colors.tertiaryLabel
                        )
                    }
                    SettingsDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { sharedViewModel.clearThumbnailCache() }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(
                            icon = Icons.Rounded.CleaningServices,
                            tint = colors.warning
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Clear Thumbnail Cache",
                                style = FolioType.rowTitle,
                                color = colors.primaryLabel
                            )
                            Text(
                                text = "Regenerated automatically as needed",
                                style = FolioType.rowSubtitle,
                                color = colors.secondaryLabel
                            )
                        }
                        Text(
                            text = Formatters.formatBytes(stats.thumbnailCacheBytes),
                            style = FolioType.rowSubtitle.copy(fontWeight = FontWeight.Medium),
                            color = colors.accent
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            // 5. About
            item(key = "about") {
                FolioSectionHeader("About")
                InsetGroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF369BFF), Color(0xFF0A6CFF))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = "Folio Icon",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            val appVersion = remember(context) {
                                runCatching {
                                    context.packageManager.getPackageInfo(context.packageName, 0).versionName
                                }.getOrNull() ?: "1.0.0"
                            }
                            Text(
                                text = "Folio",
                                style = FolioType.inlineHeader.copy(fontWeight = FontWeight.Bold),
                                color = colors.primaryLabel
                            )
                            Text(
                                text = "Version $appVersion",
                                style = FolioType.rowSubtitle,
                                color = colors.secondaryLabel
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "100% offline private file vault. No telemetry, no cloud uploads, and zero public storage exposure.",
                                style = FolioType.caption,
                                color = colors.secondaryLabel
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDrivePreviewSheet) {
        GoogleDriveSyncPreviewSheet(
            syncStatus = syncStatus,
            onRunEncryptionTest = { passphrase ->
                sharedViewModel.runEncryptedDriveDryRunTest(passphrase)
            },
            onDismiss = { showDrivePreviewSheet = false }
        )
    }
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    tint: Color
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 60.dp),
        thickness = FolioMotion.hairlineThickness,
        color = FolioTheme.colors.hairline.copy(alpha = 0.5f)
    )
}

@Composable
private fun <T> SegmentedOptionBar(
    options: List<T>,
    selected: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit
) {
    val colors = FolioTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FolioShapes.searchPill)
            .background(colors.fillSecondary.copy(alpha = if (colors.isDark) 0.9f else 0.72f))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (isSelected) colors.surface else Color.Transparent)
                    .then(
                        if (isSelected) {
                            Modifier.border(
                                FolioMotion.hairlineThickness,
                                colors.hairline.copy(alpha = 0.35f),
                                RoundedCornerShape(9.dp)
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clickable { onSelect(option) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelFor(option),
                    style = FolioType.rowSubtitle.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (isSelected) colors.primaryLabel else colors.secondaryLabel
                )
            }
        }
    }
}
