package com.example.ui.components

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CoverPreset
import com.example.data.ImageUtils
import com.example.data.MainThemeConfig
import com.example.data.NewsCoverPresetItem
import com.example.ui.i18n.AppLanguageManager
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.ChristmasRed
import com.example.ui.theme.ChristmasRedContainer
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch

@Composable
fun AdminMainThemeView(
    mainThemeConfig: MainThemeConfig?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveTheme: (
        imageUrl: String?,
        imageBase64: String?,
        taglineMs: String?,
        taglineEn: String?,
        christmasMode: Boolean
    ) -> Unit,
    onToggleChristmasMode: (Boolean) -> Unit,
    onResetTheme: (onDone: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val appLang = LocalAppLanguage.current

    var imageUrl by remember(mainThemeConfig?.updatedAt, mainThemeConfig?.imageUrl) {
        mutableStateOf(mainThemeConfig?.imageUrl.orEmpty())
    }
    var imageBase64 by remember(mainThemeConfig?.updatedAt, mainThemeConfig?.imageBase64) {
        mutableStateOf(mainThemeConfig?.imageBase64)
    }
    var taglineMs by remember(mainThemeConfig?.updatedAt, mainThemeConfig?.taglineMs) {
        mutableStateOf(mainThemeConfig?.taglineMs.orEmpty())
    }
    var taglineEn by remember(mainThemeConfig?.updatedAt, mainThemeConfig?.taglineEn) {
        mutableStateOf(mainThemeConfig?.taglineEn.orEmpty())
    }
    var christmasMode by remember(mainThemeConfig?.updatedAt, mainThemeConfig?.christmasMode) {
        mutableStateOf(mainThemeConfig?.christmasMode ?: false)
    }
    var isEncodingPhoto by remember { mutableStateOf(false) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var pendingConfirmResetTheme by remember { mutableStateOf(false) }

    fun handlePickedUri(uri: Uri?) {
        if (uri == null) return
        isEncodingPhoto = true
        validationError = null
        scope.launch {
            val res = ImageUtils.encodeUriToBase64(context, uri)
            isEncodingPhoto = false
            res.onSuccess { encoded ->
                imageBase64 = encoded.base64
                imageUrl = ""
                statusNote = AppLanguageManager.tr(
                    "Foto sedia disimpan (${encoded.sizeKb} KB • ${encoded.width}×${encoded.height})",
                    "Photo ready to save (${encoded.sizeKb} KB • ${encoded.width}×${encoded.height})"
                )
            }.onFailure { err ->
                validationError = err.localizedMessage ?: AppLanguageManager.tr(
                    "Gagal memproses foto daripada peranti.",
                    "Failed to process photo from device."
                )
            }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> handlePickedUri(uri) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handlePickedUri(uri) }

    fun launchPhotoPicker() {
        try {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: ActivityNotFoundException) {
            openDocumentLauncher.launch(arrayOf("image/*"))
        }
    }

    val effectiveUrl = imageUrl.trim().takeIf { it.isNotBlank() }
    val hasDraftCustomImage = !imageBase64.isNullOrBlank() || effectiveUrl != null
    val hasDraftCustomTagline = taglineMs.isNotBlank() || taglineEn.isNotBlank()
    val hasDraftCustomTheme = hasDraftCustomImage || hasDraftCustomTagline || christmasMode
    val draftPreviewTagline = MainThemeConfig(
        taglineMs = taglineMs.trim().takeIf { it.isNotBlank() },
        taglineEn = taglineEn.trim().takeIf { it.isNotBlank() },
        christmasMode = christmasMode
    ).resolvedTagline(appLang)

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("admin_main_theme_page")
        ) {
            AdminSubPageHeader(
                title = tr("Tema", "Theme"),
                subtitle = tr(
                    "Mod tema Krismas bersalji, teks tema & gambar latar kad utama",
                    "Christmas snowy theme mode, theme text & main card background"
                ),
                badgeText = when {
                    christmasMode -> tr("Krismas", "Christmas")
                    mainThemeConfig?.hasCustomTheme() == true -> tr("Tersuai", "Custom")
                    else -> tr("Asal", "Default")
                },
                onBack = onBack
            )

            // Christmas Theme Mode Card
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = if (christmasMode) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    }
                ),
                border = if (christmasMode) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                } else {
                    null
                },
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("christmas_theme_mode_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ChristmasRedContainer,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AcUnit,
                                contentDescription = null,
                                tint = ChristmasRed,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = tr("Mod Tema Krismas", "Christmas Theme Mode"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = tr(
                                "Tukar warna aplikasi kepada tema Krismas bersalji (Merah Krismas apabila Mod Gelap aktif).",
                                "Switch the app to snowy Christmas colors (Christmas Red when device Dark Mode is enabled)."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = christmasMode,
                        onCheckedChange = { enabled ->
                            christmasMode = enabled
                            onToggleChristmasMode(enabled)
                        },
                        enabled = !isBusy,
                        modifier = Modifier.testTag("christmas_theme_mode_switch")
                    )
                }
            }

            // Live Expanded + Retracted Card Preview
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
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Pratonton Kad Utama", "Main Card Preview"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = tr(
                                    "Paparan penuh dan paparan kecil semasa pengguna menatal ke atas",
                                    "Full card and retracted bar shown when users scroll up"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Expanded Header Preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .clip(MaterialTheme.shapes.large)
                    ) {
                        BulletinCoverImage(
                            coverPreset = CoverPreset.SANCTUARY,
                            imageUrl = effectiveUrl,
                            imageBase64 = imageBase64,
                            contentDescription = tr("Pratonton tema utama penuh", "Expanded main theme preview"),
                            modifier = Modifier.fillMaxSize()
                        )
                        val isDark = LocalIsDarkTheme.current
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = when {
                                            christmasMode && isDark -> listOf(Color(0x669E1B1B), Color(0xDD4A080C))
                                            christmasMode -> listOf(Color(0x66C44924), Color(0xDD2E5B49))
                                            else -> listOf(Color(0x550E4139), Color(0xDD0B2D27))
                                        }
                                    )
                                )
                        )
                        SnowfallOverlay(
                            enabled = christmasMode,
                            modifier = Modifier.fillMaxSize()
                        )
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.End,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.secondary
                                ) {
                                    Text(
                                        text = tr("Admin Gereja", "Church Admin"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "SIB Toburon",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = draftPreviewTagline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Text(
                        text = tr("Pratonton Mod Kecil (Semasa Tatal)", "Retracted Preview (On Scroll Up)"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Retracted Header Preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .clip(MaterialTheme.shapes.medium)
                    ) {
                        BulletinCoverImage(
                            coverPreset = CoverPreset.SANCTUARY,
                            imageUrl = effectiveUrl,
                            imageBase64 = imageBase64,
                            contentDescription = tr("Pratonton tema kecil", "Retracted main theme preview"),
                            modifier = Modifier.fillMaxSize()
                        )
                        val isDarkRetracted = LocalIsDarkTheme.current
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = when {
                                            christmasMode && isDarkRetracted -> listOf(Color(0x779E1B1B), Color(0xE04A080C))
                                            christmasMode -> listOf(Color(0x77C44924), Color(0xE02E5B49))
                                            else -> listOf(Color(0x770E4139), Color(0xE00B2D27))
                                        }
                                    )
                                )
                        )
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "SIB Toburon",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.58f)
                                )
                                Text(
                                    text = draftPreviewTagline,
                                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                                    color = Color.White.copy(alpha = 0.90f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondary
                            ) {
                                Text(
                                    text = tr("Admin Gereja", "Church Admin"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Theme Text & Image Source Controls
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
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = tr("Teks Tema", "Theme Text"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    OutlinedTextField(
                        value = taglineEn,
                        onValueChange = {
                            if (it.length <= MainThemeConfig.MAX_TAGLINE_LENGTH) {
                                taglineEn = it
                            }
                            validationError = null
                        },
                        label = { Text(tr("Teks Tema (Bahasa Inggeris)", "Theme Text (English)")) },
                        placeholder = { Text(MainThemeConfig.DEFAULT_TAGLINE_EN) },
                        supportingText = {
                            Text(
                                text = "${taglineEn.length}/${MainThemeConfig.MAX_TAGLINE_LENGTH} • " +
                                    tr("Kosongkan untuk teks asal", "Leave blank for default")
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("main_theme_tagline_en_input")
                    )

                    OutlinedTextField(
                        value = taglineMs,
                        onValueChange = {
                            if (it.length <= MainThemeConfig.MAX_TAGLINE_LENGTH) {
                                taglineMs = it
                            }
                            validationError = null
                        },
                        label = { Text(tr("Teks Tema (Bahasa Melayu)", "Theme Text (Malay)")) },
                        placeholder = { Text(MainThemeConfig.DEFAULT_TAGLINE_MS) },
                        supportingText = {
                            Text(
                                text = "${taglineMs.length}/${MainThemeConfig.MAX_TAGLINE_LENGTH} • " +
                                    tr("Pilihan (guna teks EN jika kosong)", "Optional (uses EN text if blank)")
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("main_theme_tagline_ms_input")
                    )

                    Text(
                        text = tr("Tukar Gambar Tema", "Change Theme Image"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { launchPhotoPicker() },
                            enabled = !isBusy && !isEncodingPhoto,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            if (isEncodingPhoto) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Galeri Telefon", "Phone Gallery"))
                        }

                        OutlinedButton(
                            onClick = { openDocumentLauncher.launch(arrayOf("image/*")) },
                            enabled = !isBusy && !isEncodingPhoto,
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

                        if (!imageBase64.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = {
                                    imageBase64 = null
                                    statusNote = null
                                    validationError = null
                                },
                                enabled = !isBusy && !isEncodingPhoto,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = tr("Buang foto", "Remove photo"),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (statusNote != null) {
                        Text(
                            text = statusNote.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = {
                            imageUrl = it
                            if (it.isNotBlank()) {
                                imageBase64 = null
                                statusNote = null
                            }
                            validationError = null
                        },
                        label = { Text(tr("Atau URL Gambar HTTPS (Pilihan)", "Or HTTPS Image URL (Optional)")) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("main_theme_url_input")
                    )

                    if (validationError != null) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                pendingConfirmResetTheme = true
                            },
                            enabled = !isBusy && !isEncodingPhoto,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("reset_main_theme_button")
                        ) {
                            Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Guna Asal", "Reset Default"))
                        }

                        Button(
                            onClick = {
                                val trimmedUrl = imageUrl.trim()
                                val trimmedTaglineMs = taglineMs.trim().takeIf { it.isNotEmpty() }
                                val trimmedTaglineEn = taglineEn.trim().takeIf { it.isNotEmpty() }
                                if (trimmedUrl.isNotEmpty() && !trimmedUrl.startsWith("https://")) {
                                    validationError = AppLanguageManager.tr(
                                        "URL gambar mesti bermula dengan https://",
                                        "Image URL must start with https://"
                                    )
                                    return@Button
                                }
                                if ((trimmedTaglineMs?.length ?: 0) > MainThemeConfig.MAX_TAGLINE_LENGTH ||
                                    (trimmedTaglineEn?.length ?: 0) > MainThemeConfig.MAX_TAGLINE_LENGTH
                                ) {
                                    validationError = AppLanguageManager.tr(
                                        "Teks tema terlalu panjang (maks ${MainThemeConfig.MAX_TAGLINE_LENGTH} aksara).",
                                        "Theme text is too long (max ${MainThemeConfig.MAX_TAGLINE_LENGTH} characters)."
                                    )
                                    return@Button
                                }
                                if (!hasDraftCustomTheme) {
                                    onResetTheme {}
                                } else {
                                    onSaveTheme(
                                        trimmedUrl.takeIf { it.isNotEmpty() },
                                        imageBase64,
                                        trimmedTaglineMs,
                                        trimmedTaglineEn,
                                        christmasMode
                                    )
                                }
                            },
                            enabled = !isBusy && !isEncodingPhoto,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("save_main_theme_button")
                        ) {
                            Text(if (isBusy) tr("Menyimpan…", "Saving…") else tr("Simpan Tema", "Save Theme"))
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (pendingConfirmResetTheme) {
        AlertDialog(
            onDismissRequest = { if (!isBusy) pendingConfirmResetTheme = false },
            title = { Text(tr("Tetapkan Semula Tema?", "Reset Theme to Default?")) },
            text = {
                Text(
                    tr(
                        "Tindakan ini akan memadam gambar tema tersuai, teks tema, dan mod Krismas kepada tetapan asal gereja.",
                        "This will clear the custom theme image, theme text, and Christmas mode back to default church settings."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetTheme {
                            imageBase64 = null
                            imageUrl = ""
                            taglineMs = ""
                            taglineEn = ""
                            christmasMode = false
                            statusNote = null
                            validationError = null
                            pendingConfirmResetTheme = false
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_reset_main_theme_button")
                ) {
                    Text(tr("Tetap Semula", "Reset"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingConfirmResetTheme = false },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("cancel_reset_main_theme_button")
                ) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }
}

@Composable
fun AdminNewsPresetsView(
    presets: List<NewsCoverPresetItem>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSavePreset: (
        existingCode: String?,
        labelMs: String,
        labelEn: String,
        fallbackPreset: CoverPreset,
        imageUrl: String?,
        imageBase64: String?,
        onDone: () -> Unit
    ) -> Unit,
    onDeletePreset: (code: String, onDone: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingPreset by remember { mutableStateOf<NewsCoverPresetItem?>(null) }
    var pendingDeletePreset by remember { mutableStateOf<NewsCoverPresetItem?>(null) }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("admin_news_presets_page")
        ) {
            item(key = "presets_mgr_header") {
                AdminSubPageHeader(
                    title = tr("Gambar Praset Berita", "News Preset Images"),
                    subtitle = tr(
                        "Tambah, edit atau padam gambar praset untuk penulisan berita",
                        "Add, edit, or delete preset cover images for news articles"
                    ),
                    badgeText = tr("${presets.size} Praset", "${presets.size} Presets"),
                    onBack = onBack
                )
            }

            item(key = "presets_mgr_add_card") {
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
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Collections,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("Urus Praset Gambar Berita", "Manage News Image Presets"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = tr(
                                        "Gambar praset ini muncul sebagai pilihan pantas semasa Admin menambah atau mengedit berita.",
                                        "These presets appear as quick cover choices when writing or editing news."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Button(
                            onClick = {
                                editingPreset = null
                                showEditorDialog = true
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_add_news_preset_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(tr("Tambah Praset Gambar Baharu", "Add New Preset Image"))
                        }
                    }
                }
            }

            itemsIndexed(
                items = presets,
                key = { _, item -> item.resolvedCode() }
            ) { index, preset ->
                val code = preset.resolvedCode()
                val primaryLabel = preset.localizedLabel(lang)
                val secondaryLabel = if (preset.labelMs.equals(preset.labelEn, ignoreCase = true)) {
                    preset.resolvedFallbackPreset().localizedLabel(lang)
                } else {
                    "${preset.labelMs} / ${preset.labelEn}"
                }
                val canDelete = presets.size > 1 && !isBusy

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 1.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_news_preset_item_$index")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 6.dp)
                    ) {
                        BulletinCoverImage(
                            coverPreset = preset.effectiveCoverPreset(),
                            imageUrl = preset.imageUrl,
                            imageBase64 = preset.imageBase64,
                            contentDescription = primaryLabel,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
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
                            Text(
                                text = if (!preset.imageBase64.isNullOrBlank() || !preset.imageUrl.isNullOrBlank()) {
                                    tr("Gambar tersuai", "Custom image")
                                } else {
                                    tr("Karya terbina", "Built-in artwork")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                editingPreset = preset
                                showEditorDialog = true
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("edit_news_preset_$code")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = tr("Edit $primaryLabel", "Edit $primaryLabel"),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { pendingDeletePreset = preset },
                            enabled = canDelete,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("delete_news_preset_$code")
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
        }
    }

    if (showEditorDialog) {
        AdminNewsPresetEditorDialog(
            initial = editingPreset,
            isBusy = isBusy,
            onDismiss = { showEditorDialog = false },
            onSave = { labelMs, labelEn, fallbackPreset, imageUrl, imageBase64 ->
                onSavePreset(
                    editingPreset?.resolvedCode(),
                    labelMs,
                    labelEn,
                    fallbackPreset,
                    imageUrl,
                    imageBase64
                ) {
                    showEditorDialog = false
                }
            }
        )
    }

    val toDelete = pendingDeletePreset
    if (toDelete != null) {
        val label = toDelete.localizedLabel(lang)
        AlertDialog(
            onDismissRequest = { if (!isBusy) pendingDeletePreset = null },
            title = { Text(tr("Padam Praset Gambar?", "Delete Image Preset?")) },
            text = {
                Text(
                    tr(
                        "Adakah anda pasti mahu memadam praset \"$label\"? Berita sedia ada tidak akan terjejas.",
                        "Are you sure you want to delete preset \"$label\"? Existing news posts will not be affected."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val code = toDelete.resolvedCode()
                        onDeletePreset(code) {
                            pendingDeletePreset = null
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_news_preset_button")
                ) {
                    Text(tr("Padam", "Delete"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeletePreset = null },
                    enabled = !isBusy
                ) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminNewsPresetEditorDialog(
    initial: NewsCoverPresetItem?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        labelMs: String,
        labelEn: String,
        fallbackPreset: CoverPreset,
        imageUrl: String?,
        imageBase64: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()

    var labelMs by remember(initial?.resolvedCode()) { mutableStateOf(initial?.labelMs.orEmpty()) }
    var labelEn by remember(initial?.resolvedCode()) { mutableStateOf(initial?.labelEn.orEmpty()) }
    var fallbackPreset by remember(initial?.resolvedCode()) {
        mutableStateOf(initial?.resolvedFallbackPreset() ?: CoverPreset.SANCTUARY)
    }
    var imageUrl by remember(initial?.resolvedCode()) { mutableStateOf(initial?.imageUrl.orEmpty()) }
    var imageBase64 by remember(initial?.resolvedCode()) { mutableStateOf(initial?.imageBase64) }
    var isEncodingPhoto by remember { mutableStateOf(false) }
    var photoStatusNote by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    fun handlePickedUri(uri: Uri?) {
        if (uri == null) return
        isEncodingPhoto = true
        validationError = null
        scope.launch {
            val res = ImageUtils.encodeUriToBase64(context, uri)
            isEncodingPhoto = false
            res.onSuccess { encoded ->
                imageBase64 = encoded.base64
                imageUrl = ""
                photoStatusNote = AppLanguageManager.tr(
                    "Foto sedia disimpan (${encoded.sizeKb} KB • ${encoded.width}×${encoded.height})",
                    "Photo ready to save (${encoded.sizeKb} KB • ${encoded.width}×${encoded.height})"
                )
            }.onFailure { err ->
                validationError = err.localizedMessage ?: AppLanguageManager.tr(
                    "Gagal memproses foto daripada peranti.",
                    "Failed to process photo from device."
                )
            }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> handlePickedUri(uri) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handlePickedUri(uri) }

    fun launchPhotoPicker() {
        try {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: ActivityNotFoundException) {
            openDocumentLauncher.launch(arrayOf("image/*"))
        }
    }

    val effectiveUrl = imageUrl.trim().takeIf { it.isNotBlank() }
    val previewCoverPreset = if (!imageBase64.isNullOrBlank() || effectiveUrl != null) {
        CoverPreset.CUSTOM
    } else {
        fallbackPreset
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy && !isEncodingPhoto) onDismiss() },
        title = {
            Text(
                text = if (initial == null) {
                    tr("Tambah Praset Gambar", "Add Preset Image")
                } else {
                    tr("Edit Praset Gambar", "Edit Preset Image")
                },
                style = MaterialTheme.typography.headlineSmall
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
                    value = labelMs,
                    onValueChange = { labelMs = it; validationError = null },
                    label = { Text(tr("Nama Praset (Bahasa Melayu) *", "Preset Name (Malay) *")) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preset_label_ms_input")
                )

                OutlinedTextField(
                    value = labelEn,
                    onValueChange = { labelEn = it; validationError = null },
                    label = { Text(tr("Nama Bahasa Inggeris (Pilihan)", "English Name (Optional)")) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preset_label_en_input")
                )

                Text(tr("Pratonton Gambar Praset", "Preset Image Preview"), style = MaterialTheme.typography.labelLarge)
                BulletinCoverImage(
                    coverPreset = previewCoverPreset,
                    imageUrl = effectiveUrl,
                    imageBase64 = imageBase64,
                    contentDescription = tr("Pratonton praset gambar", "Preset image preview"),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                        .clip(RoundedCornerShape(12.dp))
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = { launchPhotoPicker() },
                        enabled = !isBusy && !isEncodingPhoto,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isEncodingPhoto) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Galeri Telefon", "Phone Gallery"))
                    }
                    OutlinedButton(
                        onClick = { openDocumentLauncher.launch(arrayOf("image/*")) },
                        enabled = !isBusy && !isEncodingPhoto
                    ) {
                        Icon(
                            Icons.Filled.FolderOpen,
                            contentDescription = tr("Pilih fail gambar", "Choose image file"),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Fail", "File"))
                    }
                    if (!imageBase64.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                imageBase64 = null
                                photoStatusNote = null
                            }
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = tr("Buang foto", "Remove photo"),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (photoStatusNote != null) {
                    Text(
                        text = photoStatusNote.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = {
                        imageUrl = it
                        if (it.isNotBlank()) {
                            imageBase64 = null
                            photoStatusNote = null
                        }
                        validationError = null
                    },
                    label = { Text(tr("Atau URL Gambar HTTPS (Pilihan)", "Or HTTPS Image URL (Optional)")) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preset_image_url_input")
                )

                Text(
                    text = tr("Karya Asal (Jika tiada foto tersuai)", "Fallback Artwork (If no custom photo)"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(CoverPreset.SANCTUARY, CoverPreset.WORSHIP, CoverPreset.FELLOWSHIP).forEach { preset ->
                        FilterChip(
                            selected = fallbackPreset == preset,
                            onClick = { fallbackPreset = preset },
                            label = { Text(preset.localizedLabel(lang), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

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
                enabled = !isBusy && !isEncodingPhoto,
                onClick = {
                    val trimmedMs = labelMs.trim()
                    val trimmedEn = labelEn.trim().ifBlank { trimmedMs }
                    val trimmedUrl = imageUrl.trim()
                    when {
                        trimmedMs.length < 2 -> validationError = AppLanguageManager.tr(
                            "Nama praset minimum 2 aksara.",
                            "Preset name must be at least 2 characters."
                        )
                        trimmedUrl.isNotEmpty() && !trimmedUrl.startsWith("https://") -> {
                            validationError = AppLanguageManager.tr(
                                "URL gambar mesti bermula dengan https://",
                                "Image URL must start with https://"
                            )
                        }
                        else -> onSave(
                            trimmedMs,
                            trimmedEn,
                            fallbackPreset,
                            trimmedUrl.takeIf { it.isNotEmpty() },
                            imageBase64
                        )
                    }
                },
                modifier = Modifier.testTag("save_news_preset_button")
            ) {
                Text(if (isBusy) tr("Menyimpan…", "Saving…") else tr("Simpan", "Save"))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy && !isEncodingPhoto
            ) {
                Text(tr("Batal", "Cancel"))
            }
        }
    )
}
