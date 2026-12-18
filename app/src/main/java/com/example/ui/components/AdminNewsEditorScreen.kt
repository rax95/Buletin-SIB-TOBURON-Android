package com.example.ui.components

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CoverPreset
import com.example.data.DynamicCategoryItem
import com.example.data.ImageUtils
import com.example.data.NewsArticle
import com.example.data.NewsCategory
import com.example.data.NewsCoverPresetItem
import com.example.data.resolveNewsCategoryLabel
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppLanguageManager
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import kotlinx.coroutines.launch

@Composable
fun AdminNewsEditorScreen(
    initial: NewsArticle?,
    initialFormatType: NewsPostFormatType = NewsPostFormatType.NEWS_ANNOUNCEMENT,
    categories: List<DynamicCategoryItem> = NewsCategory.defaultCategoryItems(),
    coverPresets: List<NewsCoverPresetItem> = CoverPreset.defaultPresetItems(),
    defaultAuthorName: String,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSave: (
        title: String,
        summary: String,
        content: String,
        categoryCode: String,
        authorName: String,
        coverPreset: CoverPreset,
        imageUrl: String?,
        imageBase64: String?,
        pinned: Boolean,
        published: Boolean,
        notifyOnUpdate: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = !isBusy) { onBack() }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("admin_news_editor_screen")
        ) {
            AdminNewsEditorContent(
                initial = initial,
                initialFormatType = initialFormatType,
                categories = categories,
                coverPresets = coverPresets,
                defaultAuthorName = defaultAuthorName,
                isBusy = isBusy,
                isDialogLayout = false,
                onDismiss = onBack,
                onSave = onSave,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun AdminNewsEditorDialog(
    initial: NewsArticle?,
    initialFormatType: NewsPostFormatType = NewsPostFormatType.NEWS_ANNOUNCEMENT,
    categories: List<DynamicCategoryItem> = NewsCategory.defaultCategoryItems(),
    coverPresets: List<NewsCoverPresetItem> = CoverPreset.defaultPresetItems(),
    defaultAuthorName: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        summary: String,
        content: String,
        categoryCode: String,
        authorName: String,
        coverPreset: CoverPreset,
        imageUrl: String?,
        imageBase64: String?,
        pinned: Boolean,
        published: Boolean,
        notifyOnUpdate: Boolean
    ) -> Unit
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
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .widthIn(max = 640.dp)
                .heightIn(max = 840.dp)
                .testTag("admin_news_editor_dialog")
        ) {
            AdminNewsEditorContent(
                initial = initial,
                initialFormatType = initialFormatType,
                categories = categories,
                coverPresets = coverPresets,
                defaultAuthorName = defaultAuthorName,
                isBusy = isBusy,
                isDialogLayout = true,
                onDismiss = onDismiss,
                onSave = onSave,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminNewsEditorContent(
    initial: NewsArticle?,
    initialFormatType: NewsPostFormatType,
    categories: List<DynamicCategoryItem>,
    coverPresets: List<NewsCoverPresetItem>,
    defaultAuthorName: String,
    isBusy: Boolean,
    isDialogLayout: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        summary: String,
        content: String,
        categoryCode: String,
        authorName: String,
        coverPreset: CoverPreset,
        imageUrl: String?,
        imageBase64: String?,
        pinned: Boolean,
        published: Boolean,
        notifyOnUpdate: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()

    val selectableCategories = remember(categories, initial?.category, lang) {
        val base = categories.ifEmpty { NewsCategory.defaultCategoryItems() }
        val existingCode = initial?.category?.trim().orEmpty()
        if (existingCode.isNotBlank() && base.none { it.resolvedCode().equals(existingCode, ignoreCase = true) }) {
            base + DynamicCategoryItem(
                id = existingCode,
                code = existingCode,
                labelMs = resolveNewsCategoryLabel(existingCode, base, AppLanguage.MS),
                labelEn = resolveNewsCategoryLabel(existingCode, base, AppLanguage.EN),
                sortOrder = base.size
            )
        } else {
            base
        }
    }

    val selectablePresets = remember(coverPresets) {
        coverPresets.ifEmpty { CoverPreset.defaultPresetItems() }
    }

    val draft = remember(initial?.id, initialFormatType, selectableCategories, selectablePresets) {
        NewsEditorDraftState(
            initial = initial,
            initialFormatType = initialFormatType,
            selectableCategories = selectableCategories,
            selectablePresets = selectablePresets,
            defaultAuthorName = defaultAuthorName
        )
    }

    var showHeaderImageDialog by remember { mutableStateOf(false) }
    var showPreviewDialog by remember { mutableStateOf(false) }
    var activeInlineImageTarget by remember { mutableStateOf<InlineImageInsertTarget?>(null) }

    fun handlePickedNewsUri(uri: Uri?) {
        if (uri == null) return
        draft.isEncodingPhoto = true
        draft.validationError = null
        scope.launch {
            val res = ImageUtils.encodeUriToBase64(context, uri)
            draft.isEncodingPhoto = false
            res.onSuccess { encoded ->
                draft.imageBase64 = encoded.base64
                draft.imageUrl = ""
                draft.coverPreset = CoverPreset.CUSTOM
                draft.selectedPresetCode = null
                draft.hasCustomCoverChoice = true
                draft.photoStatusNote = AppLanguageManager.tr(
                    "Foto sedia dimuat naik (${encoded.sizeKb} KB • ${encoded.width}×${encoded.height})",
                    "Photo ready to upload (${encoded.sizeKb} KB • ${encoded.width}×${encoded.height})"
                )
            }.onFailure { err ->
                draft.validationError = err.localizedMessage ?: AppLanguageManager.tr(
                    "Gagal memproses foto daripada peranti.",
                    "Failed to process photo from device."
                )
            }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> handlePickedNewsUri(uri) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handlePickedNewsUri(uri) }

    fun launchNewsPhotoPicker() {
        try {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: ActivityNotFoundException) {
            openDocumentLauncher.launch(arrayOf("image/*"))
        }
    }

    val selectedFormat = draft.selectedFormat
    val editorTitle = when {
        initial != null -> tr("Edit ${selectedFormat.localizedLabel(lang)}", "Edit ${selectedFormat.localizedLabel(lang)}")
        else -> when (selectedFormat) {
            NewsPostFormatType.NEWS_ANNOUNCEMENT -> tr("Tambah Berita / Pengumuman", "Add News / Announcement")
            NewsPostFormatType.DEVOTIONAL -> tr("Tulis Renungan Baharu", "Write New Devotional")
            NewsPostFormatType.OTHERS -> tr("Siaran Baharu (Lain-lain)", "New Post (Others)")
        }
    }

    val horizontalPad = if (isDialogLayout) 18.dp else 16.dp

    Column(modifier = modifier) {
        Surface(
            color = if (isDialogLayout) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            tonalElevation = if (isDialogLayout) 0.dp else 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (isDialogLayout) 18.dp else 8.dp,
                        end = if (isDialogLayout) 18.dp else 16.dp,
                        top = if (isDialogLayout) 16.dp else 10.dp,
                        bottom = 10.dp
                    )
            ) {
                if (!isDialogLayout) {
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("news_editor_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = tr("Kembali", "Back")
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = selectedFormat.containerColor(),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = selectedFormat.icon(),
                            contentDescription = null,
                            tint = selectedFormat.onContainerColor(),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = editorTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("news_editor_dialog_title")
                    )
                    Text(
                        text = selectedFormat.localizedSubtitle(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

        val bodyModifier = if (isDialogLayout) {
            Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPad, vertical = 14.dp)
        } else {
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPad, vertical = 14.dp)
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = bodyModifier
        ) {
            // Mockup Top Row: Category pills + Title on left, Header Image card on right
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = tr("Kategori", "Category"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    NewsFormatSelectorRow(
                        selectedFormat = selectedFormat,
                        lang = lang,
                        onSelectFormat = { format ->
                            draft.switchFormat(format, selectableCategories, selectablePresets)
                        }
                    )
                    OutlinedTextField(
                        value = draft.title,
                        onValueChange = { draft.title = it; draft.validationError = null },
                        label = {
                            Text(
                                when (selectedFormat) {
                                    NewsPostFormatType.NEWS_ANNOUNCEMENT -> tr("Tajuk Berita / Pengumuman *", "News/Announcement Title *")
                                    NewsPostFormatType.DEVOTIONAL -> tr("Tajuk Renungan *", "Devotional Title *")
                                    NewsPostFormatType.OTHERS -> tr("Tajuk Siaran *", "Post Title *")
                                }
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("news_title_input")
                    )
                }

                HeaderImageSlotCard(
                    draft = draft,
                    onClick = { showHeaderImageDialog = true },
                    modifier = Modifier
                        .width(114.dp)
                        .padding(top = 4.dp)
                )
            }

            if (draft.photoStatusNote != null) {
                Text(
                    text = draft.photoStatusNote ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            OutlinedTextField(
                value = draft.summary,
                onValueChange = { draft.summary = it; draft.validationError = null },
                label = {
                    Text(
                        when (selectedFormat) {
                            NewsPostFormatType.NEWS_ANNOUNCEMENT -> tr("Ringkasan Singkat / Kapsyen (Pilihan)", "Brief summary/Caption (Optional)")
                            NewsPostFormatType.DEVOTIONAL -> tr("Tema / Pengenalan Singkat (Pilihan)", "Brief summary/Intro (Optional)")
                            NewsPostFormatType.OTHERS -> tr("Ringkasan Singkat / Kapsyen (Pilihan)", "Brief summary/Caption (Optional)")
                        }
                    )
                },
                placeholder = {
                    Text(
                        tr(
                            "Kosongkan untuk jana automatik daripada kandungan penuh",
                            "Leave blank to auto-generate preview from full content"
                        )
                    )
                },
                maxLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("news_summary_input")
            )

            // Mockup Large Tonal Full Content Container with paragraphs + inline images + italic captions
            NewsFullContentComposerCard(
                draft = draft,
                onOpenInsertImageDialog = { target ->
                    activeInlineImageTarget = target
                }
            )

            OutlinedTextField(
                value = draft.authorName,
                onValueChange = { draft.authorName = it },
                label = {
                    Text(
                        when (selectedFormat) {
                            NewsPostFormatType.DEVOTIONAL -> tr("Penulis / Pelayan Firman", "Author / Minister")
                            else -> tr("Nama Penulis / Sidang Editorial", "Author / Editorial Team")
                        }
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(tr("Tag Bahagian", "Section Tag"), style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                selectableCategories.forEach { item ->
                    val itemCode = item.resolvedCode()
                    FilterChip(
                        selected = draft.categoryCode.equals(itemCode, ignoreCase = true),
                        onClick = {
                            draft.categoryCode = itemCode
                            draft.hasCustomCategoryChoice = true
                        },
                        label = { Text(item.localizedLabel(lang), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(tr("Sematkan sebagai Berita Utama", "Pin as Featured News"), style = MaterialTheme.typography.bodyMedium)
                Switch(checked = draft.pinned, onCheckedChange = { draft.pinned = it })
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(tr("Terbitkan terus kepada Jemaat", "Publish directly to Congregation"), style = MaterialTheme.typography.bodyMedium)
                Switch(checked = draft.published, onCheckedChange = { draft.published = it })
            }

            if (initial != null && initial.published && draft.published) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        tr("Hantar notifikasi kemas kini kepada Jemaat", "Send update notification to Congregation"),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Switch(checked = draft.notifyOnUpdate, onCheckedChange = { draft.notifyOnUpdate = it })
                }
            }

            if (draft.validationError != null) {
                Text(
                    text = draft.validationError ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(Modifier.height(4.dp))
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Surface(
            color = if (isDialogLayout) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                OutlinedButton(
                    onClick = { showPreviewDialog = true },
                    enabled = !isBusy && !draft.isEncodingPhoto,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("news_editor_preview_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr("Pratonton", "Preview"), maxLines = 1)
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(
                    onClick = onDismiss,
                    enabled = !isBusy,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(tr("Batal", "Cancel"), maxLines = 1)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Button(
                    enabled = !isBusy && !draft.isEncodingPhoto,
                    onClick = {
                        val t = draft.title.trim()
                        when {
                            t.isEmpty() -> draft.validationError = AppLanguageManager.tr(
                                "Tajuk siaran wajib diisi.",
                                "Post title is required."
                            )
                            !draft.hasValidContentForSave() -> draft.validationError = AppLanguageManager.tr(
                                "Isi kandungan wajib diisi.",
                                "Post content is required."
                            )
                            draft.totalBase64CharLength() > MAX_NEWS_TOTAL_BASE64_CHARS -> {
                                draft.validationError = AppLanguageManager.tr(
                                    "Jumlah saiz foto terlalu besar untuk disimpan. Kurangkan gambar atau pilih fail yang lebih kecil.",
                                    "Total image size exceeds the post limit. Remove some images or choose smaller photos."
                                )
                            }
                            else -> {
                                val structuredContent = draft.buildStructuredContent()
                                val resolvedSummary = draft.resolvedSummaryForSave()
                                onSave(
                                    t,
                                    resolvedSummary,
                                    structuredContent,
                                    draft.categoryCode,
                                    draft.authorName,
                                    draft.coverPreset,
                                    draft.imageUrl.trim().takeIf { it.isNotBlank() },
                                    draft.imageBase64,
                                    draft.pinned,
                                    draft.published,
                                    initial != null && initial.published && draft.published && draft.notifyOnUpdate
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("save_news_button")
                ) {
                    Text(if (isBusy) tr("Menyimpan…", "Saving…") else tr("Simpan", "Save"))
                }
            }
        }
    }

    if (showHeaderImageDialog) {
        NewsHeaderImagePickerDialog(
            draft = draft,
            onPickGallery = { launchNewsPhotoPicker() },
            onPickFile = { openDocumentLauncher.launch(arrayOf("image/*")) },
            onDismiss = { showHeaderImageDialog = false }
        )
    }

    activeInlineImageTarget?.let { target ->
        NewsInlineImagePickerDialog(
            target = target,
            currentInlineCount = draft.inlineImagesCount(),
            currentTotalBase64Chars = draft.totalBase64CharLength(),
            onDismiss = { activeInlineImageTarget = null },
            onConfirm = { pickedBase64, pickedUrl, caption ->
                when (target) {
                    is InlineImageInsertTarget.AtParagraphCursor -> {
                        draft.insertImageAtParagraphCursor(
                            paragraphId = target.paragraphId,
                            cursorPosition = target.cursorPosition,
                            imageBase64 = pickedBase64,
                            imageUrl = pickedUrl,
                            caption = caption
                        )
                    }
                    is InlineImageInsertTarget.NextToRow -> {
                        draft.addImageNextToRow(
                            rowId = target.rowId,
                            imageBase64 = pickedBase64,
                            imageUrl = pickedUrl,
                            caption = caption
                        )
                    }
                }
                activeInlineImageTarget = null
            }
        )
    }

    if (showPreviewDialog) {
        NewsEditorPreviewDialog(
            draft = draft,
            categories = selectableCategories,
            defaultAuthorName = defaultAuthorName,
            onDismiss = { showPreviewDialog = false }
        )
    }
}

@Composable
private fun HeaderImageSlotCard(
    draft: NewsEditorDraftState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasImage = draft.hasHeaderImage()
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (hasImage) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (hasImage) {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.36f)
            }
        ),
        modifier = modifier
            .height(128.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("news_header_image_picker")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (hasImage) {
                BulletinCoverImage(
                    coverPreset = CoverPreset.CUSTOM,
                    imageUrl = draft.imageUrl.trim().takeIf { it.isNotBlank() },
                    imageBase64 = draft.imageBase64,
                    contentDescription = tr("Pilih gambar utama", "Select header image"),
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.08f),
                                    Color.Black.copy(alpha = 0.62f)
                                )
                            )
                        )
                )
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddPhotoAlternate,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tr("Gambar utama", "Header image"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                        .testTag("news_header_empty_state")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = tr("Tambah gambar utama", "Add header image"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = tr("+ Gambar utama", "+ Header image"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tr("Atau guna Tajuk", "Or Title header"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
