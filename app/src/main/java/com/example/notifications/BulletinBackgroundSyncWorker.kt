package com.example.notifications

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.AppVersionConfig
import com.example.data.BulletinRepository
import com.example.data.NotificationEvent
import com.example.ui.i18n.AppLanguageManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.io.IOException

class BulletinBackgroundSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val appContext = applicationContext
        AppLanguageManager.init(appContext)
        BulletinNotificationManager.ensureNotificationChannel(appContext)

        if (!BulletinNotificationManager.isMasterPushEnabled(appContext) ||
            !BulletinNotificationManager.hasNotificationPermission(appContext)
        ) {
            return Result.success()
        }

        return try {
            val databaseId = appContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            val currentUser = Firebase.auth.currentUser
            BulletinNotificationManager.prepareSessionForUser(appContext, currentUser?.uid)

            val isAdmin = resolveAdminStatus(db, currentUser?.uid, currentUser?.email, currentUser?.isEmailVerified == true)
            BulletinNotificationManager.setAdminCached(appContext, isAdmin)

            val eventsSnapshot = try {
                if (isAdmin && currentUser != null) {
                    db.collection("notification_events")
                        .get(Source.SERVER)
                        .await()
                } else {
                    db.collection("notification_events")
                        .whereEqualTo("published", true)
                        .get(Source.SERVER)
                        .await()
                }
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && isAdmin) {
                    // Fallback to public published updates if admin privilege changed remotely
                    db.collection("notification_events")
                        .whereEqualTo("published", true)
                        .get(Source.SERVER)
                        .await()
                } else {
                    throw e
                }
            }

            val events = eventsSnapshot.toObjects(
                NotificationEvent::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedBy { it.createdAt?.toDate()?.time ?: 0L }

            val publicEvents = events.filter {
                !it.eventType.equals(BulletinNotificationManager.TYPE_MEMBER_REGISTERED, ignoreCase = true)
            }
            val memberEvents = events.filter {
                it.eventType.equals(BulletinNotificationManager.TYPE_MEMBER_REGISTERED, ignoreCase = true)
            }

            if (!BulletinNotificationManager.isBaselineInitialized(appContext)) {
                BulletinNotificationManager.seedBaselineIfNeeded(
                    context = appContext,
                    events = publicEvents.map { it.id to (it.createdAt?.toDate()?.time ?: 0L) }
                )
            } else {
                publicEvents.forEach { event ->
                    val createdAtMs = event.createdAt?.toDate()?.time ?: 0L
                    if (event.id.isBlank()) return@forEach
                    if (!BulletinNotificationManager.tryMarkEventAsNewAndSeen(
                            context = appContext,
                            eventId = event.id,
                            createdAtMs = createdAtMs,
                            isMemberRegistration = false
                        )
                    ) {
                        return@forEach
                    }
                    if (currentUser != null && event.authorId == currentUser.uid) {
                        return@forEach
                    }
                    if (BulletinNotificationManager.isAlertEnabledForType(appContext, event.eventType)) {
                        BulletinNotificationManager.showBulletinNotification(
                            context = appContext,
                            type = event.eventType,
                            itemId = event.targetId,
                            title = event.title,
                            body = event.body
                        )
                    }
                }
            }

            if (isAdmin && currentUser != null) {
                if (!BulletinNotificationManager.isAdminBaselineInitialized(appContext)) {
                    BulletinNotificationManager.seedAdminBaselineIfNeeded(
                        context = appContext,
                        memberEvents = memberEvents.map { it.id to (it.createdAt?.toDate()?.time ?: 0L) }
                    )
                } else {
                    for (event in memberEvents) {
                        val createdAtMs = event.createdAt?.toDate()?.time ?: 0L
                        if (event.id.isBlank()) continue
                        if (!BulletinNotificationManager.shouldCheckNewEvent(
                                context = appContext,
                                eventId = event.id,
                                createdAtMs = createdAtMs,
                                isMemberRegistration = true
                            )
                        ) {
                            continue
                        }
                        val memberExists = doesMemberExistOnServer(db, event.targetId)
                        when (memberExists) {
                            false -> {
                                BulletinNotificationManager.markEventSeen(
                                    appContext,
                                    event.id,
                                    isMemberRegistration = true
                                )
                                runCatching {
                                    db.collection("notification_events").document(event.id).delete().await()
                                }
                            }
                            true -> {
                                if (!BulletinNotificationManager.tryMarkEventAsNewAndSeen(
                                        context = appContext,
                                        eventId = event.id,
                                        createdAtMs = createdAtMs,
                                        isMemberRegistration = true
                                    )
                                ) {
                                    continue
                                }
                                if (BulletinNotificationManager.isAlertEnabledForType(
                                        appContext,
                                        BulletinNotificationManager.TYPE_MEMBER_REGISTERED
                                    )
                                ) {
                                    BulletinNotificationManager.showBulletinNotification(
                                        context = appContext,
                                        type = BulletinNotificationManager.TYPE_MEMBER_REGISTERED,
                                        itemId = event.targetId,
                                        title = event.title,
                                        body = event.body
                                    )
                                }
                            }
                            null -> Unit
                        }
                    }
                }
            }

            runCatching {
                val versionSnap = db.collection("app_config")
                    .document("version")
                    .get(Source.SERVER)
                    .await()
                val versionConfig = versionSnap.toObject(AppVersionConfig::class.java)
                if (versionConfig != null) {
                    BulletinNotificationManager.notifyAppUpdateAvailable(appContext, versionConfig)
                }
            }

            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            Log.w(TAG, "Penyegerakan notifikasi latar Firestore gagal (${e.code}): ${e.message}")
            if (isTransientFirestoreError(e) && runAttemptCount < 3) {
                Result.retry()
            } else {
                Result.success()
            }
        } catch (e: IOException) {
            Log.w(TAG, "Ralat rangkaian penyegerakan latar: ${e.message}")
            if (runAttemptCount < 3) Result.retry() else Result.success()
        } catch (e: Exception) {
            Log.w(TAG, "Ralat tidak dijangka penyegerakan notifikasi latar: ${e.message}")
            Result.success()
        }
    }

    private suspend fun doesMemberExistOnServer(
        db: FirebaseFirestore,
        memberId: String
    ): Boolean? {
        val cleanId = memberId.trim()
        if (cleanId.isEmpty()) return false
        return try {
            db.collection("church_members")
                .document(cleanId)
                .get(Source.SERVER)
                .await()
                .exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun resolveAdminStatus(
        db: FirebaseFirestore,
        uid: String?,
        email: String?,
        emailVerified: Boolean
    ): Boolean {
        if (uid.isNullOrBlank()) return false
        if (emailVerified && email?.equals(BulletinRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true) {
            return true
        }
        return try {
            db.collection("admins")
                .document(uid)
                .get(Source.SERVER)
                .await()
                .exists()
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                false
            } else {
                throw e
            }
        }
    }

    private fun isTransientFirestoreError(e: FirebaseFirestoreException): Boolean =
        when (e.code) {
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
            FirebaseFirestoreException.Code.ABORTED,
            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED -> true
            else -> false
        }

    companion object {
        private const val TAG = "BulletinBgSyncWorker"
    }
}
