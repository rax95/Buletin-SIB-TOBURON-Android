package com.example.ui.components

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CoverPreset
import com.example.data.ImageUtils
import com.example.data.MainThemeConfig
import com.example.ui.i18n.AppLanguageManager
import com.example.ui.i18n.tr
import kotlinx.coroutines.launch

@Composable
fun ChurchAdminViewDropdownPill(
    isViewingAsNormalUser: Boolean,
    testTag: String,
    onSelectAdminView: () -> Unit,
    onSelectUserView: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.secondary,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.25f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(50))
                .clickable { expanded = true }
                .testTag(testTag)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp)
            ) {
                Text(
                    text = tr("Admin Gereja", "Church Admin"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondary
                )
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = tr("Tukar mod paparan", "Switch view mode"),
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = tr("Paparan Admin", "Admin View"),
                        fontWeight = if (!isViewingAsNormalUser) FontWeight.Bold else FontWeight.Normal
                    )
                },
                leadingIcon = {
                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                },
                trailingIcon = if (!isViewingAsNormalUser) {
                    { Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                } else null,
                onClick = {
                    expanded = false
                    onSelectAdminView()
                },
                modifier = Modifier.testTag("header_dropdown_admin_view")
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = tr("Paparan Pengguna", "User View"),
                        fontWeight = if (isViewingAsNormalUser) FontWeight.Bold else FontWeight.Normal
                    )
                },
                leadingIcon = {
                    Icon(Icons.Filled.Person, contentDescription = null)
                },
                trailingIcon = if (isViewingAsNormalUser) {
                    { Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                } else null,
                onClick = {
                    expanded = false
                    onSelectUserView()
                },
                modifier = Modifier.testTag("header_dropdown_user_view")
            )
        }
    }
}

@Composable
fun QuickHeaderImageThemeDialog(
    mainThemeConfig: MainThemeConfig?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        imageUrl: String?,
        imageBase64: String?,
        taglineMs: String?,
        taglineEn: String?,
        christmasMode: Boolean,
        onDone: () -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var imageUrl by remember(mainThemeConfig?.imageUrl) {
        mutableStateOf(mainThemeConfig?.imageUrl.orEmpty())
    }
    var imageBase64 by remember(mainThemeConfig?.imageBase64) {
        mutableStateOf(mainThemeConfig?.imageBase64)
    }
    var christmasMode by remember(mainThemeConfig?.christmasMode) {
        mutableStateOf(mainThemeConfig?.christmasMode ?: false)
    }
    var isEncoding by remember { mutableStateOf(false) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var errorNote by remember { mutableStateOf<String?>(null) }

    fun handleUri(uri: Uri?) {
        if (uri == null) return
        isEncoding = true
        errorNote = null
        scope.launch {
            val res = ImageUtils.encodeUriToBase64(context, uri)
            isEncoding = false
            res.onSuccess { encoded ->
                imageBase64 = encoded.base64
                imageUrl = ""
                statusNote = AppLanguageManager.tr(
                    "Foto sedia disimpan (${encoded.sizeKb} KB)",
                    "Photo ready to save (${encoded.sizeKb} KB)"
                )
            }.onFailure { err ->
                errorNote = err.localizedMessage ?: AppLanguageManager.tr(
                    "Gagal memproses gambar.",
                    "Failed to process image."
                )
            }
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> handleUri(uri) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handleUri(uri) }

    val effectiveUrl = imageUrl.trim().takeIf { it.isNotBlank() }

    AlertDialog(
        onDismissRequest = { if (!isBusy && !isEncoding) onDismiss() },
        title = { Text(tr("Tema Gambar Pengepala", "Header Image Theme")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    BulletinCoverImage(
                        coverPreset = CoverPreset.SANCTUARY,
                        imageUrl = effectiveUrl,
                        imageBase64 = imageBase64,
                        contentDescription = tr("Pratonton gambar pengepala", "Header image preview"),
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            try {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            } catch (_: ActivityNotFoundException) {
                                openDocLauncher.launch(arrayOf("image/*"))
                            }
                        },
                        enabled = !isBusy && !isEncoding,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        if (isEncoding) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Galeri", "Gallery"))
                    }
                    OutlinedButton(
                        onClick = { openDocLauncher.launch(arrayOf("image/*")) },
                        enabled = !isBusy && !isEncoding,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Fail", "File"))
                    }
                    if (!imageBase64.isNullOrBlank() || imageUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                imageBase64 = null
                                imageUrl = ""
                                statusNote = null
                                errorNote = null
                            },
                            enabled = !isBusy && !isEncoding,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = tr("Gambar asal", "Reset image"),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                statusNote?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }

                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = {
                        imageUrl = it
                        if (it.isNotBlank()) {
                            imageBase64 = null
                            statusNote = null
                        }
                        errorNote = null
                    },
                    label = { Text(tr("Atau URL HTTPS", "Or HTTPS URL")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.Filled.AcUnit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tr("Mod Krismas (Salji)", "Christmas Mode (Snow)"),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = christmasMode,
                            onCheckedChange = { christmasMode = it },
                            enabled = !isBusy && !isEncoding
                        )
                    }
                }

                errorNote?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedUrl = imageUrl.trim()
                    if (trimmedUrl.isNotEmpty() && !trimmedUrl.startsWith("https://")) {
                        errorNote = AppLanguageManager.tr(
                            "URL gambar mesti bermula dengan https://",
                            "Image URL must start with https://"
                        )
                        return@Button
                    }
                    onSave(
                        trimmedUrl.takeIf { it.isNotEmpty() },
                        imageBase64,
                        mainThemeConfig?.taglineMs,
                        mainThemeConfig?.taglineEn,
                        christmasMode,
                        onDismiss
                    )
                },
                enabled = !isBusy && !isEncoding,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("quick_header_image_save_btn")
            ) {
                Text(if (isBusy) tr("Menyimpan…", "Saving…") else tr("Simpan", "Save"))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy && !isEncoding,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(tr("Batal", "Cancel"))
            }
        }
    )
}

