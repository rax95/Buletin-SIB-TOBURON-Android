package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.InfoChecklistItem
import com.example.data.InfoEntry
import com.example.data.InfoSection
import com.example.ui.i18n.tr

@Composable
fun AdminInfoSectionEditorDialog(
    initial: InfoSection?,
    isChecklist: Boolean = false,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        titleMs: String,
        titleEn: String,
        descriptionMs: String,
        descriptionEn: String
    ) -> Unit
) {
    val effectiveChecklist = initial?.isChecklist() ?: isChecklist
    var titleMs by remember(initial) { mutableStateOf(initial?.titleMs.orEmpty()) }
    var titleEn by remember(initial) { mutableStateOf(initial?.titleEn.orEmpty()) }
    var descriptionMs by remember(initial) { mutableStateOf(initial?.descriptionMs.orEmpty()) }
    var descriptionEn by remember(initial) { mutableStateOf(initial?.descriptionEn.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val missingTitleError = tr(
        "Tajuk item wajib diisi (maks 80 aksara).",
        "Item title is required (max 80 characters)."
    )

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = {
            Text(
                text = when {
                    initial == null && effectiveChecklist -> tr("Tambah Checklist Info", "Add Info Checklist")
                    initial != null && effectiveChecklist -> tr("Edit Checklist Info", "Edit Info Checklist")
                    initial == null -> tr("Tambah Senarai Info", "Add Info List")
                    else -> tr("Edit Senarai Info", "Edit Info List")
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = titleMs,
                    onValueChange = {
                        titleMs = it.take(80)
                        errorText = null
                    },
                    label = { Text(tr("Tajuk (Bahasa Melayu) *", "Title (Malay) *")) },
                    placeholder = {
                        Text(
                            if (effectiveChecklist) {
                                tr("cth. Persediaan Ibadah Ahad", "e.g. Sunday Service Checklist")
                            } else {
                                tr("cth. Lirik Lagu", "e.g. Song Lyrics")
                            }
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("info_section_title_ms_input")
                )

                OutlinedTextField(
                    value = titleEn,
                    onValueChange = {
                        titleEn = it.take(80)
                        errorText = null
                    },
                    label = { Text(tr("Tajuk (Bahasa Inggeris)", "Title (English)")) },
                    placeholder = { Text(tr("Kosongkan jika sama dengan BM", "Leave blank if same as Malay")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("info_section_title_en_input")
                )

                OutlinedTextField(
                    value = descriptionMs,
                    onValueChange = { descriptionMs = it.take(200) },
                    label = { Text(tr("Keterangan ringkas (BM)", "Short description (Malay)")) },
                    placeholder = {
                        Text(
                            if (effectiveChecklist) {
                                tr(
                                    "cth. Senarai semak tugasan dan peralatan gereja",
                                    "e.g. Task & equipment preparation checklist"
                                )
                            } else {
                                tr(
                                    "cth. Koleksi lirik lagu pujian & penyembahan",
                                    "e.g. Praise & worship lyrics collection"
                                )
                            }
                        )
                    },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("info_section_desc_ms_input")
                )

                OutlinedTextField(
                    value = descriptionEn,
                    onValueChange = { descriptionEn = it.take(200) },
                    label = { Text(tr("Keterangan ringkas (Inggeris)", "Short description (English)")) },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("info_section_desc_en_input")
                )

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanMs = titleMs.trim()
                    if (cleanMs.isBlank()) {
                        errorText = missingTitleError
                    } else {
                        val resolvedEn = titleEn.trim().ifBlank { cleanMs }
                        val cleanDescMs = descriptionMs.trim()
                        val resolvedDescEn = descriptionEn.trim().ifBlank { cleanDescMs }
                        onSave(cleanMs, resolvedEn, cleanDescMs, resolvedDescEn)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("save_info_section_button")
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
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy,
                modifier = Modifier.testTag("cancel_info_section_button")
            ) {
                Text(tr("Batal", "Cancel"))
            }
        }
    )
}

@Composable
fun AdminInfoEntryEditorDialog(
    initial: InfoEntry?,
    sectionTitle: String,
    isLyricsSection: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        subtitle: String?,
        content: String,
        pinned: Boolean
    ) -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var subtitle by remember(initial) { mutableStateOf(initial?.subtitle.orEmpty()) }
    var content by remember(initial) { mutableStateOf(initial?.content.orEmpty()) }
    var pinned by remember(initial) { mutableStateOf(initial?.pinned ?: false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val missingTitleErr = tr("Tajuk wajib diisi.", "Title is required.")
    val missingContentErr = if (isLyricsSection) {
        tr("Sila masukkan teks lirik penuh.", "Please enter the full lyrics text.")
    } else {
        tr("Kandungan wajib diisi.", "Content is required.")
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = {
            Column {
                Text(
                    text = if (initial == null) {
                        if (isLyricsSection) tr("Tambah Lirik Lagu", "Add Song Lyrics")
                        else tr("Tambah Kandungan Info", "Add Info Entry")
                    } else {
                        if (isLyricsSection) tr("Edit Lirik Lagu", "Edit Song Lyrics")
                        else tr("Edit Kandungan Info", "Edit Info Entry")
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = sectionTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(160)
                        errorText = null
                    },
                    label = {
                        Text(
                            if (isLyricsSection) tr("Tajuk Lagu *", "Song Title *")
                            else tr("Tajuk *", "Title *")
                        )
                    },
                    placeholder = {
                        Text(
                            if (isLyricsSection) tr("cth. Tuhan Adalah Gembalaku", "e.g. Amazing Grace")
                            else tr("Masukkan tajuk", "Enter title")
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("info_entry_title_input")
                )

                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it.take(160) },
                    label = {
                        Text(
                            if (isLyricsSection) tr("Artis / Nada Kunci (Pilihan)", "Artist / Key (Optional)")
                            else tr("Subtajuk / Catatan (Pilihan)", "Subtitle / Note (Optional)")
                        )
                    },
                    placeholder = {
                        Text(
                            if (isLyricsSection) tr("cth. Key: G • Tempo Sederhana", "e.g. Key: G • Worship")
                            else tr("Catatan ringkas pilihan", "Optional short note")
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("info_entry_subtitle_input")
                )

                OutlinedTextField(
                    value = content,
                    onValueChange = {
                        content = it.take(12000)
                        errorText = null
                    },
                    label = {
                        Text(
                            if (isLyricsSection) tr("Lirik Penuh *", "Full Lyrics *")
                            else tr("Kandungan Penuh *", "Full Content *")
                        )
                    },
                    placeholder = {
                        Text(
                            if (isLyricsSection) {
                                tr(
                                    "Taip atau tampal lirik penuh lagu di sini...",
                                    "Type or paste the full song lyrics here..."
                                )
                            } else {
                                tr(
                                    "Taip maklumat penuh di sini...",
                                    "Type full content here..."
                                )
                            }
                        )
                    },
                    minLines = 6,
                    maxLines = 14,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("info_entry_content_input")
                )

                Text(
                    text = "${content.length} / 12000",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Semat di atas", "Pin to top"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = tr(
                                    "Paparkan tajuk ini di bahagian paling atas",
                                    "Keep this title at the top of the list"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = pinned,
                            onCheckedChange = { pinned = it },
                            modifier = Modifier.testTag("info_entry_pinned_switch")
                        )
                    }
                }

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanContent = content.trimEnd()
                    when {
                        cleanTitle.isBlank() -> errorText = missingTitleErr
                        cleanContent.isBlank() -> errorText = missingContentErr
                        else -> onSave(
                            cleanTitle,
                            subtitle.trim().takeIf { it.isNotEmpty() },
                            cleanContent,
                            pinned
                        )
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("save_info_entry_button")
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
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy,
                modifier = Modifier.testTag("cancel_info_entry_button")
            ) {
                Text(tr("Batal", "Cancel"))
            }
        }
    )
}

@Composable
fun AdminChecklistItemEditorDialog(
    initial: InfoChecklistItem?,
    sectionTitle: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        note: String?,
        checked: Boolean
    ) -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var note by remember(initial) { mutableStateOf(initial?.note.orEmpty()) }
    var checked by remember(initial) { mutableStateOf(initial?.checked ?: false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val missingTitleErr = tr(
        "Tajuk item checklist wajib diisi.",
        "Checklist item title is required."
    )

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = {
            Column {
                Text(
                    text = if (initial == null) {
                        tr("Tambah Item Checklist", "Add Checklist Item")
                    } else {
                        tr("Edit Item Checklist", "Edit Checklist Item")
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = sectionTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(160)
                        errorText = null
                    },
                    label = { Text(tr("Perkara / Tugasan *", "Checklist Item *")) },
                    placeholder = {
                        Text(
                            tr(
                                "cth. Semak sistem audio & mikrofon",
                                "e.g. Check audio system & microphones"
                            )
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checklist_item_title_input")
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text(tr("Catatan (Pilihan)", "Note (Optional)")) },
                    placeholder = {
                        Text(
                            tr(
                                "cth. Bertugas: Pasukan Teknikal",
                                "e.g. Assigned: Media Team"
                            )
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checklist_item_note_input")
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Tandakan sudah selesai", "Mark as completed"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = tr(
                                    "Status semakan item ini",
                                    "Current completion status"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = checked,
                            onCheckedChange = { checked = it },
                            modifier = Modifier.testTag("checklist_item_checked_switch")
                        )
                    }
                }

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isBlank()) {
                        errorText = missingTitleErr
                    } else {
                        onSave(
                            cleanTitle,
                            note.trim().takeIf { it.isNotEmpty() },
                            checked
                        )
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("save_checklist_item_button")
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
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy,
                modifier = Modifier.testTag("cancel_checklist_item_button")
            ) {
                Text(tr("Batal", "Cancel"))
            }
        }
    )
}

