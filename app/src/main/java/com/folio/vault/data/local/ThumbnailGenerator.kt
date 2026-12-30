package com.folio.vault.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.pdf.PdfRenderer
import android.media.MediaMetadataRetriever
import android.os.Build
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

class ThumbnailGenerator internal constructor(
    private val storageManager: FileVaultStorageManager,
    private val thumbsDir: File
) {
    constructor(context: Context, storageManager: FileVaultStorageManager) : this(
        storageManager = storageManager,
        thumbsDir = File(context.cacheDir, THUMBS_DIR_NAME).apply { mkdirs() }
    )

    init {
        thumbsDir.mkdirs()
    }

    fun getExistingThumbnail(itemId: String): File? {
        val file = File(thumbsDir, "$itemId.jpg")
        return file.takeIf { it.exists() && it.length() > 0L }
    }

    suspend fun getOrGenerateThumbnail(item: VaultItemEntity): File? = withContext(Dispatchers.IO) {
        if (item.isFolder || item.storageKey == null) return@withContext null
        val category = item.fileCategory()
        if (category !in setOf(FileCategory.IMAGE, FileCategory.PDF, FileCategory.VIDEO)) {
            return@withContext null
        }

        thumbsDir.mkdirs()
        val target = File(thumbsDir, "${item.id}.jpg")
        if (target.exists() && target.length() > 0L) {
            return@withContext target
        }

        val sourceFile = runCatching { storageManager.resolveVaultFile(item.storageKey) }.getOrNull()
            ?: return@withContext null
        if (!sourceFile.exists() || sourceFile.length() == 0L) return@withContext null

        val bitmap: Bitmap? = runCatching {
            when (category) {
                FileCategory.IMAGE -> decodeSampledImage(sourceFile, TARGET_PX)
                FileCategory.PDF -> renderPdfFirstPage(sourceFile, TARGET_PX)
                FileCategory.VIDEO -> extractVideoFrame(sourceFile, TARGET_PX)
                else -> null
            }
        }.getOrNull()

        if (bitmap == null) return@withContext null

        return@withContext try {
            FileOutputStream(target).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
                out.flush()
            }
            target.takeIf { it.exists() && it.length() > 0L }
        } catch (_: Throwable) {
            target.delete()
            null
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun deleteThumbnail(itemId: String) = withContext(Dispatchers.IO) {
        File(thumbsDir, "$itemId.jpg").delete()
    }

    suspend fun calculateCacheSizeBytes(): Long = withContext(Dispatchers.IO) {
        if (!thumbsDir.exists()) return@withContext 0L
        thumbsDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    suspend fun clearAllThumbnails(): Long = withContext(Dispatchers.IO) {
        val freed = calculateCacheSizeBytes()
        if (thumbsDir.exists()) {
            thumbsDir.listFiles()?.forEach { it.deleteRecursively() }
        }
        freed
    }

    private fun decodeSampledImage(file: File, maxDimension: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(file)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val width = info.size.width
                val height = info.size.height
                if (width > maxDimension || height > maxDimension) {
                    val ratio = maxDimension.toFloat() / max(width, height).toFloat()
                    decoder.setTargetSize(
                        (width * ratio).roundToInt().coerceAtLeast(1),
                        (height * ratio).roundToInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDimension * 2 ||
                bounds.outHeight / sampleSize > maxDimension * 2
            ) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            return BitmapFactory.decodeFile(file.absolutePath, opts)
        }
    }

    private fun renderPdfFirstPage(file: File, maxDimension: Int): Bitmap? {
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        return try {
            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            if (renderer.pageCount <= 0) return null
            renderer.openPage(0).use { page ->
                val ratio = maxDimension.toFloat() / max(page.width, page.height).toFloat()
                val width = (page.width * ratio).roundToInt().coerceAtLeast(1)
                val height = (page.height * ratio).roundToInt().coerceAtLeast(1)
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                Canvas(bitmap).drawColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap
            }
        } finally {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
        }
    }

    private fun extractVideoFrame(file: File, maxDimension: Int): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(
                    1_000_000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    maxDimension,
                    maxDimension
                ) ?: retriever.getScaledFrameAtTime(
                    0L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    maxDimension,
                    maxDimension
                )
            } else {
                retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }
        } finally {
            runCatching { retriever.release() }
        }
    }

    companion object {
        private const val THUMBS_DIR_NAME = "folio_thumbs"
        private const val TARGET_PX = 360
    }
}
