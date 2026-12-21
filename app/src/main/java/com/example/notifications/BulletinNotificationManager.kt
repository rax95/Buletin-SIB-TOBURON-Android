package com.example.notifications

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.BuildConfig
import com.example.MainActivity
import com.example.R
import com.example.data.AppVersionConfig
import com.example.ui.i18n.AppLanguageManager
import com.google.firebase.Firebase
import com.google.firebase.messaging.messaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

object BulletinNotificationManager {
    private const val TAG = "BulletinFCM"
    private const val PREFS_NAME = "prefs_bulletin_notifications"
    private const val KEY_MASTER_ENABLED = "master_push_enabled"
    private const val KEY_USER_OPTED_OUT = "user_opted_out"
    private const val KEY_PERMISSION_REQUESTED_ONCE = "permission_requested_once"
    private const val KEY_NEWS_ENABLED = "news_enabled"
    private const val KEY_SCHEDULES_ENABLED = "schedules_enabled"
    private const val KEY_GALLERY_ENABLED = "gallery_enabled"
    private const val KEY_INFO_ENABLED = "info_enabled"
    private const val KEY_DISCUSSIONS_ENABLED = "discussions_enabled"
    private const val KEY_ADMIN_MEMBERS_ENABLED = "admin_members_enabled"
    private const val KEY_FCM_TOKEN = "fcm_token"
    private const val KEY_NOTIFIED_VERSION_CODE = "last_notified_update_version_code"
    private const val KEY_IS_ADMIN_CACHED = "is_admin_cached"
    private const val KEY_BASELINE_INITIALIZED = "notif_baseline_initialized"
    private const val KEY_ADMIN_BASELINE_INITIALIZED = "notif_admin_baseline_initialized"
    private const val KEY_LAST_BASELINE_MS = "notif_last_baseline_ms"
    private const val KEY_LAST_ADMIN_BASELINE_MS = "notif_last_admin_baseline_ms"
    private const val KEY_LAST_AUTH_UID = "notif_last_auth_uid"
    private const val KEY_SEEN_EVENT_IDS = "notif_seen_event_ids"
    private const val KEY_ADMIN_SEEN_EVENT_IDS = "notif_admin_seen_event_ids"
    private const val MAX_SEEN_EVENT_IDS = 500
    private const val GUEST_SESSION_KEY = "__guest__"
    private const val BACKGROUND_SYNC_WORK_NAME = "sib_toburon_bulletin_bg_sync"
    private const val IMMEDIATE_SYNC_WORK_NAME = "sib_toburon_bulletin_immediate_sync"
    private const val POST_CLOSE_SYNC_WORK_NAME = "sib_toburon_bulletin_post_close_sync"

    private val eventDedupLock = Any()

    const val CHANNEL_ID = "bulletin_updates_channel"
    const val TOPIC_NEWS = "sib_toburon_news"
    const val TOPIC_SCHEDULES = "sib_toburon_schedules"
    const val TOPIC_GALLERY = "sib_toburon_gallery"
    const val TOPIC_INFO = "sib_toburon_info"
    const val TOPIC_DISCUSSIONS = "sib_toburon_discussions"
    const val TOPIC_ADMIN_MEMBERS = "sib_toburon_admin_members"

    const val EXTRA_NAV_TYPE = "extra_nav_type"
    const val EXTRA_NAV_ITEM_ID = "extra_nav_item_id"

