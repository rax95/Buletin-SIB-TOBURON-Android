package com.example.ui.components

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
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

    val horizontalPad = if (isDialogLayout) 20.dp else 16.dp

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
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (isDialogLayout) 20.dp else 8.dp,
                        end = if (isDialogLayout) 20.dp else 16.dp,
                        top = if (isDialogLayout) 18.dp else 10.dp,
                        bottom = 10.dp
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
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

                NewsFormatSelectorRow(
                    selectedFormat = selectedFormat,
                    lang = lang,
                    onSelectFormat = { format ->
                        draft.switchFormat(format, selectableCategories, selectablePresets)
                    },
                    modifier = Modifier.padding(start = if (isDialogLayout) 0.dp else 8.dp)
                )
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = bodyModifier
        ) {
            OutlinedTextField(
                value = draft.title,
                onValueChange = { draft.title = it; draft.validationError = null },
                label = {
                    Text(
                        when (selectedFormat) {
                            NewsPostFormatType.NEWS_ANNOUNCEMENT -> tr("Tajuk Berita / Pengumuman *", "News / Announcement Title *")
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

            OutlinedTextField(
                value = draft.summary,
                onValueChange = { draft.summary = it; draft.validationError = null },
                label = {
                    Text(
                        when (selectedFormat) {
                            NewsPostFormatType.NEWS_ANNOUNCEMENT -> tr("Ringkasan Berita / Pengumuman *", "Brief Summary *")
                            NewsPostFormatType.DEVOTIONAL -> tr("Tema / Pengenalan Singkat *", "Theme / Brief Intro *")
                            NewsPostFormatType.OTHERS -> tr("Ringkasan Singkat *", "Short Summary *")
                        }
                    )
                },
                maxLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("news_summary_input")
            )

            NewsFormatStructuredEditorCard(draft = draft)

            OutlinedTextField(
                value = draft.bodyContent,
                onValueChange = { draft.bodyContent = it; draft.validationError = null },
                label = {
                    Text(
                        when (selectedFormat) {
                            NewsPostFormatType.NEWS_ANNOUNCEMENT -> tr("Isi Lengkap Warta / Pengumuman *", "Full Bulletin / Announcement Content *")
                            NewsPostFormatType.DEVOTIONAL -> tr("Isi Renungan *", "Devotional Reflection *")
                            NewsPostFormatType.OTHERS -> tr("Kandungan Siaran *", "Post Content *")
                        }
                    )
                },
                minLines = 4,
                maxLines = 9,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("news_content_input")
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

            Text(tr("Kategori", "Category"), style = MaterialTheme.typography.labelLarge)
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

            Text(tr("Gambar Sampul", "Cover Image"), style = MaterialTheme.typography.labelLarge)
            BulletinCoverImage(
                coverPreset = draft.coverPreset,
                imageUrl = draft.imageUrl.takeIf { it.isNotBlank() },
                imageBase64 = draft.imageBase64,
                contentDescription = tr("Pratonton sampul", "Cover preview"),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(12.dp))
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = { launchNewsPhotoPicker() },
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
                    onClick = { openDocumentLauncher.launch(arrayOf("image/*")) },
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
            if (draft.photoStatusNote != null) {
                Text(
                    text = draft.photoStatusNote ?: "",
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
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !isBusy,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(tr("Batal", "Cancel"))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    enabled = !isBusy && !draft.isEncodingPhoto,
                    onClick = {
                        val t = draft.title.trim()
                        val s = draft.summary.trim()
                        val b = draft.bodyContent.trim()
                        when {
                            t.isEmpty() -> draft.validationError = AppLanguageManager.tr(
                                "Tajuk siaran wajib diisi.",
                                "Post title is required."
                            )
                            s.isEmpty() -> draft.validationError = AppLanguageManager.tr(
                                "Ringkasan siaran wajib diisi.",
                                "Post summary is required."
                            )
                            b.isEmpty() -> draft.validationError = AppLanguageManager.tr(
                                "Isi kandungan wajib diisi.",
                                "Post content is required."
                            )
                            else -> {
                                onSave(
                                    t,
                                    s,
                                    draft.buildStructuredContent(),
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
}
