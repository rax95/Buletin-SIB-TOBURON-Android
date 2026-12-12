package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChurchSchedule
import com.example.data.DynamicCategoryItem
import com.example.data.UiState
import com.example.data.resolveScheduleCategoryLabel
import com.example.ui.components.AdminCategoryManagerDialog
import com.example.ui.components.CategoryChooserActionPill
import com.example.ui.components.CategoryFilterRow
import com.example.ui.components.EmptyBulletinState
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ExpressivePageHeader
import com.example.ui.components.IbadahAhadSibttDisplayData
import com.example.ui.components.IbadahAhadSibttField
import com.example.ui.components.LinkifiedText
import com.example.ui.components.extractIbadahAhadSibttDisplayData
import com.example.ui.components.formatScheduleTimeDisplay
import com.example.ui.components.formatScheduleTitleDisplay
import com.example.ui.components.parseIbadahAhadSibttDescription
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.expressivePressScale
import com.google.firebase.Timestamp
import kotlin.math.abs

@Composable
fun SchedulesScreen(
    schedulesState: UiState<List<ChurchSchedule>>,
    categories: List<DynamicCategoryItem>,
    selectedCategory: String?,
    bookmarkedIds: Set<String>,
    isAdmin: Boolean,
    isBusy: Boolean,
    isExpandedScreen: Boolean,
    focusedScheduleId: String?,
    onConsumeFocusedSchedule: () -> Unit,
    onSelectCategory: (String?) -> Unit,
    onSaveCategory: (existingCode: String?, labelMs: String, labelEn: String, onDone: () -> Unit) -> Unit = { _, _, _, onDone -> onDone() },
    onDeleteCategory: (code: String, onDone: () -> Unit) -> Unit = { _, onDone -> onDone() },
    onReorderCategories: (orderedCodes: List<String>) -> Unit = {},
    onToggleBookmark: (ChurchSchedule) -> Unit,
    onCopySchedule: (ChurchSchedule) -> Unit = {},
    onTogglePinSchedule: (ChurchSchedule) -> Unit,
    onToggleFeaturedInNews: (ChurchSchedule) -> Unit,
    onEditSchedule: (ChurchSchedule) -> Unit,
    onDeleteSchedule: (ChurchSchedule, onDone: () -> Unit) -> Unit,
    onAddSchedule: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedScheduleId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteSchedule by remember { mutableStateOf<ChurchSchedule?>(null) }

    val allSchedules = (schedulesState as? UiState.Success)?.data ?: emptyList()

    LaunchedEffect(focusedScheduleId, allSchedules) {
        if (focusedScheduleId != null && allSchedules.any { it.id == focusedScheduleId }) {
            selectedScheduleId = focusedScheduleId
            onConsumeFocusedSchedule()
        }
    }

    val filteredSchedules = remember(allSchedules, selectedCategory) {
        allSchedules
            .filter { item ->
                selectedCategory == null ||
                    item.category.equals(selectedCategory, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<ChurchSchedule> { it.pinned }
                    .thenByDescending { it.createdAt ?: it.updatedAt ?: Timestamp(0, 0) }
                    .thenByDescending { it.updatedAt ?: Timestamp(0, 0) }
            )
    }

    val activeSchedule = remember(allSchedules, selectedScheduleId, isExpandedScreen, filteredSchedules) {
        allSchedules.firstOrNull { it.id == selectedScheduleId }
            ?: if (isExpandedScreen) filteredSchedules.firstOrNull() else null
    }

    if (!isExpandedScreen && selectedScheduleId != null && activeSchedule != null) {
        BackHandler { selectedScheduleId = null }
        ScheduleDetailPane(
            schedule = activeSchedule,
            categories = categories,
            isBookmarked = bookmarkedIds.contains(activeSchedule.id),
            isAdmin = isAdmin,
            isBusy = isBusy,
            showBackButton = true,
            onBack = { selectedScheduleId = null },
            onToggleBookmark = { onToggleBookmark(activeSchedule) },
            onCopy = { onCopySchedule(activeSchedule) },
            onTogglePin = { onTogglePinSchedule(activeSchedule) },
            onToggleFeaturedInNews = { onToggleFeaturedInNews(activeSchedule) },
            onEdit = { onEditSchedule(activeSchedule) },
            onDelete = {
                pendingDeleteSchedule = activeSchedule
            },
            modifier = modifier.fillMaxSize()
        )
    } else if (isExpandedScreen) {
        Row(modifier = modifier.fillMaxSize()) {
            ScheduleListPane(
                schedulesState = schedulesState,
                categories = categories,
                filteredSchedules = filteredSchedules,
                selectedCategory = selectedCategory,
                selectedScheduleId = activeSchedule?.id,
                bookmarkedIds = bookmarkedIds,
                isAdmin = isAdmin,
                isBusy = isBusy,
                onSelectCategory = onSelectCategory,
                onSaveCategory = onSaveCategory,
                onDeleteCategory = onDeleteCategory,
                onReorderCategories = onReorderCategories,
                onScheduleClick = { selectedScheduleId = it.id },
                onToggleBookmark = onToggleBookmark,
                onCopySchedule = onCopySchedule,
                onTogglePinSchedule = onTogglePinSchedule,
                onAddSchedule = onAddSchedule,
                modifier = Modifier
                    .weight(0.48f)
                    .fillMaxHeight()
            )
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Box(
                modifier = Modifier
                    .weight(0.52f)
                    .fillMaxHeight()
            ) {
                if (activeSchedule != null) {
                    ScheduleDetailPane(
                        schedule = activeSchedule,
                        categories = categories,
                        isBookmarked = bookmarkedIds.contains(activeSchedule.id),
                        isAdmin = isAdmin,
                        isBusy = isBusy,
                        showBackButton = false,
                        onBack = {},
                        onToggleBookmark = { onToggleBookmark(activeSchedule) },
                        onCopy = { onCopySchedule(activeSchedule) },
                        onTogglePin = { onTogglePinSchedule(activeSchedule) },
                        onToggleFeaturedInNews = { onToggleFeaturedInNews(activeSchedule) },
                        onEdit = { onEditSchedule(activeSchedule) },
                        onDelete = {
                            pendingDeleteSchedule = activeSchedule
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    EmptyBulletinState(
                        icon = Icons.Filled.CalendarMonth,
                        title = tr("Pilih Jadual Kegiatan", "Select Event Schedule"),
                        description = tr(
                            "Ketik salah satu agenda gereja di sebelah kiri untuk melihat butiran masa, lokasi, dan pelayan.",
                            "Tap any church event on the left to view time, location, and speaker details."
                        ),
                        isAdmin = false
                    )
                }
            }
        }
    } else {
        ScheduleListPane(
            schedulesState = schedulesState,
            categories = categories,
            filteredSchedules = filteredSchedules,
            selectedCategory = selectedCategory,
            selectedScheduleId = null,
            bookmarkedIds = bookmarkedIds,
            isAdmin = isAdmin,
            isBusy = isBusy,
            onSelectCategory = onSelectCategory,
            onSaveCategory = onSaveCategory,
            onDeleteCategory = onDeleteCategory,
            onReorderCategories = onReorderCategories,
            onScheduleClick = { selectedScheduleId = it.id },
            onToggleBookmark = onToggleBookmark,
            onCopySchedule = onCopySchedule,
            onTogglePinSchedule = onTogglePinSchedule,
            onAddSchedule = onAddSchedule,
            modifier = modifier.fillMaxSize()
        )
    }

    pendingDeleteSchedule?.let { scheduleToDelete ->
        AlertDialog(
            onDismissRequest = { if (!isBusy) pendingDeleteSchedule = null },
            title = { Text(tr("Padam Jadual Kegiatan?", "Delete Activity Schedule?")) },
            text = {
                Text(
                    tr(
                        "Adakah anda pasti mahu memadam jadual \"${scheduleToDelete.title}\"? Tindakan ini tidak boleh dibatalkan.",
                        "Are you sure you want to delete schedule \"${scheduleToDelete.title}\"? This action cannot be undone."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSchedule(scheduleToDelete) {
                            pendingDeleteSchedule = null
                            if (selectedScheduleId == scheduleToDelete.id) {
                                selectedScheduleId = null
                            }
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_schedule_button")
                ) {
                    Text(tr("Padam", "Delete"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteSchedule = null },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("cancel_delete_schedule_button")
                ) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }
}

@Composable
private fun ScheduleListPane(
    schedulesState: UiState<List<ChurchSchedule>>,
    categories: List<DynamicCategoryItem>,
    filteredSchedules: List<ChurchSchedule>,
    selectedCategory: String?,
    selectedScheduleId: String?,
    bookmarkedIds: Set<String>,
    isAdmin: Boolean,
    isBusy: Boolean,
    onSelectCategory: (String?) -> Unit,
    onSaveCategory: (existingCode: String?, labelMs: String, labelEn: String, onDone: () -> Unit) -> Unit,
    onDeleteCategory: (code: String, onDone: () -> Unit) -> Unit,
    onReorderCategories: (orderedCodes: List<String>) -> Unit,
    onScheduleClick: (ChurchSchedule) -> Unit,
    onToggleBookmark: (ChurchSchedule) -> Unit,
    onCopySchedule: (ChurchSchedule) -> Unit,
    onTogglePinSchedule: (ChurchSchedule) -> Unit,
    onAddSchedule: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCategoryManagerDialog by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
    ) {
        LazyColumn(
            contentPadding = PaddingValues(top = 12.dp, bottom = if (isAdmin) 112.dp else 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
        item(key = "schedule_header") {
            ExpressivePageHeader(
                title = tr("Jadual & Pelayanan", "Schedules & Ministries"),
                subtitle = tr(
                    "Ibadah raya, doa, belia, sekolah minggu & mesyuarat",
                    "Sunday worship, prayer, youth, Sunday school & meetings"
                ),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
        }

        item(key = "schedule_chips") {
            val lang = LocalAppLanguage.current
            val selectedItem = remember(categories, selectedCategory) {
                selectedCategory?.let { code ->
                    categories.firstOrNull { it.resolvedCode().equals(code, ignoreCase = true) }
                }
            }
            CategoryFilterRow(
                items = categories,
                selected = selectedItem,
                labelProvider = { it.localizedLabel(lang) },
                keyProvider = { it.resolvedCode() },
                onSelect = { item -> onSelectCategory(item?.resolvedCode()) },
                contentPadding = if (isAdmin) {
                    PaddingValues(start = 16.dp, end = 4.dp)
                } else {
                    PaddingValues(horizontal = 16.dp)
                },
                trailingContent = if (isAdmin) {
                    {
                        CategoryChooserActionPill(
                            icon = Icons.Filled.Tune,
                            label = tr("Urus", "Manage"),
                            contentDescription = tr("Urus kategori jadual", "Manage schedule categories"),
                            onClick = { showCategoryManagerDialog = true },
                            testTagName = "schedule_manage_categories_button",
                            emphasized = true,
                            modifier = Modifier.padding(end = 16.dp)
                        )
                    }
                } else null
            )
        }

        when (schedulesState) {
            is UiState.Loading -> {
                item(key = "loading_schedules") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp)
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item(key = "error_schedules") {
                    ErrorStateCard(message = schedulesState.message)
                }
            }
            is UiState.Success -> {
                if (filteredSchedules.isEmpty()) {
                    item(key = "empty_schedules") {
                        EmptyBulletinState(
                            icon = Icons.Filled.CalendarMonth,
                            title = if (schedulesState.data.isEmpty()) {
                                tr("Belum Ada Jadual Kegiatan", "No Event Schedules Yet")
                            } else {
                                tr("Jadual Tidak Dijumpai", "No Schedules Found")
                            },
                            description = if (schedulesState.data.isEmpty()) {
                                tr(
                                    "Jadual ibadah dan kegiatan pelayanan gereja akan disegerakkan di sini.",
                                    "Church worship services and ministry schedules will be synced here."
                                )
                            } else {
                                tr(
                                    "Cuba ubah penapis kategori.",
                                    "Try changing the category filter."
                                )
                            },
                            isAdmin = isAdmin && schedulesState.data.isEmpty(),
                            primaryActionLabel = tr("Tambah Jadual", "Add Schedule"),
                            onPrimaryAction = onAddSchedule
                        )
                    }
                } else {
                    items(filteredSchedules, key = { it.id }) { schedule ->
                        ScheduleTimelineCard(
                            schedule = schedule,
                            categories = categories,
                            isSelected = schedule.id == selectedScheduleId,
                            isBookmarked = bookmarkedIds.contains(schedule.id),
                            isAdmin = isAdmin,
                            onClick = { onScheduleClick(schedule) },
                            onCopy = { onCopySchedule(schedule) },
                            onToggleBookmark = { onToggleBookmark(schedule) },
                            onTogglePin = { onTogglePinSchedule(schedule) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }

        if (isAdmin && showCategoryManagerDialog) {
            AdminCategoryManagerDialog(
                title = tr("Kategori Jadual", "Schedule Categories"),
                subtitle = tr(
                    "Tambah, edit atau padam kategori untuk tab Jadual",
                    "Add, edit, or delete categories for the Schedule tab"
                ),
                categories = categories,
                isBusy = isBusy,
                dialogTestTag = "schedule_category_manager_dialog",
                onDismiss = { showCategoryManagerDialog = false },
                onSaveCategory = onSaveCategory,
                onDeleteCategory = onDeleteCategory,
                onReorderCategories = onReorderCategories
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduleTimelineCard(
    schedule: ChurchSchedule,
    categories: List<DynamicCategoryItem>,
    isSelected: Boolean,
    isBookmarked: Boolean,
    isAdmin: Boolean,
    onClick: () -> Unit,
    onCopy: () -> Unit,
    onToggleBookmark: () -> Unit,
    onTogglePin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentPalette = listOf(
        MaterialTheme.colorScheme.primary,
        HarvestGold,
        MaterialTheme.colorScheme.tertiary,
        Color(0xFF2B7A9E),
        Color(0xFF5B7A3D),
        MaterialTheme.colorScheme.secondary
    )
    val accentColor = when (schedule.category.uppercase()) {
        "IBADAH" -> MaterialTheme.colorScheme.primary
        "DOA" -> HarvestGold
        "PEMUDA" -> MaterialTheme.colorScheme.tertiary
        "SEKOLAH_MINGGU" -> Color(0xFF2B7A9E)
        "PERSEKUTUAN" -> Color(0xFF5B7A3D)
        "RAPAT" -> MaterialTheme.colorScheme.secondary
        else -> accentPalette[abs(schedule.category.hashCode()) % accentPalette.size]
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            }
        ),
        border = if (schedule.pinned) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f))
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f))
        },
        elevation = CardDefaults.cardElevation(defaultElevation = if (schedule.pinned) 3.dp else 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .expressivePressScale(pressedScale = 0.985f)
            .clickable(onClick = onClick)
            .testTag("schedule_card_${schedule.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Expressive inset pill accent ribbon
            Box(
                modifier = Modifier
                    .padding(start = 10.dp, top = 14.dp, bottom = 14.dp)
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(accentColor, RoundedCornerShape(50))
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accentColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = resolveScheduleCategoryLabel(schedule.category, categories, LocalAppLanguage.current),
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                        if (schedule.pinned) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondary
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PushPin,
                                        contentDescription = null,
                                        modifier = Modifier.size(11.dp),
                                        tint = MaterialTheme.colorScheme.onSecondary
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = tr("Disemat", "Pinned"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondary
                                    )
                                }
                            }
                        }
                        if (schedule.recurring) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Repeat,
                                        contentDescription = null,
                                        modifier = Modifier.size(11.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = tr("Berkala", "Recurring"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (schedule.featuredInNews) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Campaign,
                                        contentDescription = null,
                                        modifier = Modifier.size(11.dp),
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = tr("Di Utama", "In Main"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                        if (!schedule.published) {
                            Icon(
                                imageVector = Icons.Filled.VisibilityOff,
                                contentDescription = tr("Draf", "Draft"),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        if (isAdmin) {
                            IconButton(
                                onClick = onTogglePin,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("pin_schedule_button_${schedule.id}")
                            ) {
                                Icon(
                                    imageVector = if (schedule.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = if (schedule.pinned) {
                                        tr("Nyahsemat jadual", "Unpin schedule")
                                    } else {
                                        tr("Sematkan jadual di atas", "Pin schedule to top")
                                    },
                                    tint = if (schedule.pinned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onToggleBookmark,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = tr("Simpan penanda buku", "Toggle bookmark"),
                                tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                val parsedSibtt = remember(schedule.id, schedule.description) {
                    parseIbadahAhadSibttDescription(schedule.description)
                }
                val sibttDisplay = remember(parsedSibtt) {
                    parsedSibtt?.let { extractIbadahAhadSibttDisplayData(it) }
                }

                SelectionContainer {
                    Column {
                        Text(
                            text = formatScheduleTitleDisplay(schedule.title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        ScheduleMetaLine(
                            icon = Icons.Filled.CalendarMonth,
                            text = "${schedule.dateLabel} • ${formatScheduleTimeDisplay(schedule.timeLabel)}"
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        ScheduleMetaLine(icon = Icons.Filled.LocationOn, text = schedule.location)
                        if (sibttDisplay == null && schedule.speaker.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            ScheduleMetaLine(icon = Icons.Filled.Person, text = schedule.speaker)
                        }
                        if (sibttDisplay != null && sibttDisplay.gridRoleItems.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            IbadahAhadTwoColumnGrid(
                                items = sibttDisplay.gridRoleItems.take(4),
                                compact = true,
                                modifier = Modifier.testTag("schedule_card_sibtt_grid_${schedule.id}")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = tr("Lihat butiran", "View details"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    TextButton(
                        onClick = onCopy,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .testTag("copy_schedule_button_${schedule.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = tr("Salin jadual untuk dikongsi", "Copy schedule for sharing"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = tr("Salin", "Copy"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleMetaLine(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        LinkifiedText(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ScheduleDetailPane(
    schedule: ChurchSchedule,
    categories: List<DynamicCategoryItem>,
    isBookmarked: Boolean,
    isAdmin: Boolean,
    isBusy: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onCopy: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFeaturedInNews: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (showBackButton) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = tr("Kembali", "Back")
                        )
                    }
                }
            } else {
                Spacer(Modifier.width(1.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isAdmin) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("detail_pin_schedule_button_${schedule.id}")
                    ) {
                        Icon(
                            imageVector = if (schedule.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (schedule.pinned) {
                                tr("Nyahsemat jadual", "Unpin schedule")
                            } else {
                                tr("Sematkan jadual di atas", "Pin schedule to top")
                            },
                            tint = if (schedule.pinned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("detail_copy_schedule_button_${schedule.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = tr("Salin jadual untuk dikongsi", "Copy schedule for sharing"),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onToggleBookmark, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = tr("Simpan penanda buku", "Toggle bookmark"),
                        tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                    )
                }
                if (isAdmin) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = tr("Edit", "Edit"))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = tr("Padam", "Delete"),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Text(
                text = resolveScheduleCategoryLabel(schedule.category, categories, LocalAppLanguage.current),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        SelectionContainer {
            Text(
                text = formatScheduleTitleDisplay(schedule.title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (isAdmin) {
            Spacer(modifier = Modifier.height(14.dp))
            if (schedule.featuredInNews) {
                OutlinedButton(
                    onClick = onToggleFeaturedInNews,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("toggle_featured_in_news_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        tr(
                            "Dipaparkan di Menu Utama (Keluarkan)",
                            "Featured on Main Menu (Remove)"
                        )
                    )
                }
            } else {
                Button(
                    onClick = onToggleFeaturedInNews,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("toggle_featured_in_news_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Campaign,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Tambahkan ke Menu Utama", "Add to Main Menu"))
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        val parsedSibtt = remember(schedule.id, schedule.description) {
            parseIbadahAhadSibttDescription(schedule.description)
        }
        val sibttDisplay = remember(parsedSibtt) {
            parsedSibtt?.let { extractIbadahAhadSibttDisplayData(it) }
        }

        SelectionContainer {
            Column {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        DetailInfoRow(Icons.Filled.CalendarMonth, tr("Hari / Tarikh", "Day / Date"), schedule.dateLabel)
                        DetailInfoRow(
                            Icons.Filled.AccessTime,
                            tr("Waktu Pelaksanaan", "Time"),
                            formatScheduleTimeDisplay(schedule.timeLabel)
                        )
                        DetailInfoRow(Icons.Filled.LocationOn, tr("Lokasi", "Location"), schedule.location)
                        if (sibttDisplay == null && schedule.speaker.isNotBlank()) {
                            DetailInfoRow(
                                Icons.Filled.Person,
                                tr("Pelayan Firman / Penyelaras", "Speaker / Coordinator"),
                                schedule.speaker
                            )
                        }
                        if (schedule.recurring) {
                            DetailInfoRow(
                                Icons.Filled.Repeat,
                                tr("Kekerapan", "Frequency"),
                                tr("Kegiatan Berkala Mingguan", "Weekly Recurring Activity")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(16.dp))

                if (sibttDisplay != null &&
                    (sibttDisplay.gridRoleItems.isNotEmpty() || sibttDisplay.fullWidthItems.isNotEmpty())
                ) {
                    IbadahAhadSibttRosterSection(
                        displayData = sibttDisplay,
                        modifier = Modifier.testTag("schedule_detail_sibtt_roster")
                    )
                } else {
                    Text(
                        text = tr("Keterangan & Maklumat Jemaat", "Details & Congregation Info"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinkifiedText(
                        text = schedule.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(64.dp))
    }
}

@Composable
private fun IbadahAhadSibttRosterSection(
    displayData: IbadahAhadSibttDisplayData,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        if (displayData.gridRoleItems.isNotEmpty()) {
            Text(
                text = tr("Susunan Pelayanan Ibadah Ahad", "Sunday Worship Roster"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            IbadahAhadTwoColumnGrid(
                items = displayData.gridRoleItems,
                compact = false
            )
        }

        if (displayData.fullWidthItems.isNotEmpty()) {
            displayData.fullWidthItems.forEach { (field, value) ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "${field.emoji} ${field.label}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        LinkifiedText(
                            text = value,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IbadahAhadTwoColumnGrid(
    items: List<Pair<IbadahAhadSibttField, String>>,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val rows = remember(items) { items.chunked(2) }
    Column(
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        rows.forEach { rowItems ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max)
            ) {
                rowItems.forEach { (field, value) ->
                    IbadahAhadRoleBox(
                        field = field,
                        value = value,
                        compact = compact,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun IbadahAhadRoleBox(
    field: IbadahAhadSibttField,
    value: String,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (compact) 10.dp else 12.dp,
                    vertical = if (compact) 8.dp else 12.dp
                )
        ) {
            Text(
                text = "${field.emoji} ${field.label}",
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis
            )
            LinkifiedText(
                text = value,
                style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (compact) 2 else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DetailInfoRow(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.Top) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LinkifiedText(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
