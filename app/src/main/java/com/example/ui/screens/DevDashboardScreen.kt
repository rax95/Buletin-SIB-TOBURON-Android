package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminAuditAction
import com.example.data.AdminAuditLog
import com.example.data.AdminMember
import com.example.data.AuditAdminGroup
import com.example.data.AuditDateGroup
import com.example.data.DevAdminDirectoryEntry
import com.example.data.DevInstallRecord
import com.example.data.DevTelemetryManager
import com.example.data.InstallSourceType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.i18n.AppLanguage
import com.example.data.CustomUiThemePreset
import com.example.data.GlobalUiThemeConfig
import com.example.ui.i18n.LocalAppLanguage

private enum class DevSubTab(val tag: String) {
    OVERVIEW("overview"),
    INSTALLS("installs"),
    AUDIT("audit"),
    THEME("theme")
}

private enum class InstallFilter(val tag: String) {
    ALL("all"),
    ACTIVE_NOW("active_now"),
    TODAY("today"),
    WEEK("week"),
    SIGNED_IN("signed_in"),
    GUEST("guest"),
    PLAY_STORE("play_store"),
    SIDELOAD("sideload")
}

@Composable
fun DevDashboardScreen(
    ownerEmail: String,
    installsState: UiState<List<DevInstallRecord>>,
    auditLogsState: UiState<List<AdminAuditLog>>,
    registeredUsersCount: Int,
    onDeleteInstallRecord: (String) -> Unit,
    onDeleteAuditLog: (String) -> Unit,
    onClearAllAuditLogs: (List<String>) -> Unit,
    ownerUid: String = "",
    adminMembers: List<AdminMember> = emptyList(),
    registeredUsers: List<UserProfile> = emptyList(),
    activeGlobalTheme: GlobalUiThemeConfig? = null,
    savedThemePresets: List<CustomUiThemePreset> = emptyList(),
    isChristmasModeActive: Boolean = false,
    isBusy: Boolean = false,
    onPushGlobalTheme: (GlobalUiThemeConfig) -> Unit = {},
    onResetGlobalTheme: () -> Unit = {},
    onSaveThemePreset: (CustomUiThemePreset, alsoPushGlobally: Boolean) -> Unit = { _, _ -> },
    onDeleteThemePreset: (CustomUiThemePreset) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isEnglish = LocalAppLanguage.current == AppLanguage.EN
    var activeSubTab by rememberSaveable { mutableStateOf(DevSubTab.OVERVIEW) }
    var installSearch by rememberSaveable { mutableStateOf("") }
    var installFilter by rememberSaveable { mutableStateOf(InstallFilter.ALL) }
    var auditSearch by rememberSaveable { mutableStateOf("") }
    var auditActionFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var auditAdminFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDeleteInstall by remember { mutableStateOf<DevInstallRecord?>(null) }
    var showClearAuditConfirm by remember { mutableStateOf(false) }

    val installs = (installsState as? UiState.Success)?.data.orEmpty()
    val auditLogs = (auditLogsState as? UiState.Success)?.data.orEmpty()
    val nowMs = remember(installs, auditLogs) { System.currentTimeMillis() }

    val activeNowCount = remember(installs, nowMs) {
        installs.count { DevTelemetryManager.isRecentlyActive(it, nowMs) }
    }
    val activeTodayCount = remember(installs, nowMs) {
        installs.count { DevTelemetryManager.isActiveWithin(it, DevTelemetryManager.ACTIVE_TODAY_THRESHOLD_MS, nowMs) }
    }
    val activeWeekCount = remember(installs, nowMs) {
        installs.count { DevTelemetryManager.isActiveWithin(it, DevTelemetryManager.ACTIVE_7D_THRESHOLD_MS, nowMs) }
    }
    val guestCount = remember(installs) {
        installs.count { it.isGuestRecord }
    }
    val signedInCount = remember(installs, guestCount) {
        (installs.size - guestCount).coerceAtLeast(0)
    }
    val totalSeconds = remember(installs) {
        installs.sumOf { it.totalActiveSeconds.coerceAtLeast(0L) }
    }
    val avgSecondsPerInstall = remember(installs, totalSeconds) {
        if (installs.isEmpty()) 0L else totalSeconds / installs.size
    }

    val filteredInstalls = remember(installs, installSearch, installFilter, nowMs) {
        val q = installSearch.trim().lowercase()
        installs.filter { record ->
            val matchesFilter = when (installFilter) {
                InstallFilter.ALL -> true
                InstallFilter.ACTIVE_NOW -> DevTelemetryManager.isRecentlyActive(record, nowMs)
                InstallFilter.TODAY -> DevTelemetryManager.isActiveWithin(record, DevTelemetryManager.ACTIVE_TODAY_THRESHOLD_MS, nowMs)
                InstallFilter.WEEK -> DevTelemetryManager.isActiveWithin(record, DevTelemetryManager.ACTIVE_7D_THRESHOLD_MS, nowMs)
                InstallFilter.SIGNED_IN -> !record.isGuestRecord
                InstallFilter.GUEST -> record.isGuestRecord
                InstallFilter.PLAY_STORE -> record.sourceType == InstallSourceType.GOOGLE_PLAY
                InstallFilter.SIDELOAD -> record.sourceType.isSideload
            }
            val matchesSearch = q.isEmpty() ||
                record.userName.lowercase().contains(q) ||
                (record.isGuestRecord && (q.contains("guest") || q.contains("tetamu"))) ||
                record.userEmail.orEmpty().lowercase().contains(q) ||
                record.deviceModel.lowercase().contains(q) ||
                record.installSource.lowercase().contains(q) ||
                record.installerPackage.orEmpty().lowercase().contains(q) ||
                record.appVersionName.lowercase().contains(q)
            matchesFilter && matchesSearch
        }
    }

    val adminDirectory = remember(
        ownerUid,
        ownerEmail,
        adminMembers,
        registeredUsers,
        installs,
        auditLogs,
        nowMs
    ) {
        DevTelemetryManager.buildAdminDirectory(
            ownerUid = ownerUid,
            ownerEmail = ownerEmail,
            adminMembers = adminMembers,
            registeredUsers = registeredUsers,
            installs = installs,
            auditLogs = auditLogs,
            nowMs = nowMs
        )
    }

    val currentAdminsCount = remember(adminDirectory) {
        adminDirectory.count { it.isCurrentAdmin }
    }

    val adminActors = remember(adminDirectory) {
        adminDirectory.map { it.actorKey to it.displayName }
    }

    val filteredAuditLogs = remember(auditLogs, auditSearch, auditActionFilter, auditAdminFilter) {
        val q = auditSearch.trim().lowercase()
        auditLogs.filter { log ->
            val matchesAction = auditActionFilter == null || log.action.equals(auditActionFilter, ignoreCase = true)
            val actorKey = log.actorUid.ifBlank { log.actorEmail ?: log.actorName }
            val matchesAdmin = auditAdminFilter == null || actorKey == auditAdminFilter
            val matchesSearch = q.isEmpty() ||
                log.actorName.lowercase().contains(q) ||
                log.actorEmail.orEmpty().lowercase().contains(q) ||
                log.entityTitle.lowercase().contains(q) ||
                log.entityType.lowercase().contains(q) ||
                log.details.orEmpty().lowercase().contains(q)
            matchesAction && matchesAdmin && matchesSearch
        }
    }

    val auditHierarchy = remember(filteredAuditLogs, isEnglish, nowMs) {
        DevTelemetryManager.buildAuditHierarchy(filteredAuditLogs, isEnglish, nowMs)
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 10.dp,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .testTag("dev_dashboard_list")
        ) {
            // Hero owner header
            item(key = "dev_header") {
                DevOwnerHeaderCard(
                    ownerEmail = ownerEmail,
                    activeNowCount = activeNowCount,
                    totalInstalls = installs.size,
                    signedInCount = signedInCount,
                    guestCount = guestCount,
                    registeredUsersCount = registeredUsersCount,
                    adminsCount = currentAdminsCount,
                    isEnglish = isEnglish
                )
            }

            // Sub-tab selector
            item(key = "dev_subtabs") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    DevSubTabChip(
                        label = if (isEnglish) "Overview" else "Ringkasan",
                        icon = Icons.Filled.Insights,
                        selected = activeSubTab == DevSubTab.OVERVIEW,
                        testTag = "dev_subtab_overview",
                        onClick = { activeSubTab = DevSubTab.OVERVIEW }
                    )
                    DevSubTabChip(
                        label = if (isEnglish) "Installs (${installs.size})" else "Pemasangan (${installs.size})",
                        icon = Icons.Filled.Devices,
                        selected = activeSubTab == DevSubTab.INSTALLS,
                        testTag = "dev_subtab_installs",
                        onClick = { activeSubTab = DevSubTab.INSTALLS }
                    )
                    DevSubTabChip(
                        label = if (isEnglish) "Admin Audit (${auditLogs.size})" else "Aktiviti Admin (${auditLogs.size})",
                        icon = Icons.Filled.History,
                        selected = activeSubTab == DevSubTab.AUDIT,
                        testTag = "dev_subtab_audit",
                        onClick = { activeSubTab = DevSubTab.AUDIT }
                    )
                    DevSubTabChip(
                        label = if (isEnglish) "Theme" else "Tema",
                        icon = Icons.Filled.Palette,
                        selected = activeSubTab == DevSubTab.THEME,
                        testTag = "dev_subtab_theme",
                        onClick = { activeSubTab = DevSubTab.THEME }
                    )
                }
            }

            when (activeSubTab) {
                DevSubTab.OVERVIEW -> {
                    when (installsState) {
                        is UiState.Loading -> item(key = "loading_overview") {
                            DevLoadingBlock(isEnglish)
                        }
                        is UiState.Error -> item(key = "error_overview") {
                            DevErrorCard(installsState.message)
                        }
                        is UiState.Success -> {
                            item(key = "kpi_grid") {
                                DevKpiGrid(
                                    totalInstalls = installs.size,
                                    activeNow = activeNowCount,
                                    activeToday = activeTodayCount,
                                    activeWeek = activeWeekCount,
                                    totalSeconds = totalSeconds,
                                    avgSeconds = avgSecondsPerInstall,
                                    isEnglish = isEnglish
                                )
                            }
                            item(key = "source_breakdown") {
                                DevInstallSourceBreakdownCard(
                                    installs = installs,
                                    isEnglish = isEnglish
                                )
                            }
                            item(key = "version_breakdown") {
                                DevVersionBreakdownCard(
                                    installs = installs,
                                    isEnglish = isEnglish
                                )
                            }
                            if (auditLogs.isNotEmpty()) {
                                item(key = "recent_audit_preview") {
                                    DevRecentAuditPreviewCard(
                                        logs = auditLogs.take(4),
                                        isEnglish = isEnglish,
                                        onViewAll = { activeSubTab = DevSubTab.AUDIT }
                                    )
                                }
                            }
                            if (installs.isNotEmpty()) {
                                item(key = "recent_active_header") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp)
                                    ) {
                                        Text(
                                            text = if (isEnglish) "Recent Active Users" else "Pengguna Aktif Terkini",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        TextButton(
                                            onClick = { activeSubTab = DevSubTab.INSTALLS },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(if (isEnglish) "See all" else "Lihat semua")
                                        }
                                    }
                                }
                                items(
                                    items = installs.take(5),
                                    key = { "overview_${it.id}" }
                                ) { record ->
                                    DevInstallCard(
                                        record = record,
                                        nowMs = nowMs,
                                        isEnglish = isEnglish,
                                        onDelete = { pendingDeleteInstall = record }
                                    )
                                }
                            }
                        }
                    }
                }

                DevSubTab.INSTALLS -> {
                    item(key = "install_search_filters") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = installSearch,
                                onValueChange = { installSearch = it },
                                placeholder = {
                                    Text(
                                        if (isEnglish) "Search user, email, device, source..."
                                        else "Cari nama, emel, peranti, sumber..."
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.Search, contentDescription = null)
                                },
                                trailingIcon = {
                                    if (installSearch.isNotEmpty()) {
                                        IconButton(onClick = { installSearch = "" }) {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = if (isEnglish) "Clear search" else "Kosongkan carian"
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dev_install_search")
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                InstallFilter.entries.forEach { filter ->
                                    val label = when (filter) {
                                        InstallFilter.ALL -> if (isEnglish) "All" else "Semua"
                                        InstallFilter.ACTIVE_NOW -> if (isEnglish) "Active Now" else "Aktif Kini"
                                        InstallFilter.TODAY -> if (isEnglish) "Today" else "Hari Ini"
                                        InstallFilter.WEEK -> if (isEnglish) "7 Days" else "7 Hari"
                                        InstallFilter.SIGNED_IN -> if (isEnglish) "Signed-In" else "Log Masuk"
                                        InstallFilter.GUEST -> if (isEnglish) "Guest" else "Tetamu"
                                        InstallFilter.PLAY_STORE -> "Google Play"
                                        InstallFilter.SIDELOAD -> if (isEnglish) "APK / Sideload" else "APK / Luar"
                                    }
                                    FilterChip(
                                        selected = installFilter == filter,
                                        onClick = { installFilter = filter },
                                        label = { Text(label) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("dev_filter_${filter.tag}")
                                    )
                                }
                            }
                        }
                    }

                    when (installsState) {
                        is UiState.Loading -> item(key = "loading_installs") {
                            DevLoadingBlock(isEnglish)
                        }
                        is UiState.Error -> item(key = "error_installs") {
                            DevErrorCard(installsState.message)
                        }
                        is UiState.Success -> {
                            if (filteredInstalls.isEmpty()) {
                                item(key = "empty_installs") {
                                    DevEmptyStateCard(
                                        icon = Icons.Filled.Devices,
                                        title = if (isEnglish) "No matching installs" else "Tiada rekod pemasangan sepadan",
                                        subtitle = if (isEnglish) {
                                            "Signed-in users and guests appear automatically when they open the app."
                                        } else {
                                            "Pengguna log masuk dan tetamu akan direkod secara automatik apabila membuka aplikasi."
                                        }
                                    )
                                }
                            } else {
                                items(
                                    items = filteredInstalls,
                                    key = { "install_${it.id}" }
                                ) { record ->
                                    DevInstallCard(
                                        record = record,
                                        nowMs = nowMs,
                                        isEnglish = isEnglish,
                                        onDelete = { pendingDeleteInstall = record }
                                    )
                                }
                            }
                        }
                    }
                }

                DevSubTab.AUDIT -> {
                    if (adminDirectory.isNotEmpty()) {
                        item(key = "all_admins_directory") {
                            DevAdminDirectoryCard(
                                admins = adminDirectory,
                                selectedActorKey = auditAdminFilter,
                                nowMs = nowMs,
                                isEnglish = isEnglish,
                                onSelectAdmin = { actorKey ->
                                    auditAdminFilter = if (auditAdminFilter == actorKey) null else actorKey
                                }
                            )
                        }
                    }

                    item(key = "audit_controls") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = auditSearch,
                                    onValueChange = { auditSearch = it },
                                    placeholder = {
                                        Text(
                                            if (isEnglish) "Search admin, item, action..."
                                            else "Cari admin, item, tindakan..."
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Search, contentDescription = null)
                                    },
                                    trailingIcon = {
                                        if (auditSearch.isNotEmpty()) {
                                            IconButton(onClick = { auditSearch = "" }) {
                                                Icon(
                                                    Icons.Filled.Close,
                                                    contentDescription = if (isEnglish) "Clear search" else "Kosongkan carian"
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("dev_audit_search")
                                )
                                if (auditLogs.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { showClearAuditConfirm = true }
                                            .testTag("dev_audit_clear_btn")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = if (isEnglish) "Clear all audit logs" else "Padam semua log audit",
                                                tint = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }
                            }

                            // Action filter chips
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                FilterChip(
                                    selected = auditActionFilter == null,
                                    onClick = { auditActionFilter = null },
                                    label = { Text(if (isEnglish) "All Actions" else "Semua Tindakan") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                                AdminAuditAction.entries.forEach { action ->
                                    FilterChip(
                                        selected = auditActionFilter == action.code,
                                        onClick = {
                                            auditActionFilter = if (auditActionFilter == action.code) null else action.code
                                        },
                                        label = { Text(action.label(isEnglish)) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("dev_audit_action_${action.code.lowercase()}")
                                    )
                                }
                            }

                            // Admin actor filter chips
                            if (adminActors.size > 1) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    FilterChip(
                                        selected = auditAdminFilter == null,
                                        onClick = { auditAdminFilter = null },
                                        label = { Text(if (isEnglish) "All Admins" else "Semua Admin") },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                    adminActors.forEach { (key, name) ->
                                        FilterChip(
                                            selected = auditAdminFilter == key,
                                            onClick = {
                                                auditAdminFilter = if (auditAdminFilter == key) null else key
                                            },
                                            label = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    when (auditLogsState) {
                        is UiState.Loading -> item(key = "loading_audit") {
                            DevLoadingBlock(isEnglish)
                        }
                        is UiState.Error -> item(key = "error_audit") {
                            DevErrorCard(auditLogsState.message)
                        }
                        is UiState.Success -> {
                            if (auditHierarchy.isEmpty()) {
                                item(key = "empty_audit") {
                                    DevEmptyStateCard(
                                        icon = Icons.Filled.History,
                                        title = if (isEnglish) "No admin activity recorded yet" else "Belum ada rekod aktiviti admin",
                                        subtitle = if (isEnglish) {
                                            "Any add, edit, update, or delete performed by an admin appears here grouped by date and admin."
                                        } else {
                                            "Setiap tindakan tambah, edit, kemas kini, atau padam oleh admin akan dipaparkan secara hierarki di sini."
                                        }
                                    )
                                }
                            } else {
                                items(
                                    items = auditHierarchy,
                                    key = { "date_${it.dateKey}" }
                                ) { dateGroup ->
                                    AuditDateHierarchyCard(
                                        dateGroup = dateGroup,
                                        isEnglish = isEnglish,
                                        onDeleteLog = onDeleteAuditLog
                                    )
                                }
                            }
                        }
                    }
                }

                DevSubTab.THEME -> {
                    devThemeEditorItems(
                        activeGlobalTheme = activeGlobalTheme,
                        savedPresets = savedThemePresets,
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
        }
    }

    pendingDeleteInstall?.let { record ->
        AlertDialog(
            onDismissRequest = { pendingDeleteInstall = null },
            title = { Text(if (isEnglish) "Remove device record?" else "Padam rekod peranti?") },
            text = {
                val targetName = if (record.isGuestRecord) {
                    if (isEnglish) "Guest" else "Tetamu"
                } else {
                    record.userName
                }
                Text(
                    if (isEnglish) {
                        "Remove $targetName (${record.deviceModel}) from the developer telemetry list? It will reappear if this device opens the app again."
                    } else {
                        "Padam $targetName (${record.deviceModel}) daripada senarai telemetri? Ia akan muncul semula jika peranti ini membuka aplikasi lagi."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteInstallRecord(record.id)
                        pendingDeleteInstall = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        if (isEnglish) "Remove" else "Padam",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteInstall = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (isEnglish) "Cancel" else "Batal")
                }
            }
        )
    }

    if (showClearAuditConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAuditConfirm = false },
            title = { Text(if (isEnglish) "Clear all audit logs?" else "Padam semua log audit?") },
            text = {
                Text(
                    if (isEnglish) {
                        "This permanently deletes ${auditLogs.size} recorded admin activity entries."
                    } else {
                        "Tindakan ini akan memadam ${auditLogs.size} rekod aktiviti admin secara kekal."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllAuditLogs(auditLogs.map { it.id })
                        showClearAuditConfirm = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        if (isEnglish) "Clear All" else "Padam Semua",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearAuditConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (isEnglish) "Cancel" else "Batal")
                }
            }
        )
    }
}

@Composable
private fun DevOwnerHeaderCard(
    ownerEmail: String,
    activeNowCount: Int,
    totalInstalls: Int,
    signedInCount: Int,
    guestCount: Int,
    registeredUsersCount: Int,
    adminsCount: Int,
    isEnglish: Boolean
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Terminal,
                                contentDescription = "dev/",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "dev/ console",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = if (isEnglish) "Owner-only telemetry & admin audit" else "Telemetri & audit admin khusus pemilik",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
                LiveStatusPill(activeNowCount = activeNowCount, isEnglish = isEnglish)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = ownerEmail,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                HeaderMetaPill(
                    text = if (isEnglish) {
                        "$totalInstalls installs ($signedInCount signed-in · $guestCount guest)"
                    } else {
                        "$totalInstalls pasang ($signedInCount log masuk · $guestCount tetamu)"
                    }
                )
                HeaderMetaPill(
                    text = if (isEnglish) "$registeredUsersCount Google" else "$registeredUsersCount akaun"
                )
                HeaderMetaPill(
                    text = if (isEnglish) "$adminsCount admins" else "$adminsCount admin"
                )
            }
        }
    }
}

@Composable
private fun HeaderMetaPill(text: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun LiveStatusPill(activeNowCount: Int, isEnglish: Boolean) {
    val liveColor = if (activeNowCount > 0) Color(0xFF1B9E5A) else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = CircleShape,
        color = liveColor.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, liveColor.copy(alpha = 0.35f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(liveColor)
            )
            Text(
                text = if (isEnglish) "$activeNowCount live" else "$activeNowCount aktif",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = liveColor
            )
        }
    }
}

@Composable
private fun DevSubTabChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        },
        label = {
            Text(
                text = label,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        },
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    )
}

