package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.data.DynamicCategoryItem
import com.example.data.moveListItem
import com.example.ui.i18n.AppLanguageManager
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.expressivePressScale
import java.util.Locale

@Composable
fun AdminCategoryManagerView(
    title: String,
    subtitle: String,
    categories: List<DynamicCategoryItem>,
    isBusy: Boolean,
    pageTestTag: String,
    onBack: () -> Unit,
    onSaveCategory: (existingCode: String?, labelMs: String, labelEn: String, onDone: () -> Unit) -> Unit,
    onDeleteCategory: (code: String, onDone: () -> Unit) -> Unit,
    onReorderCategories: ((orderedCodes: List<String>) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<DynamicCategoryItem?>(null) }
    var pendingDeleteCategory by remember { mutableStateOf<DynamicCategoryItem?>(null) }
    val reorderState = rememberReorderableListState(
        items = categories,
        keySelector = { it.resolvedCode() },
        onReorderCommitted = { reordered ->
            onReorderCategories?.invoke(reordered.map { it.resolvedCode() })
        }
    )
    val canReorderRows = onReorderCategories != null && reorderState.displayItems.size > 1

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            state = reorderState.lazyListState,
            userScrollEnabled = reorderState.draggingKey == null,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag(pageTestTag)
        ) {
            item(key = "category_mgr_header") {
                AdminSubPageHeader(
                    title = title,
                    subtitle = subtitle,
                    badgeText = tr("${categories.size} Kategori", "${categories.size} Categories"),
                    onBack = onBack
                )
            }

            item(key = "category_mgr_add_card") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Category,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("Urus Senarai Kategori", "Manage Category List"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = tr(
                                        "Tambah, kemas kini, atau padam kategori. Perubahan disegerakkan secara langsung kepada semua pengguna.",
                                        "Add, edit, or delete categories. Changes sync in real time for all users."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Button(
                            onClick = {
                                editingCategory = null
                                showEditorDialog = true
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_add_category_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(tr("Tambah Kategori Baharu", "Add New Category"))
                        }
                    }
                }
            }

            if (canReorderRows) {
                item(key = "category_mgr_reorder_hint") {
                    CategoryReorderHintBanner(
                        modifier = Modifier.testTag("${pageTestTag}_reorder_hint")
                    )
                }
            }

            itemsIndexed(
                items = reorderState.displayItems,
                key = { _, item -> item.resolvedCode() }
            ) { index, category ->
                val code = category.resolvedCode()
                val primaryLabel = category.localizedLabel(lang)
                val secondaryLabel = if (category.labelMs.equals(category.labelEn, ignoreCase = true)) {
                    code
                } else {
                    "${category.labelMs} / ${category.labelEn}"
                }
                val canDelete = reorderState.displayItems.size > 1 && !isBusy
                val isDragging = reorderState.draggingKey == code
                val dragOffsetY = if (isDragging) reorderState.draggingOffsetY else 0f
                val dragEnabled = canReorderRows && !isBusy && !showEditorDialog && pendingDeleteCategory == null

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = if (isDragging) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    tonalElevation = if (isDragging) 6.dp else 1.dp,
                    shadowElevation = if (isDragging) 6.dp else 0.dp,
                    border = BorderStroke(
                        width = if (isDragging) 1.5.dp else 1.dp,
                        color = if (isDragging) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isDragging) Modifier else Modifier.animateItem())
                        .zIndex(if (isDragging) 2f else 0f)
                        .graphicsLayer {
                            translationY = dragOffsetY
                            scaleX = if (isDragging) 1.02f else 1f
                            scaleY = if (isDragging) 1.02f else 1f
                        }
                        .testTag("admin_category_item_$index")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = if (canReorderRows) 4.dp else 16.dp, top = 8.dp, bottom = 8.dp, end = 6.dp)
                    ) {
                        if (canReorderRows) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .dragHandleToReorder(
                                        state = reorderState,
                                        key = code,
                                        enabled = dragEnabled
                                    )
                                    .testTag("admin_drag_handle_$code")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DragIndicator,
                                    contentDescription = tr("Seret untuk susun", "Drag to reorder"),
                                    tint = if (isDragging) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .longPressDragToReorder(
                                    state = reorderState,
                                    key = code,
                                    enabled = dragEnabled
                                )
                                .padding(vertical = 4.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = primaryLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = secondaryLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                if (!reorderState.isClickSuppressed()) {
                                    editingCategory = category
                                    showEditorDialog = true
                                }
                            },
                            enabled = !isBusy && reorderState.draggingKey == null,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("edit_category_$code")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = tr("Edit $primaryLabel", "Edit $primaryLabel"),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                if (!reorderState.isClickSuppressed()) {
                                    pendingDeleteCategory = category
                                }
                            },
                            enabled = canDelete && reorderState.draggingKey == null,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("delete_category_$code")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = tr("Padam $primaryLabel", "Delete $primaryLabel"),
                                tint = if (canDelete) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                }
                            )
                        }
                    }
                }
            }

            if (categories.size <= 1) {
                item(key = "category_mgr_min_hint") {
                    Text(
                        text = tr(
                            "Sekurang-kurangnya satu kategori mesti dikekalkan.",
                            "At least one category must remain."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }

    if (showEditorDialog) {
        AdminCategoryEditorDialog(
            initial = editingCategory,
            isBusy = isBusy,
            onDismiss = { showEditorDialog = false },
            onSave = { labelMs, labelEn ->
                onSaveCategory(editingCategory?.resolvedCode(), labelMs, labelEn) {
                    showEditorDialog = false
                }
            }
        )
    }

    val deleteTarget = pendingDeleteCategory
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { if (!isBusy) pendingDeleteCategory = null },
            title = { Text(tr("Padam Kategori?", "Delete Category?")) },
            text = {
                Text(
                    tr(
                        "Adakah anda pasti mahu memadam kategori \"${deleteTarget.localizedLabel(lang)}\"? Item sedia ada yang menggunakan kategori ini tidak akan dipadam.",
                        "Are you sure you want to delete the \"${deleteTarget.localizedLabel(lang)}\" category? Existing posts using this category will not be deleted."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val code = deleteTarget.resolvedCode()
                        onDeleteCategory(code) {
                            pendingDeleteCategory = null
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_category_button")
                ) {
                    Text(tr("Padam", "Delete"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteCategory = null },
                    enabled = !isBusy
                ) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }
}

@Composable
private fun AdminCategoryEditorDialog(
    initial: DynamicCategoryItem?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (labelMs: String, labelEn: String) -> Unit
) {
    var labelMs by remember(initial) { mutableStateOf(initial?.labelMs.orEmpty()) }
    var labelEn by remember(initial) { mutableStateOf(initial?.labelEn.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = {
            Text(
                text = if (initial == null) {
                    tr("Tambah Kategori Baharu", "Add New Category")
                } else {
                    tr("Edit Kategori", "Edit Category")
                },
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = labelMs,
                    onValueChange = {
                        labelMs = it.take(60)
                        validationError = null
                    },
                    label = { Text(tr("Nama Kategori (Bahasa Melayu) *", "Category Name (Malay) *")) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_label_ms_input")
                )
                OutlinedTextField(
                    value = labelEn,
                    onValueChange = {
                        labelEn = it.take(60)
                        validationError = null
                    },
                    label = { Text(tr("Nama Kategori (Inggeris - Pilihan)", "Category Name (English - Optional)")) },
                    placeholder = {
                        Text(tr("Guna nama BM jika dikosongkan", "Uses Malay name if left blank"))
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_label_en_input")
                )
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val cleanMs = labelMs.trim()
                    val cleanEn = labelEn.trim().ifBlank { cleanMs }
                    if (cleanMs.isEmpty()) {
                        validationError = AppLanguageManager.tr(
                            "Nama kategori wajib diisi.",
                            "Category name is required."
                        )
                    } else {
                        onSave(cleanMs, cleanEn)
                    }
                },
                modifier = Modifier.testTag("save_category_button")
            ) {
                Text(if (isBusy) tr("Menyimpan…", "Saving…") else tr("Simpan", "Save"))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy
            ) {
                Text(tr("Batal", "Cancel"))
            }
        }
    )
}

@Composable
fun AdminCategoryManagerDialog(
    title: String,
    subtitle: String,
    categories: List<DynamicCategoryItem>,
    isBusy: Boolean,
    dialogTestTag: String,
    onDismiss: () -> Unit,
    onSaveCategory: (existingCode: String?, labelMs: String, labelEn: String, onDone: () -> Unit) -> Unit,
    onDeleteCategory: (code: String, onDone: () -> Unit) -> Unit,
    onReorderCategories: ((orderedCodes: List<String>) -> Unit)? = null,
    onOpenPersonalReorder: (() -> Unit)? = null
) {
    val lang = LocalAppLanguage.current
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<DynamicCategoryItem?>(null) }
    var pendingDeleteCategory by remember { mutableStateOf<DynamicCategoryItem?>(null) }
    val reorderState = rememberReorderableListState(
        items = categories,
        keySelector = { it.resolvedCode() },
        onReorderCommitted = { reordered ->
            onReorderCategories?.invoke(reordered.map { it.resolvedCode() })
        }
    )
    val canReorderRows = onReorderCategories != null && reorderState.displayItems.size > 1

    Dialog(
        onDismissRequest = { if (!isBusy && reorderState.draggingKey == null) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 4.dp,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag(dialogTestTag)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, top = 16.dp, end = 8.dp, bottom = 12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Category,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("${dialogTestTag}_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = tr("Tutup", "Close")
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                LazyColumn(
                    state = reorderState.lazyListState,
                    userScrollEnabled = reorderState.draggingKey == null,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                ) {
                    item(key = "dialog_add_cat") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    editingCategory = null
                                    showEditorDialog = true
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .expressivePressScale(pressedScale = 0.97f)
                                    .testTag("admin_add_category_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("Tambah Kategori", "Add Category"))
                            }

                            if (onOpenPersonalReorder != null && categories.size > 1) {
                                OutlinedButton(
                                    onClick = {
                                        onDismiss()
                                        onOpenPersonalReorder()
                                    },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("admin_open_personal_reorder_button")
                                ) {
                                    Icon(Icons.Filled.SwapVert, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(tr("Susun", "Reorder"))
                                }
                            }
                        }
                    }

                    if (canReorderRows) {
                        item(key = "dialog_reorder_hint") {
                            CategoryReorderHintBanner(
                                modifier = Modifier.testTag("${dialogTestTag}_reorder_hint")
                            )
                        }
                    }

                    itemsIndexed(
                        items = reorderState.displayItems,
                        key = { _, item -> item.resolvedCode() }
                    ) { index, category ->
                        val code = category.resolvedCode()
                        val primaryLabel = category.localizedLabel(lang)
                        val secondaryLabel = if (category.labelMs.equals(category.labelEn, ignoreCase = true)) {
                            code
                        } else {
                            "${category.labelMs} / ${category.labelEn}"
                        }
                        val canDelete = reorderState.displayItems.size > 1 && !isBusy
                        val isDragging = reorderState.draggingKey == code
                        val dragOffsetY = if (isDragging) reorderState.draggingOffsetY else 0f
                        val dragEnabled = canReorderRows && !isBusy && !showEditorDialog && pendingDeleteCategory == null

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (isDragging) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            tonalElevation = if (isDragging) 6.dp else 1.dp,
                            shadowElevation = if (isDragging) 6.dp else 0.dp,
                            border = BorderStroke(
                                width = if (isDragging) 1.5.dp else 1.dp,
                                color = if (isDragging) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (isDragging) Modifier else Modifier.animateItem())
                                .zIndex(if (isDragging) 2f else 0f)
                                .graphicsLayer {
                                    translationY = dragOffsetY
                                    scaleX = if (isDragging) 1.02f else 1f
                                    scaleY = if (isDragging) 1.02f else 1f
                                }
                                .testTag("admin_category_item_$index")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = if (canReorderRows) 4.dp else 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp)
                            ) {
                                if (canReorderRows) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .dragHandleToReorder(
                                                state = reorderState,
                                                key = code,
                                                enabled = dragEnabled
                                            )
                                            .testTag("admin_drag_handle_$code")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DragIndicator,
                                            contentDescription = tr("Seret untuk susun", "Drag to reorder"),
                                            tint = if (isDragging) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                            },
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .longPressDragToReorder(
                                            state = reorderState,
                                            key = code,
                                            enabled = dragEnabled
                                        )
                                        .padding(vertical = 4.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "${index + 1}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = primaryLabel,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = secondaryLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        if (!reorderState.isClickSuppressed()) {
                                            editingCategory = category
                                            showEditorDialog = true
                                        }
                                    },
                                    enabled = !isBusy && reorderState.draggingKey == null,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("edit_category_$code")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = tr("Edit $primaryLabel", "Edit $primaryLabel"),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (!reorderState.isClickSuppressed()) {
                                            pendingDeleteCategory = category
                                        }
                                    },
                                    enabled = canDelete && reorderState.draggingKey == null,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("delete_category_$code")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = tr("Padam $primaryLabel", "Delete $primaryLabel"),
                                        tint = if (canDelete) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (categories.size <= 1) {
                        item(key = "dialog_min_hint") {
                            Text(
                                text = tr(
                                    "Sekurang-kurangnya satu kategori mesti dikekalkan.",
                                    "At least one category must remain."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(tr("Selesai", "Done"))
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        AdminCategoryEditorDialog(
            initial = editingCategory,
            isBusy = isBusy,
            onDismiss = { showEditorDialog = false },
            onSave = { labelMs, labelEn ->
                onSaveCategory(editingCategory?.resolvedCode(), labelMs, labelEn) {
                    showEditorDialog = false
                }
            }
        )
    }

    val deleteTarget = pendingDeleteCategory
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { if (!isBusy) pendingDeleteCategory = null },
            title = { Text(tr("Padam Kategori?", "Delete Category?")) },
            text = {
                Text(
                    tr(
                        "Adakah anda pasti mahu memadam kategori \"${deleteTarget.localizedLabel(lang)}\"? Item sedia ada yang menggunakan kategori ini tidak akan dipadam.",
                        "Are you sure you want to delete the \"${deleteTarget.localizedLabel(lang)}\" category? Existing posts using this category will not be deleted."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val code = deleteTarget.resolvedCode()
                        onDeleteCategory(code) {
                            pendingDeleteCategory = null
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_category_button")
                ) {
                    Text(tr("Padam", "Delete"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteCategory = null },
                    enabled = !isBusy
                ) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }
}

@Composable
private fun CategoryReorderHintBanner(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.DragIndicator,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = tr(
                    "Seret pemegang atau tekan lama item untuk susun semula urutan kategori.",
                    "Drag the handle or long-press any item to rearrange category order."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun UserReorderCategoriesDialog(
    currentCategories: List<DynamicCategoryItem>,
    defaultCategories: List<DynamicCategoryItem>,
    onDismiss: () -> Unit,
    onSaveOrder: (orderedCodes: List<String>) -> Unit,
    onResetOrder: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var draftCategories by remember(currentCategories) { mutableStateOf(currentCategories) }
    val reorderState = rememberReorderableListState(
        items = draftCategories,
        keySelector = { it.resolvedCode() },
        onReorderCommitted = { reordered ->
            draftCategories = reordered
        }
    )
    val canDrag = reorderState.displayItems.size > 1

    val isAlreadyDefault = remember(draftCategories, defaultCategories) {
        draftCategories.map { it.resolvedCode().uppercase(Locale.ROOT) } ==
            defaultCategories.map { it.resolvedCode().uppercase(Locale.ROOT) }
    }

    Dialog(
        onDismissRequest = { if (reorderState.draggingKey == null) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 4.dp,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("user_reorder_categories_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, top = 16.dp, end = 8.dp, bottom = 12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.SwapVert,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Susun Kategori Utama", "Reorder Main Categories"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tr(
                                "Seret pemegang (=) atau guna anak panah untuk susun paparan kategori anda.",
                                "Drag the (=) handle or use arrows to arrange your personal Main tab category order."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = reorderState.draggingKey == null,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("user_reorder_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = tr("Tutup", "Close")
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                LazyColumn(
                    state = reorderState.lazyListState,
                    userScrollEnabled = reorderState.draggingKey == null,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                ) {
                    itemsIndexed(
                        items = reorderState.displayItems,
                        key = { _, item -> item.resolvedCode() }
                    ) { index, category ->
                        val code = category.resolvedCode()
                        val isDragging = reorderState.draggingKey == code
                        val dragOffsetY = if (isDragging) reorderState.draggingOffsetY else 0f
                        val canMoveUp = index > 0 && reorderState.draggingKey == null
                        val canMoveDown = index < reorderState.displayItems.lastIndex && reorderState.draggingKey == null

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (isDragging) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            tonalElevation = if (isDragging) 6.dp else 1.dp,
                            shadowElevation = if (isDragging) 6.dp else 0.dp,
                            border = BorderStroke(
                                width = if (isDragging) 1.5.dp else 1.dp,
                                color = if (isDragging) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (isDragging) Modifier else Modifier.animateItem())
                                .zIndex(if (isDragging) 2f else 0f)
                                .graphicsLayer {
                                    translationY = dragOffsetY
                                    scaleX = if (isDragging) 1.02f else 1f
                                    scaleY = if (isDragging) 1.02f else 1f
                                }
                                .testTag("reorder_category_row_$code")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 4.dp, top = 6.dp, bottom = 6.dp, end = 4.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .dragHandleToReorder(
                                            state = reorderState,
                                            key = code,
                                            enabled = canDrag
                                        )
                                        .testTag("reorder_drag_handle_$code")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DragHandle,
                                        contentDescription = tr("Seret untuk susun", "Drag to reorder"),
                                        tint = if (isDragging) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .longPressDragToReorder(
                                            state = reorderState,
                                            key = code,
                                            enabled = canDrag
                                        )
                                        .padding(vertical = 6.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "${index + 1}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }

                                    Spacer(Modifier.width(12.dp))

                                    Text(
                                        text = category.localizedLabel(lang),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        if (canMoveUp && !reorderState.isClickSuppressed()) {
                                            val updated = moveListItem(draftCategories, index, index - 1)
                                            draftCategories = updated
                                            reorderState.clearPendingAndSync(updated)
                                        }
                                    },
                                    enabled = canMoveUp,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("move_up_category_$code")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowUp,
                                        contentDescription = tr("Naikkan ${category.localizedLabel(lang)}", "Move ${category.localizedLabel(lang)} up")
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        if (canMoveDown && !reorderState.isClickSuppressed()) {
                                            val updated = moveListItem(draftCategories, index, index + 1)
                                            draftCategories = updated
                                            reorderState.clearPendingAndSync(updated)
                                        }
                                    },
                                    enabled = canMoveDown,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("move_down_category_$code")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = tr("Turunkan ${category.localizedLabel(lang)}", "Move ${category.localizedLabel(lang)} down")
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    TextButton(
                        onClick = {
                            draftCategories = defaultCategories
                            reorderState.clearPendingAndSync(defaultCategories)
                            onResetOrder()
                        },
                        enabled = !isAlreadyDefault && reorderState.draggingKey == null,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reset_category_order_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Asal", "Reset"))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = onDismiss,
                            enabled = reorderState.draggingKey == null,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(tr("Batal", "Cancel"))
                        }
                        Button(
                            onClick = {
                                onSaveOrder(reorderState.displayItems.map { it.resolvedCode() })
                            },
                            enabled = reorderState.draggingKey == null,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("save_category_order_button")
                        ) {
                            Text(tr("Simpan", "Save"))
                        }
                    }
                }
            }
        }
    }
}