    const val TYPE_NEWS = "NEWS"
    const val TYPE_SCHEDULE = "SCHEDULE"
    const val TYPE_GALLERY = "GALLERY"
    const val TYPE_INFO = "INFO"
    const val TYPE_DISCUSSION = "DISCUSSION"
    const val TYPE_MEMBER_REGISTERED = "MEMBER_REGISTERED"
    const val TYPE_APP_UPDATE = "APP_UPDATE"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isMasterPushEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_MASTER_ENABLED, true)

    fun hasUserOptedOut(context: Context): Boolean =
        prefs(context).getBoolean(KEY_USER_OPTED_OUT, false)

    fun isNewsNotificationsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NEWS_ENABLED, true)

    fun isScheduleNotificationsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SCHEDULES_ENABLED, true)

    fun isGalleryNotificationsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_GALLERY_ENABLED, true)

    fun isInfoNotificationsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_INFO_ENABLED, true)

    fun isDiscussionNotificationsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DISCUSSIONS_ENABLED, true)

    fun isAdminMemberNotificationsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ADMIN_MEMBERS_ENABLED, true)

    fun anyPublicCategoryEnabled(
        newsEnabled: Boolean,
        schedulesEnabled: Boolean,
        galleryEnabled: Boolean,
        infoEnabled: Boolean,
        discussionsEnabled: Boolean = false
    ): Boolean = newsEnabled || schedulesEnabled || galleryEnabled || infoEnabled || discussionsEnabled

    fun wasPermissionRequestedBefore(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PERMISSION_REQUESTED_ONCE, false)

    fun markPermissionRequested(context: Context) {
        prefs(context).edit { putBoolean(KEY_PERMISSION_REQUESTED_ONCE, true) }
    }

    fun getSavedFcmToken(context: Context): String? =
        prefs(context).getString(KEY_FCM_TOKEN, null)

    fun saveFcmTokenLocally(context: Context, token: String) {
        prefs(context).edit { putString(KEY_FCM_TOKEN, token) }
    }

    fun setAdminCached(context: Context, isAdmin: Boolean) {
        prefs(context).edit { putBoolean(KEY_IS_ADMIN_CACHED, isAdmin) }
    }

    fun isAdminCached(context: Context): Boolean =
        prefs(context).getBoolean(KEY_IS_ADMIN_CACHED, false)

    fun prepareSessionForUser(context: Context, userId: String?) = synchronized(eventDedupLock) {
        val sessionKey = userId?.takeIf { it.isNotBlank() } ?: GUEST_SESSION_KEY
        val sp = prefs(context)
        val previousKey = sp.getString(KEY_LAST_AUTH_UID, null)
        if (previousKey != sessionKey) {
            // Preserve public bulletin baseline & seen IDs so Guest, signed-out, and signed-in
            // users still receive closed/background notifications for new Admin updates without
            // re-seeding away events published while logged out or switching modes.
            sp.edit(commit = true) {
                putString(KEY_LAST_AUTH_UID, sessionKey)
                putBoolean(KEY_ADMIN_BASELINE_INITIALIZED, false)
                putLong(KEY_LAST_ADMIN_BASELINE_MS, 0L)
                putString(KEY_ADMIN_SEEN_EVENT_IDS, "")
                if (sessionKey == GUEST_SESSION_KEY) {
                    putBoolean(KEY_IS_ADMIN_CACHED, false)
                }
            }
        }
    }

    fun clearSessionOnSignOut(context: Context) {
        synchronized(eventDedupLock) {
            prefs(context).edit(commit = true) {
                putString(KEY_LAST_AUTH_UID, GUEST_SESSION_KEY)
                putBoolean(KEY_ADMIN_BASELINE_INITIALIZED, false)
                putLong(KEY_LAST_ADMIN_BASELINE_MS, 0L)
                putString(KEY_ADMIN_SEEN_EVENT_IDS, "")
                putBoolean(KEY_IS_ADMIN_CACHED, false)
            }
        }
        try {
            Firebase.messaging.unsubscribeFromTopic(TOPIC_ADMIN_MEMBERS)
                .addOnFailureListener { Log.w(TAG, "Gagal berhenti melanggan $TOPIC_ADMIN_MEMBERS", it) }
        } catch (e: Exception) {
            Log.w(TAG, "FCM topic unsubscribe on sign-out skipped: ${e.message}")
        }
    }

    fun isBaselineInitialized(context: Context): Boolean =
        synchronized(eventDedupLock) {
            val sp = prefs(context)
            sp.getBoolean(KEY_BASELINE_INITIALIZED, false) &&
                sp.getLong(KEY_LAST_BASELINE_MS, 0L) > 0L
        }

    fun isAdminBaselineInitialized(context: Context): Boolean =
        synchronized(eventDedupLock) {
            val sp = prefs(context)
            sp.getBoolean(KEY_ADMIN_BASELINE_INITIALIZED, false) &&
                sp.getLong(KEY_LAST_ADMIN_BASELINE_MS, 0L) > 0L
        }

    private fun seenKeyFor(isMemberRegistration: Boolean): String =
        if (isMemberRegistration) KEY_ADMIN_SEEN_EVENT_IDS else KEY_SEEN_EVENT_IDS

    private fun readSeenIdsLocked(
        context: Context,
        key: String = KEY_SEEN_EVENT_IDS
    ): MutableList<String> {
        val raw = prefs(context).getString(key, "").orEmpty()
        if (raw.isBlank()) return mutableListOf()
        return raw.split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableList()
    }

    private fun writeSeenIdsLocked(
        context: Context,
        seenIds: List<String>,
        key: String = KEY_SEEN_EVENT_IDS,
        extra: android.content.SharedPreferences.Editor.() -> Unit = {}
    ) {
        val bounded = seenIds.distinct().takeLast(MAX_SEEN_EVENT_IDS)
        prefs(context).edit(commit = true) {
            putString(key, bounded.joinToString("\n"))
            extra()
        }
    }

    fun seedBaselineIfNeeded(
        context: Context,
        events: List<Pair<String, Long>>,
        fallbackBaselineMs: Long = (System.currentTimeMillis() - 60_000L).coerceAtLeast(1L)
    ): Boolean = synchronized(eventDedupLock) {
        val sp = prefs(context)
        val alreadyInit = sp.getBoolean(KEY_BASELINE_INITIALIZED, false) &&
            sp.getLong(KEY_LAST_BASELINE_MS, 0L) > 0L
        if (alreadyInit) return false
        val seenIds = readSeenIdsLocked(context, KEY_SEEN_EVENT_IDS)
        var maxTs = sp.getLong(KEY_LAST_BASELINE_MS, 0L)
        events.forEach { (rawId, ts) ->
            val id = rawId.replace("\n", "").trim()
            if (id.isNotEmpty() && id !in seenIds) {
                seenIds.add(id)
            }
            if (ts > maxTs) maxTs = ts
        }
        val effectiveBaseline = if (maxTs > 0L) maxTs else fallbackBaselineMs.coerceAtLeast(1L)
        writeSeenIdsLocked(context, seenIds, KEY_SEEN_EVENT_IDS) {
            putBoolean(KEY_BASELINE_INITIALIZED, true)
            putLong(KEY_LAST_BASELINE_MS, effectiveBaseline)
        }
        true
    }

    fun seedAdminBaselineIfNeeded(
        context: Context,
        memberEvents: List<Pair<String, Long>>,
        fallbackBaselineMs: Long = (System.currentTimeMillis() - 60_000L).coerceAtLeast(1L)
    ): Boolean = synchronized(eventDedupLock) {
        val sp = prefs(context)
        val alreadyInit = sp.getBoolean(KEY_ADMIN_BASELINE_INITIALIZED, false) &&
            sp.getLong(KEY_LAST_ADMIN_BASELINE_MS, 0L) > 0L
        if (alreadyInit) return false
        val seenIds = readSeenIdsLocked(context, KEY_ADMIN_SEEN_EVENT_IDS)
        var maxTs = sp.getLong(KEY_LAST_ADMIN_BASELINE_MS, 0L)
        memberEvents.forEach { (rawId, ts) ->
            val id = rawId.replace("\n", "").trim()
            if (id.isNotEmpty() && id !in seenIds) {
                seenIds.add(id)
            }
            if (ts > maxTs) maxTs = ts
        }
        val effectiveBaseline = if (maxTs > 0L) maxTs else fallbackBaselineMs.coerceAtLeast(1L)
        writeSeenIdsLocked(context, seenIds, KEY_ADMIN_SEEN_EVENT_IDS) {
            putBoolean(KEY_ADMIN_BASELINE_INITIALIZED, true)
            putLong(KEY_LAST_ADMIN_BASELINE_MS, effectiveBaseline)
        }
        true
    }

    fun isEventAlreadySeen(
        context: Context,
        eventId: String,
        isMemberRegistration: Boolean = false
    ): Boolean = synchronized(eventDedupLock) {
        val cleanId = eventId.replace("\n", "").trim()
        if (cleanId.isEmpty()) return@synchronized false
        cleanId in readSeenIdsLocked(context, seenKeyFor(isMemberRegistration))
    }

    fun shouldCheckNewEvent(
        context: Context,
        eventId: String,
        createdAtMs: Long,
        isMemberRegistration: Boolean = false
    ): Boolean = synchronized(eventDedupLock) {
        val cleanId = eventId.replace("\n", "").trim()
        if (cleanId.isEmpty()) return@synchronized false

        val sp = prefs(context)
        val key = seenKeyFor(isMemberRegistration)
        val seenIds = readSeenIdsLocked(context, key)
        if (cleanId in seenIds) return@synchronized false

        val baselineMs = if (isMemberRegistration) {
            sp.getLong(KEY_LAST_ADMIN_BASELINE_MS, 0L)
        } else {
            sp.getLong(KEY_LAST_BASELINE_MS, 0L)
        }
        if (baselineMs <= 0L || (createdAtMs in 1L..baselineMs)) {
            return@synchronized false
        }
        true
    }

    fun markEventSeen(
        context: Context,
        eventId: String,
        isMemberRegistration: Boolean = false
    ) = synchronized(eventDedupLock) {
        val cleanId = eventId.replace("\n", "").trim()
        if (cleanId.isEmpty()) return@synchronized
        val key = seenKeyFor(isMemberRegistration)
        val seenIds = readSeenIdsLocked(context, key)
        if (cleanId !in seenIds) {
            seenIds.add(cleanId)
            writeSeenIdsLocked(context, seenIds, key)
        }
    }

    fun tryMarkEventAsNewAndSeen(
        context: Context,
        eventId: String,
        createdAtMs: Long,
        isMemberRegistration: Boolean = false
    ): Boolean = synchronized(eventDedupLock) {
        val cleanId = eventId.replace("\n", "").trim()
        if (cleanId.isEmpty()) return@synchronized false

        val sp = prefs(context)
        val key = seenKeyFor(isMemberRegistration)
        val seenIds = readSeenIdsLocked(context, key)
        if (cleanId in seenIds) return@synchronized false

        val baselineMs = if (isMemberRegistration) {
            sp.getLong(KEY_LAST_ADMIN_BASELINE_MS, 0L)
        } else {
            sp.getLong(KEY_LAST_BASELINE_MS, 0L)
        }
        if (baselineMs <= 0L || createdAtMs in 1L..baselineMs) {
            seenIds.add(cleanId)
            writeSeenIdsLocked(context, seenIds, key)
            return@synchronized false
        }

        seenIds.add(cleanId)
        writeSeenIdsLocked(context, seenIds, key)
        true
    }

    fun syncBackgroundAndPublicTopicsOnLaunch(context: Context, userId: String?) {
        val appContext = context.applicationContext
        ensureNotificationChannel(appContext)
        prepareSessionForUser(appContext, userId)
        val masterEnabled = isMasterPushEnabled(appContext)
        val optedOut = hasUserOptedOut(appContext)
        if (masterEnabled && !optedOut) {
            syncTopicSubscriptions(
                context = appContext,
                newsEnabled = isNewsNotificationsEnabled(appContext),
                schedulesEnabled = isScheduleNotificationsEnabled(appContext),
                galleryEnabled = isGalleryNotificationsEnabled(appContext),
                infoEnabled = isInfoNotificationsEnabled(appContext),
                discussionsEnabled = isDiscussionNotificationsEnabled(appContext),
                adminMembersEnabled = isAdminMemberNotificationsEnabled(appContext),
                isAdmin = !userId.isNullOrBlank() && isAdminCached(appContext),
                masterEnabled = true,
                optedOut = false
            )
            if (!isBaselineInitialized(appContext) && hasNotificationPermission(appContext)) {
                triggerImmediateBackgroundSync(appContext, delaySeconds = 0L)
            }
        }
    }

    fun scheduleBackgroundSync(context: Context) {
        val appContext = context.applicationContext
        if (!isMasterPushEnabled(appContext)) {
            cancelBackgroundSync(appContext)
            return
        }
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<BulletinBackgroundSyncWorker>(
                15, TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
                BACKGROUND_SYNC_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }.onFailure { err ->
            Log.w(TAG, "Gagal menjadualkan penyegerakan latar WorkManager: ${err.message}")
        }
    }

    fun triggerImmediateBackgroundSync(
        context: Context,
        delaySeconds: Long = 0L
    ) {
        val appContext = context.applicationContext
        if (!isMasterPushEnabled(appContext) || !hasNotificationPermission(appContext)) {
            return
        }
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val builder = OneTimeWorkRequestBuilder<BulletinBackgroundSyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            val workName = if (delaySeconds > 0L) {
                builder.setInitialDelay(delaySeconds, TimeUnit.SECONDS)
                POST_CLOSE_SYNC_WORK_NAME
            } else {
                builder.setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                IMMEDIATE_SYNC_WORK_NAME
            }
            WorkManager.getInstance(appContext).enqueueUniqueWork(
                workName,
                ExistingWorkPolicy.REPLACE,
                builder.build()
            )
        }.onFailure { err ->
            Log.w(TAG, "Gagal menjalankan penyegerakan segera WorkManager: ${err.message}")
        }
    }

    fun cancelBackgroundSync(context: Context) {
        runCatching {
            val wm = WorkManager.getInstance(context.applicationContext)
            wm.cancelUniqueWork(BACKGROUND_SYNC_WORK_NAME)
            wm.cancelUniqueWork(IMMEDIATE_SYNC_WORK_NAME)
            wm.cancelUniqueWork(POST_CLOSE_SYNC_WORK_NAME)
        }.onFailure { err ->
            Log.w(TAG, "Gagal membatalkan penyegerakan latar WorkManager: ${err.message}")
        }
    }

    fun savePreferences(
        context: Context,
        newsEnabled: Boolean,
        schedulesEnabled: Boolean,
        galleryEnabled: Boolean = isGalleryNotificationsEnabled(context),
        infoEnabled: Boolean = isInfoNotificationsEnabled(context),
        discussionsEnabled: Boolean = isDiscussionNotificationsEnabled(context),
        adminMembersEnabled: Boolean = isAdminMemberNotificationsEnabled(context),
        masterEnabled: Boolean = isMasterPushEnabled(context),
        optedOut: Boolean = hasUserOptedOut(context)
    ) {
        prefs(context).edit {
            putBoolean(KEY_MASTER_ENABLED, masterEnabled)
            putBoolean(KEY_USER_OPTED_OUT, optedOut)
            putBoolean(KEY_NEWS_ENABLED, newsEnabled)
            putBoolean(KEY_SCHEDULES_ENABLED, schedulesEnabled)
            putBoolean(KEY_GALLERY_ENABLED, galleryEnabled)
            putBoolean(KEY_INFO_ENABLED, infoEnabled)
            putBoolean(KEY_DISCUSSIONS_ENABLED, discussionsEnabled)
            putBoolean(KEY_ADMIN_MEMBERS_ENABLED, adminMembersEnabled)
        }
    }

    fun optOutPushNotifications(context: Context) {
        savePreferences(
            context = context,
            newsEnabled = false,
            schedulesEnabled = false,
            galleryEnabled = false,
            infoEnabled = false,
            discussionsEnabled = false,
            adminMembersEnabled = false,
            masterEnabled = false,
            optedOut = true
        )
        cancelBackgroundSync(context)
        syncTopicSubscriptions(
            context = context,
            newsEnabled = false,
            schedulesEnabled = false,
            galleryEnabled = false,
            infoEnabled = false,
            discussionsEnabled = false,
            adminMembersEnabled = false,
            isAdmin = false,
            masterEnabled = false,
            optedOut = true
        )
    }

    fun optInPushNotifications(
        context: Context,
        newsEnabled: Boolean = true,
        schedulesEnabled: Boolean = true,
        galleryEnabled: Boolean = true,
        infoEnabled: Boolean = true,
        discussionsEnabled: Boolean = true,
        adminMembersEnabled: Boolean = true,
        isAdmin: Boolean = false
    ) {
        val noneSelected = !anyPublicCategoryEnabled(
            newsEnabled = newsEnabled,
            schedulesEnabled = schedulesEnabled,
            galleryEnabled = galleryEnabled,
            infoEnabled = infoEnabled,
            discussionsEnabled = discussionsEnabled
        ) && (!isAdmin || !adminMembersEnabled)
        val resolvedNews = if (noneSelected) true else newsEnabled
        val resolvedSchedules = if (noneSelected) true else schedulesEnabled
        val resolvedGallery = if (noneSelected) true else galleryEnabled
        val resolvedInfo = if (noneSelected) true else infoEnabled
        val resolvedDiscussions = if (noneSelected) true else discussionsEnabled
        val resolvedAdminMembers = if (noneSelected) true else adminMembersEnabled
        ensureNotificationChannel(context)
        syncTopicSubscriptions(
            context = context,
            newsEnabled = resolvedNews,
            schedulesEnabled = resolvedSchedules,
            galleryEnabled = resolvedGallery,
            infoEnabled = resolvedInfo,
            discussionsEnabled = resolvedDiscussions,
            adminMembersEnabled = resolvedAdminMembers,
            isAdmin = isAdmin,
            masterEnabled = true,
            optedOut = false
        )
        scheduleBackgroundSync(context)
        triggerImmediateBackgroundSync(context, delaySeconds = 0L)
    }

    fun buildTokenDocId(token: String): String {
        val hexHash = token.hashCode().toUInt().toString(16)
        return "token_$hexHash"
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun shouldShowOptInPopup(context: Context): Boolean {
        if (hasUserOptedOut(context)) return false
        if (!isMasterPushEnabled(context)) return false
        return !hasNotificationPermission(context)
    }

    fun shouldOpenSystemSettingsForPermission(context: Context): Boolean {
        if (hasNotificationPermission(context)) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            // Below Android 13, notifications are only disabled if toggled off in OS settings
            return true
        }
        if (!wasPermissionRequestedBefore(context)) return false
        val activity = context.findActivity() ?: return false
        val canShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(
            activity,
            Manifest.permission.POST_NOTIFICATIONS
        )
        // If we already asked once and Android won't show rationale, user permanently denied or blocked in settings
        return !canShowRationale
    }

    fun openAppNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            runCatching {
                val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            }.onFailure { err ->
                Log.w(TAG, "Gagal membuka tetapan notifikasi peranti: ${err.message}")
            }
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    fun isAlertEnabledForType(context: Context, type: String): Boolean {
        if (!isMasterPushEnabled(context)) return false
        return when {
            type.equals(TYPE_MEMBER_REGISTERED, ignoreCase = true) -> isAdminMemberNotificationsEnabled(context)
            type.equals(TYPE_APP_UPDATE, ignoreCase = true) -> true
            type.equals(TYPE_SCHEDULE, ignoreCase = true) -> isScheduleNotificationsEnabled(context)
            type.equals(TYPE_GALLERY, ignoreCase = true) -> isGalleryNotificationsEnabled(context)
            type.equals(TYPE_INFO, ignoreCase = true) -> isInfoNotificationsEnabled(context)
            type.equals(TYPE_DISCUSSION, ignoreCase = true) -> isDiscussionNotificationsEnabled(context)
            else -> isNewsNotificationsEnabled(context)
        }
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val appContext = context.applicationContext
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            appContext.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = appContext.getString(R.string.notif_channel_desc)
            enableLights(true)
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun syncTopicSubscriptions(
        context: Context,
        newsEnabled: Boolean,
        schedulesEnabled: Boolean,
        galleryEnabled: Boolean = isGalleryNotificationsEnabled(context),
        infoEnabled: Boolean = isInfoNotificationsEnabled(context),
        discussionsEnabled: Boolean = isDiscussionNotificationsEnabled(context),
        adminMembersEnabled: Boolean = isAdminMemberNotificationsEnabled(context),
        isAdmin: Boolean = false,
        masterEnabled: Boolean = isMasterPushEnabled(context),
        optedOut: Boolean = hasUserOptedOut(context)
    ) {
        savePreferences(
            context = context,
            newsEnabled = newsEnabled,
            schedulesEnabled = schedulesEnabled,
            galleryEnabled = galleryEnabled,
            infoEnabled = infoEnabled,
            discussionsEnabled = discussionsEnabled,
            adminMembersEnabled = adminMembersEnabled,
            masterEnabled = masterEnabled,
            optedOut = optedOut
        )
        if (!optedOut) {
            setAdminCached(context, isAdmin)
        }
        if (masterEnabled && !optedOut) {
            scheduleBackgroundSync(context)
        } else {
            cancelBackgroundSync(context)
        }
        val effectiveNews = masterEnabled && newsEnabled
        val effectiveSchedules = masterEnabled && schedulesEnabled
        val effectiveGallery = masterEnabled && galleryEnabled
        val effectiveInfo = masterEnabled && infoEnabled
        val effectiveDiscussions = masterEnabled && discussionsEnabled
        val effectiveAdmin = masterEnabled && isAdmin && adminMembersEnabled

        try {
            val messaging = Firebase.messaging
            if (effectiveNews) {
                messaging.subscribeToTopic(TOPIC_NEWS)
                    .addOnFailureListener { Log.w(TAG, "Gagal melanggan topik $TOPIC_NEWS", it) }
            } else {
                messaging.unsubscribeFromTopic(TOPIC_NEWS)
                    .addOnFailureListener { Log.w(TAG, "Gagal berhenti melanggan $TOPIC_NEWS", it) }
            }

            if (effectiveSchedules) {
                messaging.subscribeToTopic(TOPIC_SCHEDULES)
                    .addOnFailureListener { Log.w(TAG, "Gagal melanggan topik $TOPIC_SCHEDULES", it) }
            } else {
                messaging.unsubscribeFromTopic(TOPIC_SCHEDULES)
                    .addOnFailureListener { Log.w(TAG, "Gagal berhenti melanggan $TOPIC_SCHEDULES", it) }
            }

            if (effectiveGallery) {
                messaging.subscribeToTopic(TOPIC_GALLERY)
                    .addOnFailureListener { Log.w(TAG, "Gagal melanggan topik $TOPIC_GALLERY", it) }
            } else {
                messaging.unsubscribeFromTopic(TOPIC_GALLERY)
                    .addOnFailureListener { Log.w(TAG, "Gagal berhenti melanggan $TOPIC_GALLERY", it) }
            }

            if (effectiveInfo) {
                messaging.subscribeToTopic(TOPIC_INFO)
                    .addOnFailureListener { Log.w(TAG, "Gagal melanggan topik $TOPIC_INFO", it) }
            } else {
                messaging.unsubscribeFromTopic(TOPIC_INFO)
                    .addOnFailureListener { Log.w(TAG, "Gagal berhenti melanggan $TOPIC_INFO", it) }
            }

            if (effectiveDiscussions) {
                messaging.subscribeToTopic(TOPIC_DISCUSSIONS)
                    .addOnFailureListener { Log.w(TAG, "Gagal melanggan topik $TOPIC_DISCUSSIONS", it) }
            } else {
                messaging.unsubscribeFromTopic(TOPIC_DISCUSSIONS)
                    .addOnFailureListener { Log.w(TAG, "Gagal berhenti melanggan $TOPIC_DISCUSSIONS", it) }
            }

            if (effectiveAdmin) {
                messaging.subscribeToTopic(TOPIC_ADMIN_MEMBERS)
                    .addOnFailureListener { Log.w(TAG, "Gagal melanggan topik $TOPIC_ADMIN_MEMBERS", it) }
            } else {
                messaging.unsubscribeFromTopic(TOPIC_ADMIN_MEMBERS)
                    .addOnFailureListener { Log.w(TAG, "Gagal berhenti melanggan $TOPIC_ADMIN_MEMBERS", it) }
            }
        } catch (e: Exception) {
            Log.w(TAG, "FCM topic sync skipped: ${e.message}")
        }
    }

    suspend fun fetchAndSyncFcmToken(
        context: Context,
        onTokenReady: suspend (token: String, newsEnabled: Boolean, schedulesEnabled: Boolean) -> Unit
    ): String? {
        val masterEnabled = isMasterPushEnabled(context)
        val newsEnabled = masterEnabled && isNewsNotificationsEnabled(context)
        val schedulesEnabled = masterEnabled && isScheduleNotificationsEnabled(context)
        return try {
            @Suppress("DEPRECATION")
            val token = Firebase.messaging.token.await()
            if (token.length in 10..512) {
                saveFcmTokenLocally(context, token)
                onTokenReady(token, newsEnabled, schedulesEnabled)
                token
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Gagal mengambil token FCM: ${e.message}")
            val cached = getSavedFcmToken(context)
            if (cached != null && cached.length in 10..512) {
                onTokenReady(cached, newsEnabled, schedulesEnabled)
            }
            cached
        }
    }

    fun showTestNotification(context: Context): Boolean {
        val appContext = context.applicationContext
        if (!hasNotificationPermission(appContext) || !isMasterPushEnabled(appContext)) return false
        showBulletinNotification(
            context = appContext,
            type = TYPE_NEWS,
            itemId = "",
            title = AppLanguageManager.tr(
                "Notifikasi SIB Toburon Aktif",
                "SIB Toburon Notifications Active"
            ),
            body = AppLanguageManager.tr(
                "Anda akan menerima makluman apabila berita, jadual, galeri, info, atau perbincangan baharu diterbitkan.",
                "You will receive alerts whenever new news, schedules, gallery photos, info entries, or discussions are published."
            ),
            forceBypassCategoryCheck = true
        )
        return true
    }

    fun notifyAppUpdateAvailable(context: Context, config: AppVersionConfig): Boolean {
        val appContext = context.applicationContext
        if (!config.isUpdateAvailable(BuildConfig.VERSION_CODE)) return false
        val lastNotifiedCode = prefs(appContext).getInt(KEY_NOTIFIED_VERSION_CODE, 0)
        if (config.latestVersionCode <= lastNotifiedCode) return false

        prefs(appContext).edit {
            putInt(KEY_NOTIFIED_VERSION_CODE, config.latestVersionCode)
        }

        if (!hasNotificationPermission(appContext) || !isMasterPushEnabled(appContext)) {
            return false
        }

        val title = AppLanguageManager.tr(
            "Kemas Kini SIB Toburon v${config.latestVersionName} Tersedia",
            "SIB Toburon Update v${config.latestVersionName} Available"
        )
        val body = config.releaseNotes.takeIf { it.isNotBlank() } ?: AppLanguageManager.tr(
            "Versi baharu v${config.latestVersionName} (Kod ${config.latestVersionCode}) kini tersedia. Ketik untuk muat turun & kemas kini.",
            "New version v${config.latestVersionName} (Build ${config.latestVersionCode}) is now available. Tap to download & update."
        )

        showBulletinNotification(
            context = appContext,
            type = TYPE_APP_UPDATE,
            itemId = config.latestVersionCode.toString(),
            title = title,
            body = body,
            forceBypassCategoryCheck = true
        )
        return true
    }

    fun showBulletinNotification(
        context: Context,
        type: String,
        itemId: String,
        title: String,
        body: String,
        forceBypassCategoryCheck: Boolean = false
    ) {
        val appContext = context.applicationContext
        ensureNotificationChannel(appContext)

        if (!isMasterPushEnabled(appContext)) return

        val normalizedType = when {
            type.equals(TYPE_MEMBER_REGISTERED, ignoreCase = true) -> TYPE_MEMBER_REGISTERED
            type.equals(TYPE_APP_UPDATE, ignoreCase = true) -> TYPE_APP_UPDATE
            type.equals(TYPE_SCHEDULE, ignoreCase = true) -> TYPE_SCHEDULE
            type.equals(TYPE_GALLERY, ignoreCase = true) -> TYPE_GALLERY
            type.equals(TYPE_INFO, ignoreCase = true) -> TYPE_INFO
            type.equals(TYPE_DISCUSSION, ignoreCase = true) -> TYPE_DISCUSSION
            else -> TYPE_NEWS
        }

        if (!forceBypassCategoryCheck) {
            if (normalizedType == TYPE_NEWS && !isNewsNotificationsEnabled(appContext)) return
            if (normalizedType == TYPE_SCHEDULE && !isScheduleNotificationsEnabled(appContext)) return
            if (normalizedType == TYPE_GALLERY && !isGalleryNotificationsEnabled(appContext)) return
            if (normalizedType == TYPE_INFO && !isInfoNotificationsEnabled(appContext)) return
            if (normalizedType == TYPE_DISCUSSION && !isDiscussionNotificationsEnabled(appContext)) return
            if (normalizedType == TYPE_MEMBER_REGISTERED && !isAdminMemberNotificationsEnabled(appContext)) return
        }
        if (!hasNotificationPermission(appContext)) return

        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAV_TYPE, normalizedType)
            if (itemId.isNotBlank()) {
                putExtra(EXTRA_NAV_ITEM_ID, itemId)
            }
        }

        val notificationId = ((normalizedType + ":" + itemId + ":" + title).hashCode() and 0x7FFFFFFF)
            .coerceAtLeast(1001)

        val pendingIntent = PendingIntent.getActivity(
            appContext,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val accentColor = ContextCompat.getColor(appContext, R.color.notification_accent)
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_bulletin)
            .setColor(accentColor)
            .setContentTitle(title.ifBlank { appContext.getString(R.string.app_name) })
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(appContext).notify(notificationId, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "Izin notifikasi belum diberikan saat menampilkan notifikasi", e)
        }
    }
}