@Composable
private fun DevKpiGrid(
    totalInstalls: Int,
    activeNow: Int,
    activeToday: Int,
    activeWeek: Int,
    totalSeconds: Long,
    avgSeconds: Long,
    isEnglish: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            DevKpiCard(
                title = if (isEnglish) "Total Installs" else "Jumlah Pasang",
                value = totalInstalls.toString(),
                subtitle = if (isEnglish) "$activeWeek active (7d)" else "$activeWeek aktif (7h)",
                icon = Icons.Filled.Android,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            DevKpiCard(
                title = if (isEnglish) "Active Now" else "Aktif Sekarang",
                value = activeNow.toString(),
                subtitle = if (isEnglish) "Foreground (≤3m)" else "Di skrin (≤3m)",
                icon = Icons.Filled.VerifiedUser,
                accentColor = Color(0xFF1B9E5A),
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            DevKpiCard(
                title = if (isEnglish) "Active Today" else "Aktif Hari Ini",
                value = activeToday.toString(),
                subtitle = if (isEnglish) "Last 24 hours" else "24 jam terkini",
                icon = Icons.Filled.Schedule,
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
            DevKpiCard(
                title = if (isEnglish) "Time Spent" else "Masa Diguna",
                value = DevTelemetryManager.formatDurationCompact(totalSeconds, isEnglish),
                subtitle = if (isEnglish) {
                    "Avg ${DevTelemetryManager.formatDurationCompact(avgSeconds, true)} / device"
                } else {
                    "Purata ${DevTelemetryManager.formatDurationCompact(avgSeconds, false)} / peranti"
                },
                icon = Icons.Filled.Timer,
                accentColor = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DevKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DevInstallSourceBreakdownCard(
    installs: List<DevInstallRecord>,
    isEnglish: Boolean
) {
    val grouped = remember(installs) {
        installs.groupingBy { it.sourceType }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
    }
    val total = installs.size.coerceAtLeast(1)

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
                text = if (isEnglish) "Install Sources" else "Sumber Pemasangan",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (grouped.isEmpty()) {
                Text(
                    text = if (isEnglish) "No install records yet." else "Belum ada rekod pemasangan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                grouped.forEach { (source, count) ->
                    val fraction = count.toFloat() / total.toFloat()
                    val pct = (fraction * 100f).toInt()
                    val barColor = installSourceColor(source)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = source.label(isEnglish),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "$count ($pct%)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = barColor
                            )
                        }
                        LinearProgressIndicator(
                            progress = { fraction.coerceIn(0f, 1f) },
                            color = barColor,
                            trackColor = barColor.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DevVersionBreakdownCard(
    installs: List<DevInstallRecord>,
    isEnglish: Boolean
) {
    val versions = remember(installs) {
        installs
            .groupingBy { "v${it.appVersionName} (${it.appVersionCode})" }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
    }
    if (versions.isEmpty()) return

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = if (isEnglish) "App Versions" else "Versi Aplikasi",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                versions.forEach { (versionLabel, count) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "$versionLabel · $count",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DevRecentAuditPreviewCard(
    logs: List<AdminAuditLog>,
    isEnglish: Boolean,
    onViewAll: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isEnglish) "Latest Admin Activity" else "Aktiviti Admin Terkini",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onViewAll, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (isEnglish) "Timeline" else "Garis masa")
                }
            }
            logs.forEach { log ->
                val color = auditActionColor(log.actionType)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${log.actorName}: ${log.actionType.label(isEnglish)} ${log.entity.label(isEnglish)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = log.entityTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = DevTelemetryManager.formatRelativeTime(log.createdAt, isEnglish),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DevInstallCard(
    record: DevInstallRecord,
    nowMs: Long,
    isEnglish: Boolean,
    onDelete: () -> Unit
) {
    var expanded by rememberSaveable(record.id) { mutableStateOf(false) }
    val isLive = DevTelemetryManager.isRecentlyActive(record, nowMs)
    val sourceColor = installSourceColor(record.sourceType)
    val liveColor = if (isLive) Color(0xFF1B9E5A) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val displayName = if (record.isGuestRecord) {
        if (isEnglish) "Guest Device" else "Peranti Tetamu"
    } else {
        record.userName.ifBlank { if (isEnglish) "User" else "Pengguna" }
    }
    val seenText = if (isLive) (if (isEnglish) "Now" else "Kini")
    else DevTelemetryManager.formatRelativeTime(record.lastActiveAt, isEnglish, nowMs)
    val summaryLine = buildString {
        append(DevTelemetryManager.formatDurationCompact(record.totalActiveSeconds, isEnglish))
        append(" · ${record.sessionCount}× · $seenText")
        if (record.appVersionName.isNotBlank()) {
            append(" · v${record.appVersionName}")
        }
        if (record.deviceModel.isNotBlank()) {
            append(" · ${record.deviceModel}")
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (isLive || expanded) 1.25.dp else 1.dp,
            color = when {
                expanded -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                isLive -> liveColor.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact summary header (tap to expand details)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded }
                    .padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp)
                    .testTag("dev_install_row_${record.id}")
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(liveColor)
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (record.isGuestRecord) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.testTag("dev_install_guest_badge_${record.id}")
                            ) {
                                Text(
                                    text = if (isEnglish) "Guest" else "Tetamu",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = summaryLine,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = sourceColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = record.sourceType.label(isEnglish),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = sourceColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .widthIn(max = 116.dp)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) {
                        if (isEnglish) "Collapse details" else "Tutup butiran"
                    } else {
                        if (isEnglish) "Expand details" else "Buka butiran"
                    },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Expandable detail drawer
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    if (!record.isGuestRecord && !record.userEmail.isNullOrBlank()) {
                        Text(
                            text = record.userEmail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        MetricMiniPill(
                            label = if (isEnglish) "Total" else "Jumlah",
                            value = DevTelemetryManager.formatDurationCompact(record.totalActiveSeconds, isEnglish)
                        )
                        MetricMiniPill(
                            label = if (isEnglish) "Sessions" else "Sesi",
                            value = record.sessionCount.toString()
                        )
                        MetricMiniPill(
                            label = if (isEnglish) "Last" else "Terakhir",
                            value = DevTelemetryManager.formatDurationCompact(record.lastSessionSeconds, isEnglish)
                        )
                        MetricMiniPill(
                            label = if (isEnglish) "Tab" else "Tab",
                            value = record.lastScreen
                        )
                        MetricMiniPill(
                            label = if (isEnglish) "Seen" else "Aktif",
                            value = seenText
                        )
                    }

                    Text(
                        text = "${record.deviceModel} · ${record.osVersion} · v${record.appVersionName} (${record.appVersionCode})",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val rawInstaller = buildString {
                        if (!record.installerPackage.isNullOrBlank()) {
                            append(if (isEnglish) "Installer: " else "Pemasang: ")
                            append(record.installerPackage)
                        }
                        if (!record.initiatingPackage.isNullOrBlank() && record.initiatingPackage != record.installerPackage) {
                            if (isNotEmpty()) append(" · ")
                            append(if (isEnglish) "From: " else "Dari: ")
                            append(record.initiatingPackage)
                        }
                    }
                    if (rawInstaller.isNotEmpty()) {
                        Text(
                            text = rawInstaller,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = (if (isEnglish) "Installed: " else "Dipasang: ") +
                                DevTelemetryManager.formatDateTimeFull(record.firstInstallTimeMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dev_install_delete_${record.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isEnglish) "Remove" else "Padam",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricMiniPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DevAdminDirectoryCard(
    admins: List<DevAdminDirectoryEntry>,
    selectedActorKey: String?,
    nowMs: Long,
    isEnglish: Boolean,
    onSelectAdmin: (String) -> Unit
) {
    val activeCount = admins.count { it.isActiveNow }
    val currentCount = admins.count { it.isCurrentAdmin }
    val formerCount = admins.size - currentCount

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dev_all_admins_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEnglish) "All Admins ($currentCount)" else "Semua Admin ($currentCount)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = buildString {
                            append(if (isEnglish) "$activeCount live" else "$activeCount aktif")
                            if (formerCount > 0) {
                                append(if (isEnglish) " · $formerCount former" else " · $formerCount bekas")
                            }
                            append(if (isEnglish) " · Tap to filter log" else " · Ketik untuk tapis log")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (selectedActorKey != null) {
                    TextButton(
                        onClick = { onSelectAdmin(selectedActorKey) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (isEnglish) "Show All" else "Semua")
                    }
                }
            }

            admins.forEach { entry ->
                val isSelected = selectedActorKey == entry.actorKey
                val statusColor = when {
                    entry.isActiveNow -> Color(0xFF1B9E5A)
                    entry.isCurrentAdmin -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
                    },
                    border = if (isSelected) {
                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectAdmin(entry.actorKey) }
                        .testTag("dev_admin_row_${entry.uid}")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = entry.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    val badgeLabel = when {
                                        entry.isOwner -> if (isEnglish) "Owner" else "Pemilik"
                                        !entry.isCurrentAdmin -> if (isEnglish) "Former" else "Bekas"
                                        else -> entry.roleTitle.ifBlank { "Admin" }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = when {
                                            entry.isOwner -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                            !entry.isCurrentAdmin -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                                            else -> MaterialTheme.colorScheme.secondaryContainer
                                        }
                                    ) {
                                        Text(
                                            text = badgeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                entry.isOwner -> MaterialTheme.colorScheme.primary
                                                !entry.isCurrentAdmin -> MaterialTheme.colorScheme.onErrorContainer
                                                else -> MaterialTheme.colorScheme.onSecondaryContainer
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (!entry.email.isNullOrBlank()) {
                                    Text(
                                        text = entry.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${entry.totalActions}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = "+${entry.createCount}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                                color = auditActionColor(AdminAuditAction.CREATE)
                            )
                            Text(
                                text = "~${entry.updateCount}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                                color = auditActionColor(AdminAuditAction.UPDATE)
                            )
                            Text(
                                text = "-${entry.deleteCount}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                                color = auditActionColor(AdminAuditAction.DELETE)
                            )
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = when {
                                    entry.isActiveNow -> if (isEnglish) "Active now" else "Aktif kini"
                                    entry.lastActiveAt != null -> (if (isEnglish) "Seen " else "Aktif ") +
                                        DevTelemetryManager.formatRelativeTime(entry.lastActiveAt, isEnglish, nowMs)
                                    entry.lastActionAt != null -> (if (isEnglish) "Log " else "Log ") +
                                        DevTelemetryManager.formatRelativeTime(entry.lastActionAt, isEnglish, nowMs)
                                    else -> if (isEnglish) "No activity yet" else "Belum ada aktiviti"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (entry.isActiveNow) Color(0xFF1B9E5A) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (entry.totalActiveSeconds > 0L) {
                                Text(
                                    text = "· ${DevTelemetryManager.formatDurationCompact(entry.totalActiveSeconds, isEnglish)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditDateHierarchyCard(
    dateGroup: AuditDateGroup,
    isEnglish: Boolean,
    onDeleteLog: (String) -> Unit
) {
    var dateExpanded by rememberSaveable(dateGroup.dateKey) { mutableStateOf(true) }
    val adminExpandedMap = remember(dateGroup.dateKey) { mutableStateMapOf<String, Boolean>() }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Level 1: Date Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable { dateExpanded = !dateExpanded }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("audit_date_${dateGroup.dateKey}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = dateGroup.displayDate,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${dateGroup.totalEvents}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Icon(
                    imageVector = if (dateExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (dateExpanded) {
                        if (isEnglish) "Collapse date" else "Tutup tarikh"
                    } else {
                        if (isEnglish) "Expand date" else "Buka tarikh"
                    }
                )
            }

            AnimatedVisibility(
                visible = dateExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                ) {
                    dateGroup.adminGroups.forEach { adminGroup ->
                        val isAdminExpanded = adminExpandedMap[adminGroup.actorKey] ?: true
                        AuditAdminBranch(
                            adminGroup = adminGroup,
                            expanded = isAdminExpanded,
                            isEnglish = isEnglish,
                            onToggle = { adminExpandedMap[adminGroup.actorKey] = !isAdminExpanded },
                            onDeleteLog = onDeleteLog
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditAdminBranch(
    adminGroup: AuditAdminGroup,
    expanded: Boolean,
    isEnglish: Boolean,
    onToggle: () -> Unit,
    onDeleteLog: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Level 2: Admin Node
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = adminGroup.actorName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!adminGroup.actorEmail.isNullOrBlank()) {
                        Text(
                            text = adminGroup.actorEmail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                ) {
                    Text(
                        text = if (isEnglish) "${adminGroup.logs.size} actions" else "${adminGroup.logs.size} tindakan",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Level 3: Chronological Timeline Nodes
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 10.dp, bottom = 10.dp)
                ) {
                    adminGroup.logs.forEachIndexed { index, log ->
                        val isLast = index == adminGroup.logs.lastIndex
                        AuditTimelineRow(
                            log = log,
                            showConnector = !isLast,
                            isEnglish = isEnglish,
                            onDelete = { onDeleteLog(log.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditTimelineRow(
    log: AdminAuditLog,
    showConnector: Boolean,
    isEnglish: Boolean,
    onDelete: () -> Unit
) {
    val actionColor = auditActionColor(log.actionType)
    val actionIcon = when (log.actionType) {
        AdminAuditAction.CREATE -> Icons.Filled.AddCircleOutline
        AdminAuditAction.UPDATE -> Icons.Filled.Edit
        AdminAuditAction.DELETE -> Icons.Filled.DeleteOutline
    }

    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth()
    ) {
        // Vertical hierarchy rail + colored dot
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(20.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(actionColor)
            )
            if (showConnector) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(54.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (showConnector) 10.dp else 2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = DevTelemetryManager.formatTimeOnly(log.createdAt),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = actionColor.copy(alpha = 0.14f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = actionIcon,
                            contentDescription = null,
                            tint = actionColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = log.actionType.label(isEnglish),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = actionColor
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                ) {
                    Text(
                        text = log.entity.label(isEnglish),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = log.entityTitle,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!log.details.isNullOrBlank()) {
                Text(
                    text = log.details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = if (isEnglish) "Delete log entry" else "Padam rekod log",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DevLoadingBlock(isEnglish: Boolean) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator()
            Text(
                text = if (isEnglish) "Loading dev telemetry..." else "Memuatkan data pembangun...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DevErrorCard(message: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun DevEmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(28.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun installSourceColor(source: InstallSourceType): Color = when (source) {
    InstallSourceType.GOOGLE_PLAY -> Color(0xFF1B9E5A)
    InstallSourceType.DRIVE_APK -> Color(0xFF2B6CB0)
    InstallSourceType.SIDELOAD_BROWSER -> Color(0xFFB7791F)
    InstallSourceType.PACKAGE_INSTALLER -> Color(0xFF805AD5)
    InstallSourceType.DIRECT_APK -> Color(0xFF0D9488)
    InstallSourceType.ADB_DEV -> Color(0xFF475569)
    InstallSourceType.OTHER -> Color(0xFF718096)
    InstallSourceType.UNKNOWN -> Color(0xFF94A3B8)
}

private fun auditActionColor(action: AdminAuditAction): Color = when (action) {
    AdminAuditAction.CREATE -> Color(0xFF1B9E5A)
    AdminAuditAction.UPDATE -> Color(0xFFB7791F)
    AdminAuditAction.DELETE -> Color(0xFFC53030)
}