@Composable
fun QuickHeaderTextThemeDialog(
    mainThemeConfig: MainThemeConfig?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        imageUrl: String?,
        imageBase64: String?,
        taglineMs: String?,
        taglineEn: String?,
        christmasMode: Boolean,
        onDone: () -> Unit
    ) -> Unit
) {
    var taglineEn by remember(mainThemeConfig?.taglineEn) {
        mutableStateOf(mainThemeConfig?.taglineEn.orEmpty())
    }
    var taglineMs by remember(mainThemeConfig?.taglineMs) {
        mutableStateOf(mainThemeConfig?.taglineMs.orEmpty())
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(tr("Tema Teks Pengepala", "Header Text Theme")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = taglineEn,
                    onValueChange = { if (it.length <= MainThemeConfig.MAX_TAGLINE_LENGTH) taglineEn = it },
                    label = { Text(tr("Teks Tema (EN)", "Theme Text (English)")) },
                    placeholder = { Text(MainThemeConfig.DEFAULT_TAGLINE_EN) },
                    supportingText = {
                        Text("${taglineEn.length}/${MainThemeConfig.MAX_TAGLINE_LENGTH}")
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_header_tagline_en_input")
                )
                OutlinedTextField(
                    value = taglineMs,
                    onValueChange = { if (it.length <= MainThemeConfig.MAX_TAGLINE_LENGTH) taglineMs = it },
                    label = { Text(tr("Teks Tema (BM)", "Theme Text (Malay)")) },
                    placeholder = { Text(MainThemeConfig.DEFAULT_TAGLINE_MS) },
                    supportingText = {
                        Text("${taglineMs.length}/${MainThemeConfig.MAX_TAGLINE_LENGTH}")
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_header_tagline_ms_input")
                )
                OutlinedButton(
                    onClick = {
                        taglineEn = ""
                        taglineMs = ""
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Kosongkan (Teks Asal)", "Clear (Use Default Text)"))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        mainThemeConfig?.imageUrl,
                        mainThemeConfig?.imageBase64,
                        taglineMs.trim().takeIf { it.isNotEmpty() },
                        taglineEn.trim().takeIf { it.isNotEmpty() },
                        mainThemeConfig?.christmasMode ?: false,
                        onDismiss
                    )
                },
                enabled = !isBusy,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("quick_header_text_save_btn")
            ) {
                Text(if (isBusy) tr("Menyimpan…", "Saving…") else tr("Simpan", "Save"))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(tr("Batal", "Cancel"))
            }
        }
    )
}
