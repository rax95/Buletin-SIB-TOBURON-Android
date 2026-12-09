package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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

    fun refreshLocalState(syncIfPermitted: Boolean = false) {
        val prevPerm = hasPermission
        hasPermission = BulletinNotificationManager.hasNotificationPermission(context)
        masterEnabled = BulletinNotificationManager.isMasterPushEnabled(context)
        if (syncIfPermitted && !prevPerm && hasPermission && masterEnabled) {
            BulletinNotificationManager.ensureNotificationChannel(context)
            BulletinNotificationManager.optInPushNotifications(
                context = context,
                newsEnabled = true,
                schedulesEnabled = true,
                galleryEnabled = true,
                infoEnabled = true,
                isAdmin = isAdmin
            )
            onPreferencesUpdated(true, true, true, true)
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
            masterEnabled = true
            BulletinNotificationManager.optInPushNotifications(
                context = context,
                newsEnabled = true,
                schedulesEnabled = true,
                galleryEnabled = true,
                infoEnabled = true,
                isAdmin = isAdmin
            )
            onPreferencesUpdated(true, true, true, true)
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

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("notification_settings_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp)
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
                    text = tr("Notifikasi Tolak", "Push Notification"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tr("Terima Notifikasi Tolak", "Receive Push Notification"),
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
                        masterEnabled = false
                        BulletinNotificationManager.optOutPushNotifications(context)
                        onPreferencesUpdated(false, false, false, false)
                    } else {
                        masterEnabled = true
                        if (hasPermission) {
                            BulletinNotificationManager.optInPushNotifications(
                                context = context,
                                newsEnabled = true,
                                schedulesEnabled = true,
                                galleryEnabled = true,
                                infoEnabled = true,
                                isAdmin = isAdmin
                            )
                            onPreferencesUpdated(true, true, true, true)
                        } else {
                            BulletinNotificationManager.savePreferences(
                                context = context,
                                newsEnabled = true,
                                schedulesEnabled = true,
                                galleryEnabled = true,
                                infoEnabled = true,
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
    var newsSelected by remember {
        mutableStateOf(BulletinNotificationManager.isNewsNotificationsEnabled(context))
    }
    var schedulesSelected by remember {
        mutableStateOf(BulletinNotificationManager.isScheduleNotificationsEnabled(context))
    }
    var gallerySelected by remember {
        mutableStateOf(BulletinNotificationManager.isGalleryNotificationsEnabled(context))
    }
    var infoSelected by remember {
        mutableStateOf(BulletinNotificationManager.isInfoNotificationsEnabled(context))
    }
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
                newsEnabled = newsSelected,
                schedulesEnabled = schedulesSelected,
                galleryEnabled = gallerySelected,
                infoEnabled = infoSelected,
                isAdmin = isAdmin
            )
            onEnabled(newsSelected, schedulesSelected, gallerySelected, infoSelected)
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
                        "Terima makluman masa nyata setiap kali warta, jadual kegiatan, foto galeri, atau info baharu diterbitkan walaupun aplikasi ditutup.",
                        "Receive real-time push alerts whenever new news, event schedules, gallery photos, or info entries are published, even when closed."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = newsSelected,
                                onCheckedChange = { newsSelected = it },
                                modifier = Modifier.testTag("opt_in_news_checkbox")
                            )
                            Spacer(Modifier.width(4.dp))
                            Column {
                                Text(
                                    text = tr("Berita & Warta Gereja", "Church Bulletins & News"),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = tr("Pengumuman dan warta terbaharu", "Latest announcements & bulletins"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = schedulesSelected,
                                onCheckedChange = { schedulesSelected = it },
                                modifier = Modifier.testTag("opt_in_schedules_checkbox")
                            )
                            Spacer(Modifier.width(4.dp))
                            Column {
                                Text(
                                    text = tr("Jadual Ibadah & Kegiatan", "Worship & Event Schedules"),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = tr("Peringatan ibadah dan aktiviti gereja", "Service times & church events"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = gallerySelected,
                                onCheckedChange = { gallerySelected = it },
                                modifier = Modifier.testTag("opt_in_gallery_checkbox")
                            )
                            Spacer(Modifier.width(4.dp))
                            Column {
                                Text(
                                    text = tr("Galeri Foto Gereja", "Church Photo Gallery"),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = tr("Album dan gambar aktiviti terbaharu", "Latest event albums & photos"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = infoSelected,
                                onCheckedChange = { infoSelected = it },
                                modifier = Modifier.testTag("opt_in_info_checkbox")
                            )
                            Spacer(Modifier.width(4.dp))
                            Column {
                                Text(
                                    text = tr("Info & Lirik Lagu", "Info & Song Lyrics"),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = tr("Lirik lagu, panduan, dan checklist baharu", "New lyrics, guides, and checklists"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Text(
                    text = tr(
                        "Anda boleh menyahaktifkan notifikasi bila-bila masa melalui tab Akaun.",
                        "You can opt out or change categories anytime in the Account tab."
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
                enabled = BulletinNotificationManager.anyPublicCategoryEnabled(
                    newsSelected, schedulesSelected, gallerySelected, infoSelected
                ),
                onClick = {
                    BulletinNotificationManager.savePreferences(
                        context = context,
                        newsEnabled = newsSelected,
                        schedulesEnabled = schedulesSelected,
                        galleryEnabled = gallerySelected,
                        infoEnabled = infoSelected,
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
