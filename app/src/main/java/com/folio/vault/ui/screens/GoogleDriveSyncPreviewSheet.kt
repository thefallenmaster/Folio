package com.folio.vault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.folio.vault.data.sync.EncryptedUploadTestReport
import com.folio.vault.data.sync.SyncStatus
import com.folio.vault.ui.components.SheetGrabHandle
import com.folio.vault.ui.components.folioTextFieldColors
import com.folio.vault.ui.theme.FolioMotion
import com.folio.vault.ui.theme.FolioShapes
import com.folio.vault.ui.theme.FolioTheme
import com.folio.vault.ui.theme.FolioType
import com.folio.vault.ui.util.Formatters
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoogleDriveSyncPreviewSheet(
    syncStatus: SyncStatus,
    onRunEncryptionTest: suspend (String) -> Result<EncryptedUploadTestReport>,
    onDismiss: () -> Unit
) {
    val colors = FolioTheme.colors
    val scope = rememberCoroutineScope()

    var passphrase by remember { mutableStateOf("") }
    var isTesting by remember { mutableStateOf(false) }
    var testReport by remember { mutableStateOf<EncryptedUploadTestReport?>(null) }
    var testError by remember { mutableStateOf<String?>(null) }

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
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.accentMuted),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudQueue,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Google Drive Sync",
                            style = FolioType.inlineHeader.copy(fontWeight = FontWeight.Bold),
                            color = colors.primaryLabel
                        )
                        ComingSoonBadge()
                    }
                    val statusText = when (syncStatus) {
                        is SyncStatus.Unavailable -> syncStatus.reason
                        SyncStatus.Disconnected -> "Not connected"
                        SyncStatus.Syncing -> "Syncing..."
                        is SyncStatus.Synced -> "Up to date"
                    }
                    Text(
                        text = statusText,
                        style = FolioType.rowSubtitle,
                        color = colors.secondaryLabel
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Test Folio's real AES-256-GCM encrypted backup pipeline locally below. Live upload to Google Drive servers requires connecting OAuth credentials and Drive REST API v3.",
                style = FolioType.rowSubtitle,
                color = colors.secondaryLabel
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Real interactive encryption & round-trip test card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(FolioShapes.groupedCard)
                    .background(colors.surface)
                    .border(FolioMotion.hairlineThickness, colors.hairline.copy(alpha = 0.45f), FolioShapes.groupedCard)
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Test Encrypted Upload (Dry-Run)",
                        style = FolioType.rowTitle.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primaryLabel
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = {
                        passphrase = it
                        testError = null
                    },
                    singleLine = true,
                    label = { Text("Backup Passphrase (min 6 chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    colors = folioTextFieldColors(),
                    shape = FolioShapes.groupedCard,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        isTesting = true
                        testError = null
                        testReport = null
                        scope.launch {
                            val res = onRunEncryptionTest(passphrase)
                            isTesting = false
                            res.onSuccess { testReport = it }
                                .onFailure { testError = it.message ?: "Encryption test failed." }
                        }
                    },
                    enabled = !isTesting && passphrase.length >= 6,
                    shape = FolioShapes.groupedCard,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Encrypting & Verifying...", color = Color.White)
                    } else {
                        Text("Run Encrypt & Verify Test", color = Color.White)
                    }
                }

                testError?.let { err ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = colors.destructive,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = err, style = FolioType.rowSubtitle, color = colors.destructive)
                    }
                }

                testReport?.let { report ->
                    Spacer(modifier = Modifier.height(12.dp))
                    val allPassed = report.roundTripVerified && report.wrongPassphraseRejected
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                (if (allPassed) colors.success else colors.destructive).copy(alpha = 0.12f)
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (allPassed) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = if (allPassed) colors.success else colors.destructive,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (allPassed) {
                                    "AES-256-GCM Dry-Run Passed"
                                } else {
                                    "Verification Failed"
                                },
                                style = FolioType.rowSubtitle.copy(fontWeight = FontWeight.Bold),
                                color = if (allPassed) colors.success else colors.destructive
                            )
                        }
                        val sourceLabel = if (report.usedSamplePayload) {
                            "1 sample payload (vault is empty)"
                        } else {
                            "${report.fileCount} vault file${if (report.fileCount == 1) "" else "s"}"
                        }
                        Text("Source: $sourceLabel", style = FolioType.caption, color = colors.primaryLabel)
                        Text(
                            "Plain → Encrypted: ${Formatters.formatBytes(report.totalPlainBytes)} → ${Formatters.formatBytes(report.totalEncryptedBytes)}",
                            style = FolioType.caption,
                            color = colors.primaryLabel
                        )
                        Text(
                            "Cipher SHA-256: ${report.sampleCipherSha256.take(16)}…",
                            style = FolioType.caption,
                            color = colors.primaryLabel
                        )
                        Text(
                            "Round-trip decrypt match: ${if (report.roundTripVerified) "Verified" else "Failed"}",
                            style = FolioType.caption,
                            color = colors.primaryLabel
                        )
                        Text(
                            "Wrong passphrase rejected: ${if (report.wrongPassphraseRejected) "Verified" else "Failed"}",
                            style = FolioType.caption,
                            color = colors.primaryLabel
                        )
                        Text(
                            "Elapsed: ${report.durationMs} ms (temp files wiped)",
                            style = FolioType.caption,
                            color = colors.secondaryLabel
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(FolioShapes.groupedCard)
                    .background(colors.surface)
                    .border(FolioMotion.hairlineThickness, colors.hairline.copy(alpha = 0.45f), FolioShapes.groupedCard)
            ) {
                PreviewToggleRow(
                    icon = Icons.Rounded.Lock,
                    title = "End-to-End Encrypted Backup",
                    subtitle = "Encrypt files with your passphrase before upload",
                    checked = true
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 52.dp),
                    thickness = FolioMotion.hairlineThickness,
                    color = colors.hairline.copy(alpha = 0.5f)
                )
                PreviewToggleRow(
                    icon = Icons.Rounded.FolderCopy,
                    title = "Selective Folder Sync",
                    subtitle = "Choose specific vault folders to mirror",
                    checked = false
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 52.dp),
                    thickness = FolioMotion.hairlineThickness,
                    color = colors.hairline.copy(alpha = 0.5f)
                )
                PreviewToggleRow(
                    icon = Icons.Rounded.Wifi,
                    title = "Sync on Wi-Fi Only",
                    subtitle = "Prevent cellular data usage during backups",
                    checked = true
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Close", color = colors.accent, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun ComingSoonBadge() {
    val colors = FolioTheme.colors
    Text(
        text = "Coming Soon",
        style = FolioType.caption.copy(fontWeight = FontWeight.SemiBold),
        color = colors.accent,
        modifier = Modifier
            .clip(FolioShapes.chip)
            .background(colors.accentMuted)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
private fun PreviewToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean
) {
    val colors = FolioTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.secondaryLabel,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = FolioType.rowTitle,
                color = colors.primaryLabel.copy(alpha = 0.65f)
            )
            Text(
                text = subtitle,
                style = FolioType.rowSubtitle,
                color = colors.secondaryLabel
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = false
        )
    }
}
