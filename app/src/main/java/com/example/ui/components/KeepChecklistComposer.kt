package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChecklistDraftItem
import com.example.ui.i18n.tr

private data class KeepDraftRowState(
    val localId: Long,
    val title: String = "",
    val checked: Boolean = false
)

@Composable
fun KeepChecklistComposerScreen(
    isBusy: Boolean,
    onBack: () -> Unit,
    onSave: (title: String, description: String, items: List<ChecklistDraftItem>) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = !isBusy) { onBack() }

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var nextRowId by remember { mutableLongStateOf(2L) }
    val rows = remember {
        mutableStateListOf(KeepDraftRowState(localId = 1L, title = "", checked = false))
    }
    var showCheckedSection by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val titleFocusRequester = remember { FocusRequester() }
    val rowFocusRequesters = remember { mutableMapOf<Long, FocusRequester>() }
    var pendingFocusRowId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(Unit) {
        titleFocusRequester.requestFocus()
    }

    LaunchedEffect(pendingFocusRowId, rows.size) {
        val targetId = pendingFocusRowId ?: return@LaunchedEffect
        val requester = rowFocusRequesters[targetId]
        if (requester != null) {
            runCatching { requester.requestFocus() }
            pendingFocusRowId = null
        }
    }

    val uncheckedRows = rows.filter { !it.checked }
    val checkedRows = rows.filter { it.checked }

    fun appendNewRow(afterRowId: Long? = null) {
        val newId = nextRowId++
        val newRow = KeepDraftRowState(localId = newId, title = "", checked = false)
        if (afterRowId == null) {
            rows.add(newRow)
        } else {
            val idx = rows.indexOfFirst { it.localId == afterRowId }
            if (idx >= 0) rows.add(idx + 1, newRow) else rows.add(newRow)
        }
        pendingFocusRowId = newId
    }

    val missingTitleErr = tr(
        "Sila masukkan tajuk checklist.",
        "Please enter a checklist title."
    )

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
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
                        enabled = !isBusy,
                        modifier = Modifier.testTag("keep_composer_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = tr("Batal dan kembali", "Cancel and go back")
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.Checklist,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr("Checklist Baharu", "New Checklist"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val cleanTitle = title.trim()
                            if (cleanTitle.isEmpty()) {
                                errorText = missingTitleErr
                                runCatching { titleFocusRequester.requestFocus() }
                            } else {
                                val drafts = rows.mapNotNull { row ->
                                    val cleanItem = row.title.trim().take(160)
                                    if (cleanItem.isEmpty()) null
                                    else ChecklistDraftItem(title = cleanItem, checked = row.checked)
                                }
                                onSave(cleanTitle, description.trim(), drafts)
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .testTag("keep_composer_save_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(tr("Simpan", "Save"))
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                    ) {
                        // Keep-style borderless Title
                        KeepBorderlessTextField(
                            value = title,
                            onValueChange = {
                                title = it.take(80)
                                errorText = null
                            },
                            placeholder = tr("Tajuk...", "Title..."),
                            textStyle = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            imeAction = ImeAction.Next,
                            onImeAction = {
                                val firstId = uncheckedRows.firstOrNull()?.localId
                                if (firstId != null) {
                                    pendingFocusRowId = firstId
                                } else {
                                    appendNewRow()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(titleFocusRequester)
                                .testTag("keep_composer_title_input")
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Optional compact subtitle/note
                        KeepBorderlessTextField(
                            value = description,
                            onValueChange = { description = it.take(200) },
                            placeholder = tr(
                                "Catatan ringkas (pilihan)...",
                                "Short note (optional)..."
                            ),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            imeAction = ImeAction.Next,
                            onImeAction = {
                                val firstId = uncheckedRows.firstOrNull()?.localId
                                if (firstId != null) {
                                    pendingFocusRowId = firstId
                                } else {
                                    appendNewRow()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("keep_composer_desc_input")
                        )

                        if (errorText != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = errorText.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            modifier = Modifier.padding(vertical = 12.dp)
                        )

                        // Active (Unchecked) Checklist Rows
                        uncheckedRows.forEach { row ->
                            val requester = remember(row.localId) {
                                rowFocusRequesters.getOrPut(row.localId) { FocusRequester() }
                            }
                            KeepComposerItemRow(
                                row = row,
                                focusRequester = requester,
                                canRemove = rows.size > 1 || row.title.isNotEmpty(),
                                onCheckedChange = { checked ->
                                    val idx = rows.indexOfFirst { it.localId == row.localId }
                                    if (idx >= 0) rows[idx] = rows[idx].copy(checked = checked)
                                },
                                onTitleChange = { newTitle ->
                                    val idx = rows.indexOfFirst { it.localId == row.localId }
                                    if (idx >= 0) rows[idx] = rows[idx].copy(title = newTitle.take(160))
                                },
                                onNextAction = { appendNewRow(afterRowId = row.localId) },
                                onRemove = {
                                    if (rows.size == 1) {
                                        rows[0] = rows[0].copy(title = "", checked = false)
                                    } else {
                                        rowFocusRequesters.remove(row.localId)
                                        rows.removeAll { it.localId == row.localId }
                                    }
                                }
                            )
                        }

                        // Keep-style "+ Item senarai" row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = !isBusy) { appendNewRow() }
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .testTag("keep_composer_add_item_row")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = tr("Item senarai", "List item"),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Collapsible Ticked Items section (just like Google Keep)
                        if (checkedRows.isNotEmpty()) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                modifier = Modifier.padding(vertical = 8.dp)
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showCheckedSection = !showCheckedSection }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("keep_composer_checked_toggle")
                            ) {
                                Icon(
                                    imageVector = if (showCheckedSection) {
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
                                        "${checkedRows.size} item selesai",
                                        "${checkedRows.size} ticked items"
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            AnimatedVisibility(visible = showCheckedSection) {
                                Column {
                                    checkedRows.forEach { row ->
                                        val requester = remember(row.localId) {
                                            rowFocusRequesters.getOrPut(row.localId) { FocusRequester() }
                                        }
                                        KeepComposerItemRow(
                                            row = row,
                                            focusRequester = requester,
                                            canRemove = true,
                                            onCheckedChange = { checked ->
                                                val idx = rows.indexOfFirst { it.localId == row.localId }
                                                if (idx >= 0) rows[idx] = rows[idx].copy(checked = checked)
                                            },
                                            onTitleChange = { newTitle ->
                                                val idx = rows.indexOfFirst { it.localId == row.localId }
                                                if (idx >= 0) rows[idx] = rows[idx].copy(title = newTitle.take(160))
                                            },
                                            onNextAction = { appendNewRow() },
                                            onRemove = {
                                                if (rows.size == 1) {
                                                    rows[0] = rows[0].copy(title = "", checked = false)
                                                } else {
                                                    rowFocusRequesters.remove(row.localId)
                                                    rows.removeAll { it.localId == row.localId }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun KeepComposerItemRow(
    row: KeepDraftRowState,
    focusRequester: FocusRequester,
    canRemove: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onTitleChange: (String) -> Unit,
    onNextAction: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Checkbox(
            checked = row.checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag("keep_draft_checkbox_${row.localId}")
        )
        KeepBorderlessTextField(
            value = row.title,
            onValueChange = onTitleChange,
            placeholder = tr("Tulis item...", "Write item..."),
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = if (row.checked) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                textDecoration = if (row.checked) TextDecoration.LineThrough else TextDecoration.None
            ),
            imeAction = ImeAction.Next,
            onImeAction = onNextAction,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp)
                .focusRequester(focusRequester)
                .testTag("keep_draft_input_${row.localId}")
        )
        if (canRemove) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier.testTag("keep_draft_remove_${row.localId}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = tr("Buang baris", "Remove row"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
internal fun KeepBorderlessTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    textStyle: androidx.compose.ui.text.TextStyle,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: () -> Unit = {}
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = textStyle,
        singleLine = true,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(
            onNext = { onImeAction() },
            onDone = { onImeAction() }
        ),
        decorationBox = { innerTextField ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = textStyle.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            textDecoration = TextDecoration.None
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                innerTextField()
            }
        },
        modifier = modifier
    )
}
