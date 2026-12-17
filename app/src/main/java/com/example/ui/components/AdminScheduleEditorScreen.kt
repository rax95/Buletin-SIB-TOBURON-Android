package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ChurchSchedule
import com.example.data.DynamicCategoryItem
import com.example.data.ScheduleCategory
import com.example.data.resolveScheduleCategoryLabel
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppLanguageManager
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun AdminScheduleEditorScreen(
    initial: ChurchSchedule?,
    initialFormatType: ScheduleFormatType = ScheduleFormatType.STANDARD,
    categories: List<DynamicCategoryItem> = ScheduleCategory.defaultCategoryItems(),
    existingSchedules: List<ChurchSchedule> = emptyList(),
    memberNames: List<String> = emptyList(),
    isBusy: Boolean,
    onBack: () -> Unit,
    onSave: (
        title: String,
        description: String,
        categoryCode: String,
        dateLabel: String,
        timeLabel: String,
        location: String,
        speaker: String,
        recurring: Boolean,
        published: Boolean,
        pinned: Boolean,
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
                .testTag("admin_schedule_editor_screen")
        ) {
            AdminScheduleEditorContent(
                initial = initial,
                initialFormatType = initialFormatType,
                categories = categories,
                existingSchedules = existingSchedules,
                memberNames = memberNames,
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
fun AdminScheduleEditorDialog(
    initial: ChurchSchedule?,
    initialFormatType: ScheduleFormatType = ScheduleFormatType.STANDARD,
    categories: List<DynamicCategoryItem> = ScheduleCategory.defaultCategoryItems(),
    existingSchedules: List<ChurchSchedule> = emptyList(),
    memberNames: List<String> = emptyList(),
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        categoryCode: String,
        dateLabel: String,
        timeLabel: String,
        location: String,
        speaker: String,
        recurring: Boolean,
        published: Boolean,
        pinned: Boolean,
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
                .heightIn(max = 820.dp)
        ) {
            AdminScheduleEditorContent(
                initial = initial,
                initialFormatType = initialFormatType,
                categories = categories,
                existingSchedules = existingSchedules,
                memberNames = memberNames,
                isBusy = isBusy,
                isDialogLayout = true,
                onDismiss = onDismiss,
                onSave = onSave,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AdminScheduleEditorContent(
    initial: ChurchSchedule?,
    initialFormatType: ScheduleFormatType,
    categories: List<DynamicCategoryItem>,
    existingSchedules: List<ChurchSchedule>,
    memberNames: List<String>,
    isBusy: Boolean,
    isDialogLayout: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        categoryCode: String,
        dateLabel: String,
        timeLabel: String,
        location: String,
        speaker: String,
        recurring: Boolean,
        published: Boolean,
        pinned: Boolean,
        notifyOnUpdate: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    var rememberedRecords by remember(context) {
        mutableStateOf(ScheduleNameHistoryStore.loadRecords(context))
    }
    val selectableCategories = remember(categories, initial?.category) {
        val base = categories.ifEmpty { ScheduleCategory.defaultCategoryItems() }
        val existingCode = initial?.category?.trim().orEmpty()
        if (existingCode.isNotBlank() && base.none { it.resolvedCode().equals(existingCode, ignoreCase = true) }) {
            base + DynamicCategoryItem(
                id = existingCode,
                code = existingCode,
                labelMs = resolveScheduleCategoryLabel(existingCode, base, AppLanguage.MS),
                labelEn = resolveScheduleCategoryLabel(existingCode, base, AppLanguage.EN),
                sortOrder = base.size
            )
        } else {
            base
        }
    }
    val defaultUtcToday = remember {
        val local = Calendar.getInstance()
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val parsedTimes = remember(initial?.id, initial?.timeLabel) { parseInitialTimeRange(initial?.timeLabel) }

    val parsedInitialSibtt = remember(initial?.id, initial?.description) {
        initial?.description?.let { parseIbadahAhadSibttDescription(it) }
    }
    val formatType = remember(initial?.id, initial?.title, parsedInitialSibtt, initialFormatType) {
        if (initial == null) {
            initialFormatType
        } else if (parsedInitialSibtt != null || initial.title.contains("IBADAH AHAD SIBTT", ignoreCase = true)) {
            ScheduleFormatType.IBADAH_AHAD_SIBTT
        } else {
            ScheduleFormatType.STANDARD
        }
    }

    var title by remember(initial?.id, formatType) {
        mutableStateOf(
            initial?.title ?: if (formatType == ScheduleFormatType.IBADAH_AHAD_SIBTT) {
                IBADAH_AHAD_SIBTT_TITLE
            } else {
                ""
            }
        )
    }
    var description by remember(initial?.id) { mutableStateOf(initial?.description ?: "") }
    val sibttValues = remember(initial?.id) {
        mutableStateMapOf<IbadahAhadSibttField, String>().apply {
            IbadahAhadSibttField.entries.forEach { field ->
                this[field] = parsedInitialSibtt?.get(field).orEmpty()
            }
        }
    }
    var categoryCode by remember(initial?.id, formatType) {
        mutableStateOf(
            initial?.category?.takeIf { it.isNotBlank() }
                ?: if (formatType == ScheduleFormatType.IBADAH_AHAD_SIBTT) {
                    selectableCategories.firstOrNull {
                        it.resolvedCode().equals(ScheduleCategory.IBADAH.code, ignoreCase = true)
                    }?.resolvedCode() ?: ScheduleCategory.IBADAH.code
                } else {
                    selectableCategories.firstOrNull()?.resolvedCode() ?: ScheduleCategory.IBADAH.code
                }
        )
    }
    var selectedDateMillis by remember(initial?.id) { mutableStateOf(defaultUtcToday) }
    var dateLabel by remember(initial?.id) {
        mutableStateOf(
            initial?.dateLabel?.ifBlank { formatScheduleDateLabel(defaultUtcToday, lang) }
                ?: formatScheduleDateLabel(defaultUtcToday, lang)
        )
    }
    var startHour by remember(initial?.id) { mutableIntStateOf(parsedTimes[0]) }
    var startMinute by remember(initial?.id) { mutableIntStateOf(parsedTimes[1]) }
    var endHour by remember(initial?.id) { mutableIntStateOf(parsedTimes[2]) }
    var endMinute by remember(initial?.id) { mutableIntStateOf(parsedTimes[3]) }
    var useEndTime by remember(initial?.id) { mutableStateOf(parsedTimes[4] == 1) }

    val formattedTimeLabel = remember(startHour, startMinute, endHour, endMinute, useEndTime) {
        val startStr = formatTimeAmPm(startHour, startMinute)
        if (useEndTime) {
            "$startStr - ${formatTimeAmPm(endHour, endMinute)}"
        } else {
            startStr
        }
    }

    var location by remember(initial?.id) {
        mutableStateOf(
            initial?.location ?: "Gereja SIB Toburon Tengah"
        )
    }
    var speaker by remember(initial?.id) { mutableStateOf(initial?.speaker ?: "") }
    var recurring by remember(initial?.id) { mutableStateOf(initial?.recurring ?: false) }
    var published by remember(initial?.id) { mutableStateOf(initial?.published ?: true) }
    var pinned by remember(initial?.id) { mutableStateOf(initial?.pinned ?: false) }
    var notifyOnUpdate by remember(initial?.id) { mutableStateOf(true) }
    var validationError by remember(initial?.id) { mutableStateOf<String?>(null) }

    val titleFocusRequester = remember { FocusRequester() }
    val locationFocusRequester = remember { FocusRequester() }
    val speakerFocusRequester = remember { FocusRequester() }
    val descriptionFocusRequester = remember { FocusRequester() }
    val sibttFocusRequesters = remember {
        IbadahAhadSibttField.entries.associateWith { FocusRequester() }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }

    val editorTitle = when {
        formatType == ScheduleFormatType.IBADAH_AHAD_SIBTT && initial == null ->
            tr("Tambah Ibadah Ahad", "Add Sunday Worship")
        formatType == ScheduleFormatType.IBADAH_AHAD_SIBTT ->
            tr("Edit Ibadah Ahad", "Edit Sunday Worship")
        initial == null ->
            tr("Tambah Jadual Kegiatan", "Add Event Schedule")
        else ->
            tr("Edit Jadual Kegiatan", "Edit Event Schedule")
    }

    val editorSubtitle = if (formatType == ScheduleFormatType.IBADAH_AHAD_SIBTT) {
        tr("Susunan pelayanan Ibadah Ahad SIBTT", "Ibadah Ahad SIBTT ministry roster")
    } else {
        tr("Lengkapkan tarikh, masa, lokasi & butiran acara", "Set event date, time, location & details")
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (isDialogLayout) 20.dp else 8.dp,
                        end = if (isDialogLayout) 20.dp else 16.dp,
                        top = if (isDialogLayout) 18.dp else 10.dp,
                        bottom = 12.dp
                    )
            ) {
                if (!isDialogLayout) {
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("schedule_editor_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = tr("Kembali", "Back")
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (formatType == ScheduleFormatType.IBADAH_AHAD_SIBTT) {
                                    Icons.AutoMirrored.Filled.EventNote
                                } else {
                                    Icons.Filled.CalendarMonth
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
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
                        modifier = Modifier.testTag("schedule_editor_title")
                    )
                    if (!isDialogLayout) {
                        Text(
                            text = editorSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (!isDialogLayout) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        }

        val bodyModifier = if (isDialogLayout) {
            Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPad)
        } else {
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPad, vertical = 14.dp)
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = bodyModifier
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; validationError = null },
                label = { Text(tr("Nama Kegiatan *", "Event Name *")) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { locationFocusRequester.requestFocus() }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(titleFocusRequester)
                    .testTag("schedule_title_input")
            )

            // Hari / Tarikh — Material 3 Date Picker
            Text(tr("Hari / Tarikh *", "Day / Date *"), style = MaterialTheme.typography.labelLarge)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
                    .testTag("schedule_date_picker_field")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tr("Ketik untuk pilih tarikh", "Tap to select date"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = tr("Pilih", "Pick"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Waktu — Material 3 Time Picker (Mula & Tamat)
            Text(tr("Waktu Kegiatan *", "Event Time *"), style = MaterialTheme.typography.labelLarge)
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ScheduleOptionRadioRow(
                    selected = !useEndTime,
                    label = tr("Waktu Mula Sahaja", "Start Time Only"),
                    onClick = { useEndTime = false }
                )
                ScheduleOptionRadioRow(
                    selected = useEndTime,
                    label = tr("Ada Waktu Mula & Tamat", "Has Start & End Time"),
                    onClick = { useEndTime = true }
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showStartTimePicker = true }
                        .testTag("schedule_start_time_picker")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccessTime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = tr("Mula", "Start"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatTimeAmPm(startHour, startMinute),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (useEndTime) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showEndTimePicker = true }
                            .testTag("schedule_end_time_picker")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccessTime,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = tr("Tamat", "End"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatTimeAmPm(endHour, endMinute),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
            Text(
                text = "${tr("Paparan waktu", "Displayed time")}: $formattedTimeLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = location,
                onValueChange = { location = it; validationError = null },
                label = { Text(tr("Lokasi *", "Location *")) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = {
                        if (formatType == ScheduleFormatType.IBADAH_AHAD_SIBTT) {
                            sibttFocusRequesters[IbadahAhadSibttField.MC]?.requestFocus()
                        } else {
                            speakerFocusRequester.requestFocus()
                        }
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(locationFocusRequester)
                    .testTag("schedule_location_input")
            )
            if (formatType != ScheduleFormatType.IBADAH_AHAD_SIBTT) {
                var speakerFocused by remember(initial?.id) { mutableStateOf(false) }
                val speakerSuggestions = remember(
                    speaker,
                    rememberedRecords,
                    existingSchedules,
                    memberNames
                ) {
                    ScheduleNameSuggestionEngine.suggestNames(
                        currentInput = speaker,
                        targetRoleKey = SCHEDULE_ROLE_SPEAKER,
                        rememberedRecords = rememberedRecords,
                        existingSchedules = existingSchedules,
                        memberNames = memberNames
                    )
                }

                var speakerFieldValue by remember(initial?.id) {
                    mutableStateOf(
                        TextFieldValue(
                            text = speaker,
                            selection = TextRange(speaker.length)
                        )
                    )
                }
                if (speakerFieldValue.text != speaker) {
                    speakerFieldValue = TextFieldValue(
                        text = speaker,
                        selection = TextRange(speaker.length)
                    )
                }

                OutlinedTextField(
                    value = speakerFieldValue,
                    onValueChange = { newVal ->
                        speakerFieldValue = newVal
                        speaker = newVal.text
                    },
                    label = { Text(tr("Pelayan Firman / Penyelaras", "Speaker / Coordinator")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { descriptionFocusRequester.requestFocus() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { speakerFocused = it.isFocused }
                        .focusRequester(speakerFocusRequester)
                        .testTag("schedule_speaker_input")
                )

                AnimatedVisibility(
                    visible = speakerFocused && speakerSuggestions.isNotEmpty(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    ScheduleNameSuggestionsBar(
                        roleLabel = tr("Pelayan Firman / Penyelaras", "Speaker / Coordinator"),
                        suggestions = speakerSuggestions,
                        onSelectSuggestion = { chosenName ->
                            val updated = ScheduleNameSuggestionEngine.applySuggestedName(speaker, chosenName)
                            speaker = updated
                            speakerFieldValue = TextFieldValue(
                                text = updated,
                                selection = TextRange(updated.length)
                            )
                        },
                        modifier = Modifier.testTag("schedule_speaker_suggestions")
                    )
                }
            }
            if (formatType == ScheduleFormatType.IBADAH_AHAD_SIBTT) {
                val orderedFields = remember { IbadahAhadSibttField.entries }
                val gridRoleFields = remember {
                    IbadahAhadSibttField.entries.filter { !it.isMultiline }
                }
                val fullWidthFields = remember {
                    IbadahAhadSibttField.entries.filter { it.isMultiline }
                }
                var focusedSibttField by remember(initial?.id) { mutableStateOf<IbadahAhadSibttField?>(null) }

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tr(
                            "Susunan Pelayanan Ibadah Ahad SIBTT",
                            "Ibadah Ahad SIBTT Ministry Roster"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    gridRoleFields.chunked(2).forEach { rowFields ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max)
                        ) {
                            rowFields.forEach { field ->
                                val nextField = orderedFields.getOrNull(orderedFields.indexOf(field) + 1)
                                IbadahAhadGridInputBox(
                                    field = field,
                                    value = sibttValues[field].orEmpty(),
                                    onValueChange = { newVal ->
                                        sibttValues[field] = newVal
                                        validationError = null
                                    },
                                    focusRequester = sibttFocusRequesters.getValue(field),
                                    onFocusChanged = { focused ->
                                        if (focused) {
                                            focusedSibttField = field
                                        } else if (focusedSibttField == field) {
                                            focusedSibttField = null
                                        }
                                    },
                                    imeAction = ImeAction.Next,
                                    onImeAction = {
                                        nextField?.let { sibttFocusRequesters[it]?.requestFocus() }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                            if (rowFields.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }

                        val activeRowField = focusedSibttField?.takeIf { it in rowFields }
                        val rowSuggestions = remember(
                            activeRowField,
                            activeRowField?.let { sibttValues[it].orEmpty() },
                            rememberedRecords,
                            existingSchedules,
                            memberNames
                        ) {
                            if (activeRowField == null) {
                                emptyList()
                            } else {
                                ScheduleNameSuggestionEngine.suggestNames(
                                    currentInput = sibttValues[activeRowField].orEmpty(),
                                    targetRoleKey = activeRowField.name,
                                    rememberedRecords = rememberedRecords,
                                    existingSchedules = existingSchedules,
                                    memberNames = memberNames
                                )
                            }
                        }
                        AnimatedVisibility(
                            visible = activeRowField != null && rowSuggestions.isNotEmpty(),
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            if (activeRowField != null) {
                                ScheduleNameSuggestionsBar(
                                    roleLabel = activeRowField.label,
                                    suggestions = rowSuggestions,
                                    onSelectSuggestion = { chosenName ->
                                        val currentVal = sibttValues[activeRowField].orEmpty()
                                        sibttValues[activeRowField] = ScheduleNameSuggestionEngine.applySuggestedName(
                                            currentInput = currentVal,
                                            suggestedName = chosenName
                                        )
                                        validationError = null
                                    },
                                    modifier = Modifier.testTag("sibtt_name_suggestions_bar")
                                )
                            }
                        }
                    }

                    fullWidthFields.forEach { field ->
                        IbadahAhadGridInputBox(
                            field = field,
                            value = sibttValues[field].orEmpty(),
                            onValueChange = { newVal ->
                                sibttValues[field] = newVal
                                validationError = null
                            },
                            focusRequester = sibttFocusRequesters.getValue(field),
                            onFocusChanged = { focused ->
                                if (focused) {
                                    focusedSibttField = null
                                }
                            },
                            imeAction = ImeAction.Default,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; validationError = null },
                    label = { Text(tr("Keterangan Kegiatan *", "Event Details *")) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(descriptionFocusRequester)
                        .testTag("schedule_description_input")
                )
            }

            Text(tr("Kategori Kegiatan", "Event Category"), style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                selectableCategories.forEach { item ->
                    val itemCode = item.resolvedCode()
                    FilterChip(
                        selected = categoryCode.equals(itemCode, ignoreCase = true),
                        onClick = { categoryCode = itemCode },
                        label = { Text(item.localizedLabel(lang), style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("schedule_category_option_$itemCode")
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(tr("Jadual Berkala Mingguan", "Weekly Recurring Schedule"), style = MaterialTheme.typography.bodyMedium)
                Switch(checked = recurring, onCheckedChange = { recurring = it })
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(tr("Sematkan di bahagian atas Jadual", "Pin to top of Schedule"), style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = pinned,
                    onCheckedChange = { pinned = it },
                    modifier = Modifier.testTag("schedule_pinned_switch")
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(tr("Terbitkan terus kepada Jemaat", "Publish directly to Congregation"), style = MaterialTheme.typography.bodyMedium)
                Switch(checked = published, onCheckedChange = { published = it })
            }

            if (initial != null && initial.published && published) {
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
                    Switch(checked = notifyOnUpdate, onCheckedChange = { notifyOnUpdate = it })
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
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
                    enabled = !isBusy,
                    onClick = {
                        val t = title.trim()
                        val d = if (formatType == ScheduleFormatType.IBADAH_AHAD_SIBTT) {
                            buildIbadahAhadSibttDescription(sibttValues).trim()
                        } else {
                            description.trim()
                        }
                        val dt = dateLabel.trim()
                        val tm = formattedTimeLabel.trim()
                        val loc = location.trim()
                        val resolvedSpeaker = if (formatType == ScheduleFormatType.IBADAH_AHAD_SIBTT) {
                            ""
                        } else {
                            speaker.trim()
                        }
                        when {
                            t.length < 3 -> validationError = AppLanguageManager.tr(
                                "Nama kegiatan minimum 3 aksara.",
                                "Event name must be at least 3 characters."
                            )
                            dt.length < 3 -> validationError = AppLanguageManager.tr(
                                "Sila pilih hari / tarikh kegiatan.",
                                "Please select the event date."
                            )
                            tm.length < 3 -> validationError = AppLanguageManager.tr(
                                "Sila pilih waktu kegiatan.",
                                "Please select the event time."
                            )
                            loc.length < 2 -> validationError = AppLanguageManager.tr(
                                "Lokasi kegiatan minimum 2 aksara.",
                                "Location must be at least 2 characters."
                            )
                            d.isEmpty() -> validationError = AppLanguageManager.tr(
                                "Keterangan kegiatan wajib diisi.",
                                "Event details are required."
                            )
                            d.length > MAX_SCHEDULE_DESCRIPTION_LENGTH -> validationError = AppLanguageManager.tr(
                                "Keterangan kegiatan terlalu panjang (maks $MAX_SCHEDULE_DESCRIPTION_LENGTH aksara).",
                                "Event details are too long (max $MAX_SCHEDULE_DESCRIPTION_LENGTH characters)."
                            )
                            else -> {
                                if (formatType == ScheduleFormatType.IBADAH_AHAD_SIBTT) {
                                    ScheduleNameHistoryStore.recordIbadahAhadEntries(context, sibttValues)
                                } else if (resolvedSpeaker.isNotBlank()) {
                                    ScheduleNameHistoryStore.recordNamesForRole(
                                        context = context,
                                        roleKey = SCHEDULE_ROLE_SPEAKER,
                                        rawInput = resolvedSpeaker
                                    )
                                }
                                rememberedRecords = ScheduleNameHistoryStore.loadRecords(context)
                                onSave(
                                    t, d, categoryCode, dt, tm, loc, resolvedSpeaker, recurring, published, pinned,
                                    initial != null && initial.published && published && notifyOnUpdate
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("save_schedule_button")
                ) {
                    Text(if (isBusy) tr("Menyimpan…", "Saving…") else tr("Simpan", "Save"))
                }
            }
        }
    }

    if (showDatePicker) {
        val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
        ExpressiveCalendarDatePickerDialog(
            title = tr("Pilih Tarikh Jadual", "Select Schedule Date"),
            initialSelectedDateMillis = selectedDateMillis,
            yearRange = (currentYear - 2)..(currentYear + 5),
            confirmLabel = tr("Pilih", "Select"),
            onConfirm = { millis ->
                selectedDateMillis = millis
                dateLabel = formatScheduleDateLabel(millis, lang)
                validationError = null
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showStartTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = startHour,
            initialMinute = startMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showStartTimePicker = false },
            title = { Text(tr("Pilih Waktu Mula", "Select Start Time"), style = MaterialTheme.typography.titleLarge) },
            text = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TimePicker(state = timeState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        startHour = timeState.hour
                        startMinute = timeState.minute
                        showStartTimePicker = false
                    }
                ) {
                    Text(tr("Pilih", "Select"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartTimePicker = false }) { Text(tr("Batal", "Cancel")) }
            }
        )
    }

    if (showEndTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = endHour,
            initialMinute = endMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showEndTimePicker = false },
            title = { Text(tr("Pilih Waktu Tamat", "Select End Time"), style = MaterialTheme.typography.titleLarge) },
            text = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TimePicker(state = timeState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        endHour = timeState.hour
                        endMinute = timeState.minute
                        showEndTimePicker = false
                    }
                ) {
                    Text(tr("Pilih", "Select"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndTimePicker = false }) { Text(tr("Batal", "Cancel")) }
            }
        )
    }
}

@Composable
private fun ScheduleNameSuggestionsBar(
    roleLabel: String,
    suggestions: List<ScheduleNameSuggestion>,
    onSelectSuggestion: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = tr("Cadangan berkaitan", "Related suggestions") + " • $roleLabel",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = tr("Ketik untuk isi", "Tap to fill"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                suggestions.forEachIndexed { index, item ->
                    val isRoleMatched = item.source == NameSuggestionSource.ROLE_HISTORY
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isRoleMatched) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isRoleMatched) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectSuggestion(item.name) }
                            .testTag("schedule_name_suggestion_$index")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = when (item.source) {
                                    NameSuggestionSource.ROLE_HISTORY,
                                    NameSuggestionSource.SCHEDULE_HISTORY -> Icons.Filled.History
                                    NameSuggestionSource.MEMBER_DIRECTORY -> Icons.Filled.Person
                                },
                                contentDescription = null,
                                tint = if (isRoleMatched) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isRoleMatched) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isRoleMatched) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IbadahAhadGridInputBox(
    field: IbadahAhadSibttField,
    value: String,
    onValueChange: (String) -> Unit,
    focusRequester: FocusRequester,
    onFocusChanged: (Boolean) -> Unit = {},
    imeAction: ImeAction = if (field.isMultiline) ImeAction.Default else ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tapInteractionSource = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = modifier.clickable(
            interactionSource = tapInteractionSource,
            indication = null
        ) {
            focusRequester.requestFocus()
        }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Text(
                text = "${field.emoji} ${field.label}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (field.isMultiline) 68.dp else 44.dp)
            ) {
                Box(
                    contentAlignment = if (field.isMultiline) Alignment.TopStart else Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    var fieldValue by remember(field) {
                        mutableStateOf(
                            TextFieldValue(
                                text = value,
                                selection = TextRange(value.length)
                            )
                        )
                    }
                    if (fieldValue.text != value) {
                        fieldValue = TextFieldValue(
                            text = value,
                            selection = TextRange(value.length)
                        )
                    }

                    BasicTextField(
                        value = fieldValue,
                        onValueChange = { newVal ->
                            fieldValue = newVal
                            onValueChange(newVal.text)
                        },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        ),
                        singleLine = !field.isMultiline,
                        maxLines = if (field.isMultiline) 6 else 1,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = imeAction
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { onImeAction?.invoke() },
                            onDone = { onImeAction?.invoke() }
                        ),
                        decorationBox = { innerTextField ->
                            if (value.isEmpty()) {
                                Text(
                                    text = if (field.isMultiline) {
                                        tr("Tulis butiran di sini...", "Write details here...")
                                    } else {
                                        tr("Isi nama...", "Enter name...")
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { onFocusChanged(it.isFocused) }
                            .focusRequester(focusRequester)
                            .testTag("sibtt_field_${field.name.lowercase()}")
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduleOptionRadioRow(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            RadioButton(
                selected = selected,
                onClick = null
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private fun formatScheduleDateLabel(
    utcMillis: Long,
    lang: AppLanguage = AppLanguageManager.current()
): String {
    val fmt = SimpleDateFormat("EEEE, dd MMM yyyy", lang.locale).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return fmt.format(Date(utcMillis))
}

private fun parseInitialTimeRange(raw: String?): List<Int> {
    if (raw.isNullOrBlank()) return listOf(8, 0, 10, 0, 1)
    val matches = Regex("(\\d{1,2})[:.](\\d{2})(?:\\s*(AM|PM))?", RegexOption.IGNORE_CASE).findAll(raw).toList()
    if (matches.isEmpty()) return listOf(8, 0, 10, 0, 1)

    fun extractHour24(match: MatchResult, fallback: Int): Int {
        val rawHour = match.groupValues[1].toIntOrNull() ?: return fallback
        val meridiem = match.groupValues[3].uppercase(Locale.US)
        return when (meridiem) {
            "AM" -> if (rawHour == 12) 0 else rawHour.coerceIn(0, 11)
            "PM" -> if (rawHour == 12) 12 else (rawHour.coerceIn(1, 11) + 12)
            else -> rawHour.coerceIn(0, 23)
        }
    }

    val sh = extractHour24(matches[0], 8)
    val sm = matches[0].groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
    return if (matches.size >= 2) {
        val eh = extractHour24(matches[1], (sh + 2) % 24)
        val em = matches[1].groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: sm
        listOf(sh, sm, eh, em, 1)
    } else {
        listOf(sh, sm, (sh + 2) % 24, sm, 0)
    }
}
