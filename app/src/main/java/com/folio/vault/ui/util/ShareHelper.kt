package com.folio.vault.ui.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.folio.vault.data.local.VaultItemEntity

object ShareHelper {
    fun shareExternally(context: Context, uri: Uri, item: VaultItemEntity): Boolean {
        val mime = item.mimeType?.takeIf { it.isNotBlank() } ?: "*/*"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, item.name)
            clipData = ClipData.newRawUri(item.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Share ${item.name}").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun openExternally(context: Context, uri: Uri, item: VaultItemEntity): Boolean {
        val mime = item.mimeType?.takeIf { it.isNotBlank() } ?: "*/*"
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            clipData = ClipData.newRawUri(item.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(viewIntent, "Open ${item.name}").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrElse {
            shareExternally(context, uri, item)
        }
    }
}
