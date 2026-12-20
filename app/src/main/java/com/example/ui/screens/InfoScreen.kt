package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.InfoChecklistItem
import com.example.data.InfoEntry
import com.example.data.InfoSection
import com.example.data.UiState
import com.example.ui.components.EditorialSearchBar
import com.example.ui.components.EmptyBulletinState
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ExpressivePageHeader
import com.example.ui.components.KeepBorderlessTextField
import com.example.ui.components.LinkifiedText
import com.example.ui.components.PinchToZoomTextContainer
import com.example.ui.components.longPressDragToReorder
import com.example.ui.components.rememberReorderableListState
import com.example.ui.i18n.AppLanguageManager
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.expressivePressScale

private enum class InfoSubView {
    SECTIONS,
    ENTRIES,
    DETAIL
}

@Composable
fun InfoScreen(
    sections: List<InfoSection>,
    entriesState: UiState<List<InfoEntry>>,
    checklistItemsState: UiState<List<InfoChecklistItem>>,
    isAdmin: Boolean,
    isBusy: Boolean,
    onActiveContextChange: (sectionCode: String?, isChecklistSection: Boolean, isViewingDetail: Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    onEditSection: (InfoSection) -> Unit,
    onDeleteSection: (InfoSection, onDone: () -> Unit) -> Unit,
    onAddEntry: (sectionId: String) -> Unit,
    onEditEntry: (InfoEntry) -> Unit,
    onTogglePinEntry: (InfoEntry) -> Unit,
    onDeleteEntry: (InfoEntry, onDone: () -> Unit) -> Unit,
    onAddChecklistItem: (sectionId: String) -> Unit,
    onQuickAddChecklistItem: (sectionId: String, title: String, sortOrder: Int) -> Unit,
    onEditChecklistItem: (InfoChecklistItem) -> Unit,
    onToggleChecklistItem: (InfoChecklistItem) -> Unit,
    onResetChecklistSection: (sectionId: String, onDone: () -> Unit) -> Unit,
    onDeleteChecklistItem: (InfoChecklistItem, onDone: () -> Unit) -> Unit,
    onReorderSections: (orderedCodes: List<String>) -> Unit = {},
    onReorderEntries: (sectionId: String, orderedEntryIds: List<String>) -> Unit = { _, _ -> },
    onImportEntries: (sectionId: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appLang = LocalAppLanguage.current
    var fontScale by rememberSaveable {
        mutableFloatStateOf(InfoReaderPreferences.getFontScale(context))
    }
    var isBoldText by rememberSaveable {
        mutableStateOf(InfoReaderPreferences.isBoldTextEnabled(context))
    }
    LaunchedEffect(Unit) {
        fontScale = InfoReaderPreferences.getFontScale(context)
        isBoldText = InfoReaderPreferences.isBoldTextEnabled(context)
    }
    val updateFontScale: (Float) -> Unit = { nextScale ->
        fontScale = nextScale.coerceIn(
            InfoReaderPreferences.MIN_FONT_SCALE,
            InfoReaderPreferences.MAX_FONT_SCALE
        )
    }
    val persistFontScale: (Float) -> Unit = { nextScale ->
        val clamped = nextScale.coerceIn(
            InfoReaderPreferences.MIN_FONT_SCALE,
            InfoReaderPreferences.MAX_FONT_SCALE
        )
        fontScale = clamped
        InfoReaderPreferences.setFontScale(context, clamped)
    }

    var selectedSectionCode by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedEntryId by rememberSaveable { mutableStateOf<String?>(null) }
    var entrySearchQuery by rememberSaveable { mutableStateOf("") }

    var pendingDeleteSection by remember { mutableStateOf<InfoSection?>(null) }
    var pendingDeleteEntry by remember { mutableStateOf<InfoEntry?>(null) }
    var pendingDeleteChecklistItem by remember { mutableStateOf<InfoChecklistItem?>(null) }
    var pendingResetChecklistSectionId by remember { mutableStateOf<String?>(null) }

    val allEntries = (entriesState as? UiState.Success)?.data ?: emptyList()
    val allChecklistItems = (checklistItemsState as? UiState.Success)?.data ?: emptyList()

    val activeSection = remember(sections, selectedSectionCode) {
        selectedSectionCode?.let { code ->
            sections.firstOrNull { it.resolvedCode().equals(code, ignoreCase = true) }
        }
    }

    val activeEntry = remember(allEntries, selectedEntryId, activeSection) {
        if (activeSection == null || activeSection.isChecklist() || selectedEntryId == null) null
        else allEntries.firstOrNull {
            it.id == selectedEntryId && it.sectionId.equals(activeSection.resolvedCode(), ignoreCase = true)
        }
    }

    // Keep state consistent if a section or entry was deleted
    LaunchedEffect(sections, selectedSectionCode) {
        if (selectedSectionCode != null &&
            sections.none { it.resolvedCode().equals(selectedSectionCode, ignoreCase = true) }
        ) {
            selectedSectionCode = null
            selectedEntryId = null
            entrySearchQuery = ""
        }
    }
    LaunchedEffect(entriesState, selectedEntryId) {
        if (entriesState is UiState.Success && selectedEntryId != null &&
            entriesState.data.none { it.id == selectedEntryId }
        ) {
            selectedEntryId = null
        }
    }

    val currentView = when {
        activeSection != null && !activeSection.isChecklist() && activeEntry != null -> InfoSubView.DETAIL
        activeSection != null -> InfoSubView.ENTRIES
        else -> InfoSubView.SECTIONS
    }

    LaunchedEffect(activeSection?.resolvedCode(), activeSection?.isChecklist(), currentView) {
        onActiveContextChange(
            activeSection?.resolvedCode(),
            activeSection?.isChecklist() == true,
            currentView == InfoSubView.DETAIL
        )
    }

    if (currentView == InfoSubView.DETAIL) {
        BackHandler { selectedEntryId = null }
    } else if (currentView == InfoSubView.ENTRIES) {
        BackHandler {
            selectedSectionCode = null
            selectedEntryId = null
            entrySearchQuery = ""
        }
    }

    PinchToZoomTextContainer(
        fontScale = fontScale,
        minScale = InfoReaderPreferences.MIN_FONT_SCALE,
        maxScale = InfoReaderPreferences.MAX_FONT_SCALE,
        defaultScale = InfoReaderPreferences.DEFAULT_FONT_SCALE,
        onScaleChange = updateFontScale,
        onScaleCommit = persistFontScale,
        indicatorTopPadding = if (currentView == InfoSubView.SECTIONS) 16.dp else 64.dp,
        indicatorTag = "info_pinch_zoom_indicator",
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize()
        ) {
            AnimatedContent(
                targetState = currentView,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "InfoSubViewTransition",
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
            ) { subView ->
                when (subView) {
                    InfoSubView.SECTIONS -> {
                        InfoSectionListView(
                            sections = sections,
                            allEntries = allEntries,
                            allChecklistItems = allChecklistItems,
                            fontScale = fontScale,
                            isAdmin = isAdmin,
                            isBusy = isBusy,
                            onOpenSection = { section ->
                                selectedSectionCode = section.resolvedCode()
                                selectedEntryId = null
                                entrySearchQuery = ""
                            },
                            onEditSection = onEditSection,
                            onRequestDeleteSection = { pendingDeleteSection = it },
                            onReorderSections = onReorderSections
                        )
                    }

                InfoSubView.ENTRIES -> {
                    val section = activeSection ?: return@AnimatedContent
                    if (section.isChecklist()) {
                        val sectionChecklistItems = remember(allChecklistItems, section) {
                            allChecklistItems.filter {
                                it.sectionId.equals(section.resolvedCode(), ignoreCase = true)
                            }
                        }
                        val filteredChecklistItems = remember(sectionChecklistItems, entrySearchQuery) {
                            val q = entrySearchQuery.trim()
                            if (q.isEmpty()) sectionChecklistItems
                            else sectionChecklistItems.filter { item ->
                                item.title.contains(q, ignoreCase = true) ||
                                    item.note.orEmpty().contains(q, ignoreCase = true)
                            }
                        }
                        InfoChecklistView(
                            section = section,
                            checklistState = checklistItemsState,
                            allSectionItems = sectionChecklistItems,
                            filteredItems = filteredChecklistItems,
                            searchQuery = entrySearchQuery,
                            fontScale = fontScale,
                            isAdmin = isAdmin,
                            isBusy = isBusy,
                            onBack = {
                                selectedSectionCode = null
                                selectedEntryId = null
                                entrySearchQuery = ""
                            },
                            onSearchQueryChange = { entrySearchQuery = it },
                            onEditSection = { onEditSection(section) },
                            onAddItem = { onAddChecklistItem(section.resolvedCode()) },
                            onQuickAddItem = { itemTitle, sortOrder ->
                                onQuickAddChecklistItem(section.resolvedCode(), itemTitle, sortOrder)
                            },
                            onToggleItem = onToggleChecklistItem,
                            onEditItem = onEditChecklistItem,
                            onResetAll = { pendingResetChecklistSectionId = section.resolvedCode() },
                            onRequestDeleteItem = { pendingDeleteChecklistItem = it }
                        )
                    } else {
                        val sectionEntries = remember(allEntries, section, entrySearchQuery) {
                            val q = entrySearchQuery.trim()
                            allEntries.filter { entry ->
                                entry.sectionId.equals(section.resolvedCode(), ignoreCase = true) &&
                                    (q.isEmpty() ||
                                        entry.title.contains(q, ignoreCase = true) ||
                                        entry.subtitle.orEmpty().contains(q, ignoreCase = true) ||
                                        entry.content.contains(q, ignoreCase = true))
                            }
                        }
                        InfoSectionEntriesView(
                            section = section,
                            entriesState = entriesState,
                            filteredEntries = sectionEntries,
                            searchQuery = entrySearchQuery,
                            fontScale = fontScale,
                            isAdmin = isAdmin,
                            isBusy = isBusy,
                            onBack = {
                                selectedSectionCode = null
                                selectedEntryId = null
                                entrySearchQuery = ""
                            },
                            onSearchQueryChange = { entrySearchQuery = it },
                            onOpenEntry = { entry -> selectedEntryId = entry.id },
                            onAddEntry = { onAddEntry(section.resolvedCode()) },
                            onEditEntry = onEditEntry,
                            onTogglePinEntry = onTogglePinEntry,
                            onRequestDeleteEntry = { pendingDeleteEntry = it },
                            onReorderEntries = { orderedIds ->
                                onReorderEntries(section.resolvedCode(), orderedIds)
                            },
                            onImportEntries = { onImportEntries(section.resolvedCode()) }
                        )
                    }
                }

                InfoSubView.DETAIL -> {
                    val section = activeSection ?: return@AnimatedContent
                    val entry = activeEntry ?: return@AnimatedContent
                    InfoEntryDetailView(
                        sectionTitle = section.localizedTitle(appLang),
                        entry = entry,
                        fontScale = fontScale,
                        isBoldText = isBoldText,
                        onFontScaleChange = persistFontScale,
                        onToggleBoldText = {
                            val nextBold = !isBoldText
                            isBoldText = nextBold
                            InfoReaderPreferences.setBoldTextEnabled(context, nextBold)
                        },
                        isAdmin = isAdmin,
                        isBusy = isBusy,
                        onBack = { selectedEntryId = null },
                        onShowMessage = onShowMessage,
                        onEditEntry = { onEditEntry(entry) },
                        onRequestDeleteEntry = { pendingDeleteEntry = entry }
                    )
                }
            }
        }
    }
    }

    pendingDeleteSection?.let { section ->
        val sectionTitle = section.localizedTitle(appLang)
        AlertDialog(
            onDismissRequest = { if (!isBusy) pendingDeleteSection = null },
            title = {
                Text(
                    if (section.isChecklist()) tr("Padam Checklist?", "Delete Checklist?")
                    else tr("Padam Item Senarai?", "Delete List Item?")
                )
            },
            text = {
                Text(
                    tr(
                        "Padam \"$sectionTitle\" serta semua kandungannya daripada tab Info?",
                        "Delete \"$sectionTitle\" and all of its items from the Info tab?"
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSection(section) {
                            pendingDeleteSection = null
                            if (selectedSectionCode.equals(section.resolvedCode(), ignoreCase = true)) {
                                selectedSectionCode = null
                                selectedEntryId = null
                                entrySearchQuery = ""
                            }
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_info_section_button")
                ) {
                    Text(tr("Padam", "Delete"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteSection = null },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("cancel_delete_info_section_button")
                ) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }

    pendingDeleteEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { if (!isBusy) pendingDeleteEntry = null },
            title = { Text(tr("Padam Kandungan?", "Delete Entry?")) },
            text = {
                Text(
                    tr(
                        "Anda pasti mahu memadam \"${entry.title}\"?",
                        "Are you sure you want to delete \"${entry.title}\"?"
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEntry(entry) {
                            pendingDeleteEntry = null
                            if (selectedEntryId == entry.id) {
                                selectedEntryId = null
                            }
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_info_entry_button")
                ) {
                    Text(tr("Padam", "Delete"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteEntry = null },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("cancel_delete_info_entry_button")
                ) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }

    pendingDeleteChecklistItem?.let { item ->
        AlertDialog(
            onDismissRequest = { if (!isBusy) pendingDeleteChecklistItem = null },
            title = { Text(tr("Padam Item Checklist?", "Delete Checklist Item?")) },
            text = {
                Text(
                    tr(
                        "Anda pasti mahu memadam \"${item.title}\"?",
                        "Are you sure you want to delete \"${item.title}\"?"
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteChecklistItem(item) {
                            pendingDeleteChecklistItem = null
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_checklist_item_button")
                ) {
                    Text(tr("Padam", "Delete"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteChecklistItem = null },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("cancel_delete_checklist_item_button")
                ) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }

    pendingResetChecklistSectionId?.let { sectionId ->
        AlertDialog(
            onDismissRequest = { if (!isBusy) pendingResetChecklistSectionId = null },
            title = { Text(tr("Tetap Semula Tanda Checklist?", "Reset Checklist Marks?")) },
            text = {
                Text(
                    tr(
                        "Semua tanda semak dalam senarai ini akan dinyahpilih. Teruskan?",
                        "All checked marks in this checklist will be cleared. Continue?"
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetChecklistSection(sectionId) {
                            pendingResetChecklistSectionId = null
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_reset_checklist_button")
                ) {
                    Text(tr("Reset", "Reset"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingResetChecklistSectionId = null },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("cancel_reset_checklist_button")
                ) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }
}

@Composable
private fun InfoSectionListView(
    sections: List<InfoSection>,
    allEntries: List<InfoEntry>,
    allChecklistItems: List<InfoChecklistItem>,
    fontScale: Float,
    isAdmin: Boolean,
    isBusy: Boolean,
    onOpenSection: (InfoSection) -> Unit,
    onEditSection: (InfoSection) -> Unit,
    onRequestDeleteSection: (InfoSection) -> Unit,
    onReorderSections: (orderedCodes: List<String>) -> Unit
) {
    val appLang = LocalAppLanguage.current
    val canReorder = isAdmin && !isBusy && sections.size > 1
    val reorderState = rememberReorderableListState(
        items = sections,
        keySelector = { it.resolvedCode() },
        onReorderCommitted = { reordered ->
            onReorderSections(reordered.map { it.resolvedCode() })
        }
    )

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            state = reorderState.lazyListState,
            userScrollEnabled = reorderState.draggingKey == null,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = if (isAdmin) 112.dp else 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .testTag("info_sections_list")
        ) {
        item(key = "info_header") {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
            ) {
                ExpressivePageHeader(
                    title = tr("Info & Sumber Gereja", "Church Info & Resources"),
                    subtitle = tr(
                        "Direktori lagu, nota pelayanan & senarai semak gereja",
                        "Song directory, ministry guides & church checklists"
                    )
                )
                if (canReorder) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("info_sections_reorder_hint")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DragIndicator,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tr(
                                "Tekan lama & seret kad untuk susun semula",
                                "Long-press & drag cards to reorder"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        itemsIndexed(
            items = reorderState.displayItems,
            key = { _, item -> item.resolvedCode() }
        ) { index, section ->
            val code = section.resolvedCode()
            val isDragging = reorderState.draggingKey == code
            val dragOffsetY = if (isDragging) reorderState.draggingOffsetY else 0f
            val isChecklist = section.isChecklist()
            val entryCount = remember(allEntries, allChecklistItems, code, isChecklist) {
                if (isChecklist) {
                    allChecklistItems.count { it.sectionId.equals(code, ignoreCase = true) }
                } else {
                    allEntries.count { it.sectionId.equals(code, ignoreCase = true) }
                }
            }
            val checkedCount = remember(allChecklistItems, code, isChecklist) {
                if (isChecklist) {
                    allChecklistItems.count { it.sectionId.equals(code, ignoreCase = true) && it.checked }
                } else {
                    0
                }
            }
            val previewItems = remember(allChecklistItems, code, isChecklist) {
                if (!isChecklist) emptyList()
                else {
                    val items = allChecklistItems.filter {
                        it.sectionId.equals(code, ignoreCase = true)
                    }
                    (items.filter { !it.checked } + items.filter { it.checked }).take(3)
                }
            }
            val isLyrics = !isChecklist && (
                code.equals(InfoSection.CODE_LYRICS, ignoreCase = true) ||
                    section.titleMs.contains("lirik", ignoreCase = true) ||
                    section.titleEn.contains("lyric", ignoreCase = true)
                )

            val accentColor = if (isChecklist) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.primary
            }
            val icon: ImageVector = when {
                isChecklist -> Icons.Filled.Checklist
                isLyrics -> Icons.Filled.LibraryMusic
                index == 1 -> Icons.AutoMirrored.Filled.MenuBook
                else -> Icons.Filled.Info
            }

            val cardModifier = Modifier
                .then(if (isDragging) Modifier else Modifier.animateItem())
                .zIndex(if (isDragging) 10f else 0f)
                .graphicsLayer {
                    translationY = dragOffsetY
                    if (isDragging) {
                        scaleX = 1.02f
                        scaleY = 1.02f
                    }
                }
                .longPressDragToReorder(
                    state = reorderState,
                    key = code,
                    enabled = canReorder
                )

            RectangularInfoRowCard(
                section = section,
                title = section.localizedTitle(appLang),
                description = section.localizedDescription(appLang),
                isChecklist = isChecklist,
                entryCount = entryCount,
                checkedCount = checkedCount,
                previewItems = previewItems,
                icon = icon,
                accentColor = accentColor,
                fontScale = fontScale,
                isAdmin = isAdmin,
                canDelete = sections.size > 1,
                isBusy = isBusy,
                isDragging = isDragging,
                showDragHint = canReorder,
                cardModifier = cardModifier,
                onClick = {
                    if (!reorderState.isClickSuppressed()) {
                        onOpenSection(section)
                    }
                },
                onEdit = { onEditSection(section) },
                onDelete = { onRequestDeleteSection(section) }
            )
        }
    }
    }
}

@Composable
private fun RectangularInfoRowCard(
    section: InfoSection,
    title: String,
    description: String,
    isChecklist: Boolean,
    entryCount: Int,
    checkedCount: Int,
    previewItems: List<InfoChecklistItem>,
    icon: ImageVector,
    accentColor: Color,
    fontScale: Float,
    isAdmin: Boolean,
    canDelete: Boolean,
    isBusy: Boolean,
    isDragging: Boolean,
    showDragHint: Boolean,
    cardModifier: Modifier = Modifier,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val code = section.resolvedCode()
    val listScale = fontScale.coerceIn(0.85f, 1.35f)
    var showOverflowMenu by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isDragging) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        tonalElevation = if (isDragging) 4.dp else 1.dp,
        shadowElevation = if (isDragging) 10.dp else 1.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (isDragging) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            }
        ),
        modifier = cardModifier
            .fillMaxWidth()
            .expressivePressScale(enabled = !isDragging, pressedScale = 0.985f)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("info_section_card_$code")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                if (showDragHint) {
                    Icon(
                        imageVector = Icons.Filled.DragIndicator,
                        contentDescription = tr(
                            "Tekan lama dan seret untuk susun semula",
                            "Long-press and drag to reorder"
                        ),
                        tint = if (isDragging) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        },
                        modifier = Modifier
                            .size(20.dp)
                            .testTag("drag_handle_info_section_$code")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = accentColor,
                    modifier = Modifier.size(50.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = (16f * listScale).sp,
                                lineHeight = (22f * listScale).sp
                            ),
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isChecklist) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accentColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = tr("Checklist", "Checklist"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        ) {
                            Text(
                                text = if (isChecklist) "$checkedCount/$entryCount" else "$entryCount",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (isChecklist && previewItems.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            previewItems.forEach { item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (item.checked) {
                                            Icons.Filled.CheckBox
                                        } else {
                                            Icons.Filled.CheckBoxOutlineBlank
                                        },
                                        contentDescription = null,
                                        tint = if (item.checked) {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                        } else {
                                            accentColor
                                        },
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = (12f * listScale).sp,
                                            lineHeight = (16f * listScale).sp
                                        ),
                                        textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                                        color = if (item.checked) {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (entryCount > previewItems.size) {
                                val remaining = entryCount - previewItems.size
                                Text(
                                    text = tr("+$remaining item lagi", "+$remaining more"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = description.ifBlank {
                                if (isChecklist) {
                                    tr("Ketik untuk membuka senarai semak", "Tap to open checklist")
                                } else {
                                    tr("Ketik untuk membuka senarai kandungan", "Tap to open list content")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = (12f * listScale).sp,
                                lineHeight = (17f * listScale).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (isAdmin) {
                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            enabled = !isBusy,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("overflow_info_section_$code")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = tr("Tindakan lain untuk $title", "More actions for $title"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                            shape = MaterialTheme.shapes.medium,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ) {
                            DropdownMenuItem(
                                text = { Text(tr("Edit", "Edit")) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onEdit()
                                },
                                enabled = !isBusy,
                                modifier = Modifier.testTag("edit_info_section_$code")
                            )
                            if (canDelete) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = tr("Padam", "Delete"),
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        onDelete()
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.testTag("delete_info_section_$code")
                                )
                            }
                        }
                    }
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoChecklistView(
    section: InfoSection,
    checklistState: UiState<List<InfoChecklistItem>>,
    allSectionItems: List<InfoChecklistItem>,
    filteredItems: List<InfoChecklistItem>,
    searchQuery: String,
    fontScale: Float,
    isAdmin: Boolean,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onEditSection: () -> Unit,
    onAddItem: () -> Unit,
    onQuickAddItem: (title: String, sortOrder: Int) -> Unit,
    onToggleItem: (InfoChecklistItem) -> Unit,
    onEditItem: (InfoChecklistItem) -> Unit,
    onResetAll: () -> Unit,
    onRequestDeleteItem: (InfoChecklistItem) -> Unit
) {
    val appLang = LocalAppLanguage.current
    val sectionTitle = section.localizedTitle(appLang)
    val sectionDescription = section.localizedDescription(appLang).trim()
    val totalCount = allSectionItems.size
    val checkedCount = allSectionItems.count { it.checked }
    val progressRatio = if (totalCount == 0) 0f else checkedCount.toFloat() / totalCount.toFloat()

    val activeItems = remember(filteredItems) { filteredItems.filter { !it.checked } }
    val tickedItems = remember(filteredItems) { filteredItems.filter { it.checked } }
    var showTickedItems by rememberSaveable(section.resolvedCode()) { mutableStateOf(true) }
    var quickAddText by rememberSaveable(section.resolvedCode()) { mutableStateOf("") }
    val nextSortOrder = remember(allSectionItems) {
        (allSectionItems.maxOfOrNull { it.sortOrder } ?: -1) + 1
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("info_checklist_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = tr("Kembali ke senarai Info", "Back to Info list")
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = sectionTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tr(
                                "$checkedCount / $totalCount selesai",
                                "$checkedCount / $totalCount completed"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isAdmin) {
                        IconButton(
                            onClick = onEditSection,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("info_checklist_edit_section_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = tr("Edit tajuk checklist", "Edit checklist title"),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (isAdmin && checkedCount > 0) {
                        TextButton(
                            onClick = onResetAll,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("info_checklist_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(tr("Reset", "Reset"))
                        }
                    }
                }
                if (totalCount > 0) {
                    LinearProgressIndicator(
                        progress = { progressRatio },
                        color = MaterialTheme.colorScheme.tertiary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                    )
                }
            }
        }

        EditorialSearchBar(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = tr("Cari item checklist...", "Search checklist items..."),
            testTagName = "info_checklist_search_input",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )

        when (checklistState) {
            is UiState.Loading -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                ErrorStateCard(
                    message = checklistState.message,
                    modifier = Modifier.padding(16.dp)
                )
            }
            is UiState.Success -> {
                if (filteredItems.isEmpty() && (!isAdmin || searchQuery.isNotBlank())) {
                    EmptyBulletinState(
                        icon = Icons.Filled.Checklist,
                        title = if (searchQuery.isNotBlank()) {
                            tr("Tiada item sepadan", "No matching items")
                        } else {
                            tr("Belum ada item checklist", "No checklist items yet")
                        },
                        description = if (searchQuery.isNotBlank()) {
                            tr(
                                "Cuba kata kunci carian yang lain.",
                                "Try a different search keyword."
                            )
                        } else {
                            tr(
                                "Senarai semak akan dipaparkan di sini sebaik sahaja Admin menambahkannya.",
                                "Checklist items will appear here once added by Admin."
                            )
                        },
                        isAdmin = false,
                        primaryActionLabel = tr("Tambah Item", "Add Item"),
                        onPrimaryAction = onAddItem,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 2.dp,
                            bottom = if (isAdmin) 104.dp else 28.dp
                        ),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("info_checklist_items_list")
                    ) {
                        item(key = "keep_checklist_note_card") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                tonalElevation = 1.dp,
                                shadowElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp)
                                ) {
                                    if (sectionDescription.isNotEmpty()) {
                                        val descScale = fontScale.coerceIn(0.85f, 1.4f)
                                        Text(
                                            text = sectionDescription,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = (14f * descScale).sp,
                                                lineHeight = (20f * descScale).sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                        )
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        )
                                    }

                                    // Active (unticked) items
                                    activeItems.forEach { item ->
                                        androidx.compose.runtime.key(item.id) {
                                            KeepChecklistItemRow(
                                                item = item,
                                                fontScale = fontScale,
                                                isAdmin = isAdmin,
                                                isBusy = isBusy,
                                                onToggle = { onToggleItem(item) },
                                                onEdit = { onEditItem(item) },
                                                onDelete = { onRequestDeleteItem(item) }
                                            )
                                        }
                                    }

                                    // Inline Keep-style "+ Item senarai" quick-add row for Admin
                                    if (isAdmin && searchQuery.isBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .padding(start = 14.dp, end = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            KeepBorderlessTextField(
                                                value = quickAddText,
                                                onValueChange = { quickAddText = it.take(160) },
                                                placeholder = tr("Item senarai baharu...", "New list item..."),
                                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                                    color = MaterialTheme.colorScheme.onSurface
                                                ),
                                                imeAction = ImeAction.Done,
                                                onImeAction = {
                                                    val clean = quickAddText.trim()
                                                    if (clean.isNotEmpty() && !isBusy) {
                                                        onQuickAddItem(clean, nextSortOrder)
                                                        quickAddText = ""
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(vertical = 10.dp)
                                                    .testTag("info_checklist_quick_add_input")
                                            )
                                            if (quickAddText.isNotBlank()) {
                                                IconButton(
                                                    onClick = {
                                                        val clean = quickAddText.trim()
                                                        if (clean.isNotEmpty()) {
                                                            onQuickAddItem(clean, nextSortOrder)
                                                            quickAddText = ""
                                                        }
                                                    },
                                                    enabled = !isBusy,
                                                    modifier = Modifier.testTag("info_checklist_quick_add_submit")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Add,
                                                        contentDescription = tr("Tambah item", "Add item"),
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Collapsible Ticked items section (Google Keep style)
                                    if (tickedItems.isNotEmpty()) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clickable { showTickedItems = !showTickedItems }
                                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                                .testTag("info_checklist_ticked_toggle")
                                        ) {
                                            Icon(
                                                imageVector = if (showTickedItems) {
                                                    Icons.Filled.KeyboardArrowUp
                                                } else {
                                                    Icons.Filled.KeyboardArrowDown
                                                },
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = tr(
                                                    "${tickedItems.size} item selesai",
                                                    "${tickedItems.size} ticked items"
                                                ),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        AnimatedVisibility(visible = showTickedItems) {
                                            Column {
                                                tickedItems.forEach { item ->
                                                    androidx.compose.runtime.key(item.id) {
                                                        KeepChecklistItemRow(
                                                            item = item,
                                                            fontScale = fontScale,
                                                            isAdmin = isAdmin,
                                                            isBusy = isBusy,
                                                            onToggle = { onToggleItem(item) },
                                                            onEdit = { onEditItem(item) },
                                                            onDelete = { onRequestDeleteItem(item) }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeepChecklistItemRow(
    item: InfoChecklistItem,
    fontScale: Float,
    isAdmin: Boolean,
    isBusy: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val itemScale = fontScale.coerceIn(0.85f, 1.45f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(
                if (isAdmin && !isBusy) Modifier.clickable(onClick = onToggle)
                else Modifier
            )
            .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
            .testTag("info_checklist_item_card_${item.id}")
    ) {
        if (isAdmin) {
            Checkbox(
                checked = item.checked,
                onCheckedChange = { if (!isBusy) onToggle() },
                enabled = !isBusy,
                modifier = Modifier.testTag("checklist_item_checkbox_${item.id}")
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (item.checked) {
                        Icons.Filled.CheckBox
                    } else {
                        Icons.Filled.CheckBoxOutlineBlank
                    },
                    contentDescription = if (item.checked) {
                        tr("Selesai", "Completed")
                    } else {
                        tr("Belum selesai", "Not yet completed")
                    },
                    tint = if (item.checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 6.dp, horizontal = 2.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = (16f * itemScale).sp,
                    lineHeight = (22f * itemScale).sp
                ),
                fontWeight = if (item.checked) FontWeight.Normal else FontWeight.Medium,
                textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                color = if (item.checked) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
            val noteText = item.note?.trim()?.takeIf { it.isNotEmpty() }
            if (noteText != null) {
                Text(
                    text = noteText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = (12f * itemScale).sp,
                        lineHeight = (17f * itemScale).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (isAdmin) {
            IconButton(
                onClick = onEdit,
                enabled = !isBusy,
                modifier = Modifier.testTag("edit_checklist_item_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = tr("Edit", "Edit"),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                enabled = !isBusy,
                modifier = Modifier.testTag("delete_checklist_item_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = tr("Padam", "Delete"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun InfoSectionEntriesView(
    section: InfoSection,
    entriesState: UiState<List<InfoEntry>>,
    filteredEntries: List<InfoEntry>,
    searchQuery: String,
    fontScale: Float,
    isAdmin: Boolean,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenEntry: (InfoEntry) -> Unit,
    onAddEntry: () -> Unit,
    onEditEntry: (InfoEntry) -> Unit,
    onTogglePinEntry: (InfoEntry) -> Unit,
    onRequestDeleteEntry: (InfoEntry) -> Unit,
    onReorderEntries: (orderedEntryIds: List<String>) -> Unit,
    onImportEntries: () -> Unit = {}
) {
    val appLang = LocalAppLanguage.current
    val sectionTitle = section.localizedTitle(appLang)
    val isLyrics = section.resolvedCode().equals(InfoSection.CODE_LYRICS, ignoreCase = true) ||
        section.titleMs.contains("lirik", ignoreCase = true) ||
        section.titleEn.contains("lyric", ignoreCase = true)

    Column(modifier = Modifier.fillMaxSize()) {
        // In-tab sub-header with Back button
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("info_entries_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("Kembali ke senarai Info", "Back to Info list")
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tr(
                            "${filteredEntries.size} tajuk disenaraikan",
                            "${filteredEntries.size} titles listed"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isAdmin) {
                    IconButton(
                        onClick = onImportEntries,
                        enabled = !isBusy,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("info_import_entries_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.UploadFile,
                            contentDescription = tr("Import daripada fail .txt atau .docx", "Import from .txt or .docx file"),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    FilledTonalButton(
                        onClick = onAddEntry,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("info_add_entry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isLyrics) tr("Tambah Lirik", "Add Lyric") else tr("Tambah", "Add"))
                    }
                }
            }
        }

        EditorialSearchBar(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = if (isLyrics) {
                tr("Cari tajuk lagu atau lirik...", "Search song title or lyrics...")
            } else {
                tr("Cari tajuk atau kandungan...", "Search title or content...")
            },
            testTagName = "info_entries_search_input",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )

        when (entriesState) {
            is UiState.Loading -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                ErrorStateCard(
                    message = entriesState.message,
                    modifier = Modifier.padding(16.dp)
                )
            }
            is UiState.Success -> {
                if (filteredEntries.isEmpty()) {
                    EmptyBulletinState(
                        icon = if (isLyrics) Icons.Filled.LibraryMusic else Icons.AutoMirrored.Filled.MenuBook,
                        title = if (searchQuery.isNotBlank()) {
                            tr("Tiada tajuk sepadan", "No matching titles")
                        } else if (isLyrics) {
                            tr("Belum ada lirik lagu", "No lyrics added yet")
                        } else {
                            tr("Belum ada kandungan", "No entries added yet")
                        },
                        description = if (isAdmin) {
                            tr(
                                "Tekan butang Tambah untuk menaip tajuk dan kandungan penuh secara manual.",
                                "Tap Add to manually enter a title and full text."
                            )
                        } else {
                            tr(
                                "Senarai akan dipaparkan di sini sebaik sahaja Admin menambahkannya.",
                                "Items will appear here once added by Admin."
                            )
                        },
                        isAdmin = isAdmin && searchQuery.isBlank(),
                        primaryActionLabel = if (isLyrics) tr("Tambah Lirik Pertama", "Add First Lyric") else tr("Tambah Tajuk", "Add Title"),
                        onPrimaryAction = onAddEntry,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
                    )
                } else {
                    val canReorderEntries = isAdmin && !isBusy && searchQuery.isBlank() && filteredEntries.size > 1
                    val entriesReorderState = rememberReorderableListState(
                        items = filteredEntries,
                        keySelector = { it.id },
                        canSwap = { from, to -> from.pinned == to.pinned },
                        onReorderCommitted = { reordered ->
                            onReorderEntries(reordered.map { it.id })
                        }
                    )

                    LazyColumn(
                        state = entriesReorderState.lazyListState,
                        userScrollEnabled = entriesReorderState.draggingKey == null,
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 2.dp,
                            bottom = if (isAdmin) 112.dp else 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("info_entries_list")
                    ) {
                        if (canReorderEntries) {
                            item(key = "info_entries_reorder_hint") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 2.dp)
                                        .testTag("info_entries_reorder_hint")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DragIndicator,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = tr(
                                            "Tekan lama & seret untuk susun semula",
                                            "Long-press & drag to reorder"
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        itemsIndexed(
                            items = entriesReorderState.displayItems,
                            key = { _, entry -> entry.id }
                        ) { _, entry ->
                            val isDragging = entriesReorderState.draggingKey == entry.id
                            val dragOffsetY = if (isDragging) entriesReorderState.draggingOffsetY else 0f
                            val cardModifier = Modifier
                                .then(if (isDragging) Modifier else Modifier.animateItem())
                                .zIndex(if (isDragging) 10f else 0f)
                                .graphicsLayer {
                                    translationY = dragOffsetY
                                    if (isDragging) {
                                        scaleX = 1.02f
                                        scaleY = 1.02f
                                    }
                                }
                                .longPressDragToReorder(
                                    state = entriesReorderState,
                                    key = entry.id,
                                    enabled = canReorderEntries
                                )

                            InfoEntryTitleRowCard(
                                entry = entry,
                                isLyrics = isLyrics,
                                fontScale = fontScale,
                                isAdmin = isAdmin,
                                isBusy = isBusy,
                                isDragging = isDragging,
                                showDragHint = canReorderEntries,
                                cardModifier = cardModifier,
                                onClick = {
                                    if (!entriesReorderState.isClickSuppressed()) {
                                        onOpenEntry(entry)
                                    }
                                },
                                onTogglePin = { onTogglePinEntry(entry) },
                                onEdit = { onEditEntry(entry) },
                                onDelete = { onRequestDeleteEntry(entry) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoEntryTitleRowCard(
    entry: InfoEntry,
    isLyrics: Boolean,
    fontScale: Float,
    isAdmin: Boolean,
    isBusy: Boolean,
    isDragging: Boolean,
    showDragHint: Boolean,
    cardModifier: Modifier = Modifier,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val rowScale = fontScale.coerceIn(0.85f, 1.4f)
    var showOverflowMenu by remember { mutableStateOf(false) }

    Surface(
        shape = if (isDragging) RoundedCornerShape(12.dp) else RoundedCornerShape(0.dp),
        color = when {
            isDragging -> MaterialTheme.colorScheme.surfaceContainerLow
            entry.pinned -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.16f)
            else -> Color.Transparent
        },
        shadowElevation = if (isDragging) 8.dp else 0.dp,
        modifier = cardModifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("info_entry_card_${entry.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 0.dp, end = 0.dp, top = 12.dp, bottom = 12.dp)
            ) {
                if (showDragHint) {
                    Icon(
                        imageVector = Icons.Filled.DragIndicator,
                        contentDescription = tr(
                            "Tekan lama dan seret untuk susun semula",
                            "Long-press and drag to reorder"
                        ),
                        tint = if (isDragging) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        },
                        modifier = Modifier
                            .size(18.dp)
                            .testTag("drag_handle_info_entry_${entry.id}")
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isLyrics) Icons.Filled.LibraryMusic else Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (entry.pinned) {
                            Icon(
                                imageVector = Icons.Filled.PushPin,
                                contentDescription = tr("Disematkan", "Pinned"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = (16f * rowScale).sp,
                                lineHeight = (22f * rowScale).sp
                            ),
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    val secondaryText = entry.subtitle?.takeIf { it.isNotBlank() }
                        ?: entry.content.lineSequence().firstOrNull { it.isNotBlank() }?.trim()
                    if (!secondaryText.isNullOrBlank()) {
                        Text(
                            text = secondaryText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = (12f * rowScale).sp,
                                lineHeight = (16f * rowScale).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (isAdmin) {
                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            enabled = !isBusy,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("overflow_info_entry_${entry.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = tr("Tindakan lain", "More actions"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                            shape = MaterialTheme.shapes.medium,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (entry.pinned) tr("Nyahsemat", "Unpin") else tr("Semat", "Pin")
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (entry.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onTogglePin()
                                },
                                enabled = !isBusy,
                                modifier = Modifier.testTag("pin_info_entry_${entry.id}")
                            )
                            DropdownMenuItem(
                                text = { Text(tr("Edit", "Edit")) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onEdit()
                                },
                                enabled = !isBusy,
                                modifier = Modifier.testTag("edit_info_entry_${entry.id}")
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = tr("Padam", "Delete"),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onDelete()
                                },
                                enabled = !isBusy,
                                modifier = Modifier.testTag("delete_info_entry_${entry.id}")
                            )
                        }
                    }
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!isDragging) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )
            }
        }
    }
}

@Composable
private fun InfoEntryDetailView(
    sectionTitle: String,
    entry: InfoEntry,
    fontScale: Float,
    isBoldText: Boolean,
    onFontScaleChange: (Float) -> Unit,
    onToggleBoldText: () -> Unit,
    isAdmin: Boolean,
    isBusy: Boolean,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    onEditEntry: () -> Unit,
    onRequestDeleteEntry: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val titleScale = 1f + (fontScale - 1f) * 0.55f

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("info_detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("Kembali", "Back")
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        onFontScaleChange(fontScale - 0.12f)
                    },
                    modifier = Modifier.testTag("info_detail_font_decrease")
                ) {
                    Text(
                        text = "A-",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = {
                        onFontScaleChange(fontScale + 0.12f)
                    },
                    modifier = Modifier.testTag("info_detail_font_increase")
                ) {
                    Text(
                        text = "A+",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onToggleBoldText,
                    modifier = Modifier.testTag("info_detail_bold_toggle")
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isBoldText) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.FormatBold,
                                contentDescription = tr("Tebalkan teks", "Bold text"),
                                tint = if (isBoldText) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
                IconButton(
                    onClick = {
                        val copyText = buildString {
                            append(entry.title)
                            entry.subtitle?.takeIf { it.isNotBlank() }?.let {
                                append("\n").append(it)
                            }
                            append("\n\n").append(entry.content)
                        }
                        clipboard.setText(AnnotatedString(copyText))
                        onShowMessage(AppLanguageManager.tr("Teks berjaya disalin.", "Text copied to clipboard."))
                    },
                    modifier = Modifier.testTag("info_detail_copy_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = tr("Salin teks", "Copy text")
                    )
                }
            }
        }

        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                SelectionContainer {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = (24f * titleScale).sp,
                                lineHeight = (30f * titleScale).sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!entry.subtitle.isNullOrBlank()) {
                            LinkifiedText(
                                text = entry.subtitle,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = (14f * titleScale).sp,
                                    lineHeight = (20f * titleScale).sp
                                ),
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        val contentWeight = if (isBoldText) FontWeight.Bold else FontWeight.Normal
                        LinkifiedText(
                            text = entry.content,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = contentWeight,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = FontFamily.SansSerif,
                                fontSize = (17f * fontScale).sp,
                                lineHeight = (27f * fontScale).sp,
                                fontWeight = contentWeight
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("info_detail_content_text")
                        )
                    }
                }
            }

            if (isAdmin) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onEditEntry,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("info_detail_edit_button")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("Edit", "Edit"))
                    }
                    OutlinedButton(
                        onClick = onRequestDeleteEntry,
                        enabled = !isBusy,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("info_detail_delete_button")
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("Padam", "Delete"))
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
        }
    }
}
