package com.folio.vault.ui.util

import com.folio.vault.data.local.FileCategory
import com.folio.vault.data.local.SortDirection
import com.folio.vault.data.local.SortField
import com.folio.vault.data.local.VaultItemEntity
import com.folio.vault.data.local.fileCategory
import java.text.DateFormat
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    private val decimalFormat = DecimalFormat("#,##0.#")

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var unitIdx = 0
        while (value >= 1024.0 && unitIdx < units.lastIndex) {
            value /= 1024.0
            unitIdx++
        }
        return if (unitIdx == 0) {
            "$bytes B"
        } else {
            "${decimalFormat.format(value)} ${units[unitIdx]}"
        }
    }

    fun formatCompactDate(timestamp: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - timestamp
        val dayMs = 86_400_000L
        return when {
            diff < dayMs -> SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))
            diff < 7 * dayMs -> SimpleDateFormat("EEE, h:mm a", Locale.getDefault()).format(Date(timestamp))
            else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestamp))
        }
    }

    fun formatFullDateTime(timestamp: Long): String {
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(timestamp))
    }

    fun describeFileKind(item: VaultItemEntity): String {
        if (item.isFolder) return "Folder"
        val ext = item.name.substringAfterLast('.', "").uppercase(Locale.getDefault())
        return when (item.fileCategory()) {
            FileCategory.IMAGE -> if (ext.isNotEmpty()) "$ext Image" else "Image"
            FileCategory.PDF -> "PDF Document"
            FileCategory.TEXT -> if (ext.isNotEmpty()) "$ext Document" else "Plain Text"
            FileCategory.AUDIO -> if (ext.isNotEmpty()) "$ext Audio" else "Audio"
            FileCategory.VIDEO -> if (ext.isNotEmpty()) "$ext Video" else "Video"
            FileCategory.OTHER -> if (ext.isNotEmpty()) "$ext File" else "Document"
            FileCategory.FOLDER -> "Folder"
        }
    }

    fun sortItems(
        items: List<VaultItemEntity>,
        field: SortField,
        direction: SortDirection
    ): List<VaultItemEntity> {
        val comparator = Comparator<VaultItemEntity> { a, b ->
            // Folders always appear before files in Finder/Files style
            if (a.isFolder != b.isFolder) {
                return@Comparator if (a.isFolder) -1 else 1
            }
            val raw = when (field) {
                SortField.NAME -> a.name.compareTo(b.name, ignoreCase = true)
                SortField.DATE_MODIFIED -> a.updatedAt.compareTo(b.updatedAt)
                SortField.DATE_ADDED -> a.createdAt.compareTo(b.createdAt)
                SortField.SIZE -> a.sizeBytes.compareTo(b.sizeBytes)
                SortField.TYPE -> describeFileKind(a).compareTo(describeFileKind(b), ignoreCase = true)
            }
            val ordered = if (direction == SortDirection.ASCENDING) raw else -raw
            if (ordered != 0) ordered else a.name.compareTo(b.name, ignoreCase = true)
        }
        return items.sortedWith(comparator)
    }
}
