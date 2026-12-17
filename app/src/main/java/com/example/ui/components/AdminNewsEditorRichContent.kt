package com.example.ui.components

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CoverPreset
import com.example.data.ImageUtils
import com.example.data.NewsCoverPresetItem
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppLanguageManager
import com.example.ui.i18n.tr
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

sealed interface InlineImageInsertTarget {
    data class AtParagraphCursor(
        val paragraphId: String,
        val cursorPosition: Int
    ) : InlineImageInsertTarget

    data class NextToRow(
        val rowId: String
    ) : InlineImageInsertTarget
}

@Composable
fun NewsFullContentComposerCard(
    draft: NewsEditorDraftState,
    onOpenInsertImageDialog: (InlineImageInsertTarget) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedFormat = draft.selectedFormat
    val blocks = draft.bodyBlocks

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = when (selectedFormat) {
                    NewsPostFormatType.NEWS_ANNOUNCEMENT -> tr("Isi Kandungan Penuh *", "Full Content *")
                    NewsPostFormatType.DEVOTIONAL -> tr("Isi Kandungan Penuh (Renungan) *", "Full Content (Reflection) *")
                    NewsPostFormatType.OTHERS -> tr("Isi Kandungan Penuh *", "Full Content *")
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = tr(
                    "Ketik di antara perenggan atau tekan Enter untuk muncul butang gambar di sebelah kanan.",
                    "Tap between paragraphs or press Enter to pop up the Add image button on the right."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("news_full_content_card")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                val firstParagraphId = blocks.filterIsInstance<NewsBodyBlock.Paragraph>().firstOrNull()?.id

                blocks.forEachIndexed { index, block ->
                    when (block) {
                        is NewsBodyBlock.Paragraph -> {
                            NewsParagraphBlockEditor(
                                block = block,
                                isFirstParagraph = block.id == firstParagraphId,
                                fieldTag = if (block.id == firstParagraphId) {
                                    "news_content_input"
                                } else {
                                    "news_content_input_$index"
                                },
                                showPromptHere = draft.promptInsertAfterParagraphId == block.id,
                                activeCursorInBlock = if (draft.activeParagraphId == block.id) {
                                    draft.activeParagraphCursor
                                } else {
                                    block.text.length
                                },
                                promptAnchorYPx = if (draft.promptInsertAfterParagraphId == block.id) {
                                    draft.promptAnchorYInBlockPx
                                } else {
                                    null
                                },
                                onTextAndCursorChanged = { newText, cursor ->
                                    draft.updateParagraphText(block.id, newText, cursor)
                                },
                                onCursorMoved = { cursor ->
                                    draft.updateActiveParagraphCursor(block.id, cursor)
                                },
                                onParagraphTouched = { tappedOffset, tapYPx ->
                                    draft.handleParagraphTap(block.id, tappedOffset, tapYPx)
                                },
                                onAcceptPromptAddImageHere = {
                                    val cursor = if (draft.activeParagraphId == block.id) {
                                        draft.activeParagraphCursor.coerceIn(0, block.text.length)
                                    } else {
                                        block.text.length
                                    }
                                    onOpenInsertImageDialog(
                                        InlineImageInsertTarget.AtParagraphCursor(
                                            paragraphId = block.id,
                                            cursorPosition = cursor
                                        )
                                    )
                                }
                            )
                        }

                        is NewsBodyBlock.ImageRow -> {
                            NewsInlineImageRowEditor(
                                rowBlock = block,
                                onCaptionChange = { imageId, caption ->
                                    draft.updateInlineImageCaption(block.id, imageId, caption)
                                },
                                onRemoveImage = { imageId ->
                                    draft.removeInlineImage(block.id, imageId)
                                },
                                onAddImageNextToRow = {
                                    onOpenInsertImageDialog(
                                        InlineImageInsertTarget.NextToRow(rowId = block.id)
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

@Composable
private fun NewsParagraphBlockEditor(
    block: NewsBodyBlock.Paragraph,
    isFirstParagraph: Boolean,
    fieldTag: String,
    showPromptHere: Boolean,
    activeCursorInBlock: Int,
    promptAnchorYPx: Float?,
    onTextAndCursorChanged: (String, Int) -> Unit,
    onCursorMoved: (Int) -> Unit,
    onParagraphTouched: (Int, Float) -> Unit,
    onAcceptPromptAddImageHere: () -> Unit
) {
    var fieldValue by remember(block.id) {
        mutableStateOf(
            TextFieldValue(
                text = block.text,
                selection = TextRange(block.text.length)
            )
        )
    }
    var textLayoutResult by remember(block.id) { mutableStateOf<TextLayoutResult?>(null) }
    var blockHeightPx by remember(block.id) { mutableIntStateOf(0) }
    var promptButtonHeightPx by remember(block.id) { mutableIntStateOf(0) }

    LaunchedEffect(block.text) {
        if (fieldValue.text != block.text) {
            fieldValue = TextFieldValue(
                text = block.text,
                selection = TextRange(block.text.length)
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (isFirstParagraph) 96.dp else 52.dp)
            .onSizeChanged { blockHeightPx = it.height }
    ) {
        if (fieldValue.text.isEmpty()) {
            Text(
                text = if (isFirstParagraph) {
                    tr(
                        "Tulis kandungan artikel di sini… Tekan Enter atau ketik antara perenggan untuk sisip gambar.",
                        "Write full content here… Press Enter or tap between paragraphs to insert an image."
                    )
                } else {
                    tr("Teruskan perenggan seterusnya di sini…", "Continue writing the next paragraph here…")
                },
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.5.sp,
                    lineHeight = 22.5.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
            )
        }

        BasicTextField(
            value = fieldValue,
            onValueChange = { updated ->
                val prevText = fieldValue.text
                fieldValue = updated
                if (updated.text != prevText) {
                    onTextAndCursorChanged(updated.text, updated.selection.start)
                } else {
                    onCursorMoved(updated.selection.start)
                }
            },
            onTextLayout = { textLayoutResult = it },
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.5.sp,
                lineHeight = 23.sp,
                color = MaterialTheme.colorScheme.onSurface
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (isFirstParagraph) 96.dp else 52.dp)
                .pointerInput(block.id) {
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial
                        )
                        val downPos = down.position
                        var upPos = downPos
                        var movedTooFar = false
                        while (true) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if ((change.position - downPos).getDistance() > viewConfiguration.touchSlop) {
                                movedTooFar = true
                            }
                            upPos = change.position
                            if (change.changedToUpIgnoreConsumed() || !change.pressed) {
                                break
                            }
                        }
                        if (!movedTooFar) {
                            val layout = textLayoutResult
                            val tappedOffset = layout?.let { textLayout ->
                                val line = textLayout.getLineForVerticalPosition(upPos.y)
                                    .coerceIn(0, (textLayout.lineCount - 1).coerceAtLeast(0))
                                val lineStart = textLayout.getLineStart(line)
                                val lineVisibleEnd = textLayout.getLineEnd(line, visibleEnd = true)
                                if (lineStart == lineVisibleEnd) {
                                    lineStart
                                } else {
                                    textLayout.getOffsetForPosition(upPos).coerceIn(
                                        lineStart,
                                        textLayout.getLineEnd(line, visibleEnd = false)
                                    )
                                }
                            } ?: fieldValue.selection.start
                            onParagraphTouched(tappedOffset, upPos.y)
                        }
                    }
                }
                .padding(bottom = 12.dp)
                .testTag(fieldTag)
        )

        if (showPromptHere) {
            val fallbackCursorY = textLayoutResult?.let { layout ->
                val maxLen = layout.layoutInput.text.length
                val safeOffset = activeCursorInBlock.coerceIn(0, maxLen)
                layout.getCursorRect(safeOffset).center.y
            } ?: 0f
            val targetCenterY = promptAnchorYPx ?: fallbackCursorY
            val clampedYPx = (targetCenterY - promptButtonHeightPx / 2f)
                .roundToInt()
                .coerceIn(0, (blockHeightPx - promptButtonHeightPx).coerceAtLeast(0))

            val topOffsetDp = with(LocalDensity.current) { clampedYPx.toDp() }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = topOffsetDp)
            ) {
                Box(
                    contentAlignment = Alignment.CenterEnd,
                    modifier = Modifier
                        .onSizeChanged { promptButtonHeightPx = it.height }
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onAcceptPromptAddImageHere)
                        .testTag("inline_add_image_here_prompt_button")
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shadowElevation = 4.dp,
                        tonalElevation = 3.dp,
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
                        ),
                        modifier = Modifier.testTag("inline_add_image_here_prompt_${block.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = tr("Tambah gambar di sini", "Add image here"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = tr("Tambah gambar?", "Add image here?"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewsInlineImageRowEditor(
    rowBlock: NewsBodyBlock.ImageRow,
    onCaptionChange: (imageId: String, caption: String) -> Unit,
    onRemoveImage: (imageId: String) -> Unit,
    onAddImageNextToRow: () -> Unit
) {
    val isSingle = rowBlock.images.size == 1

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("editor_image_row_${rowBlock.id}")
    ) {
        if (isSingle) {
            val img = rowBlock.images.first()
            NewsInlineEditableFigure(
                image = img,
                isSideBySide = false,
                onCaptionChange = { onCaptionChange(img.id, it) },
                onRemove = { onRemoveImage(img.id) },
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .widthIn(max = 320.dp)
            )
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                rowBlock.images.forEach { img ->
                    NewsInlineEditableFigure(
                        image = img,
                        isSideBySide = true,
                        onCaptionChange = { onCaptionChange(img.id, it) },
                        onRemove = { onRemoveImage(img.id) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (rowBlock.images.size < MAX_INLINE_IMAGES_PER_ROW) {
            OutlinedButton(
                onClick = onAddImageNextToRow,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("add_image_beside_${rowBlock.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.ViewColumn,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tr("Tambah gambar di sebelah", "Add image next to this"),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun NewsInlineEditableFigure(
    image: NewsInlineImage,
    isSideBySide: Boolean,
    onCaptionChange: (String) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    var captionValue by remember(image.id) {
        mutableStateOf(
            TextFieldValue(
                text = image.caption,
                selection = TextRange(image.caption.length)
            )
        )
    }

    LaunchedEffect(image.caption) {
        if (captionValue.text != image.caption) {
            captionValue = TextFieldValue(
                text = image.caption,
                selection = TextRange(image.caption.length)
            )
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
        ) {
            BulletinCoverImage(
                coverPreset = CoverPreset.CUSTOM,
                imageUrl = image.imageUrl,
                imageBase64 = image.imageBase64,
                contentDescription = image.caption.ifBlank { tr("Pratonton gambar artikel", "Inline image preview") },
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (isSideBySide) 1.25f else 1.48f)
            )

            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.56f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
            ) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("remove_inline_image_${image.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = tr("Padam gambar", "Remove image"),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 2.dp, vertical = 4.dp)
        ) {
            if (captionValue.text.isEmpty()) {
                Text(
                    text = tr("Tambah kapsyen condong…", "Add italic caption…"),
                    style = TextStyle(
                        fontStyle = FontStyle.Italic,
                        fontSize = if (isSideBySide) 12.5.sp else 14.sp,
                        lineHeight = 19.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
            BasicTextField(
                value = captionValue,
                onValueChange = { updated ->
                    captionValue = updated
                    if (updated.text != image.caption) {
                        onCaptionChange(updated.text)
                    }
                },
                textStyle = TextStyle(
                    fontStyle = FontStyle.Italic,
                    fontSize = if (isSideBySide) 12.5.sp else 14.sp,
                    lineHeight = 19.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inline_image_caption_${image.id}")
            )
        }
    }
}

@Composable
fun NewsInlineImagePickerDialog(
    target: InlineImageInsertTarget,
    currentInlineCount: Int,
    currentTotalBase64Chars: Int,
    onDismiss: () -> Unit,
    onConfirm: (imageBase64: String?, imageUrl: String?, caption: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pickedBase64 by remember { mutableStateOf<String?>(null) }
    var urlText by remember { mutableStateOf("") }
    var captionText by remember { mutableStateOf("") }
    var isEncoding by remember { mutableStateOf(false) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }

    fun handlePickedUri(uri: Uri?) {
        if (uri == null) return
        isEncoding = true
        localError = null
        scope.launch {
            val result = ImageUtils.encodeUriToBase64(
                context = context,
                uri = uri,
                maxBase64Length = 90_000,
                initialMaxDimensionPx = 800
            )
            isEncoding = false
            result.onSuccess { encoded ->
                val projected = currentTotalBase64Chars + encoded.base64.length
                if (projected > MAX_NEWS_TOTAL_BASE64_CHARS) {
                    localError = AppLanguageManager.tr(
                        "Had saiz jumlah foto artikel telah dicapai. Gunakan URL gambar atau padam foto lain.",
                        "Article total photo size limit reached. Use an image URL or remove another photo."
                    )
                } else {
                    pickedBase64 = encoded.base64
                    urlText = ""
                    statusNote = AppLanguageManager.tr(
                        "Foto dimuatkan (${encoded.sizeKb} KB • ${encoded.width}×${encoded.height})",
                        "Photo ready (${encoded.sizeKb} KB • ${encoded.width}×${encoded.height})"
                    )
                }
            }.onFailure { err ->
                localError = err.localizedMessage ?: AppLanguageManager.tr(
                    "Gagal membaca foto daripada peranti.",
                    "Failed to read photo from device."
                )
            }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> handlePickedUri(uri) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handlePickedUri(uri) }

    fun launchGallery() {
        try {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: ActivityNotFoundException) {
            openDocumentLauncher.launch(arrayOf("image/*"))
        }
    }

    val dialogTitle = when (target) {
        is InlineImageInsertTarget.AtParagraphCursor -> tr("Tambah gambar di sini?", "Add image here?")
        is InlineImageInsertTarget.NextToRow -> tr("Tambah gambar di sebelah?", "Add image next to image?")
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .widthIn(max = 520.dp)
                .testTag("news_inline_image_dialog")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = dialogTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = tr("Tutup dialog", "Close dialog")
                        )
                    }
                }

                if (!pickedBase64.isNullOrBlank() || urlText.trim().startsWith("http")) {
                    BulletinCoverImage(
                        coverPreset = CoverPreset.CUSTOM,
                        imageUrl = urlText.trim().takeIf { it.isNotBlank() },
                        imageBase64 = pickedBase64,
                        contentDescription = captionText.ifBlank { tr("Pratonton gambar baharu", "New image preview") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = { launchGallery() },
                        enabled = !isEncoding,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("inline_image_gallery_button")
                    ) {
                        if (isEncoding) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Galeri", "Gallery"))
                    }
                    OutlinedButton(
                        onClick = { openDocumentLauncher.launch(arrayOf("image/*")) },
                        enabled = !isEncoding,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("inline_image_file_button")
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Fail", "File"))
                    }
                }

                statusNote?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                OutlinedTextField(
                    value = urlText,
                    onValueChange = {
                        urlText = it
                        if (it.isNotBlank()) pickedBase64 = null
                        localError = null
                    },
                    label = { Text(tr("Atau URL Gambar HTTPS (Pilihan)", "Or HTTPS Image URL (Optional)")) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inline_image_url_input")
                )

                OutlinedTextField(
                    value = captionText,
                    onValueChange = { captionText = it },
                    label = { Text(tr("Kapsyen Condong (Pilihan)", "Italic Caption (Optional)")) },
                    placeholder = { Text(tr("cth. Suasana pagi di perkarangan gereja", "e.g. Nice photograph of sky")) },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    maxLines = 2,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inline_image_caption_input")
                )

                localError?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(tr("Batal", "Cancel"))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = !isEncoding,
                        onClick = {
                            val cleanUrl = urlText.trim().takeIf { it.isNotBlank() }
                            when {
                                currentInlineCount >= MAX_TOTAL_INLINE_IMAGES -> {
                                    localError = AppLanguageManager.tr(
                                        "Maksimum $MAX_TOTAL_INLINE_IMAGES gambar dibenarkan dalam satu siaran.",
                                        "Maximum $MAX_TOTAL_INLINE_IMAGES inline images allowed per post."
                                    )
                                }
                                pickedBase64.isNullOrBlank() && cleanUrl == null -> {
                                    localError = AppLanguageManager.tr(
                                        "Sila pilih gambar daripada peranti atau masukkan URL gambar.",
                                        "Please pick an image from your device or enter an image URL."
                                    )
                                }
                                else -> {
                                    onConfirm(pickedBase64, cleanUrl, captionText.trim())
                                }
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("confirm_insert_inline_image_button")
                    ) {
                        Text(tr("Tambah Gambar", "Add Image"))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewsHeaderImagePickerDialog(
    draft: NewsEditorDraftState,
    selectablePresets: List<NewsCoverPresetItem>,
    lang: AppLanguage,
    onPickGallery: () -> Unit,
    onPickFile: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .widthIn(max = 540.dp)
                .testTag("news_header_image_dialog")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Collections,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = tr("Gambar Utama (Header)", "Header Image"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = tr("Tutup dialog", "Close dialog")
                        )
                    }
                }

                BulletinCoverImage(
                    coverPreset = draft.coverPreset,
                    imageUrl = draft.imageUrl.takeIf { it.isNotBlank() },
                    imageBase64 = draft.imageBase64,
                    contentDescription = tr("Pratonton gambar utama", "Header image preview"),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(14.dp))
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = onPickGallery,
                        enabled = !draft.isEncodingPhoto,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        if (draft.isEncodingPhoto) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Galeri Telefon", "Phone Gallery"))
                    }
                    OutlinedButton(
                        onClick = onPickFile,
                        enabled = !draft.isEncodingPhoto,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            Icons.Filled.FolderOpen,
                            contentDescription = tr("Pilih fail gambar", "Choose image file"),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Fail", "File"))
                    }
                    if (!draft.imageBase64.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                draft.imageBase64 = null
                                draft.selectedPresetCode = null
                                draft.photoStatusNote = null
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = tr("Padam foto dimuat naik", "Remove uploaded photo"),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                draft.photoStatusNote?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(tr("Praset Gambar", "Preset Images"), style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    selectablePresets.forEach { preset ->
                        val presetCode = preset.resolvedCode()
                        FilterChip(
                            selected = draft.selectedPresetCode == presetCode,
                            onClick = {
                                draft.selectedPresetCode = presetCode
                                draft.coverPreset = preset.effectiveCoverPreset()
                                draft.imageUrl = preset.imageUrl.orEmpty()
                                draft.imageBase64 = preset.imageBase64
                                draft.hasCustomCoverChoice = true
                                draft.photoStatusNote = null
                            },
                            leadingIcon = {
                                BulletinCoverImage(
                                    coverPreset = preset.effectiveCoverPreset(),
                                    imageUrl = preset.imageUrl,
                                    imageBase64 = preset.imageBase64,
                                    contentDescription = preset.localizedLabel(lang),
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                )
                            },
                            label = { Text(preset.localizedLabel(lang), style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("news_cover_preset_chip_$presetCode")
                        )
                    }
                }

                OutlinedTextField(
                    value = draft.imageUrl,
                    onValueChange = {
                        draft.imageUrl = it
                        draft.selectedPresetCode = null
                        draft.hasCustomCoverChoice = true
                        if (it.isNotBlank() && draft.imageBase64 == null) {
                            draft.coverPreset = CoverPreset.CUSTOM
                        }
                    },
                    label = { Text(tr("Atau URL Gambar HTTPS (Pilihan)", "Or HTTPS Image URL (Optional)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("news_header_image_done_button")
                    ) {
                        Text(tr("Selesai", "Done"))
                    }
                }
            }
        }
    }
}
