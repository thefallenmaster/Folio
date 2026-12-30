package com.folio.vault.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.WrapText
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.folio.vault.data.local.VaultItemEntity
import com.folio.vault.ui.components.FolioTopBar
import com.folio.vault.ui.components.GetInfoSheet
import com.folio.vault.ui.components.iconAndTintForItem
import com.folio.vault.ui.theme.FolioMotion
import com.folio.vault.ui.theme.FolioShapes
import com.folio.vault.ui.theme.FolioTheme
import com.folio.vault.ui.theme.FolioType
import com.folio.vault.ui.util.Formatters
import com.folio.vault.ui.util.ShareHelper
import com.folio.vault.ui.viewmodel.PreviewContentState
import com.folio.vault.ui.viewmodel.PreviewViewModel
import com.folio.vault.ui.viewmodel.VaultSharedViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun PreviewScreen(
    viewModel: PreviewViewModel,
    sharedViewModel: VaultSharedViewModel,
    onBack: () -> Unit
) {
    val item by viewModel.item.collectAsStateWithLifecycle()
    val contentState by viewModel.contentState.collectAsStateWithLifecycle()
    val virtualPath by viewModel.virtualPath.collectAsStateWithLifecycle()
    val colors = FolioTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showInfo by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .navigationBarsPadding()
    ) {
        FolioTopBar(
            inlineTitle = item?.name ?: "Preview",
            showInlineTitle = true,
            backLabel = "Back",
            onBackClick = onBack,
            trailingContent = {
                item?.let { current ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable { viewModel.toggleFavourite() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (current.isFavourite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = "Toggle Favourite",
                            tint = if (current.isFavourite) colors.warning else colors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable { showInfo = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Get Info",
                            tint = colors.accent,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable {
                                scope.launch {
                                    val uri = sharedViewModel.prepareShareUri(current)
                                    if (uri != null) {
                                        ShareHelper.shareExternally(context, uri, current)
                                    } else {
                                        sharedViewModel.postNotice("Unable to prepare private file for sharing.")
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share",
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (val state = contentState) {
                PreviewContentState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.accent)
                    }
                }
                is PreviewContentState.MissingOrCorrupt -> {
                    ErrorOrMissingCard(
                        title = "File Unavailable",
                        message = state.message
                    )
                }
                is PreviewContentState.Image -> {
                    ZoomableImageViewer(file = state.file, contentDescription = item?.name ?: "Image")
                }
                is PreviewContentState.Pdf -> {
                    PdfViewer(file = state.file)
                }
                is PreviewContentState.Text -> {
                    TextFileViewer(
                        content = state.content,
                        isTruncated = state.isTruncated,
                        isCodeLike = item?.name?.substringAfterLast('.', "")?.lowercase() in setOf(
                            "json", "xml", "kt", "java", "py", "js", "ts", "html", "css", "yaml", "yml", "sh"
                        ),
                        onCopied = { sharedViewModel.postNotice("Copied text to clipboard.") }
                    )
                }
                is PreviewContentState.Media -> {
                    MediaPreviewPlayer(
                        file = state.file,
                        title = item?.name ?: "Media",
                        isVideo = state.isVideo
                    )
                }
                is PreviewContentState.Unsupported -> {
                    UnsupportedFileCard(
                        item = state.item,
                        onOpenExternally = {
                            scope.launch {
                                val uri = sharedViewModel.prepareShareUri(state.item)
                                if (uri != null) {
                                    ShareHelper.openExternally(context, uri, state.item)
                                } else {
                                    sharedViewModel.postNotice("Unable to open file.")
                                }
                            }
                        },
                        onShare = {
                            scope.launch {
                                val uri = sharedViewModel.prepareShareUri(state.item)
                                if (uri != null) {
                                    ShareHelper.shareExternally(context, uri, state.item)
                                } else {
                                    sharedViewModel.postNotice("Unable to share file.")
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    if (showInfo) {
        item?.let { current ->
            GetInfoSheet(
                item = current,
                virtualPath = virtualPath,
                loadThumbnail = { null },
                onDismiss = { showInfo = false }
            )
        }
    }
}

@Composable
private fun ZoomableImageViewer(
    file: File,
    contentDescription: String
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.2f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val nextScale = (scale * zoom).coerceIn(1f, 5f)
                    scale = nextScale
                    offset = if (nextScale > 1f) {
                        offset + pan
                    } else {
                        Offset.Zero
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(file)
                .crossfade(true)
                .build(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
        )
    }
}

@Composable
private fun PdfViewer(file: File) {
    val colors = FolioTheme.colors
    var rendererHolder by remember { mutableStateOf<Pair<ParcelFileDescriptor, PdfRenderer>?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val renderMutex = remember { Mutex() }

    DisposableEffect(file.absolutePath) {
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        runCatching {
            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd!!)
            rendererHolder = pfd!! to renderer!!
        }.onFailure {
            errorMsg = "Unable to render PDF document (it may be corrupt or password-protected)."
        }

        onDispose {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
            rendererHolder = null
        }
    }

    if (errorMsg != null) {
        ErrorOrMissingCard(title = "Cannot Open PDF", message = errorMsg!!)
        return
    }

    val pair = rendererHolder
    if (pair == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = colors.accent)
        }
        return
    }

    val renderer = pair.second
    val pageCount = renderer.pageCount

    if (pageCount == 0) {
        ErrorOrMissingCard(title = "Empty PDF", message = "This PDF document has 0 pages.")
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(pageCount) { pageIndex ->
            PdfPageCard(
                renderer = renderer,
                pageIndex = pageIndex,
                pageCount = pageCount,
                mutex = renderMutex
            )
        }
    }
}

@Composable
private fun PdfPageCard(
    renderer: PdfRenderer,
    pageIndex: Int,
    pageCount: Int,
    mutex: Mutex
) {
    val colors = FolioTheme.colors
    val pageState by produceState<Pair<Bitmap, Float>?>(initialValue = null, key1 = pageIndex) {
        value = withContext(Dispatchers.IO) {
            mutex.withLock {
                runCatching {
                    renderer.openPage(pageIndex).use { page ->
                        val aspect = page.width.toFloat() / page.height.coerceAtLeast(1).toFloat()
                        val targetWidth = 1080
                        val targetHeight = (targetWidth / aspect).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                        Canvas(bitmap).drawColor(AndroidColor.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap to aspect
                    }
                }.getOrNull()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FolioShapes.groupedCard)
            .background(Color.White)
            .border(FolioMotion.hairlineThickness, colors.hairline.copy(alpha = 0.45f), FolioShapes.groupedCard)
    ) {
        val loaded = pageState
        if (loaded != null) {
            Image(
                bitmap = loaded.first.asImageBitmap(),
                contentDescription = "Page ${pageIndex + 1}",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(loaded.second)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.75f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = colors.accent, modifier = Modifier.size(28.dp))
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = "Page ${pageIndex + 1} of $pageCount",
                style = FolioType.caption,
                color = colors.secondaryLabel
            )
        }
    }
}

@Composable
private fun TextFileViewer(
    content: String,
    isTruncated: Boolean,
    isCodeLike: Boolean,
    onCopied: () -> Unit
) {
    val colors = FolioTheme.colors
    val context = LocalContext.current
    var wrapLines by remember { mutableStateOf(true) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(FolioShapes.chip)
                    .background(colors.surface)
                    .border(FolioMotion.hairlineThickness, colors.hairline.copy(alpha = 0.5f), FolioShapes.chip)
                    .clickable { wrapLines = !wrapLines }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.WrapText,
                    contentDescription = null,
                    tint = if (wrapLines) colors.accent else colors.secondaryLabel,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (wrapLines) "Wrap: On" else "Wrap: Off",
                    style = FolioType.rowSubtitle,
                    color = colors.primaryLabel
                )
            }

            Row(
                modifier = Modifier
                    .clip(FolioShapes.chip)
                    .background(colors.accentMuted)
                    .clickable {
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        cm?.setPrimaryClip(ClipData.newPlainText("Folio Note", content))
                        onCopied()
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Copy",
                    style = FolioType.rowSubtitle.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.accent
                )
            }
        }

        if (isTruncated) {
            Text(
                text = "Showing the first 512 KB of this file for smooth reading.",
                style = FolioType.caption,
                color = colors.warning,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }

        val vScroll = rememberScrollState()
        val hScroll = rememberScrollState()
        val baseModifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(FolioShapes.groupedCard)
            .background(colors.surface)
            .border(FolioMotion.hairlineThickness, colors.hairline.copy(alpha = 0.45f), FolioShapes.groupedCard)
            .verticalScroll(vScroll)
            .let { if (!wrapLines) it.horizontalScroll(hScroll) else it }
            .padding(16.dp)

        Box(modifier = baseModifier) {
            if (content.isEmpty()) {
                Text(
                    text = "This text file is empty (0 B).",
                    style = FolioType.rowSubtitle,
                    color = colors.secondaryLabel
                )
            } else {
                Text(
                    text = content,
                    style = FolioType.rowSubtitle.copy(
                        fontFamily = if (isCodeLike) FontFamily.Monospace else FontFamily.SansSerif,
                        fontSize = 14.sp,
                        lineHeight = 21.sp
                    ),
                    color = colors.primaryLabel
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun MediaPreviewPlayer(
    file: File,
    title: String,
    isVideo: Boolean
) {
    val colors = FolioTheme.colors
    val context = LocalContext.current
    val player = remember(file.absolutePath) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
            prepare()
        }
    }

    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                durationMs = player.duration.coerceAtLeast(0L)
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(player, isPlaying) {
        while (true) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            durationMs = player.duration.coerceAtLeast(0L)
            delay(250L)
        }
    }

    if (isVideo) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        this.player = player
                        useController = true
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(colors.surface)
                    .border(FolioMotion.hairlineThickness, colors.hairline.copy(alpha = 0.5f), RoundedCornerShape(28.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AudioFile,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(56.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = title,
                style = FolioType.inlineHeader,
                color = colors.primaryLabel,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))

            Slider(
                value = if (durationMs > 0) positionMs.toFloat() / durationMs.toFloat() else 0f,
                onValueChange = { fraction ->
                    if (durationMs > 0) {
                        player.seekTo((fraction * durationMs).toLong())
                    }
                },
                colors = SliderDefaults.colors(
                    thumbColor = colors.accent,
                    activeTrackColor = colors.accent,
                    inactiveTrackColor = colors.fillSecondary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatDuration(positionMs), style = FolioType.caption, color = colors.secondaryLabel)
                Text(formatDuration(durationMs), style = FolioType.caption, color = colors.secondaryLabel)
            }

            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(colors.accent)
                    .clickable {
                        if (player.isPlaying) player.pause() else player.play()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}

@Composable
private fun UnsupportedFileCard(
    item: VaultItemEntity,
    onOpenExternally: () -> Unit,
    onShare: () -> Unit
) {
    val colors = FolioTheme.colors
    val (icon, tint) = iconAndTintForItem(item)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.surface)
                .border(FolioMotion.hairlineThickness, colors.hairline.copy(alpha = 0.5f), RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(48.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = item.name,
            style = FolioType.inlineHeader,
            color = colors.primaryLabel,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${Formatters.describeFileKind(item)} • ${Formatters.formatBytes(item.sizeBytes)}",
            style = FolioType.rowSubtitle,
            color = colors.secondaryLabel
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "No built-in preview is available for this file format. You can securely open it with another app.",
            style = FolioType.rowSubtitle,
            color = colors.secondaryLabel,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))
        Button(
            onClick = onOpenExternally,
            shape = FolioShapes.groupedCard,
            colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Open with Another App", color = Color.White)
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onShare,
            shape = FolioShapes.groupedCard,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null, tint = colors.accent)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Share", color = colors.accent)
        }
    }
}

@Composable
private fun ErrorOrMissingCard(title: String, message: String) {
    val colors = FolioTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = colors.destructive,
            modifier = Modifier.size(52.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = title, style = FolioType.inlineHeader, color = colors.primaryLabel)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = message,
            style = FolioType.rowSubtitle,
            color = colors.secondaryLabel,
            textAlign = TextAlign.Center
        )
    }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}
