package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Wc
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.MemberExportField
import com.example.data.MemberExportFormat
import com.example.ui.i18n.AppLanguageManager
import com.example.ui.i18n.tr

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminMemberExportDialog(
    membersCount: Int,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSelectFormat: (MemberExportFormat, Set<MemberExportField>) -> Unit
) {
    var selectedFields by remember { mutableStateOf(MemberExportField.defaultSet()) }
    val lang = AppLanguageManager.current()
    val hasSelection = selectedFields.isNotEmpty()
    val totalFieldCount = MemberExportField.entries.size

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .heightIn(max = 680.dp)
                .testTag("export_members_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = tr("Eksport Senarai Ahli", "Export Members List"),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tr(
                                    "$membersCount ahli • ${selectedFields.size}/$totalFieldCount maklumat dipilih",
                                    "$membersCount members • ${selectedFields.size}/$totalFieldCount details selected"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("export_selected_count_label")
                            )
                        }
                    }
                    IconButton(
                        onClick = { if (!isBusy) onDismiss() }
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = tr("Tutup", "Close"))
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                if (isBusy) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp, horizontal = 20.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 3.dp
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = tr(
                                "Menyediakan fail eksport & gambar profil...",
                                "Preparing export file & profile photos..."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        // Section 1: Detail Selector
                        Text(
                            text = tr("1. Pilih Maklumat untuk Dieksport", "1. Choose Details to Export"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))

                        // Quick Preset Chips
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val allSet = MemberExportField.defaultSet()
                            val basicSet = MemberExportField.basicPreset()
                            val churchSet = MemberExportField.churchRecordPreset()

                            FilterChip(
                                selected = selectedFields == allSet,
                                onClick = { selectedFields = allSet },
                                label = { Text(tr("Semua", "All")) },
                                leadingIcon = if (selectedFields == allSet) {
                                    { Icon(Icons.Filled.Check, null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("export_preset_all")
                            )
                            FilterChip(
                                selected = selectedFields == basicSet,
                                onClick = { selectedFields = basicSet },
                                label = { Text(tr("Ringkas", "Basic")) },
                                leadingIcon = if (selectedFields == basicSet) {
                                    { Icon(Icons.Filled.Check, null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("export_preset_basic")
                            )
                            FilterChip(
                                selected = selectedFields == churchSet,
                                onClick = { selectedFields = churchSet },
                                label = { Text(tr("Rekod Gereja", "Church Record")) },
                                leadingIcon = if (selectedFields == churchSet) {
                                    { Icon(Icons.Filled.Check, null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("export_preset_church")
                            )
                            FilterChip(
                                selected = selectedFields.isEmpty(),
                                onClick = { selectedFields = emptySet() },
                                label = { Text(tr("Kosongkan", "Clear")) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("export_preset_clear")
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        // Checklist Container
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                MemberExportField.entries.forEachIndexed { idx, field ->
                                    val checked = field in selectedFields
                                    val onToggle = {
                                        selectedFields = if (checked) {
                                            selectedFields - field
                                        } else {
                                            selectedFields + field
                                        }
                                    }
                                    ExportFieldCheckRow(
                                        field = field,
                                        label = field.localizedLabel(lang),
                                        subtitle = if (field == MemberExportField.PROFILE_PHOTO) {
                                            tr(
                                                "Disertakan terus dalam jadual Excel & PDF",
                                                "Embedded directly inside Excel & PDF tables"
                                            )
                                        } else null,
                                        checked = checked,
                                        onToggle = onToggle,
                                        modifier = Modifier.testTag("export_field_${field.name.lowercase()}")
                                    )
                                    if (idx < MemberExportField.entries.lastIndex) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        // Section 2: Export Format
                        Text(
                            text = tr("2. Pilih Format Fail", "2. Choose File Format"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (!hasSelection) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = tr(
                                    "Sila pilih sekurang-kurangnya satu maklumat ahli di atas.",
                                    "Please select at least one member detail above."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("export_empty_selection_error")
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        ExportFormatOptionCard(
                            icon = Icons.Filled.TableChart,
                            title = "Excel (.xlsx)",
                            description = tr(
                                "Fail jadual dengan kolum pilihan & gambar profil terbenam.",
                                "Spreadsheet with selected columns & embedded profile photos."
                            ),
                            enabled = hasSelection,
                            onClick = { onSelectFormat(MemberExportFormat.EXCEL, selectedFields) },
                            modifier = Modifier.testTag("export_excel_option")
                        )

                        Spacer(Modifier.height(10.dp))

                        ExportFormatOptionCard(
                            icon = Icons.Filled.PictureAsPdf,
                            title = "PDF (.pdf)",
                            description = tr(
                                "Dokumen rasmi sedia cetak dengan kolum pilihan & foto profil.",
                                "Print-ready official document with selected columns & profile photos."
                            ),
                            enabled = hasSelection,
                            onClick = { onSelectFormat(MemberExportFormat.PDF, selectedFields) },
                            modifier = Modifier.testTag("export_pdf_option")
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    TextButton(
                        onClick = { if (!isBusy) onDismiss() },
                        enabled = !isBusy,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(tr("Batal", "Cancel"))
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportFieldCheckRow(
    field: MemberExportField,
    label: String,
    subtitle: String?,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = { onToggle() }
            )
            .padding(start = 6.dp, end = 14.dp, top = 4.dp, bottom = 4.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.padding(12.dp)
        )
        Icon(
            imageVector = fieldIcon(field),
            contentDescription = null,
            tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun fieldIcon(field: MemberExportField): ImageVector = when (field) {
    MemberExportField.PROFILE_PHOTO -> Icons.Filled.AccountCircle
    MemberExportField.FULL_NAME -> Icons.Filled.Person
    MemberExportField.MYKAD -> Icons.Filled.Badge
    MemberExportField.PHONE -> Icons.Filled.Phone
    MemberExportField.GENDER -> Icons.Filled.Wc
    MemberExportField.BIRTH_DATE -> Icons.Filled.CalendarToday
    MemberExportField.AGE -> Icons.Filled.Cake
    MemberExportField.MARITAL_STATUS -> Icons.Filled.Favorite
    MemberExportField.SPOUSE_NAME -> Icons.Filled.Favorite
    MemberExportField.BAPTISM_STATUS -> Icons.Filled.WaterDrop
    MemberExportField.SIB_NUMBER -> Icons.Filled.ConfirmationNumber
    MemberExportField.EMAIL -> Icons.Filled.Email
}

@Composable
private fun ExportFormatOptionCard(
    icon: ImageVector,
    title: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (enabled) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
