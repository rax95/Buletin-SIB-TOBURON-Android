package com.example.notifications

import android.util.Log
import com.example.R
import com.example.data.BulletinRepository
import com.example.ui.i18n.AppLanguageManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class BulletinMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val appContext = applicationContext
        BulletinNotificationManager.saveFcmTokenLocally(appContext, token)

        val masterEnabled = BulletinNotificationManager.isMasterPushEnabled(appContext)
        val newsEnabled = BulletinNotificationManager.isNewsNotificationsEnabled(appContext)
        val schedulesEnabled = BulletinNotificationManager.isScheduleNotificationsEnabled(appContext)
        val galleryEnabled = BulletinNotificationManager.isGalleryNotificationsEnabled(appContext)
        val infoEnabled = BulletinNotificationManager.isInfoNotificationsEnabled(appContext)
        val discussionsEnabled = BulletinNotificationManager.isDiscussionNotificationsEnabled(appContext)
        val isAdmin = BulletinNotificationManager.isAdminCached(appContext)
        BulletinNotificationManager.syncTopicSubscriptions(
            context = appContext,
            newsEnabled = newsEnabled,
            schedulesEnabled = schedulesEnabled,
            galleryEnabled = galleryEnabled,
            infoEnabled = infoEnabled,
            discussionsEnabled = discussionsEnabled,
            isAdmin = isAdmin,
            masterEnabled = masterEnabled
        )
        if (masterEnabled) {
            BulletinNotificationManager.scheduleBackgroundSync(appContext)
        }

        if (Firebase.auth.currentUser != null && token.length in 10..512) {
            serviceScope.launch {
                val repo = BulletinRepository(appContext)
                repo.saveFcmToken(
                    token = token,
                    newsEnabled = masterEnabled && newsEnabled,
                    schedulesEnabled = masterEnabled && schedulesEnabled
                ).onFailure { err ->
                    Log.w(TAG, "Gagal menyegerakkan token FCM baharu: ${err.message}")
                }
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        AppLanguageManager.init(applicationContext)
        val data = message.data
        val eventId = data["eventId"] ?: ""
        val type = data["eventType"]
            ?: data["type"]
            ?: BulletinNotificationManager.TYPE_NEWS
        val itemId = data["targetId"] ?: data["itemId"] ?: ""
        val isMemberRegistration = type.equals(BulletinNotificationManager.TYPE_MEMBER_REGISTERED, ignoreCase = true)

        if (eventId.isNotBlank() &&
            BulletinNotificationManager.isEventAlreadySeen(
                applicationContext,
                eventId,
                isMemberRegistration = isMemberRegistration
            )
        ) {
            return
        }

        if (isMemberRegistration) {
            if (Firebase.auth.currentUser == null || !BulletinNotificationManager.isAdminCached(applicationContext)) {
                return
            }
            if (itemId.isNotBlank()) {
                val stillExists = runBlocking {
                    withTimeoutOrNull(3500L) {
                        runCatching {
                            val dbId = applicationContext.getString(R.string.firestore_database_id)
                            FirebaseFirestore.getInstance(dbId)
                                .collection("church_members")
                                .document(itemId)
                                .get(Source.SERVER)
                                .await()
                                .exists()
                        }.getOrNull()
                    }
                }
                if (stillExists == false) {
                    if (eventId.isNotBlank()) {
                        BulletinNotificationManager.markEventSeen(
                            applicationContext,
                            eventId,
                            isMemberRegistration = true
                        )
                    }
                    return
                }
            }
        }

        if (eventId.isNotBlank()) {
            BulletinNotificationManager.markEventSeen(
                applicationContext,
                eventId,
                isMemberRegistration = isMemberRegistration
            )
        }
        val title = data["title"]
            ?: message.notification?.title
            ?: applicationContext.getString(R.string.app_name)
        val body = data["body"]
            ?: message.notification?.body
            ?: AppLanguageManager.tr(
                "Terdapat kemas kini terbaharu di SIB Toburon.",
                "There is a new update in SIB Toburon."
            )

        BulletinNotificationManager.showBulletinNotification(
            context = applicationContext,
            type = type,
            itemId = itemId,
            title = title,
            body = body
        )
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "BulletinFCMService"
    }
}
