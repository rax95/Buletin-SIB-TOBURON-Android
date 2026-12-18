package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.notifications.BulletinNotificationManager
import com.example.ui.i18n.tr

@Composable
fun NotificationSettingsCard(
    isAdmin: Boolean,
    onPreferencesUpdated: (
        newsEnabled: Boolean,
        schedulesEnabled: Boolean,
        galleryEnabled: Boolean,
        infoEnabled: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasPermission by remember {
        mutableStateOf(BulletinNotificationManager.hasNotificationPermission(context))
    }
    var masterEnabled by remember {
        mutableStateOf(BulletinNotificationManager.isMasterPushEnabled(context))
    }
    var newsEnabled by remember {
        mutableStateOf(BulletinNotificationManager.isNewsNotificationsEnabled(context))
    }
    var schedulesEnabled by remember {
        mutableStateOf(BulletinNotificationManager.isScheduleNotificationsEnabled(context))
    }
    var galleryEnabled by remember {
        mutableStateOf(BulletinNotificationManager.isGalleryNotificationsEnabled(context))
    }
    var infoEnabled by remember {
        mutableStateOf(BulletinNotificationManager.isInfoNotificationsEnabled(context))
    }
    var discussionsEnabled by remember {
        mutableStateOf(BulletinNotificationManager.isDiscussionNotificationsEnabled(context))
    }
    var adminMembersEnabled by remember {
        mutableStateOf(BulletinNotificationManager.isAdminMemberNotificationsEnabled(context))
    }

    fun applyCategoryPreferences(
        nextNews: Boolean = newsEnabled,
        nextSchedules: Boolean = schedulesEnabled,
        nextGallery: Boolean = galleryEnabled,
        nextInfo: Boolean = infoEnabled,
        nextDiscussions: Boolean = discussionsEnabled,
        nextAdminMembers: Boolean = adminMembersEnabled
    ) {
        val anySelected = BulletinNotificationManager.anyPublicCategoryEnabled(
            newsEnabled = nextNews,
            schedulesEnabled = nextSchedules,
            galleryEnabled = nextGallery,
            infoEnabled = nextInfo,
            discussionsEnabled = nextDiscussions
        ) || (isAdmin && nextAdminMembers)

        if (!anySelected) {
            masterEnabled = false
            newsEnabled = false
            schedulesEnabled = false
            galleryEnabled = false
            infoEnabled = false
            discussionsEnabled = false
            adminMembersEnabled = false
            BulletinNotificationManager.optOutPushNotifications(context)
            onPreferencesUpdated(false, false, false, false)
        } else {
            masterEnabled = true
            newsEnabled = nextNews
            schedulesEnabled = nextSchedules
            galleryEnabled = nextGallery
            infoEnabled = nextInfo
            discussionsEnabled = nextDiscussions
            adminMembersEnabled = nextAdminMembers
            BulletinNotificationManager.optInPushNotifications(
                context = context,
                newsEnabled = nextNews,
                schedulesEnabled = nextSchedules,
                galleryEnabled = nextGallery,
                infoEnabled = nextInfo,
                discussionsEnabled = nextDiscussions,
                adminMembersEnabled = nextAdminMembers,
                isAdmin = isAdmin
            )
            onPreferencesUpdated(nextNews, nextSchedules, nextGallery, nextInfo)
        }
    }

    fun refreshLocalState(syncIfPermitted: Boolean = false) {
        val prevPerm = hasPermission
        hasPermission = BulletinNotificationManager.hasNotificationPermission(context)
        masterEnabled = BulletinNotificationManager.isMasterPushEnabled(context)
        newsEnabled = BulletinNotificationManager.isNewsNotificationsEnabled(context)
        schedulesEnabled = BulletinNotificationManager.isScheduleNotificationsEnabled(context)
        galleryEnabled = BulletinNotificationManager.isGalleryNotificationsEnabled(context)
        infoEnabled = BulletinNotificationManager.isInfoNotificationsEnabled(context)
        discussionsEnabled = BulletinNotificationManager.isDiscussionNotificationsEnabled(context)
        adminMembersEnabled = BulletinNotificationManager.isAdminMemberNotificationsEnabled(context)

        if (syncIfPermitted && !prevPerm && hasPermission && masterEnabled) {
            BulletinNotificationManager.ensureNotificationChannel(context)
            val anyStored = BulletinNotificationManager.anyPublicCategoryEnabled(
                newsEnabled = newsEnabled,
                schedulesEnabled = schedulesEnabled,
                galleryEnabled = galleryEnabled,
                infoEnabled = infoEnabled,
                discussionsEnabled = discussionsEnabled
            ) || (isAdmin && adminMembersEnabled)
            applyCategoryPreferences(
                nextNews = if (anyStored) newsEnabled else true,
                nextSchedules = if (anyStored) schedulesEnabled else true,
                nextGallery = if (anyStored) galleryEnabled else true,
                nextInfo = if (anyStored) infoEnabled else true,
                nextDiscussions = if (anyStored) discussionsEnabled else true,
                nextAdminMembers = if (anyStored) adminMembersEnabled else true
            )
        }
    }

    // Refresh permission & saved preference whenever user returns from Android system settings
    DisposableEffect(lifecycleOwner, context, isAdmin) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshLocalState(syncIfPermitted = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        BulletinNotificationManager.markPermissionRequested(context)
        hasPermission = granted && BulletinNotificationManager.hasNotificationPermission(context)
        if (hasPermission) {
            val anyStored = BulletinNotificationManager.anyPublicCategoryEnabled(
                newsEnabled = newsEnabled,
                schedulesEnabled = schedulesEnabled,
                galleryEnabled = galleryEnabled,
                infoEnabled = infoEnabled,
                discussionsEnabled = discussionsEnabled
            ) || (isAdmin && adminMembersEnabled)
            applyCategoryPreferences(
                nextNews = if (anyStored) newsEnabled else true,
                nextSchedules = if (anyStored) schedulesEnabled else true,
                nextGallery = if (anyStored) galleryEnabled else true,
                nextInfo = if (anyStored) infoEnabled else true,
                nextDiscussions = if (anyStored) discussionsEnabled else true,
                nextAdminMembers = if (anyStored) adminMembersEnabled else true
            )
        }
    }

    fun requestOrOpenNotificationSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !BulletinNotificationManager.shouldOpenSystemSettingsForPermission(context)
        ) {
            BulletinNotificationManager.markPermissionRequested(context)
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            BulletinNotificationManager.openAppNotificationSettings(context)
        }
    }

    val isPushActive = masterEnabled && hasPermission
    val totalCategories = if (isAdmin) 6 else 5
    val activeCategories = listOfNotNull(
        newsEnabled,
        schedulesEnabled,
        galleryEnabled,
        infoEnabled,
        discussionsEnabled,
        adminMembersEnabled.takeIf { isAdmin }
    ).count { it }

    val statusSubtitle = when {
        !hasPermission -> tr(
            "Izin sistem dimatikan — ketik untuk aktifkan",
            "System permission off — tap to enable"
        )
        !masterEnabled -> tr(
            "Semua notifikasi dimatikan",
            "All notifications turned off"
        )
        else -> tr(
            "$activeCategories daripada $totalCategories jenis notifikasi aktif",
            "$activeCategories of $totalCategories notification types active"
        )
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("notification_settings_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isPushActive) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPushActive) {
                                Icons.Filled.NotificationsActive
                            } else {
                                Icons.Filled.NotificationsOff
                            },
                            contentDescription = null,
                            tint = if (isPushActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Notifikasi Secara Langsung", "Push Notifications"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = statusSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Switch(
                    checked = isPushActive,
                    onCheckedChange = { enable ->
                        if (!enable) {
                            applyCategoryPreferences(
                                nextNews = false,
                                nextSchedules = false,
                                nextGallery = false,
                                nextInfo = false,
                                nextDiscussions = false,
                                nextAdminMembers = false
                            )
                        } else {
                            val anyStored = BulletinNotificationManager.anyPublicCategoryEnabled(
                                newsEnabled = newsEnabled,
                                schedulesEnabled = schedulesEnabled,
                                galleryEnabled = galleryEnabled,
                                infoEnabled = infoEnabled,
                                discussionsEnabled = discussionsEnabled
                            ) || (isAdmin && adminMembersEnabled)
                            val targetNews = if (anyStored) newsEnabled else true
                            val targetSchedules = if (anyStored) schedulesEnabled else true
                            val targetGallery = if (anyStored) galleryEnabled else true
                            val targetInfo = if (anyStored) infoEnabled else true
                            val targetDiscussions = if (anyStored) discussionsEnabled else true
                            val targetAdminMembers = if (anyStored) adminMembersEnabled else true

                            masterEnabled = true
                            newsEnabled = targetNews
                            schedulesEnabled = targetSchedules
                            galleryEnabled = targetGallery
                            infoEnabled = targetInfo
                            discussionsEnabled = targetDiscussions
                            adminMembersEnabled = targetAdminMembers

                            if (hasPermission) {
                                applyCategoryPreferences(
                                    nextNews = targetNews,
                                    nextSchedules = targetSchedules,
                                    nextGallery = targetGallery,
                                    nextInfo = targetInfo,
                                    nextDiscussions = targetDiscussions,
                                    nextAdminMembers = targetAdminMembers
                                )
                            } else {
                                BulletinNotificationManager.savePreferences(
                                    context = context,
                                    newsEnabled = targetNews,
                                    schedulesEnabled = targetSchedules,
                                    galleryEnabled = targetGallery,
                                    infoEnabled = targetInfo,
                                    discussionsEnabled = targetDiscussions,
                                    adminMembersEnabled = targetAdminMembers,
                                    masterEnabled = true,
                                    optedOut = false
                                )
                                requestOrOpenNotificationSettings()
                            }
                        }
                    },
                    modifier = Modifier.testTag("master_push_switch")
                )
            }

            AnimatedVisibility(visible = isPushActive) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                    Text(
                        text = tr(
                            "Pilih notifikasi untuk diterima atau dimatikan",
                            "Choose which notifications to keep on or turn off"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp)
                    )

                    NotificationCategoryToggleRow(
                        icon = Icons.Outlined.Home,
                        title = tr("Berita & Warta", "News & Bulletin"),
                        subtitle = tr("Pengumuman & berita gereja", "Church news & announcements"),
                        checked = newsEnabled,
                        onCheckedChange = { applyCategoryPreferences(nextNews = it) },
                        switchTestTag = "notif_toggle_news"
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    NotificationCategoryToggleRow(
                        icon = Icons.Outlined.CalendarMonth,
                        title = tr("Jadual Ibadah", "Schedules & Events"),
                        subtitle = tr("Ibadah & acara mingguan", "Services & weekly events"),
                        checked = schedulesEnabled,
                        onCheckedChange = { applyCategoryPreferences(nextSchedules = it) },
                        switchTestTag = "notif_toggle_schedules"
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    NotificationCategoryToggleRow(
                        icon = Icons.Outlined.PhotoLibrary,
                        title = tr("Galeri Foto", "Photo Gallery"),
                        subtitle = tr("Album & foto aktiviti baharu", "New activity albums & photos"),
                        checked = galleryEnabled,
                        onCheckedChange = { applyCategoryPreferences(nextGallery = it) },
                        switchTestTag = "notif_toggle_gallery"
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    NotificationCategoryToggleRow(
                        icon = Icons.Outlined.Info,
                        title = tr("Info & Lirik Lagu", "Info & Lyrics"),
                        subtitle = tr("Lirik lagu & maklumat gereja", "Song lyrics & church info"),
                        checked = infoEnabled,
                        onCheckedChange = { applyCategoryPreferences(nextInfo = it) },
                        switchTestTag = "notif_toggle_info"
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    NotificationCategoryToggleRow(
                        icon = Icons.Outlined.Forum,
                        title = tr("Perbincangan", "Discussions"),
                        subtitle = tr("Topik & balasan komuniti", "Community topics & replies"),
                        checked = discussionsEnabled,
                        onCheckedChange = { applyCategoryPreferences(nextDiscussions = it) },
                        switchTestTag = "notif_toggle_discussions"
                    )

                    if (isAdmin) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        NotificationCategoryToggleRow(
                            icon = Icons.Outlined.PersonAdd,
                            title = tr("Ahli Baharu (Admin)", "New Members (Admin)"),
                            subtitle = tr("Pendaftaran ahli jemaat baharu", "New church member registrations"),
                            checked = adminMembersEnabled,
                            onCheckedChange = { applyCategoryPreferences(nextAdminMembers = it) },
                            switchTestTag = "notif_toggle_admin_members"
                        )
                    }

                    Spacer(Modifier.heightIn(min = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun NotificationCategoryToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
            },
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = if (checked) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(switchTestTag)
        )
    }
}

@Composable
fun PushNotificationOptInDialog(
    isAdmin: Boolean,
    onEnabled: (
        newsEnabled: Boolean,
        schedulesEnabled: Boolean,
        galleryEnabled: Boolean,
        infoEnabled: Boolean
    ) -> Unit,
    onOptOut: () -> Unit,
    onDismissForNow: () -> Unit
) {
    val context = LocalContext.current
    val needsSystemSettings = remember(context) {
        BulletinNotificationManager.shouldOpenSystemSettingsForPermission(context)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        BulletinNotificationManager.markPermissionRequested(context)
        if (granted && BulletinNotificationManager.hasNotificationPermission(context)) {
            BulletinNotificationManager.optInPushNotifications(
                context = context,
                newsEnabled = true,
                schedulesEnabled = true,
                galleryEnabled = true,
                infoEnabled = true,
                discussionsEnabled = true,
                isAdmin = isAdmin
            )
            onEnabled(true, true, true, true)
        } else {
            onDismissForNow()
        }
    }

    AlertDialog(
        onDismissRequest = onDismissForNow,
        modifier = Modifier.testTag("push_notification_opt_in_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Filled.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
        },
        title = {
            Text(
                text = tr(
                    "Aktifkan Notifikasi SIB Toburon",
                    "Enable SIB Toburon Notifications"
                ),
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
                Text(
                    text = tr(
                        "Terima notifikasi secara langsung setiap kali berita, jadual kegiatan, foto galeri, info, atau perbincangan baharu diterbitkan walaupun aplikasi ditutup.",
                        "Receive real-time push alerts whenever new news, event schedules, gallery photos, info entries, or discussions are published, even when closed."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = tr(
                        "Anda boleh menyahaktifkan notifikasi bila-bila masa melalui tab Akaun.",
                        "You can disable notifications anytime in the Account tab."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                TextButton(
                    onClick = {
                        BulletinNotificationManager.optOutPushNotifications(context)
                        onOptOut()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("opt_in_disable_button")
                ) {
                    Text(
                        text = tr("Tidak mahu notifikasi (Matikan)", "Don't enable (Opt out)"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    BulletinNotificationManager.savePreferences(
                        context = context,
                        newsEnabled = true,
                        schedulesEnabled = true,
                        galleryEnabled = true,
                        infoEnabled = true,
                        discussionsEnabled = true,
                        masterEnabled = true,
                        optedOut = false
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !needsSystemSettings) {
                        BulletinNotificationManager.markPermissionRequested(context)
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        BulletinNotificationManager.openAppNotificationSettings(context)
                        onDismissForNow()
                    }
                },
                modifier = Modifier.testTag("opt_in_enable_push_button")
            ) {
                Text(
                    text = if (needsSystemSettings) {
                        tr("Buka Tetapan", "Open Settings")
                    } else {
                        tr("Aktifkan Sekarang", "Enable Now")
                    }
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissForNow,
                modifier = Modifier.testTag("opt_in_later_button")
            ) {
                Text(tr("Nanti", "Not Now"))
            }
        }
    )
}
