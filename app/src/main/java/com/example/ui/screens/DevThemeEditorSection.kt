package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CustomUiThemePreset
import com.example.data.GlobalUiThemeConfig
import com.example.ui.theme.CustomThemeColors
import com.example.ui.theme.roundPercent

private enum class ThemeColorSlot(
    val key: String,
    val labelEn: String,
    val labelMs: String,
    val descEn: String,
    val descMs: String
) {
    PRIMARY("primary", "Primary", "Utama", "Buttons, active tabs, highlights", "Butang, tab aktif, sorotan"),
    SECONDARY("secondary", "Secondary", "Sekunder", "Badges, accents, secondary pills", "Lencana, aksen, pil sekunder"),
    TERTIARY("tertiary", "Tertiary", "Tertier", "Special tags & callouts", "Tag khas & peringatan"),
    BACKGROUND("background", "Background", "Latar Belakang", "Main screen backdrop", "Latar belakang skrin utama"),
    SURFACE("surface", "Surface / Cards", "Kad / Permukaan", "Cards, sheets & dialogs", "Kad, helaian & dialog")
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.devThemeEditorItems(
    activeGlobalTheme: GlobalUiThemeConfig?,
    savedPresets: List<CustomUiThemePreset>,
    isChristmasModeActive: Boolean,
    isBusy: Boolean,
    isEnglish: Boolean,
    onPushGlobalTheme: (GlobalUiThemeConfig) -> Unit,
    onResetGlobalTheme: () -> Unit,
    onSaveThemePreset: (CustomUiThemePreset, alsoPushGlobally: Boolean) -> Unit,
    onDeleteThemePreset: (CustomUiThemePreset) -> Unit
) {
    item(key = "dev_theme_studio") {
        DevThemeStudioContent(
            activeGlobalTheme = activeGlobalTheme,
            savedPresets = savedPresets,
            isChristmasModeActive = isChristmasModeActive,
            isBusy = isBusy,
            isEnglish = isEnglish,
            onPushGlobalTheme = onPushGlobalTheme,
            onResetGlobalTheme = onResetGlobalTheme,
            onSaveThemePreset = onSaveThemePreset,
            onDeleteThemePreset = onDeleteThemePreset
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DevThemeStudioContent(
    activeGlobalTheme: GlobalUiThemeConfig?,
    savedPresets: List<CustomUiThemePreset>,
    isChristmasModeActive: Boolean,
    isBusy: Boolean,
    isEnglish: Boolean,
    onPushGlobalTheme: (GlobalUiThemeConfig) -> Unit,
    onResetGlobalTheme: () -> Unit,
    onSaveThemePreset: (CustomUiThemePreset, alsoPushGlobally: Boolean) -> Unit,
    onDeleteThemePreset: (CustomUiThemePreset) -> Unit
) {
    val initial = activeGlobalTheme ?: GlobalUiThemeConfig()
    var editingPresetId by rememberSaveable { mutableStateOf("") }
    var themeName by rememberSaveable { mutableStateOf(initial.activeThemeName.ifBlank { "Custom Theme" }) }
    var editingDark by rememberSaveable { mutableStateOf(false) }
    var previewDark by rememberSaveable { mutableStateOf(false) }

    var lightPrimary by rememberSaveable { mutableStateOf(CustomThemeColors.normalizeHex(initial.lightPrimaryHex, CustomThemeColors.DEFAULT_LIGHT_PRIMARY)) }
    var lightSecondary by rememberSaveable { mutableStateOf(CustomThemeColors.normalizeHex(initial.lightSecondaryHex, CustomThemeColors.DEFAULT_LIGHT_SECONDARY)) }
    var lightTertiary by rememberSaveable { mutableStateOf(CustomThemeColors.normalizeHex(initial.lightTertiaryHex, CustomThemeColors.DEFAULT_LIGHT_TERTIARY)) }
    var lightBackground by rememberSaveable { mutableStateOf(CustomThemeColors.normalizeHex(initial.lightBackgroundHex, CustomThemeColors.DEFAULT_LIGHT_BACKGROUND)) }
    var lightSurface by rememberSaveable { mutableStateOf(CustomThemeColors.normalizeHex(initial.lightSurfaceHex, CustomThemeColors.DEFAULT_LIGHT_SURFACE)) }

    var darkPrimary by rememberSaveable { mutableStateOf(CustomThemeColors.normalizeHex(initial.darkPrimaryHex, CustomThemeColors.DEFAULT_DARK_PRIMARY)) }
    var darkSecondary by rememberSaveable { mutableStateOf(CustomThemeColors.normalizeHex(initial.darkSecondaryHex, CustomThemeColors.DEFAULT_DARK_SECONDARY)) }
    var darkTertiary by rememberSaveable { mutableStateOf(CustomThemeColors.normalizeHex(initial.darkTertiaryHex, CustomThemeColors.DEFAULT_DARK_TERTIARY)) }
    var darkBackground by rememberSaveable { mutableStateOf(CustomThemeColors.normalizeHex(initial.darkBackgroundHex, CustomThemeColors.DEFAULT_DARK_BACKGROUND)) }
    var darkSurface by rememberSaveable { mutableStateOf(CustomThemeColors.normalizeHex(initial.darkSurfaceHex, CustomThemeColors.DEFAULT_DARK_SURFACE)) }

    var activePickerSlot by remember { mutableStateOf<ThemeColorSlot?>(null) }
    var pendingDeletePreset by remember { mutableStateOf<CustomUiThemePreset?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val draftConfig = remember(
        editingPresetId, themeName,
        lightPrimary, lightSecondary, lightTertiary, lightBackground, lightSurface,
        darkPrimary, darkSecondary, darkTertiary, darkBackground, darkSurface
    ) {
        GlobalUiThemeConfig(
            activeThemeId = editingPresetId.ifBlank { CustomThemeColors.sanitizePresetId(themeName) },
            activeThemeName = themeName.trim().ifBlank { "Custom Theme" }.take(60),
            enabled = true,
            lightPrimaryHex = CustomThemeColors.normalizeHex(lightPrimary, CustomThemeColors.DEFAULT_LIGHT_PRIMARY),
            lightSecondaryHex = CustomThemeColors.normalizeHex(lightSecondary, CustomThemeColors.DEFAULT_LIGHT_SECONDARY),
            lightTertiaryHex = CustomThemeColors.normalizeHex(lightTertiary, CustomThemeColors.DEFAULT_LIGHT_TERTIARY),
            lightBackgroundHex = CustomThemeColors.normalizeHex(lightBackground, CustomThemeColors.DEFAULT_LIGHT_BACKGROUND),
            lightSurfaceHex = CustomThemeColors.normalizeHex(lightSurface, CustomThemeColors.DEFAULT_LIGHT_SURFACE),
            darkPrimaryHex = CustomThemeColors.normalizeHex(darkPrimary, CustomThemeColors.DEFAULT_DARK_PRIMARY),
            darkSecondaryHex = CustomThemeColors.normalizeHex(darkSecondary, CustomThemeColors.DEFAULT_DARK_SECONDARY),
            darkTertiaryHex = CustomThemeColors.normalizeHex(darkTertiary, CustomThemeColors.DEFAULT_DARK_TERTIARY),
            darkBackgroundHex = CustomThemeColors.normalizeHex(darkBackground, CustomThemeColors.DEFAULT_DARK_BACKGROUND),
            darkSurfaceHex = CustomThemeColors.normalizeHex(darkSurface, CustomThemeColors.DEFAULT_DARK_SURFACE)
        )
    }

    fun loadPresetIntoEditor(preset: CustomUiThemePreset, asNewCopy: Boolean = false) {
        editingPresetId = if (asNewCopy) "" else preset.id
        themeName = preset.name
        lightPrimary = preset.lightPrimaryHex
        lightSecondary = preset.lightSecondaryHex
        lightTertiary = preset.lightTertiaryHex
        lightBackground = preset.lightBackgroundHex
        lightSurface = preset.lightSurfaceHex
        darkPrimary = preset.darkPrimaryHex
        darkSecondary = preset.darkSecondaryHex
        darkTertiary = preset.darkTertiaryHex
        darkBackground = preset.darkBackgroundHex
        darkSurface = preset.darkSurfaceHex
        validationError = null
    }

    fun getSlotHex(slot: ThemeColorSlot): String = if (editingDark) {
        when (slot) {
            ThemeColorSlot.PRIMARY -> darkPrimary
            ThemeColorSlot.SECONDARY -> darkSecondary
            ThemeColorSlot.TERTIARY -> darkTertiary
            ThemeColorSlot.BACKGROUND -> darkBackground
            ThemeColorSlot.SURFACE -> darkSurface
        }
    } else {
        when (slot) {
            ThemeColorSlot.PRIMARY -> lightPrimary
            ThemeColorSlot.SECONDARY -> lightSecondary
            ThemeColorSlot.TERTIARY -> lightTertiary
            ThemeColorSlot.BACKGROUND -> lightBackground
            ThemeColorSlot.SURFACE -> lightSurface
        }
    }

    fun setSlotHex(slot: ThemeColorSlot, hex: String) {
        if (editingDark) {
            when (slot) {
                ThemeColorSlot.PRIMARY -> darkPrimary = hex
                ThemeColorSlot.SECONDARY -> darkSecondary = hex
                ThemeColorSlot.TERTIARY -> darkTertiary = hex
                ThemeColorSlot.BACKGROUND -> darkBackground = hex
                ThemeColorSlot.SURFACE -> darkSurface = hex
            }
        } else {
            when (slot) {
                ThemeColorSlot.PRIMARY -> lightPrimary = hex
                ThemeColorSlot.SECONDARY -> lightSecondary = hex
                ThemeColorSlot.TERTIARY -> lightTertiary = hex
                ThemeColorSlot.BACKGROUND -> lightBackground = hex
                ThemeColorSlot.SURFACE -> lightSurface = hex
            }
        }
    }

    val isCustomActive = activeGlobalTheme?.enabled == true
    val previewScheme = remember(draftConfig, previewDark) {
        if (previewDark) CustomThemeColors.buildDarkColorScheme(draftConfig)
        else CustomThemeColors.buildLightColorScheme(draftConfig)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Live Global Status Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEnglish) "Global UI Theme" else "Tema UI Global",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isCustomActive) {
                                if (isEnglish) "Active: ${activeGlobalTheme?.activeThemeName}" else "Aktif: ${activeGlobalTheme?.activeThemeName}"
                            } else {
                                if (isEnglish) "Active: Built-in Default" else "Aktif: Tetapan Asal"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (isCustomActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Text(
                            text = if (isCustomActive) (if (isEnglish) "Custom" else "Tersuai") else (if (isEnglish) "Default" else "Asal"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isCustomActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                if (isChristmasModeActive) {
                    Text(
                        text = if (isEnglish) {
                            "Note: Christmas mode is ON, but a pushed global custom theme overrides its colors while enabled."
                        } else {
                            "Nota: Mod Krismas sedang aktif, tetapi tema global tersuai akan menggantikan warnanya semasa diaktifkan."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                if (isCustomActive) {
                    OutlinedButton(
                        onClick = onResetGlobalTheme,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("dev_theme_reset_default_btn")
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isEnglish) "Reset All Users to Default Theme" else "Pulihkan Tema Asal Untuk Semua")
                    }
                }
            }
        }

        // 2. Live Mini App Preview Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dev_theme_preview_card")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isEnglish) "Live App Preview" else "Pratonton Aplikasi",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = !previewDark,
                            onClick = { previewDark = false },
                            leadingIcon = { Icon(Icons.Filled.LightMode, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(if (isEnglish) "Light" else "Cerah") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = previewDark,
                            onClick = { previewDark = true },
                            leadingIcon = { Icon(Icons.Filled.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(if (isEnglish) "Dark" else "Gelap") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                MaterialTheme(colorScheme = previewScheme) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            // Mock top bar
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "SIB Toburon",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondary
                                ) {
                                    Text(
                                        text = if (isEnglish) "Admin" else "Admin",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            // Mock card
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.tertiaryContainer
                                        ) {
                                            Text(
                                                text = if (isEnglish) "Featured" else "Pilihan",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = draftConfig.activeThemeName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isEnglish) "Sunday Worship Bulletin" else "Buletin Ibadah Ahad",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.primary
                                        ) {
                                            Text(
                                                text = if (isEnglish) "Primary" else "Utama",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = if (isEnglish) "Secondary" else "Sekunder",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            // Mock bottom nav strip
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = if (isEnglish) "Main" else "Utama",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = if (isEnglish) "Schedule" else "Jadual",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (isEnglish) "Gallery" else "Galeri",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "dev/",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Color Palette Editor Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = if (isEnglish) "Create / Edit UI Theme" else "Cipta / Edit Tema UI",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedTextField(
                    value = themeName,
                    onValueChange = {
                        if (it.length <= 60) themeName = it
                        validationError = null
                    },
                    label = { Text(if (isEnglish) "Theme Name" else "Nama Tema") },
                    placeholder = { Text(if (isEnglish) "e.g. Easter Gold" else "cth. Emas Paskah") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dev_theme_name_input")
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = !editingDark,
                        onClick = {
                            editingDark = false
                            previewDark = false
                        },
                        leadingIcon = { Icon(Icons.Filled.LightMode, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (isEnglish) "Light Palette" else "Warna Cerah") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dev_theme_mode_light")
                    )
                    FilterChip(
                        selected = editingDark,
                        onClick = {
                            editingDark = true
                            previewDark = true
                        },
                        leadingIcon = { Icon(Icons.Filled.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (isEnglish) "Dark Palette" else "Warna Gelap") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dev_theme_mode_dark")
                    )
                    OutlinedButton(
                        onClick = {
                            val derivedBg = CustomThemeColors.deriveDarkColor(lightBackground, isAccent = false)
                            darkPrimary = CustomThemeColors.deriveDarkColor(lightPrimary, isAccent = true)
                            darkSecondary = CustomThemeColors.deriveDarkColor(lightSecondary, isAccent = true)
                            darkTertiary = CustomThemeColors.deriveDarkColor(lightTertiary, isAccent = true)
                            darkBackground = derivedBg
                            darkSurface = CustomThemeColors.deriveDarkSurface(lightPrimary, derivedBg)
                            editingDark = true
                            previewDark = true
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isEnglish) "Auto Dark" else "Gelap Auto")
                    }
                }

                ThemeColorSlot.entries.forEach { slot ->
                    val hexValue = getSlotHex(slot)
                    val color = CustomThemeColors.parseColor(hexValue, MaterialTheme.colorScheme.primary)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { activePickerSlot = slot }
                            .testTag("dev_theme_slot_${slot.key}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(color)
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isEnglish) slot.labelEn else slot.labelMs,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isEnglish) slot.descEn else slot.descMs,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = hexValue,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.ColorLens,
                                contentDescription = if (isEnglish) "Pick color" else "Pilih warna",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                validationError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            val trimmed = themeName.trim()
                            if (trimmed.isEmpty()) {
                                validationError = if (isEnglish) "Please enter a theme name." else "Sila masukkan nama tema."
                                return@OutlinedButton
                            }
                            val preset = CustomUiThemePreset(
                                id = editingPresetId.ifBlank { CustomThemeColors.sanitizePresetId(trimmed) },
                                name = trimmed,
                                lightPrimaryHex = draftConfig.lightPrimaryHex,
                                lightSecondaryHex = draftConfig.lightSecondaryHex,
                                lightTertiaryHex = draftConfig.lightTertiaryHex,
                                lightBackgroundHex = draftConfig.lightBackgroundHex,
                                lightSurfaceHex = draftConfig.lightSurfaceHex,
                                darkPrimaryHex = draftConfig.darkPrimaryHex,
                                darkSecondaryHex = draftConfig.darkSecondaryHex,
                                darkTertiaryHex = draftConfig.darkTertiaryHex,
                                darkBackgroundHex = draftConfig.darkBackgroundHex,
                                darkSurfaceHex = draftConfig.darkSurfaceHex
                            )
                            onSaveThemePreset(preset, false)
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dev_theme_save_preset_btn")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isEnglish) "Save Preset" else "Simpan Praset")
                    }
                    Button(
                        onClick = {
                            val trimmed = themeName.trim()
                            if (trimmed.isEmpty()) {
                                validationError = if (isEnglish) "Please enter a theme name." else "Sila masukkan nama tema."
                                return@Button
                            }
                            val preset = CustomUiThemePreset(
                                id = editingPresetId.ifBlank { CustomThemeColors.sanitizePresetId(trimmed) },
                                name = trimmed,
                                lightPrimaryHex = draftConfig.lightPrimaryHex,
                                lightSecondaryHex = draftConfig.lightSecondaryHex,
                                lightTertiaryHex = draftConfig.lightTertiaryHex,
                                lightBackgroundHex = draftConfig.lightBackgroundHex,
                                lightSurfaceHex = draftConfig.lightSurfaceHex,
                                darkPrimaryHex = draftConfig.darkPrimaryHex,
                                darkSecondaryHex = draftConfig.darkSecondaryHex,
                                darkTertiaryHex = draftConfig.darkTertiaryHex,
                                darkBackgroundHex = draftConfig.darkBackgroundHex,
                                darkSurfaceHex = draftConfig.darkSurfaceHex
                            )
                            onSaveThemePreset(preset, true)
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dev_theme_push_global_btn")
                    ) {
                        Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isEnglish) "Push Globally" else "Tolak Global")
                    }
                }
            }
        }

        // 4. Built-in Starter Palettes
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = if (isEnglish) "Starter Palettes" else "Palet Permulaan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CustomThemeColors.starterPresets().forEach { starter ->
                        val p = CustomThemeColors.parseColor(starter.lightPrimaryHex, MaterialTheme.colorScheme.primary)
                        val s = CustomThemeColors.parseColor(starter.lightSecondaryHex, MaterialTheme.colorScheme.secondary)
                        val t = CustomThemeColors.parseColor(starter.lightTertiaryHex, MaterialTheme.colorScheme.tertiary)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { loadPresetIntoEditor(starter, asNewCopy = true) }
                                .testTag("dev_theme_starter_${starter.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                ColorDotStrip(listOf(p, s, t))
                                Text(
                                    text = starter.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Saved Custom Themes Library
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = if (isEnglish) "Saved Custom Themes (${savedPresets.size})" else "Tema Tersuai Disimpan (${savedPresets.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (savedPresets.isEmpty()) {
                    Text(
                        text = if (isEnglish) {
                            "No saved themes yet. Pick colors above and tap Save Preset or Push Globally."
                        } else {
                            "Belum ada tema disimpan. Pilih warna di atas dan tekan Simpan Praset atau Tolak Global."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    savedPresets.forEach { preset ->
                        val isActiveNow = activeGlobalTheme?.enabled == true &&
                            activeGlobalTheme.activeThemeId == preset.id
                        val p = CustomThemeColors.parseColor(preset.lightPrimaryHex, MaterialTheme.colorScheme.primary)
                        val s = CustomThemeColors.parseColor(preset.lightSecondaryHex, MaterialTheme.colorScheme.secondary)
                        val t = CustomThemeColors.parseColor(preset.lightTertiaryHex, MaterialTheme.colorScheme.tertiary)
                        val bg = CustomThemeColors.parseColor(preset.lightBackgroundHex, MaterialTheme.colorScheme.background)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(
                                width = if (isActiveNow) 1.5.dp else 1.dp,
                                color = if (isActiveNow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
                            ) {
                                ColorDotStrip(listOf(p, s, t, bg))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${preset.lightPrimaryHex} · ${preset.lightSecondaryHex}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                TextButton(
                                    onClick = { onPushGlobalTheme(preset.toGlobalConfig(enabled = true)) },
                                    enabled = !isBusy,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    if (isActiveNow) {
                                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(if (isActiveNow) (if (isEnglish) "Active" else "Aktif") else (if (isEnglish) "Push" else "Guna"))
                                }
                                IconButton(
                                    onClick = { loadPresetIntoEditor(preset, asNewCopy = false) },
                                    enabled = !isBusy
                                ) {
                                    Icon(
                                        Icons.Filled.Edit,
                                        contentDescription = if (isEnglish) "Edit theme" else "Edit tema",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { pendingDeletePreset = preset },
                                    enabled = !isBusy
                                ) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = if (isEnglish) "Delete theme" else "Padam tema",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activePickerSlot?.let { slot ->
        DevColorPickerDialog(
            title = if (isEnglish) "Pick ${slot.labelEn} Color" else "Pilih Warna ${slot.labelMs}",
            initialHex = getSlotHex(slot),
            isEnglish = isEnglish,
            onDismiss = { activePickerSlot = null },
            onConfirm = { newHex ->
                setSlotHex(slot, newHex)
                activePickerSlot = null
            }
        )
    }

    pendingDeletePreset?.let { preset ->
        AlertDialog(
            onDismissRequest = { pendingDeletePreset = null },
            title = { Text(if (isEnglish) "Delete theme preset?" else "Padam praset tema?") },
            text = {
                Text(
                    if (isEnglish) {
                        "Delete \"${preset.name}\" from your saved themes library?"
                    } else {
                        "Padam \"${preset.name}\" daripada koleksi tema tersimpan?"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteThemePreset(preset)
                        pendingDeletePreset = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (isEnglish) "Delete" else "Padam", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeletePreset = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (isEnglish) "Cancel" else "Batal")
                }
            }
        )
    }
}

@Composable
private fun ColorDotStrip(colors: List<Color>) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        colors.forEach { c ->
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(c)
                    .border(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DevColorPickerDialog(
    title: String,
    initialHex: String,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val startColor = remember(initialHex) { CustomThemeColors.parseColor(initialHex, Color(0xFF165B50)) }
    val startHsl = remember(startColor) { CustomThemeColors.colorToHsl(startColor) }
    var hue by remember { mutableFloatStateOf(startHsl[0]) }
    var sat by remember { mutableFloatStateOf(startHsl[1]) }
    var light by remember { mutableFloatStateOf(startHsl[2]) }
    var hexInput by remember { mutableStateOf(CustomThemeColors.normalizeHex(initialHex, "#165B50")) }

    val previewColor = CustomThemeColors.hslToColor(hue, sat, light)

    fun syncFromHex(raw: String) {
        hexInput = raw
        if (CustomThemeColors.isValidHex(raw)) {
            val parsed = CustomThemeColors.parseColor(raw, previewColor)
            val hsl = CustomThemeColors.colorToHsl(parsed)
            hue = hsl[0]
            sat = hsl[1]
            light = hsl[2]
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(previewColor)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { if (it.length <= 7) syncFromHex(it.uppercase()) },
                        label = { Text("HEX") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dev_color_picker_hex_input")
                    )
                }

                Column {
                    Text(
                        text = (if (isEnglish) "Hue" else "Rona") + " ${hue.toInt()}°",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Slider(
                        value = hue,
                        onValueChange = {
                            hue = it
                            hexInput = CustomThemeColors.toHex(CustomThemeColors.hslToColor(hue, sat, light))
                        },
                        valueRange = 0f..360f
                    )
                }
                Column {
                    Text(
                        text = (if (isEnglish) "Saturation" else "Ketepuan") + " ${sat.roundPercent()}%",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Slider(
                        value = sat,
                        onValueChange = {
                            sat = it
                            hexInput = CustomThemeColors.toHex(CustomThemeColors.hslToColor(hue, sat, light))
                        },
                        valueRange = 0f..1f
                    )
                }
                Column {
                    Text(
                        text = (if (isEnglish) "Lightness" else "Kecerahan") + " ${light.roundPercent()}%",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Slider(
                        value = light,
                        onValueChange = {
                            light = it
                            hexInput = CustomThemeColors.toHex(CustomThemeColors.hslToColor(hue, sat, light))
                        },
                        valueRange = 0.04f..0.98f
                    )
                }

                Text(
                    text = if (isEnglish) "Quick Swatches" else "Warna Pantas",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CustomThemeColors.quickSwatches.forEach { swatchHex ->
                        val sc = CustomThemeColors.parseColor(swatchHex, Color.Gray)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(sc)
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape)
                                .clickable { syncFromHex(swatchHex) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(CustomThemeColors.normalizeHex(hexInput, CustomThemeColors.toHex(previewColor))) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dev_color_picker_apply_btn")
            ) {
                Text(if (isEnglish) "Apply" else "Guna")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (isEnglish) "Cancel" else "Batal")
            }
        }
    )
}
