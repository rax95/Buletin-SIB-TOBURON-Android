package com.example.data

import android.content.Context
import com.example.R
import com.example.notifications.BulletinNotificationManager
import com.example.ui.components.buildAutoNewsSummaryPreview
import com.example.ui.i18n.AppLanguageManager
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class BulletinRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException(
                AppLanguageManager.tr(
                    "Pengguna mesti log masuk dengan Google sebelum mengakses data.",
                    "You must sign in with Google before accessing this data."
                )
            )
        }
        return uid
    }

    private fun isBootstrappedAdminEmail(email: String?, emailVerified: Boolean): Boolean {
        return emailVerified && email?.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true
    }

    // --- REAL-TIME STREAMS (snapshots() with ESTIMATE) ---

    fun observeAdminAccess(uid: String?, email: String?, emailVerified: Boolean): Flow<Boolean> {
        if (uid.isNullOrBlank()) return flowOf(false)
        if (isBootstrappedAdminEmail(email, emailVerified)) return flowOf(true)
        val path = "admins/$uid"
        return db.collection("admins").document(uid)
            .snapshots()
            .map { it.exists() }
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                }
                emit(false)
            }
    }

    fun observeNews(uid: String?, isAdmin: Boolean, isBootstrappedAdmin: Boolean): Flow<List<NewsArticle>> = flow {
        val path = "news"
        val sourceFlow: Flow<List<NewsArticle>> = when {
            !uid.isNullOrBlank() && isAdmin && isBootstrappedAdmin -> {
                db.collection("news").snapshots().map { snapshot ->
                    snapshot.toObjects(NewsArticle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            !uid.isNullOrBlank() && isAdmin -> {
                val publishedFlow = db.collection("news").whereEqualTo("published", true).snapshots().map {
                    it.toObjects(NewsArticle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                val ownFlow = db.collection("news").whereEqualTo("authorId", uid).snapshots().map {
                    it.toObjects(NewsArticle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                combine(publishedFlow, ownFlow) { pub, own ->
                    (pub + own).associateBy { it.id }.values.toList()
                }
            }
            else -> {
                // Guest or standard Jemaat: strictly filtered to published == true
                db.collection("news").whereEqualTo("published", true).snapshots().map { snapshot ->
                    snapshot.toObjects(NewsArticle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
        }
        emitAll(
            sourceFlow
                .map { list ->
                    list.sortedWith(
                        compareByDescending<NewsArticle> { it.pinned }
                            .thenByDescending { it.createdAt ?: it.updatedAt ?: Timestamp(0, 0) }
                            .thenByDescending { it.updatedAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeSchedules(uid: String?, isAdmin: Boolean, isBootstrappedAdmin: Boolean): Flow<List<ChurchSchedule>> = flow {
        val path = "schedules"
        val sourceFlow: Flow<List<ChurchSchedule>> = when {
            !uid.isNullOrBlank() && isAdmin && isBootstrappedAdmin -> {
                db.collection("schedules").snapshots().map { snapshot ->
                    snapshot.toObjects(ChurchSchedule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            !uid.isNullOrBlank() && isAdmin -> {
                val publishedFlow = db.collection("schedules").whereEqualTo("published", true).snapshots().map {
                    it.toObjects(ChurchSchedule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                val ownFlow = db.collection("schedules").whereEqualTo("authorId", uid).snapshots().map {
                    it.toObjects(ChurchSchedule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                combine(publishedFlow, ownFlow) { pub, own ->
                    (pub + own).associateBy { it.id }.values.toList()
                }
            }
            else -> {
                db.collection("schedules").whereEqualTo("published", true).snapshots().map { snapshot ->
                    snapshot.toObjects(ChurchSchedule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
        }
        emitAll(
            sourceFlow
                .map { list ->
                    list.sortedWith(
                        compareByDescending<ChurchSchedule> { it.pinned }
                            .thenByDescending { it.createdAt ?: it.updatedAt ?: Timestamp(0, 0) }
                            .thenByDescending { it.updatedAt ?: Timestamp(0, 0) }
                            .thenBy { it.title.lowercase() }
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeGallery(uid: String?, isAdmin: Boolean, isBootstrappedAdmin: Boolean): Flow<List<GalleryPhoto>> = flow {
        val path = "gallery_photos"
        val sourceFlow: Flow<List<GalleryPhoto>> = when {
            !uid.isNullOrBlank() && isAdmin && isBootstrappedAdmin -> {
                db.collection("gallery_photos").snapshots().map { snapshot ->
                    snapshot.toObjects(GalleryPhoto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            !uid.isNullOrBlank() && isAdmin -> {
                val publishedFlow = db.collection("gallery_photos").whereEqualTo("published", true).snapshots().map {
                    it.toObjects(GalleryPhoto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                val ownFlow = db.collection("gallery_photos").whereEqualTo("authorId", uid).snapshots().map {
                    it.toObjects(GalleryPhoto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                combine(publishedFlow, ownFlow) { pub, own ->
                    (pub + own).associateBy { it.id }.values.toList()
                }
            }
            else -> {
                db.collection("gallery_photos").whereEqualTo("published", true).snapshots().map { snapshot ->
                    snapshot.toObjects(GalleryPhoto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
        }
        emitAll(
            sourceFlow
                .map { list ->
                    list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeUserBookmarks(uid: String?): Flow<List<UserBookmark>> = flow {
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/bookmarks"
        emitAll(
            db.collection("users").document(uid).collection("bookmarks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserBookmark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeLikedPhotoIds(uid: String?): Flow<Set<String>> = flow {
        if (uid.isNullOrBlank()) {
            emit(emptySet())
            return@flow
        }
        val path = "users/$uid/liked_photos"
        emitAll(
            db.collection("users").document(uid).collection("liked_photos")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.map { it.id }.toSet()
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeLikedDiscussionPostIds(uid: String?): Flow<Set<String>> = flow {
        if (uid.isNullOrBlank()) {
            emit(emptySet())
            return@flow
        }
        val path = "users/$uid/liked_discussions"
        emitAll(
            db.collection("users").document(uid).collection("liked_discussions")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.map { it.id }.toSet()
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeLikedDiscussionReplyKeys(uid: String?): Flow<Set<String>> = flow {
        if (uid.isNullOrBlank()) {
            emit(emptySet())
            return@flow
        }
        val path = "users/$uid/liked_discussion_replies"
        emitAll(
            db.collection("users").document(uid).collection("liked_discussion_replies")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.map { it.id }.toSet()
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeUserProfile(uid: String?): Flow<UserProfile?> = flow {
        if (uid.isNullOrBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeAdminMembers(uid: String?, isBootstrappedAdmin: Boolean): Flow<List<AdminMember>> = flow {
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "admins"
        val query = if (isBootstrappedAdmin) {
            db.collection("admins")
        } else {
            db.collection("admins").whereEqualTo("addedBy", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AdminMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeRegisteredUsers(uid: String?): Flow<List<UserProfile>> = flow {
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<UserProfile> {
                                (it.lastLoginAt ?: it.updatedAt ?: it.createdAt ?: Timestamp(0, 0)).seconds
                            }.thenBy { it.displayName.lowercase() }
                        )
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    data class NotificationEventsSnapshot(
        val events: List<NotificationEvent>,
        val isFromCache: Boolean
    )

    fun observeNotificationEvents(uid: String?, isAdmin: Boolean = false): Flow<List<NotificationEvent>> =
        observeNotificationEventsWithMetadata(uid, isAdmin).map { it.events }

    fun observeNotificationEventsWithMetadata(
        uid: String?,
        isAdmin: Boolean = false
    ): Flow<NotificationEventsSnapshot> = flow {
        val path = "notification_events"
        val query = if (isAdmin && !uid.isNullOrBlank()) {
            db.collection("notification_events")
        } else {
            db.collection("notification_events").whereEqualTo("published", true)
        }
        emitAll(
            query
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    val list = snapshot.toObjects(
                        NotificationEvent::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    NotificationEventsSnapshot(
                        events = list,
                        isFromCache = snapshot.metadata.isFromCache
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun doesChurchMemberExist(memberId: String): Boolean? {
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

    suspend fun deleteNotificationEventQuietly(eventId: String) {
        val cleanId = eventId.trim()
        if (cleanId.isEmpty()) return
        runCatching {
            db.collection("notification_events").document(cleanId).delete().await()
        }
    }

    suspend fun saveFcmToken(
        token: String,
        newsEnabled: Boolean,
        schedulesEnabled: Boolean
    ): Result<Unit> {
        var docPath = "users/fcm_tokens"
        return try {
            val uid = requireUserId()
            val cleanToken = token.trim()
            require(cleanToken.length in 10..512) {
                AppLanguageManager.tr("Token FCM tidak sah.", "Invalid FCM token.")
            }
            val tokenDocId = BulletinNotificationManager.buildTokenDocId(cleanToken)
            val docRef = db.collection("users")
                .document(uid)
                .collection("fcm_tokens")
                .document(tokenDocId)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "token" to cleanToken,
                    "newsEnabled" to newsEnabled,
                    "schedulesEnabled" to schedulesEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun buildNotificationEventPayload(
        title: String,
        body: String,
        eventType: String,
        targetId: String,
        topic: String,
        authorId: String,
        replyId: String? = null
    ): Map<String, Any> {
        val safeTitle = title.trim().take(160).let { if (it.length < 2) "SIB Toburon" else it }
        val safeBody = body.trim().take(320).let {
            if (it.length < 2) AppLanguageManager.tr("Kemas kini terbaharu tersedia.", "A new update is available.") else it
        }
        return buildMap {
            put("title", safeTitle)
            put("body", safeBody)
            put("eventType", eventType)
            put("targetId", targetId)
            put("topic", topic)
            put("published", true)
            put("authorId", authorId)
            replyId?.trim()?.takeIf { it.isNotEmpty() }?.let { put("replyId", it) }
            put("createdAt", FieldValue.serverTimestamp())
        }
    }

    // --- NEWS MUTATIONS (ADMIN) ---

    suspend fun createNews(
        title: String,
        summary: String,
        content: String,
        categoryCode: String,
        authorName: String,
        coverPreset: CoverPreset,
        imageUrl: String?,
        imageBase64: String?,
        pinned: Boolean,
        published: Boolean
    ): Result<Unit> {
        var docPath = "news"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanContent = content.trim()
            val cleanSummary = summary.trim().ifEmpty {
                buildAutoNewsSummaryPreview(cleanContent, fallbackTitle = cleanTitle)
            }
            val cleanCategory = categoryCode.trim()
            val cleanAuthor = authorName.trim().ifBlank { "Admin SIB Toburon" }.take(80)
            val cleanUrl = imageUrl?.trim()?.takeIf { it.isNotBlank() }
            val cleanBase64 = imageBase64?.takeIf { it.isNotBlank() }

            require(cleanCategory.matches(Regex("^[a-zA-Z0-9_\\-]{1,40}$"))) {
                AppLanguageManager.tr("Kategori berita tidak sah.", "Invalid news category.")
            }
            require(cleanTitle.isNotEmpty()) {
                AppLanguageManager.tr("Tajuk berita wajib diisi.", "News title is required.")
            }
            require(cleanContent.isNotEmpty()) {
                AppLanguageManager.tr("Kandungan berita wajib diisi.", "News content is required.")
            }
            if (cleanUrl != null) require(cleanUrl.length <= 1000) {
                AppLanguageManager.tr("URL gambar terlalu panjang.", "Image URL is too long.")
            }
            if (cleanBase64 != null) require(cleanBase64.length <= 260_000) {
                AppLanguageManager.tr("Saiz gambar terlalu besar.", "Image size is too large.")
            }

            val docRef = db.collection("news").document()
            docPath = docRef.path
            val payload = mapOf<String, Any?>(
                "title" to cleanTitle,
                "summary" to cleanSummary,
                "content" to cleanContent,
                "category" to cleanCategory,
                "authorId" to uid,
                "authorName" to cleanAuthor,
                "coverPreset" to coverPreset.code,
                "imageUrl" to cleanUrl,
                "imageBase64" to cleanBase64,
                "pinned" to pinned,
                "published" to published,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            if (published) {
                val batch = db.batch()
                val notifRef = db.collection("notification_events").document()
                batch.set(docRef, payload)
                batch.set(
                    notifRef,
                    buildNotificationEventPayload(
                        title = AppLanguageManager.tr("Berita Baharu: $cleanTitle", "Latest News: $cleanTitle"),
                        body = cleanSummary,
                        eventType = BulletinNotificationManager.TYPE_NEWS,
                        targetId = docRef.id,
                        topic = BulletinNotificationManager.TOPIC_NEWS,
                        authorId = uid
                    )
                )
                batch.commit().await()
            } else {
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateNews(
        newsId: String,
        title: String,
        summary: String,
        content: String,
        categoryCode: String,
        authorName: String,
        coverPreset: CoverPreset,
        imageUrl: String?,
        imageBase64: String?,
        pinned: Boolean,
        published: Boolean,
        notifyOnPublish: Boolean = false,
        isUpdateAlert: Boolean = false
    ): Result<Unit> {
        val docPath = "news/$newsId"
        return try {
            val uid = requireUserId()
            require(newsId.isNotBlank()) { AppLanguageManager.tr("ID berita tidak sah.", "Invalid news ID.") }
            val cleanTitle = title.trim()
            val cleanContent = content.trim()
            val cleanSummary = summary.trim().ifEmpty {
                buildAutoNewsSummaryPreview(cleanContent, fallbackTitle = cleanTitle)
            }
            val cleanCategory = categoryCode.trim()
            val cleanAuthor = authorName.trim().ifBlank { "Admin SIB Toburon" }.take(80)
            val cleanUrl = imageUrl?.trim()?.takeIf { it.isNotBlank() }
            val cleanBase64 = imageBase64?.takeIf { it.isNotBlank() }

            require(cleanCategory.matches(Regex("^[a-zA-Z0-9_\\-]{1,40}$"))) {
                AppLanguageManager.tr("Kategori berita tidak sah.", "Invalid news category.")
            }
            require(cleanTitle.isNotEmpty()) {
                AppLanguageManager.tr("Tajuk berita wajib diisi.", "News title is required.")
            }
            require(cleanContent.isNotEmpty()) {
                AppLanguageManager.tr("Kandungan berita wajib diisi.", "News content is required.")
            }
            if (cleanUrl != null) require(cleanUrl.length <= 1000) {
                AppLanguageManager.tr("URL gambar terlalu panjang.", "Image URL is too long.")
            }
            if (cleanBase64 != null) require(cleanBase64.length <= 260_000) {
                AppLanguageManager.tr("Saiz gambar terlalu besar.", "Image size is too large.")
            }

            val updates = mapOf<String, Any?>(
                "title" to cleanTitle,
                "summary" to cleanSummary,
                "content" to cleanContent,
                "category" to cleanCategory,
                "authorName" to cleanAuthor,
                "coverPreset" to coverPreset.code,
                "imageUrl" to cleanUrl,
                "imageBase64" to cleanBase64,
                "pinned" to pinned,
                "published" to published,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val docRef = db.collection("news").document(newsId)
            if (published && notifyOnPublish) {
                val batch = db.batch()
                val notifRef = db.collection("notification_events").document()
                val notifTitle = if (isUpdateAlert) {
                    AppLanguageManager.tr("Kemas Kini Berita: $cleanTitle", "News Update: $cleanTitle")
                } else {
                    AppLanguageManager.tr("Berita Baharu: $cleanTitle", "Latest News: $cleanTitle")
                }
                batch.update(docRef, updates)
                batch.set(
                    notifRef,
                    buildNotificationEventPayload(
                        title = notifTitle,
                        body = cleanSummary,
                        eventType = BulletinNotificationManager.TYPE_NEWS,
                        targetId = newsId,
                        topic = BulletinNotificationManager.TOPIC_NEWS,
                        authorId = uid
                    )
                )
                batch.commit().await()
            } else {
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNews(newsId: String): Result<Unit> {
        val docPath = "news/$newsId"
        return try {
            requireUserId()
            val cleanId = newsId.trim()
            require(cleanId.isNotBlank()) { AppLanguageManager.tr("ID berita tidak sah.", "Invalid news ID.") }
            val newsRef = db.collection("news").document(cleanId)
            val commentRefs = runCatching {
                newsRef.collection("comments").get().await().documents.map { it.reference }
            }.getOrDefault(emptyList())
            val firstBatch = db.batch()
            firstBatch.delete(newsRef)
            commentRefs.take(450).forEach { firstBatch.delete(it) }
            firstBatch.commit().await()
            if (commentRefs.size > 450) {
                deleteDocRefsInBatches(commentRefs.drop(450))
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setNewsPinned(
        newsId: String,
        pinned: Boolean
    ): Result<Unit> {
        val docPath = "news/$newsId"
        return try {
            requireUserId()
            require(newsId.isNotBlank()) { AppLanguageManager.tr("ID berita tidak sah.", "Invalid news ID.") }
            db.collection("news").document(newsId).update(
                mapOf(
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeNewsComments(newsId: String, uid: String?): Flow<List<NewsComment>> = flow {
        if (newsId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "news/$newsId/comments"
        emitAll(
            db.collection("news")
                .document(newsId)
                .collection("comments")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        NewsComment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun addNewsComment(
        newsId: String,
        authorName: String,
        text: String,
        parentCommentId: String? = null,
        replyToAuthorName: String? = null
    ): Result<Unit> {
        var docPath = "news/$newsId/comments"
        return try {
            val uid = requireUserId()
            require(newsId.isNotBlank()) {
                AppLanguageManager.tr("ID berita tidak sah.", "Invalid news ID.")
            }
            val cleanText = text.trim()
            val cleanAuthor = authorName.trim().ifBlank { "Jemaat SIB Toburon" }.take(80)
            val cleanParentId = parentCommentId?.trim()?.takeIf { it.isNotBlank() }
            val cleanReplyTo = replyToAuthorName?.trim()?.takeIf { it.isNotBlank() }?.take(80)

            require(cleanText.length in 1..500) {
                AppLanguageManager.tr(
                    "Komen mestilah antara 1 hingga 500 aksara.",
                    "Comment must be between 1 and 500 characters."
                )
            }

            val docRef = db.collection("news")
                .document(newsId)
                .collection("comments")
                .document()
            docPath = docRef.path

            val payload = mapOf<String, Any?>(
                "newsId" to newsId,
                "authorId" to uid,
                "authorName" to cleanAuthor,
                "text" to cleanText,
                "parentCommentId" to cleanParentId,
                "replyToAuthorName" to cleanReplyTo,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNewsComment(newsId: String, commentId: String): Result<Unit> {
        val docPath = "news/$newsId/comments/$commentId"
        return try {
            requireUserId()
            require(newsId.isNotBlank() && commentId.isNotBlank()) {
                AppLanguageManager.tr("ID komen tidak sah.", "Invalid comment ID.")
            }
            db.collection("news")
                .document(newsId)
                .collection("comments")
                .document(commentId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- SCHEDULE MUTATIONS (ADMIN) ---

    suspend fun createSchedule(
        title: String,
        description: String,
        categoryCode: String,
        dateLabel: String,
        timeLabel: String,
        location: String,
        speaker: String,
        sortOrder: Long,
        recurring: Boolean,
        published: Boolean,
        pinned: Boolean = false
    ): Result<Unit> {
        var docPath = "schedules"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            val cleanCategory = categoryCode.trim()
            val cleanDate = dateLabel.trim()
            val cleanTime = timeLabel.trim()
            val cleanLocation = location.trim()
            val cleanSpeaker = speaker.trim()

            require(cleanCategory.matches(Regex("^[a-zA-Z0-9_\\-]{1,40}$"))) {
                AppLanguageManager.tr("Kategori jadual tidak sah.", "Invalid schedule category.")
            }
            require(cleanTitle.length in 3..140) {
                AppLanguageManager.tr("Nama kegiatan mestilah 3-140 aksara.", "Activity name must be 3-140 characters.")
            }
            require(cleanDesc.length in 1..4000) {
                AppLanguageManager.tr("Keterangan kegiatan wajib diisi (maks 4000 aksara).", "Activity description is required (max 4000 characters).")
            }
            require(cleanDate.length in 3..60) {
                AppLanguageManager.tr("Tarikh / hari wajib diisi (3-60 aksara).", "Date / day is required (3-60 characters).")
            }
            require(cleanTime.length in 3..40) {
                AppLanguageManager.tr("Masa kegiatan wajib diisi (3-40 aksara).", "Activity time is required (3-40 characters).")
            }
            require(cleanLocation.length in 2..120) {
                AppLanguageManager.tr("Lokasi kegiatan wajib diisi (2-120 aksara).", "Activity location is required (2-120 characters).")
            }
            require(cleanSpeaker.length <= 100) {
                AppLanguageManager.tr("Nama pengkhotbah/penyelaras maks 100 aksara.", "Speaker/coordinator name max 100 characters.")
            }
            require(sortOrder in 0L..9_999_999_999_999L) {
                AppLanguageManager.tr("Susunan jadual tidak sah.", "Invalid schedule sort order.")
            }

            val docRef = db.collection("schedules").document()
            docPath = docRef.path
            val payload = mapOf(
                "title" to cleanTitle,
                "description" to cleanDesc,
                "category" to cleanCategory,
                "dateLabel" to cleanDate,
                "timeLabel" to cleanTime,
                "location" to cleanLocation,
                "speaker" to cleanSpeaker,
                "sortOrder" to sortOrder,
                "recurring" to recurring,
                "published" to published,
                "pinned" to pinned,
                "authorId" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (published) {
                val batch = db.batch()
                val notifRef = db.collection("notification_events").document()
                batch.set(docRef, payload)
                batch.set(
                    notifRef,
                    buildNotificationEventPayload(
                        title = AppLanguageManager.tr("Jadual Baharu: $cleanTitle", "New Schedule: $cleanTitle"),
                        body = "$cleanDate • $cleanTime — $cleanLocation",
                        eventType = BulletinNotificationManager.TYPE_SCHEDULE,
                        targetId = docRef.id,
                        topic = BulletinNotificationManager.TOPIC_SCHEDULES,
                        authorId = uid
                    )
                )
                batch.commit().await()
            } else {
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSchedule(
        scheduleId: String,
        title: String,
        description: String,
        categoryCode: String,
        dateLabel: String,
        timeLabel: String,
        location: String,
        speaker: String,
        sortOrder: Long,
        recurring: Boolean,
        published: Boolean,
        pinned: Boolean = false,
        notifyOnPublish: Boolean = false,
        isUpdateAlert: Boolean = false
    ): Result<Unit> {
        val docPath = "schedules/$scheduleId"
        return try {
            val uid = requireUserId()
            require(scheduleId.isNotBlank()) { AppLanguageManager.tr("ID jadual tidak sah.", "Invalid schedule ID.") }
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            val cleanCategory = categoryCode.trim()
            val cleanDate = dateLabel.trim()
            val cleanTime = timeLabel.trim()
            val cleanLocation = location.trim()
            val cleanSpeaker = speaker.trim()

            require(cleanCategory.matches(Regex("^[a-zA-Z0-9_\\-]{1,40}$"))) {
                AppLanguageManager.tr("Kategori jadual tidak sah.", "Invalid schedule category.")
            }
            require(cleanTitle.length in 3..140) {
                AppLanguageManager.tr("Nama kegiatan mestilah 3-140 aksara.", "Activity name must be 3-140 characters.")
            }
            require(cleanDesc.length in 1..4000) {
                AppLanguageManager.tr("Keterangan kegiatan wajib diisi (maks 4000 aksara).", "Activity description is required (max 4000 characters).")
            }
            require(cleanDate.length in 3..60) {
                AppLanguageManager.tr("Tarikh / hari wajib diisi.", "Date / day is required.")
            }
            require(cleanTime.length in 3..40) {
                AppLanguageManager.tr("Masa kegiatan wajib diisi.", "Activity time is required.")
            }
            require(cleanLocation.length in 2..120) {
                AppLanguageManager.tr("Lokasi kegiatan wajib diisi.", "Activity location is required.")
            }
            require(cleanSpeaker.length <= 100) {
                AppLanguageManager.tr("Nama pengkhotbah maks 100 aksara.", "Speaker name max 100 characters.")
            }
            require(sortOrder in 0L..9_999_999_999_999L) {
                AppLanguageManager.tr("Susunan jadual tidak sah.", "Invalid schedule sort order.")
            }

            val updates = mapOf(
                "title" to cleanTitle,
                "description" to cleanDesc,
                "category" to cleanCategory,
                "dateLabel" to cleanDate,
                "timeLabel" to cleanTime,
                "location" to cleanLocation,
                "speaker" to cleanSpeaker,
                "sortOrder" to sortOrder,
                "recurring" to recurring,
                "published" to published,
                "pinned" to pinned,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val docRef = db.collection("schedules").document(scheduleId)
            if (published && notifyOnPublish) {
                val batch = db.batch()
                val notifRef = db.collection("notification_events").document()
                val notifTitle = if (isUpdateAlert) {
                    AppLanguageManager.tr("Kemas Kini Jadual: $cleanTitle", "Schedule Update: $cleanTitle")
                } else {
                    AppLanguageManager.tr("Jadual Baharu: $cleanTitle", "New Schedule: $cleanTitle")
                }
                batch.update(docRef, updates)
                batch.set(
                    notifRef,
                    buildNotificationEventPayload(
                        title = notifTitle,
                        body = "$cleanDate • $cleanTime — $cleanLocation",
                        eventType = BulletinNotificationManager.TYPE_SCHEDULE,
                        targetId = scheduleId,
                        topic = BulletinNotificationManager.TOPIC_SCHEDULES,
                        authorId = uid
                    )
                )
                batch.commit().await()
            } else {
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSchedule(scheduleId: String): Result<Unit> {
        val docPath = "schedules/$scheduleId"
        return try {
            requireUserId()
            require(scheduleId.isNotBlank()) { AppLanguageManager.tr("ID jadual tidak sah.", "Invalid schedule ID.") }
            db.collection("schedules").document(scheduleId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setSchedulePinned(
        scheduleId: String,
        pinned: Boolean
    ): Result<Unit> {
        val docPath = "schedules/$scheduleId"
        return try {
            requireUserId()
            require(scheduleId.isNotBlank()) { AppLanguageManager.tr("ID jadual tidak sah.", "Invalid schedule ID.") }
            db.collection("schedules").document(scheduleId).update(
                mapOf(
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setScheduleFeaturedInNews(
        scheduleId: String,
        featured: Boolean
    ): Result<Unit> {
        val docPath = "schedules/$scheduleId"
        return try {
            requireUserId()
            require(scheduleId.isNotBlank()) { AppLanguageManager.tr("ID jadual tidak sah.", "Invalid schedule ID.") }
            db.collection("schedules").document(scheduleId).update(
                mapOf(
                    "featuredInNews" to featured,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- GALLERY MUTATIONS (ADMIN + ATOMIC JEMAAT LIKES) ---

    suspend fun createGalleryPhoto(
        title: String,
        caption: String,
        categoryCode: String,
        eventDate: String,
        coverPreset: CoverPreset,
        imageUrl: String?,
        imageBase64: String?,
        extraImagesBase64: List<String> = emptyList(),
        photographerName: String,
        published: Boolean
    ): Result<Unit> {
        var docPath = "gallery_photos"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanCaption = caption.trim()
            val cleanCategory = categoryCode.trim()
            val cleanDate = eventDate.trim()
            val cleanPhotoBy = photographerName.trim().ifBlank {
                AppLanguageManager.tr("Pasukan Multimedia SIB Toburon", "SIB Toburon Media Team")
            }.take(80)
            val cleanUrl = imageUrl?.trim()?.takeIf { it.isNotBlank() }
            val cleanBase64 = imageBase64?.takeIf { it.isNotBlank() }
            val cleanExtras = extraImagesBase64.map { it.trim() }.filter { it.isNotBlank() }

            require(cleanTitle.length in 2..120) {
                AppLanguageManager.tr("Tajuk foto mestilah 2-120 aksara.", "Photo title must be 2-120 characters.")
            }
            require(cleanCaption.length <= 600) {
                AppLanguageManager.tr("Keterangan foto maksimum 600 aksara.", "Photo caption maximum 600 characters.")
            }
            require(cleanCategory.matches(Regex("^[a-zA-Z0-9_\\-]{1,40}$"))) {
                AppLanguageManager.tr("Kod kategori galeri tidak sah.", "Invalid gallery category code.")
            }
            require(cleanDate.length in 2..50) {
                AppLanguageManager.tr("Tarikh acara wajib diisi (2-50 aksara).", "Event date is required (2-50 characters).")
            }
            if (cleanUrl != null) require(cleanUrl.length <= 1000) {
                AppLanguageManager.tr("URL gambar terlalu panjang.", "Image URL is too long.")
            }
            if (cleanBase64 != null) require(cleanBase64.length <= 260_000) {
                AppLanguageManager.tr("Saiz gambar terlalu besar.", "Image size is too large.")
            }
            require(cleanExtras.size <= 7) {
                AppLanguageManager.tr(
                    "Maksimum 8 gambar dibenarkan dalam satu muat naik.",
                    "A maximum of 8 photos is allowed per upload."
                )
            }
            require(cleanExtras.all { it.length <= 260_000 }) {
                AppLanguageManager.tr("Salah satu gambar melebihi had saiz.", "One of the selected images exceeds the size limit.")
            }
            val totalB64Size = (cleanBase64?.length ?: 0) + cleanExtras.sumOf { it.length }
            require(totalB64Size <= 840_000) {
                AppLanguageManager.tr(
                    "Jumlah saiz semua gambar terlalu besar. Sila kurangkan bilangan gambar.",
                    "Combined size of all selected photos is too large. Please remove a few photos."
                )
            }

            val docRef = db.collection("gallery_photos").document()
            docPath = docRef.path
            val payload = mapOf<String, Any?>(
                "title" to cleanTitle,
                "caption" to cleanCaption,
                "category" to cleanCategory,
                "eventDate" to cleanDate,
                "coverPreset" to coverPreset.code,
                "imageUrl" to cleanUrl,
                "imageBase64" to cleanBase64,
                "extraImagesBase64" to cleanExtras.takeIf { it.isNotEmpty() },
                "likesCount" to 0L,
                "published" to published,
                "authorId" to uid,
                "photographerName" to cleanPhotoBy,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            if (published) {
                val batch = db.batch()
                val notifRef = db.collection("notification_events").document()
                batch.set(docRef, payload)
                batch.set(
                    notifRef,
                    buildNotificationEventPayload(
                        title = AppLanguageManager.tr("Foto Galeri Baharu: $cleanTitle", "New Gallery Album: $cleanTitle"),
                        body = cleanCaption.ifBlank { "$cleanDate • $cleanPhotoBy" },
                        eventType = BulletinNotificationManager.TYPE_GALLERY,
                        targetId = docRef.id,
                        topic = BulletinNotificationManager.TOPIC_GALLERY,
                        authorId = uid
                    )
                )
                batch.commit().await()
            } else {
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateGalleryPhoto(
        photoId: String,
        title: String,
        caption: String,
        categoryCode: String,
        eventDate: String,
        coverPreset: CoverPreset,
        imageUrl: String?,
        imageBase64: String?,
        extraImagesBase64: List<String> = emptyList(),
        photographerName: String,
        published: Boolean,
        notifyOnPublish: Boolean = false,
        isUpdateAlert: Boolean = false
    ): Result<Unit> {
        val docPath = "gallery_photos/$photoId"
        return try {
            val uid = requireUserId()
            require(photoId.isNotBlank()) { AppLanguageManager.tr("ID foto tidak sah.", "Invalid photo ID.") }
            val cleanTitle = title.trim()
            val cleanCaption = caption.trim()
            val cleanCategory = categoryCode.trim()
            val cleanDate = eventDate.trim()
            val cleanPhotoBy = photographerName.trim().ifBlank {
                AppLanguageManager.tr("Pasukan Multimedia SIB Toburon", "SIB Toburon Media Team")
            }.take(80)
            val cleanUrl = imageUrl?.trim()?.takeIf { it.isNotBlank() }
            val cleanBase64 = imageBase64?.takeIf { it.isNotBlank() }
            val cleanExtras = extraImagesBase64.map { it.trim() }.filter { it.isNotBlank() }

            require(cleanTitle.length in 2..120) {
                AppLanguageManager.tr("Tajuk foto mestilah 2-120 aksara.", "Photo title must be 2-120 characters.")
            }
            require(cleanCaption.length <= 600) {
                AppLanguageManager.tr("Keterangan foto maksimum 600 aksara.", "Photo caption maximum 600 characters.")
            }
            require(cleanCategory.matches(Regex("^[a-zA-Z0-9_\\-]{1,40}$"))) {
                AppLanguageManager.tr("Kod kategori galeri tidak sah.", "Invalid gallery category code.")
            }
            require(cleanDate.length in 2..50) {
                AppLanguageManager.tr("Tarikh acara wajib diisi.", "Event date is required.")
            }
            if (cleanUrl != null) require(cleanUrl.length <= 1000) {
                AppLanguageManager.tr("URL gambar terlalu panjang.", "Image URL is too long.")
            }
            if (cleanBase64 != null) require(cleanBase64.length <= 260_000) {
                AppLanguageManager.tr("Saiz gambar terlalu besar.", "Image size is too large.")
            }
            require(cleanExtras.size <= 7) {
                AppLanguageManager.tr(
                    "Maksimum 8 gambar dibenarkan dalam satu muat naik.",
                    "A maximum of 8 photos is allowed per upload."
                )
            }
            require(cleanExtras.all { it.length <= 260_000 }) {
                AppLanguageManager.tr("Salah satu gambar melebihi had saiz.", "One of the selected images exceeds the size limit.")
            }
            val totalB64Size = (cleanBase64?.length ?: 0) + cleanExtras.sumOf { it.length }
            require(totalB64Size <= 840_000) {
                AppLanguageManager.tr(
                    "Jumlah saiz semua gambar terlalu besar. Sila kurangkan bilangan gambar.",
                    "Combined size of all selected photos is too large. Please remove a few photos."
                )
            }

            val updates = mapOf<String, Any?>(
                "title" to cleanTitle,
                "caption" to cleanCaption,
                "category" to cleanCategory,
                "eventDate" to cleanDate,
                "coverPreset" to coverPreset.code,
                "imageUrl" to cleanUrl,
                "imageBase64" to cleanBase64,
                "extraImagesBase64" to cleanExtras,
                "photographerName" to cleanPhotoBy,
                "published" to published,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val docRef = db.collection("gallery_photos").document(photoId)
            if (published && notifyOnPublish) {
                val batch = db.batch()
                val notifRef = db.collection("notification_events").document()
                val notifTitle = if (isUpdateAlert) {
                    AppLanguageManager.tr("Kemas Kini Galeri: $cleanTitle", "Gallery Update: $cleanTitle")
                } else {
                    AppLanguageManager.tr("Foto Galeri Baharu: $cleanTitle", "New Gallery Album: $cleanTitle")
                }
                batch.update(docRef, updates)
                batch.set(
                    notifRef,
                    buildNotificationEventPayload(
                        title = notifTitle,
                        body = cleanCaption.ifBlank { "$cleanDate • $cleanPhotoBy" },
                        eventType = BulletinNotificationManager.TYPE_GALLERY,
                        targetId = photoId,
                        topic = BulletinNotificationManager.TOPIC_GALLERY,
                        authorId = uid
                    )
                )
                batch.commit().await()
            } else {
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteGalleryPhoto(photoId: String): Result<Unit> {
        val docPath = "gallery_photos/$photoId"
        return try {
            requireUserId()
            val cleanId = photoId.trim()
            require(cleanId.isNotBlank()) { AppLanguageManager.tr("ID foto tidak sah.", "Invalid photo ID.") }
            val photoRef = db.collection("gallery_photos").document(cleanId)
            val commentRefs = runCatching {
                photoRef.collection("comments").get().await().documents.map { it.reference }
            }.getOrDefault(emptyList())
            val firstBatch = db.batch()
            firstBatch.delete(photoRef)
            commentRefs.take(450).forEach { firstBatch.delete(it) }
            firstBatch.commit().await()
            if (commentRefs.size > 450) {
                deleteDocRefsInBatches(commentRefs.drop(450))
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun togglePhotoLike(photoId: String, currentlyLiked: Boolean): Result<Unit> {
        val docPath = "gallery_photos/$photoId"
        return try {
            val uid = requireUserId()
            require(photoId.isNotBlank()) { AppLanguageManager.tr("ID foto tidak sah.", "Invalid photo ID.") }
            val photoRef = db.collection("gallery_photos").document(photoId)
            val likeRef = db.collection("users").document(uid).collection("liked_photos").document(photoId)
            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                batch.update(
                    photoRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "photoId" to photoId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    photoRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeGalleryComments(photoId: String, uid: String?): Flow<List<GalleryComment>> = flow {
        if (photoId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "gallery_photos/$photoId/comments"
        emitAll(
            db.collection("gallery_photos")
                .document(photoId)
                .collection("comments")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GalleryComment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun addGalleryComment(
        photoId: String,
        authorName: String,
        text: String,
        parentCommentId: String? = null,
        replyToAuthorName: String? = null
    ): Result<Unit> {
        var docPath = "gallery_photos/$photoId/comments"
        return try {
            val uid = requireUserId()
            require(photoId.isNotBlank()) {
                AppLanguageManager.tr("ID foto tidak sah.", "Invalid photo ID.")
            }
            val cleanText = text.trim()
            val cleanAuthor = authorName.trim().ifBlank { "Jemaat SIB Toburon" }.take(80)
            val cleanParentId = parentCommentId?.trim()?.takeIf { it.isNotBlank() }
            val cleanReplyTo = replyToAuthorName?.trim()?.takeIf { it.isNotBlank() }?.take(80)

            require(cleanText.length in 1..500) {
                AppLanguageManager.tr(
                    "Komen mestilah antara 1 hingga 500 aksara.",
                    "Comment must be between 1 and 500 characters."
                )
            }

            val docRef = db.collection("gallery_photos")
                .document(photoId)
                .collection("comments")
                .document()
            docPath = docRef.path

            val payload = mapOf<String, Any?>(
                "photoId" to photoId,
                "authorId" to uid,
                "authorName" to cleanAuthor,
                "text" to cleanText,
                "parentCommentId" to cleanParentId,
                "replyToAuthorName" to cleanReplyTo,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteGalleryComment(photoId: String, commentId: String): Result<Unit> {
        val docPath = "gallery_photos/$photoId/comments/$commentId"
        return try {
            requireUserId()
            require(photoId.isNotBlank() && commentId.isNotBlank()) {
                AppLanguageManager.tr("ID komen tidak sah.", "Invalid comment ID.")
            }
            db.collection("gallery_photos")
                .document(photoId)
                .collection("comments")
                .document(commentId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- JEMAAT BOOKMARKS & PROFILE ---

    suspend fun toggleBookmark(
        itemId: String,
        itemType: String,
        title: String,
        currentlyBookmarked: Boolean
    ): Result<Unit> {
        var docPath = "users/bookmarks"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank()) { AppLanguageManager.tr("ID item tidak sah.", "Invalid item ID.") }
            val bookmarkDocId = "${itemType.lowercase()}_$itemId"
            val docRef = db.collection("users").document(uid).collection("bookmarks").document(bookmarkDocId)
            docPath = docRef.path
            if (currentlyBookmarked) {
                docRef.delete().await()
            } else {
                val payload = mapOf(
                    "itemId" to itemId,
                    "itemType" to itemType,
                    "title" to title.trim().take(160).ifBlank {
                        AppLanguageManager.tr("Item Tersimpan", "Saved Item")
                    },
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordSignedInUser(
        googleDisplayName: String?,
        googleEmail: String?
    ): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            val cleanEmail = googleEmail?.trim().orEmpty().take(160)
            val fallbackName = googleDisplayName?.trim()?.takeIf { it.isNotBlank() }
                ?: cleanEmail.substringBefore("@").takeIf { it.isNotBlank() }
                ?: "Jemaat SIB Toburon"
            val cleanName = fallbackName.take(80)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "displayName" to cleanName,
                        "email" to cleanEmail,
                        "fellowshipGroup" to FellowshipGroup.UMUM.code,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                        "lastLoginAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastLoginAt" to FieldValue.serverTimestamp()
                )
                if (cleanEmail.isNotBlank()) {
                    updates["email"] = cleanEmail
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveUserProfile(
        displayName: String,
        fellowshipGroup: FellowshipGroup,
        existingProfile: UserProfile?,
        userEmail: String? = null
    ): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().ifBlank { "Jemaat SIB Toburon" }.take(80)
            val cleanEmail = userEmail?.trim().orEmpty().take(160)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val exists = existingProfile != null || docRef.get().await().exists()
            if (!exists) {
                docRef.set(
                    mapOf(
                        "displayName" to cleanName,
                        "email" to cleanEmail,
                        "fellowshipGroup" to fellowshipGroup.code,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                        "lastLoginAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "fellowshipGroup" to fellowshipGroup.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanEmail.isNotBlank()) {
                    updates["email"] = cleanEmail
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfilePhoto(
        photoBase64: String?,
        existingProfile: UserProfile?,
        defaultDisplayName: String? = null,
        userEmail: String? = null
    ): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            val cleanBase64 = photoBase64?.trim()?.takeIf { it.isNotBlank() }
            if (cleanBase64 != null) {
                require(cleanBase64.length <= 160_000) {
                    AppLanguageManager.tr(
                        "Saiz gambar profil terlalu besar. Sila pilih foto lain.",
                        "Profile photo is too large. Please choose another image."
                    )
                }
            }
            val cleanEmail = userEmail?.trim().orEmpty().take(160)
            val fallbackName = existingProfile?.displayName?.trim()?.takeIf { it.isNotBlank() }
                ?: defaultDisplayName?.trim()?.takeIf { it.isNotBlank() }
                ?: cleanEmail.substringBefore("@").takeIf { it.isNotBlank() }
                ?: "Jemaat SIB Toburon"
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val exists = existingProfile != null || docRef.get().await().exists()
            if (!exists) {
                val payload = mutableMapOf<String, Any?>(
                    "displayName" to fallbackName.take(80),
                    "email" to cleanEmail,
                    "fellowshipGroup" to (existingProfile?.resolvedGroup() ?: FellowshipGroup.UMUM).code,
                    "photoBase64" to cleanBase64,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastLoginAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mapOf<String, Any?>(
                    "photoBase64" to cleanBase64,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- DELEGATED ADMIN MANAGEMENT ---

    suspend fun addAdminMember(targetUid: String, displayName: String, roleTitle: String): Result<Unit> {
        val cleanUid = targetUid.trim()
        val docPath = "admins/$cleanUid"
        return try {
            val uid = requireUserId()
            require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]+$")) && cleanUid.length in 1..128) {
                AppLanguageManager.tr(
                    "Format UID tidak sah (hanya huruf, nombor, _ atau -).",
                    "Invalid UID format (letters, numbers, _ or - only)."
                )
            }
            val cleanName = displayName.trim()
            val cleanRole = roleTitle.trim()
            require(cleanName.length in 1..80) {
                AppLanguageManager.tr("Nama pengurus wajib diisi (maks 80 aksara).", "Admin name is required (max 80 characters).")
            }
            require(cleanRole.length in 1..60) {
                AppLanguageManager.tr("Jawatan pelayanan wajib diisi (maks 60 aksara).", "Ministry role is required (max 60 characters).")
            }

            db.collection("admins").document(cleanUid).set(
                mapOf(
                    "displayName" to cleanName,
                    "roleTitle" to cleanRole,
                    "addedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeAdminMember(targetUid: String): Result<Unit> {
        val docPath = "admins/$targetUid"
        return try {
            requireUserId()
            require(targetUid.isNotBlank()) { AppLanguageManager.tr("UID tidak sah.", "Invalid UID.") }
            db.collection("admins").document(targetUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- CHURCH MEMBERS DIRECTORY (/church_members & /church_member_details) ---

    fun observeChurchMembers(uid: String?): Flow<List<ChurchMemberPublic>> = flow {
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "church_members"
        emitAll(
            db.collection("church_members")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChurchMemberPublic::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<ChurchMemberPublic> {
                            (it.createdAt ?: Timestamp(0, 0)).seconds
                        }.thenByDescending {
                            (it.createdAt ?: Timestamp(0, 0)).nanoseconds
                        }.thenBy {
                            it.fullName.lowercase()
                        }
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeOwnChurchMemberDetail(uid: String?, email: String?): Flow<ChurchMemberDetail?> = flow {
        val cleanEmail = email?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        if (uid.isNullOrBlank() || cleanEmail == null) {
            emit(null)
            return@flow
        }
        val path = "church_member_details"
        emitAll(
            db.collection("church_member_details")
                .whereEqualTo("memberEmail", cleanEmail)
                .limit(5)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc ->
                            doc.toObject(
                                ChurchMemberDetail::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        }
                        .maxWithOrNull(
                            compareBy<ChurchMemberDetail> { (it.updatedAt ?: Timestamp(0, 0)).seconds }
                                .thenBy { (it.updatedAt ?: Timestamp(0, 0)).nanoseconds }
                        )
                }
                .catch { error ->
                    // Gracefully emit null if account email isn't verified or not linked yet
                    val firestoreErr = unwrapFirestoreException(error)
                    if (firestoreErr == null && error is CancellationException) throw error
                    emit(null)
                }
        )
    }

    private fun normalizeMemberName(name: String): String =
        name.trim().lowercase().replace(Regex("\\s+"), " ")

    fun observeOwnMemberStatus(
        uid: String?,
        email: String?,
        candidateNamesFlow: Flow<List<String>>
    ): Flow<OwnMemberStatus> {
        if (uid.isNullOrBlank()) {
            return flowOf(OwnMemberStatus(detail = null, isInMembersList = false, isLoaded = false))
        }
        val cleanEmail = email?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }

        val detailFlow: Flow<Pair<ChurchMemberDetail?, Boolean>> = if (cleanEmail == null) {
            flowOf(null to false)
        } else {
            db.collection("church_member_details")
                .whereEqualTo("memberEmail", cleanEmail)
                .limit(5)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    val detail = snapshot.documents
                        .mapNotNull { doc ->
                            doc.toObject(
                                ChurchMemberDetail::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        }
                        .maxWithOrNull(
                            compareBy<ChurchMemberDetail> { (it.updatedAt ?: Timestamp(0, 0)).seconds }
                                .thenBy { (it.updatedAt ?: Timestamp(0, 0)).nanoseconds }
                        )
                    detail to snapshot.metadata.isFromCache
                }
                .catch { error ->
                    val firestoreErr = unwrapFirestoreException(error)
                    if (firestoreErr == null && error is CancellationException) throw error
                    emit(null to false)
                }
        }

        val membersListFlow: Flow<Pair<List<Pair<String, String>>, Boolean>> =
            db.collection("church_members")
                .whereEqualTo("published", true)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    val docs = snapshot.documents.map { doc ->
                        doc.id to doc.getString("fullName").orEmpty()
                    }
                    docs to snapshot.metadata.isFromCache
                }
                .catch { error ->
                    val firestoreErr = unwrapFirestoreException(error)
                    if (firestoreErr == null && error is CancellationException) throw error
                    emit(emptyList<Pair<String, String>>() to false)
                }

        return combine(detailFlow, membersListFlow, candidateNamesFlow) { detailPair, membersPair, candidateNames ->
            val (detail, detailFromCache) = detailPair
            val (membersDocs, membersFromCache) = membersPair
            val expectedDocId = "member_$uid"
            val normalizedCandidates = candidateNames
                .map { normalizeMemberName(it) }
                .filter { it.isNotEmpty() }
                .toSet()

            val isInMembersList = membersDocs.any { (docId, fullName) ->
                docId == expectedDocId ||
                    (normalizedCandidates.isNotEmpty() && normalizeMemberName(fullName) in normalizedCandidates)
            }
            val isLoaded = (!detailFromCache && !membersFromCache) || detail != null || isInMembersList
            OwnMemberStatus(
                detail = detail,
                isInMembersList = isInMembersList,
                isLoaded = isLoaded
            )
        }
    }

    suspend fun getChurchMemberDetail(memberId: String): Result<ChurchMemberDetail?> {
        val docPath = "church_member_details/$memberId"
        return try {
            requireUserId()
            require(memberId.isNotBlank()) { AppLanguageManager.tr("ID ahli tidak sah.", "Invalid member ID.") }
            val snap = db.collection("church_member_details").document(memberId).get().await()
            val detail = if (snap.exists()) {
                snap.toObject(ChurchMemberDetail::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
            Result.success(detail)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun getAllChurchMemberDetails(
        memberIds: List<String>,
        isBootstrappedAdmin: Boolean
    ): Result<List<ChurchMemberDetail>> {
        val path = "church_member_details"
        return try {
            requireUserId()
            val details = if (isBootstrappedAdmin) {
                val snap = db.collection("church_member_details").get().await()
                snap.toObjects(
                    ChurchMemberDetail::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                memberIds.mapNotNull { id ->
                    if (id.isBlank()) return@mapNotNull null
                    val snap = db.collection("church_member_details").document(id).get().await()
                    if (snap.exists()) {
                        snap.toObject(
                            ChurchMemberDetail::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
            }
            Result.success(details.sortedBy { it.fullName.lowercase() })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    private data class NormalizedMemberInput(
        val cleanName: String,
        val cleanMyKad: String?,
        val cleanPhone: String?,
        val cleanBirth: String,
        val cleanSpouse: String?,
        val cleanSibNo: String?,
        val cleanPhoto: String?,
        val cleanEmail: String?
    )

    private fun normalizeAndValidateMemberInput(
        fullName: String,
        myKadNumber: String?,
        phoneNumber: String?,
        birthDateIso: String,
        baptismStatus: BaptismStatus,
        maritalStatus: MaritalStatus,
        spouseName: String?,
        sibMembershipNumber: String?,
        passportPhotoBase64: String?,
        memberEmail: String?
    ): NormalizedMemberInput {
        val cleanName = fullName.trim()
        val cleanMyKad = myKadNumber?.trim()?.takeIf { it.isNotEmpty() }
        val cleanPhone = phoneNumber?.trim()?.takeIf { it.isNotEmpty() }
        val cleanBirth = birthDateIso.trim()
        val cleanSpouse = if (maritalStatus == MaritalStatus.BERKAHWIN) {
            spouseName?.trim()?.takeIf { it.isNotEmpty() }
        } else {
            null
        }
        val cleanSibNo = sibMembershipNumber?.trim()?.takeIf { it.isNotEmpty() }
        val cleanPhoto = passportPhotoBase64?.trim()?.takeIf { it.isNotEmpty() }
        val cleanEmail = memberEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }

        require(cleanName.length in 2..120) {
            AppLanguageManager.tr("Nama penuh mestilah 2 hingga 120 aksara.", "Full name must be 2 to 120 characters.")
        }
        require(isValidOptionalMyKad(cleanMyKad)) {
            AppLanguageManager.tr(
                "Format nombor MyKad mestilah xxxxxx-xx-xxxx.",
                "MyKad number must follow xxxxxx-xx-xxxx format."
            )
        }
        require(cleanPhone == null || cleanPhone.length <= 25) {
            AppLanguageManager.tr("Nombor telefon terlalu panjang (maks 25 aksara).", "Phone number is too long (max 25 characters).")
        }
        require(cleanBirth.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) {
            AppLanguageManager.tr("Format tarikh lahir tidak sah (YYYY-MM-DD).", "Invalid date of birth format (YYYY-MM-DD).")
        }
        require(calculateAgeFromIsoDate(cleanBirth) != null) {
            AppLanguageManager.tr("Tarikh lahir tidak sah atau melebihi tarikh hari ini.", "Invalid date of birth or date is in the future.")
        }
        require(cleanSpouse == null || cleanSpouse.length <= 120) {
            AppLanguageManager.tr("Nama pasangan terlalu panjang (maks 120 aksara).", "Spouse name is too long (max 120 characters).")
        }
        require(cleanSibNo == null || cleanSibNo.length <= 40) {
            AppLanguageManager.tr("Nombor keanggotaan SIB terlalu panjang (maks 40 aksara).", "SIB membership number is too long (max 40 characters).")
        }
        require(cleanPhoto == null || cleanPhoto.length <= 160_000) {
            AppLanguageManager.tr("Saiz foto pasport terlalu besar. Sila pilih foto lain.", "Passport photo is too large. Please pick another photo.")
        }
        require(cleanEmail == null || cleanEmail.length <= 160) {
            AppLanguageManager.tr("Alamat emel terlalu panjang (maks 160 aksara).", "Email address is too long (max 160 characters).")
        }

        return NormalizedMemberInput(
            cleanName = cleanName,
            cleanMyKad = cleanMyKad,
            cleanPhone = cleanPhone,
            cleanBirth = cleanBirth,
            cleanSpouse = cleanSpouse,
            cleanSibNo = cleanSibNo,
            cleanPhoto = cleanPhoto,
            cleanEmail = cleanEmail
        )
    }

    private fun buildCreateMemberDetailPayload(
        input: NormalizedMemberInput,
        gender: MemberGender,
        baptismStatus: BaptismStatus,
        maritalStatus: MaritalStatus,
        uid: String
    ): Map<String, Any?> = buildMap {
        put("fullName", input.cleanName)
        if (input.cleanMyKad != null) put("myKadNumber", input.cleanMyKad)
        if (input.cleanPhone != null) put("phoneNumber", input.cleanPhone)
        put("gender", gender.code)
        put("birthDate", input.cleanBirth)
        put("baptismStatus", baptismStatus.code)
        put("maritalStatus", maritalStatus.code)
        if (input.cleanSpouse != null) put("spouseName", input.cleanSpouse)
        if (input.cleanSibNo != null) put("sibMembershipNumber", input.cleanSibNo)
        if (input.cleanPhoto != null) put("passportPhotoBase64", input.cleanPhoto)
        if (input.cleanEmail != null) put("memberEmail", input.cleanEmail)
        put("authorId", uid)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    suspend fun createChurchMember(
        fullName: String,
        myKadNumber: String?,
        phoneNumber: String? = null,
        gender: MemberGender,
        birthDateIso: String,
        baptismStatus: BaptismStatus,
        maritalStatus: MaritalStatus,
        spouseName: String?,
        sibMembershipNumber: String?,
        passportPhotoBase64: String? = null,
        memberEmail: String? = null
    ): Result<Unit> {
        var docPath = "church_members"
        return try {
            val uid = requireUserId()
            val input = normalizeAndValidateMemberInput(
                fullName = fullName,
                myKadNumber = myKadNumber,
                phoneNumber = phoneNumber,
                birthDateIso = birthDateIso,
                baptismStatus = baptismStatus,
                maritalStatus = maritalStatus,
                spouseName = spouseName,
                sibMembershipNumber = sibMembershipNumber,
                passportPhotoBase64 = passportPhotoBase64,
                memberEmail = memberEmail
            )

            // If Admin entered an email that already matches an existing member record (e.g. user self-registered first),
            // update that existing record instead of creating a duplicate entry in the Admin Members list.
            if (input.cleanEmail != null) {
                val existingMatchId = runCatching {
                    db.collection("church_member_details")
                        .whereEqualTo("memberEmail", input.cleanEmail)
                        .limit(1)
                        .get()
                        .await()
                        .documents
                        .firstOrNull()
                        ?.id
                }.getOrNull()
                if (!existingMatchId.isNullOrBlank()) {
                    return updateChurchMember(
                        memberId = existingMatchId,
                        fullName = input.cleanName,
                        myKadNumber = input.cleanMyKad,
                        phoneNumber = input.cleanPhone,
                        gender = gender,
                        birthDateIso = input.cleanBirth,
                        baptismStatus = baptismStatus,
                        maritalStatus = maritalStatus,
                        spouseName = input.cleanSpouse,
                        sibMembershipNumber = input.cleanSibNo,
                        passportPhotoBase64 = input.cleanPhoto,
                        memberEmail = input.cleanEmail
                    )
                }
            }

            val publicRef = db.collection("church_members").document()
            val detailRef = db.collection("church_member_details").document(publicRef.id)
            docPath = publicRef.path

            val publicPayload = buildMap<String, Any?> {
                put("fullName", input.cleanName)
                put("gender", gender.code)
                put("baptismStatus", baptismStatus.code)
                if (input.cleanPhoto != null) put("passportPhotoBase64", input.cleanPhoto)
                put("published", true)
                put("authorId", uid)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val detailPayload = buildCreateMemberDetailPayload(
                input = input,
                gender = gender,
                baptismStatus = baptismStatus,
                maritalStatus = maritalStatus,
                uid = uid
            )

            val batch = db.batch()
            batch.set(publicRef, publicPayload)
            batch.set(detailRef, detailPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Allows a signed-in user with a verified Google email to self-register their own
     * church member details directly from the Account tab.
     * Atomically writes /church_members/{member_$uid}, /church_member_details/{member_$uid},
     * and an admin-only MEMBER_REGISTERED notification event.
     */
    suspend fun registerOwnChurchMember(
        fullName: String,
        myKadNumber: String?,
        phoneNumber: String? = null,
        gender: MemberGender,
        birthDateIso: String,
        baptismStatus: BaptismStatus,
        maritalStatus: MaritalStatus,
        spouseName: String?,
        sibMembershipNumber: String?,
        passportPhotoBase64: String? = null,
        verifiedMemberEmail: String
    ): Result<Unit> {
        var docPath = "church_members"
        return try {
            val uid = requireUserId()
            val cleanEmail = verifiedMemberEmail.trim().lowercase()
            require(cleanEmail.isNotEmpty() && cleanEmail.length <= 160) {
                AppLanguageManager.tr(
                    "Emel akaun Google yang disahkan diperlukan untuk mendaftar Kad Ahli.",
                    "A verified Google account email is required to register your Member Card."
                )
            }
            val input = normalizeAndValidateMemberInput(
                fullName = fullName,
                myKadNumber = myKadNumber,
                phoneNumber = phoneNumber,
                birthDateIso = birthDateIso,
                baptismStatus = baptismStatus,
                maritalStatus = maritalStatus,
                spouseName = spouseName,
                sibMembershipNumber = sibMembershipNumber,
                passportPhotoBase64 = passportPhotoBase64,
                memberEmail = cleanEmail
            )

            val memberId = "member_$uid"
            val publicRef = db.collection("church_members").document(memberId)
            val detailRef = db.collection("church_member_details").document(memberId)
            val notifRef = db.collection("notification_events").document()
            docPath = publicRef.path

            // First check if an Admin already pre-registered this member using their matching Google email,
            // or if this user's own member_$uid document already exists. If so, update it automatically to avoid duplicates.
            val existingByEmailId = runCatching {
                db.collection("church_member_details")
                    .whereEqualTo("memberEmail", cleanEmail)
                    .limit(1)
                    .get()
                    .await()
                    .documents
                    .firstOrNull()
                    ?.id
            }.getOrNull()
            val targetExistingId = existingByEmailId ?: if (runCatching { detailRef.get().await().exists() }.getOrDefault(false)) {
                memberId
            } else {
                null
            }
            if (targetExistingId != null) {
                return updateChurchMember(
                    memberId = targetExistingId,
                    fullName = input.cleanName,
                    myKadNumber = input.cleanMyKad,
                    phoneNumber = input.cleanPhone,
                    gender = gender,
                    birthDateIso = input.cleanBirth,
                    baptismStatus = baptismStatus,
                    maritalStatus = maritalStatus,
                    spouseName = input.cleanSpouse,
                    sibMembershipNumber = input.cleanSibNo,
                    passportPhotoBase64 = input.cleanPhoto,
                    memberEmail = cleanEmail
                )
            }

            val publicPayload = buildMap<String, Any?> {
                put("fullName", input.cleanName)
                put("gender", gender.code)
                put("baptismStatus", baptismStatus.code)
                if (input.cleanPhoto != null) put("passportPhotoBase64", input.cleanPhoto)
                put("published", true)
                put("authorId", uid)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val detailPayload = buildCreateMemberDetailPayload(
                input = input,
                gender = gender,
                baptismStatus = baptismStatus,
                maritalStatus = maritalStatus,
                uid = uid
            )
            val adminNotifPayload = mapOf(
                "title" to AppLanguageManager.tr("Ahli Baharu Berdaftar", "New Member Registered"),
                "body" to AppLanguageManager.tr(
                    "${input.cleanName} telah mengisi maklumat ahli SIB Toburon.",
                    "${input.cleanName} has registered their SIB Toburon member details."
                ).take(320),
                "eventType" to BulletinNotificationManager.TYPE_MEMBER_REGISTERED,
                "targetId" to memberId,
                "topic" to BulletinNotificationManager.TOPIC_ADMIN_MEMBERS,
                "published" to false,
                "authorId" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(publicRef, publicPayload)
            batch.set(detailRef, detailPayload)
            batch.set(notifRef, adminNotifPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateChurchMember(
        memberId: String,
        fullName: String,
        myKadNumber: String?,
        phoneNumber: String? = null,
        gender: MemberGender,
        birthDateIso: String,
        baptismStatus: BaptismStatus,
        maritalStatus: MaritalStatus,
        spouseName: String?,
        sibMembershipNumber: String?,
        passportPhotoBase64: String? = null,
        memberEmail: String? = null
    ): Result<Unit> {
        val docPath = "church_members/$memberId"
        return try {
            requireUserId()
            require(memberId.isNotBlank()) { AppLanguageManager.tr("ID ahli tidak sah.", "Invalid member ID.") }
            val input = normalizeAndValidateMemberInput(
                fullName = fullName,
                myKadNumber = myKadNumber,
                phoneNumber = phoneNumber,
                birthDateIso = birthDateIso,
                baptismStatus = baptismStatus,
                maritalStatus = maritalStatus,
                spouseName = spouseName,
                sibMembershipNumber = sibMembershipNumber,
                passportPhotoBase64 = passportPhotoBase64,
                memberEmail = memberEmail
            )

            val publicRef = db.collection("church_members").document(memberId)
            val detailRef = db.collection("church_member_details").document(memberId)

            val batch = db.batch()
            batch.update(
                publicRef,
                mapOf(
                    "fullName" to input.cleanName,
                    "gender" to gender.code,
                    "baptismStatus" to baptismStatus.code,
                    "passportPhotoBase64" to input.cleanPhoto,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                detailRef,
                mapOf(
                    "fullName" to input.cleanName,
                    "myKadNumber" to input.cleanMyKad,
                    "phoneNumber" to input.cleanPhone,
                    "gender" to gender.code,
                    "birthDate" to input.cleanBirth,
                    "baptismStatus" to baptismStatus.code,
                    "maritalStatus" to maritalStatus.code,
                    "spouseName" to input.cleanSpouse,
                    "sibMembershipNumber" to input.cleanSibNo,
                    "passportPhotoBase64" to input.cleanPhoto,
                    "memberEmail" to input.cleanEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteChurchMember(memberId: String): Result<Unit> {
        val docPath = "church_members/$memberId"
        return try {
            requireUserId()
            require(memberId.isNotBlank()) { AppLanguageManager.tr("ID ahli tidak sah.", "Invalid member ID.") }

            val relatedNotifRefs = runCatching {
                db.collection("notification_events")
                    .whereEqualTo("targetId", memberId)
                    .get()
                    .await()
                    .documents
                    .filter {
                        it.getString("eventType").equals(
                            BulletinNotificationManager.TYPE_MEMBER_REGISTERED,
                            ignoreCase = true
                        )
                    }
                    .map { it.reference }
            }.getOrDefault(emptyList())

            val batch = db.batch()
            batch.delete(db.collection("church_members").document(memberId))
            batch.delete(db.collection("church_member_details").document(memberId))
            relatedNotifRefs.forEach { ref -> batch.delete(ref) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- APP VERSION CONFIG (/app_config/version) ---

    fun observeAppVersionConfig(uid: String?): Flow<AppVersionConfig?> =
        db.collection("app_config").document("version")
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(AppVersionConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logStreamErrorIfActive(uid, error, OperationType.GET, "app_config/version")
                emit(null)
            }

    suspend fun saveAppVersionConfig(
        latestVersionCode: Int,
        latestVersionName: String,
        releaseNotes: String,
        updateUrl: String,
        forceUpdate: Boolean
    ): Result<Unit> {
        val docPath = "app_config/version"
        return try {
            val uid = requireUserId()
            val cleanName = latestVersionName.trim()
            val cleanNotes = releaseNotes.trim()
            val cleanUrl = updateUrl.trim()

            require(latestVersionCode in 1..1_000_000) {
                AppLanguageManager.tr("Kod versi tidak sah (1-1000000).", "Invalid version code (1-1000000).")
            }
            require(cleanName.length in 1..32) {
                AppLanguageManager.tr("Nama versi wajib diisi (maks 32 aksara).", "Version name is required (max 32 characters).")
            }
            require(cleanNotes.length <= 1000) {
                AppLanguageManager.tr("Nota perubahan maks 1000 aksara.", "Release notes max 1000 characters.")
            }
            require(cleanUrl.length <= 500 && (cleanUrl.isEmpty() || cleanUrl.startsWith("https://"))) {
                AppLanguageManager.tr("Pautan kemas kini mesti bermula dengan https://", "Update URL must start with https://")
            }

            db.collection("app_config").document("version")
                .set(
                    mapOf(
                        "latestVersionCode" to latestVersionCode,
                        "latestVersionName" to cleanName,
                        "releaseNotes" to cleanNotes,
                        "updateUrl" to cleanUrl,
                        "forceUpdate" to forceUpdate,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- WEB MEMBER REGISTRATION LINK & QR CONFIG (/app_config/member_registration) ---

    fun observeMemberRegistrationConfig(uid: String?, isAdmin: Boolean): Flow<MemberRegistrationConfig?> = flow {
        if (uid.isNullOrBlank() || !isAdmin) {
            emit(null)
            return@flow
        }
        val docPath = "app_config/member_registration"
        emitAll(
            db.collection("app_config").document("member_registration")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        MemberRegistrationConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.GET, docPath)
                    emit(null)
                }
        )
    }

    suspend fun saveMemberRegistrationConfig(
        portalUrl: String,
        accessToken: String,
        enabled: Boolean
    ): Result<Unit> {
        val docPath = "app_config/member_registration"
        return try {
            val uid = requireUserId()
            val cleanUrl = MemberRegistrationConfig.normalizePortalUrl(portalUrl)
            val cleanToken = accessToken.trim()

            require(cleanUrl.length in 10..500 && cleanUrl.startsWith("https://")) {
                AppLanguageManager.tr(
                    "Pautan portal pendaftaran mesti bermula dengan https:// (10–500 aksara).",
                    "Registration portal URL must start with https:// (10–500 characters)."
                )
            }
            require(cleanToken.matches(Regex("^[a-zA-Z0-9_\\-]{16,64}$"))) {
                AppLanguageManager.tr(
                    "Token akses pendaftaran tidak sah (16–64 aksara alfanumerik).",
                    "Invalid registration access token (16–64 alphanumeric characters)."
                )
            }

            db.collection("app_config").document("member_registration")
                .set(
                    mapOf(
                        "portalUrl" to cleanUrl,
                        "accessToken" to cleanToken,
                        "enabled" to enabled,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun ensureMemberRegistrationConfig(): Result<MemberRegistrationConfig> {
        val docPath = "app_config/member_registration"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("app_config").document("member_registration")
            val snap = docRef.get().await()
            val existing = if (snap.exists()) {
                snap.toObject(
                    MemberRegistrationConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else null
            if (existing != null && existing.accessToken.isNotBlank() && !existing.isUnconfiguredGitHubPagesUrl()) {
                Result.success(existing)
            } else {
                val portal = existing?.portalUrl
                    ?.let { MemberRegistrationConfig.normalizePortalUrl(it) }
                    ?.takeIf { it.startsWith("https://") && !MemberRegistrationConfig(portalUrl = it).isUnconfiguredGitHubPagesUrl() }
                    ?: MemberRegistrationConfig.DEFAULT_PORTAL_URL
                val token = existing?.accessToken?.takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]{16,64}$")) }
                    ?: MemberQrUtils.generateRegistrationAccessToken()
                val enabled = existing?.enabled ?: true
                docRef.set(
                    mapOf(
                        "portalUrl" to portal,
                        "accessToken" to token,
                        "enabled" to enabled,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(
                    MemberRegistrationConfig(
                        id = "member_registration",
                        portalUrl = portal,
                        accessToken = token,
                        enabled = enabled,
                        updatedBy = uid
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- DYNAMIC NEWS & SCHEDULE CATEGORIES ---

    fun observeNewsCategories(uid: String?): Flow<List<DynamicCategoryItem>> =
        observeDynamicCategories(
            uid = uid,
            collection = COLLECTION_NEWS_CATEGORIES,
            defaults = NewsCategory.defaultCategoryItems()
        )

    fun observeScheduleCategories(uid: String?): Flow<List<DynamicCategoryItem>> =
        observeDynamicCategories(
            uid = uid,
            collection = COLLECTION_SCHEDULE_CATEGORIES,
            defaults = ScheduleCategory.defaultCategoryItems()
        )

    fun observeGalleryCategories(uid: String?): Flow<List<DynamicCategoryItem>> =
        observeDynamicCategories(
            uid = uid,
            collection = COLLECTION_GALLERY_CATEGORIES,
            defaults = GalleryCategory.defaultCategoryItems()
        )

    private fun observeDynamicCategories(
        uid: String?,
        collection: String,
        defaults: List<DynamicCategoryItem>
    ): Flow<List<DynamicCategoryItem>> =
        db.collection(collection)
            .snapshots()
            .map { snapshot ->
                if (snapshot.documents.isEmpty()) {
                    defaults
                } else {
                    snapshot.toObjects(
                        DynamicCategoryItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        .filter { it.resolvedCode().isNotBlank() }
                        .sortedWith(
                            compareBy<DynamicCategoryItem> { it.sortOrder }
                                .thenBy { it.labelMs.lowercase() }
                        )
                        .ifEmpty { defaults }
                }
            }
            .catch { error ->
                logStreamErrorIfActive(uid, error, OperationType.LIST, collection)
                emit(defaults)
            }

    suspend fun saveCategoryItem(
        collection: String,
        defaults: List<DynamicCategoryItem>,
        existingCode: String?,
        labelMs: String,
        labelEn: String
    ): Result<Unit> {
        var docPath = collection
        return try {
            val uid = requireUserId()
            val cleanMs = labelMs.trim().take(60)
            val cleanEn = labelEn.trim().ifBlank { cleanMs }.take(60)

            require(cleanMs.length in 1..60) {
                AppLanguageManager.tr("Nama kategori wajib diisi (1–60 aksara).", "Category name is required (1–60 characters).")
            }
            require(cleanEn.length in 1..60) {
                AppLanguageManager.tr("Nama kategori (Inggeris) mestilah 1–60 aksara.", "English category name must be 1–60 characters.")
            }

            val existingSnap = db.collection(collection).get().await()
            if (existingSnap.isEmpty) {
                val batch = db.batch()
                var maxOrder = 0
                var updatedExisting = false
                defaults.forEachIndexed { idx, def ->
                    val code = def.resolvedCode()
                    val docRef = db.collection(collection).document(code)
                    val isEditedDefault = !existingCode.isNullOrBlank() && code.equals(existingCode, ignoreCase = true)
                    if (isEditedDefault) updatedExisting = true
                    batch.set(
                        docRef,
                        mapOf(
                            "code" to code,
                            "labelMs" to if (isEditedDefault) cleanMs else def.labelMs,
                            "labelEn" to if (isEditedDefault) cleanEn else def.labelEn,
                            "sortOrder" to idx,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    maxOrder = idx + 1
                }
                if (existingCode.isNullOrBlank() || !updatedExisting) {
                    val code = existingCode?.trim()?.takeIf { it.isNotBlank() }
                        ?: generateUniqueCategoryCode(cleanMs, defaults.map { it.resolvedCode() }.toSet())
                    val docRef = db.collection(collection).document(code)
                    docPath = docRef.path
                    batch.set(
                        docRef,
                        mapOf(
                            "code" to code,
                            "labelMs" to cleanMs,
                            "labelEn" to cleanEn,
                            "sortOrder" to maxOrder,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            } else if (!existingCode.isNullOrBlank()) {
                val cleanCode = existingCode.trim()
                val docRef = db.collection(collection).document(cleanCode)
                docPath = docRef.path
                val existingDoc = existingSnap.documents.firstOrNull { it.id == cleanCode }
                if (existingDoc != null) {
                    docRef.update(
                        mapOf(
                            "labelMs" to cleanMs,
                            "labelEn" to cleanEn,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    val nextOrder = existingSnap.documents.size
                    docRef.set(
                        mapOf(
                            "code" to cleanCode,
                            "labelMs" to cleanMs,
                            "labelEn" to cleanEn,
                            "sortOrder" to nextOrder,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                val existingCodes = existingSnap.documents.map { it.id }.toSet()
                val newCode = generateUniqueCategoryCode(cleanMs, existingCodes)
                val maxSortOrder = existingSnap.documents.maxOfOrNull { doc ->
                    (doc.get("sortOrder") as? Number)?.toInt() ?: 0
                } ?: existingSnap.documents.size
                val docRef = db.collection(collection).document(newCode)
                docPath = docRef.path
                docRef.set(
                    mapOf(
                        "code" to newCode,
                        "labelMs" to cleanMs,
                        "labelEn" to cleanEn,
                        "sortOrder" to (maxSortOrder + 1),
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCategoryItem(
        collection: String,
        defaults: List<DynamicCategoryItem>,
        code: String
    ): Result<Unit> {
        var docPath = "$collection/$code"
        return try {
            val uid = requireUserId()
            val cleanCode = code.trim()
            require(cleanCode.isNotBlank()) {
                AppLanguageManager.tr("Kod kategori tidak sah.", "Invalid category code.")
            }

            val existingSnap = db.collection(collection).get().await()
            if (existingSnap.isEmpty) {
                val remaining = defaults.filterNot { it.resolvedCode().equals(cleanCode, ignoreCase = true) }
                require(remaining.isNotEmpty()) {
                    AppLanguageManager.tr("Sekurang-kurangnya satu kategori mesti dikekalkan.", "At least one category must remain.")
                }
                val batch = db.batch()
                remaining.forEachIndexed { idx, def ->
                    val defCode = def.resolvedCode()
                    batch.set(
                        db.collection(collection).document(defCode),
                        mapOf(
                            "code" to defCode,
                            "labelMs" to def.labelMs,
                            "labelEn" to def.labelEn,
                            "sortOrder" to idx,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            } else {
                val remainingDocs = existingSnap.documents.filterNot { it.id.equals(cleanCode, ignoreCase = true) }
                require(remainingDocs.isNotEmpty()) {
                    AppLanguageManager.tr("Sekurang-kurangnya satu kategori mesti dikekalkan.", "At least one category must remain.")
                }
                val targetDoc = existingSnap.documents.firstOrNull { it.id.equals(cleanCode, ignoreCase = true) }
                val docRef = targetDoc?.reference ?: db.collection(collection).document(cleanCode)
                docPath = docRef.path
                docRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reorderCategories(
        collection: String,
        defaults: List<DynamicCategoryItem>,
        orderedCodes: List<String>
    ): Result<Unit> {
        val docPath = collection
        return try {
            val uid = requireUserId()
            val normalizedOrder = orderedCodes.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            if (normalizedOrder.isEmpty()) return Result.success(Unit)

            val orderIndexByCode = normalizedOrder.withIndex().associate { (idx, code) -> code.uppercase() to idx }
            val existingSnap = db.collection(collection).get().await()

            if (existingSnap.isEmpty) {
                val sortedDefaults = defaults.sortedWith(
                    compareBy<DynamicCategoryItem> { orderIndexByCode[it.resolvedCode().uppercase()] ?: Int.MAX_VALUE }
                        .thenBy { it.sortOrder }
                )
                val batch = db.batch()
                sortedDefaults.forEachIndexed { idx, def ->
                    val code = def.resolvedCode()
                    batch.set(
                        db.collection(collection).document(code),
                        mapOf(
                            "code" to code,
                            "labelMs" to def.labelMs,
                            "labelEn" to def.labelEn,
                            "sortOrder" to idx,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            } else {
                val sortedDocs = existingSnap.documents.sortedWith(
                    compareBy<DocumentSnapshot> { doc ->
                        val docCode = (doc.getString("code")?.takeIf { it.isNotBlank() } ?: doc.id).uppercase()
                        orderIndexByCode[docCode] ?: Int.MAX_VALUE
                    }.thenBy { doc ->
                        (doc.get("sortOrder") as? Number)?.toInt() ?: Int.MAX_VALUE
                    }
                )
                sortedDocs.chunked(400).forEachIndexed { chunkIdx, chunk ->
                    val batch = db.batch()
                    chunk.forEachIndexed { localIdx, doc ->
                        val newOrder = (chunkIdx * 400 + localIdx).coerceIn(0, 100_000)
                        batch.update(
                            doc.reference,
                            mapOf(
                                "sortOrder" to newOrder,
                                "updatedBy" to uid,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- MAIN TAB HERO THEME CONFIG (/app_config/main_theme) ---

    fun observeMainThemeConfig(uid: String?): Flow<MainThemeConfig?> =
        db.collection("app_config").document("main_theme")
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(
                    MainThemeConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(uid, error, OperationType.GET, "app_config/main_theme")
                emit(null)
            }

    suspend fun saveMainThemeConfig(
        imageUrl: String?,
        imageBase64: String?,
        taglineMs: String?,
        taglineEn: String?,
        christmasMode: Boolean = false
    ): Result<Unit> {
        val docPath = "app_config/main_theme"
        return try {
            val uid = requireUserId()
            val cleanUrl = imageUrl?.trim()?.takeIf { it.isNotBlank() }
            val cleanBase64 = imageBase64?.trim()?.takeIf { it.isNotBlank() }
            val cleanTaglineMs = taglineMs?.trim()?.takeIf { it.isNotBlank() }
            val cleanTaglineEn = taglineEn?.trim()?.takeIf { it.isNotBlank() }

            if (cleanUrl != null) {
                require(cleanUrl.length <= 1000 && cleanUrl.startsWith("https://")) {
                    AppLanguageManager.tr(
                        "Pautan gambar mesti bermula dengan https:// (maks 1000 aksara).",
                        "Image URL must start with https:// (max 1000 characters)."
                    )
                }
            }
            if (cleanBase64 != null) {
                require(cleanBase64.length <= 260_000) {
                    AppLanguageManager.tr("Saiz gambar tema terlalu besar.", "Theme image size is too large.")
                }
            }
            if (cleanTaglineMs != null) {
                require(cleanTaglineMs.length <= MainThemeConfig.MAX_TAGLINE_LENGTH) {
                    AppLanguageManager.tr(
                        "Teks tema BM terlalu panjang (maks ${MainThemeConfig.MAX_TAGLINE_LENGTH} aksara).",
                        "BM theme text is too long (max ${MainThemeConfig.MAX_TAGLINE_LENGTH} characters)."
                    )
                }
            }
            if (cleanTaglineEn != null) {
                require(cleanTaglineEn.length <= MainThemeConfig.MAX_TAGLINE_LENGTH) {
                    AppLanguageManager.tr(
                        "Teks tema EN terlalu panjang (maks ${MainThemeConfig.MAX_TAGLINE_LENGTH} aksara).",
                        "EN theme text is too long (max ${MainThemeConfig.MAX_TAGLINE_LENGTH} characters)."
                    )
                }
            }

            db.collection("app_config").document("main_theme")
                .set(
                    mapOf(
                        "imageUrl" to cleanUrl,
                        "imageBase64" to cleanBase64,
                        "taglineMs" to cleanTaglineMs,
                        "taglineEn" to cleanTaglineEn,
                        "christmasMode" to christmasMode,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- GLOBAL UI THEME CONFIG (/app_config/ui_theme) & PRESETS (/ui_theme_presets/{presetId}) ---

    fun observeGlobalUiThemeConfig(uid: String?): Flow<GlobalUiThemeConfig?> =
        db.collection("app_config").document("ui_theme")
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(
                    GlobalUiThemeConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(uid, error, OperationType.GET, "app_config/ui_theme")
                emit(null)
            }

    suspend fun saveGlobalUiThemeConfig(config: GlobalUiThemeConfig): Result<Unit> {
        val docPath = "app_config/ui_theme"
        return try {
            val uid = requireUserId()
            val safeId = config.activeThemeId.trim()
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .take(120)
                .ifBlank { "custom" }
            val safeName = config.activeThemeName.trim().ifBlank { "Custom Theme" }.take(60)
            val payload = mapOf(
                "activeThemeId" to safeId,
                "activeThemeName" to safeName,
                "enabled" to config.enabled,
                "lightPrimaryHex" to com.example.ui.theme.CustomThemeColors.normalizeHex(config.lightPrimaryHex, com.example.ui.theme.CustomThemeColors.DEFAULT_LIGHT_PRIMARY),
                "lightSecondaryHex" to com.example.ui.theme.CustomThemeColors.normalizeHex(config.lightSecondaryHex, com.example.ui.theme.CustomThemeColors.DEFAULT_LIGHT_SECONDARY),
                "lightTertiaryHex" to com.example.ui.theme.CustomThemeColors.normalizeHex(config.lightTertiaryHex, com.example.ui.theme.CustomThemeColors.DEFAULT_LIGHT_TERTIARY),
                "lightBackgroundHex" to com.example.ui.theme.CustomThemeColors.normalizeHex(config.lightBackgroundHex, com.example.ui.theme.CustomThemeColors.DEFAULT_LIGHT_BACKGROUND),
                "lightSurfaceHex" to com.example.ui.theme.CustomThemeColors.normalizeHex(config.lightSurfaceHex, com.example.ui.theme.CustomThemeColors.DEFAULT_LIGHT_SURFACE),
                "darkPrimaryHex" to com.example.ui.theme.CustomThemeColors.normalizeHex(config.darkPrimaryHex, com.example.ui.theme.CustomThemeColors.DEFAULT_DARK_PRIMARY),
                "darkSecondaryHex" to com.example.ui.theme.CustomThemeColors.normalizeHex(config.darkSecondaryHex, com.example.ui.theme.CustomThemeColors.DEFAULT_DARK_SECONDARY),
                "darkTertiaryHex" to com.example.ui.theme.CustomThemeColors.normalizeHex(config.darkTertiaryHex, com.example.ui.theme.CustomThemeColors.DEFAULT_DARK_TERTIARY),
                "darkBackgroundHex" to com.example.ui.theme.CustomThemeColors.normalizeHex(config.darkBackgroundHex, com.example.ui.theme.CustomThemeColors.DEFAULT_DARK_BACKGROUND),
                "darkSurfaceHex" to com.example.ui.theme.CustomThemeColors.normalizeHex(config.darkSurfaceHex, com.example.ui.theme.CustomThemeColors.DEFAULT_DARK_SURFACE),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_config").document("ui_theme").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resetGlobalUiThemeConfig(): Result<Unit> =
        saveGlobalUiThemeConfig(
            GlobalUiThemeConfig(
                activeThemeId = "default",
                activeThemeName = "Sanctuary Pine",
                enabled = false
            )
        )

    fun observeUiThemePresets(uid: String?): Flow<List<CustomUiThemePreset>> {
        if (uid.isNullOrBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection(COLLECTION_UI_THEME_PRESETS)
            .orderBy("updatedAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        CustomUiThemePreset::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            .catch { error ->
                logStreamErrorIfActive(uid, error, OperationType.LIST, COLLECTION_UI_THEME_PRESETS)
                emit(emptyList())
            }
    }

    suspend fun saveUiThemePreset(preset: CustomUiThemePreset): Result<String> {
        val safeId = preset.id.trim()
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(120)
            .ifBlank { com.example.ui.theme.CustomThemeColors.sanitizePresetId(preset.name) }
        val docPath = "$COLLECTION_UI_THEME_PRESETS/$safeId"
        return try {
            val uid = requireUserId()
            val safeName = preset.name.trim().ifBlank { "Custom Theme" }.take(60)
            val docRef = db.collection(COLLECTION_UI_THEME_PRESETS).document(safeId)
            val existing = runCatching { docRef.get().await() }.getOrNull()
            val baseFields = mutableMapOf<String, Any>(
                "name" to safeName,
                "lightPrimaryHex" to com.example.ui.theme.CustomThemeColors.normalizeHex(preset.lightPrimaryHex, com.example.ui.theme.CustomThemeColors.DEFAULT_LIGHT_PRIMARY),
                "lightSecondaryHex" to com.example.ui.theme.CustomThemeColors.normalizeHex(preset.lightSecondaryHex, com.example.ui.theme.CustomThemeColors.DEFAULT_LIGHT_SECONDARY),
                "lightTertiaryHex" to com.example.ui.theme.CustomThemeColors.normalizeHex(preset.lightTertiaryHex, com.example.ui.theme.CustomThemeColors.DEFAULT_LIGHT_TERTIARY),
                "lightBackgroundHex" to com.example.ui.theme.CustomThemeColors.normalizeHex(preset.lightBackgroundHex, com.example.ui.theme.CustomThemeColors.DEFAULT_LIGHT_BACKGROUND),
                "lightSurfaceHex" to com.example.ui.theme.CustomThemeColors.normalizeHex(preset.lightSurfaceHex, com.example.ui.theme.CustomThemeColors.DEFAULT_LIGHT_SURFACE),
                "darkPrimaryHex" to com.example.ui.theme.CustomThemeColors.normalizeHex(preset.darkPrimaryHex, com.example.ui.theme.CustomThemeColors.DEFAULT_DARK_PRIMARY),
                "darkSecondaryHex" to com.example.ui.theme.CustomThemeColors.normalizeHex(preset.darkSecondaryHex, com.example.ui.theme.CustomThemeColors.DEFAULT_DARK_SECONDARY),
                "darkTertiaryHex" to com.example.ui.theme.CustomThemeColors.normalizeHex(preset.darkTertiaryHex, com.example.ui.theme.CustomThemeColors.DEFAULT_DARK_TERTIARY),
                "darkBackgroundHex" to com.example.ui.theme.CustomThemeColors.normalizeHex(preset.darkBackgroundHex, com.example.ui.theme.CustomThemeColors.DEFAULT_DARK_BACKGROUND),
                "darkSurfaceHex" to com.example.ui.theme.CustomThemeColors.normalizeHex(preset.darkSurfaceHex, com.example.ui.theme.CustomThemeColors.DEFAULT_DARK_SURFACE),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing != null && existing.exists()) {
                docRef.update(baseFields).await()
            } else {
                baseFields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseFields).await()
            }
            Result.success(safeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteUiThemePreset(presetId: String): Result<Unit> {
        val cleanId = presetId.trim()
        if (cleanId.isBlank()) return Result.success(Unit)
        val docPath = "$COLLECTION_UI_THEME_PRESETS/$cleanId"
        return try {
            requireUserId()
            db.collection(COLLECTION_UI_THEME_PRESETS).document(cleanId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resetMainThemeConfig(): Result<Unit> =
        saveMainThemeConfig(
            imageUrl = null,
            imageBase64 = null,
            taglineMs = null,
            taglineEn = null,
            christmasMode = false
        )

    // --- DYNAMIC NEWS COVER PRESETS (/news_cover_presets/{presetId}) ---

    fun observeNewsCoverPresets(uid: String?): Flow<List<NewsCoverPresetItem>> {
        val defaults = CoverPreset.defaultPresetItems()
        return db.collection(COLLECTION_NEWS_COVER_PRESETS)
            .snapshots()
            .map { snapshot ->
                if (snapshot.documents.isEmpty()) {
                    defaults
                } else {
                    snapshot.toObjects(
                        NewsCoverPresetItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        .filter { it.resolvedCode().isNotBlank() }
                        .sortedWith(
                            compareBy<NewsCoverPresetItem> { it.sortOrder }
                                .thenBy { it.labelMs.lowercase() }
                        )
                        .ifEmpty { defaults }
                }
            }
            .catch { error ->
                logStreamErrorIfActive(uid, error, OperationType.LIST, COLLECTION_NEWS_COVER_PRESETS)
                emit(defaults)
            }
    }

    suspend fun saveNewsCoverPreset(
        existingCode: String?,
        labelMs: String,
        labelEn: String,
        fallbackPreset: CoverPreset,
        imageUrl: String?,
        imageBase64: String?
    ): Result<Unit> {
        var docPath = COLLECTION_NEWS_COVER_PRESETS
        return try {
            val uid = requireUserId()
            val cleanMs = labelMs.trim().take(60)
            val cleanEn = labelEn.trim().ifBlank { cleanMs }.take(60)
            val cleanFallback = when (fallbackPreset) {
                CoverPreset.WORSHIP -> CoverPreset.WORSHIP.code
                CoverPreset.FELLOWSHIP -> CoverPreset.FELLOWSHIP.code
                else -> CoverPreset.SANCTUARY.code
            }
            val cleanUrl = imageUrl?.trim()?.takeIf { it.isNotBlank() }
            val cleanBase64 = imageBase64?.trim()?.takeIf { it.isNotBlank() }

            require(cleanMs.length in 1..60) {
                AppLanguageManager.tr(
                    "Nama praset wajib diisi (1–60 aksara).",
                    "Preset name is required (1–60 characters)."
                )
            }
            require(cleanEn.length in 1..60) {
                AppLanguageManager.tr(
                    "Nama praset (Inggeris) mestilah 1–60 aksara.",
                    "English preset name must be 1–60 characters."
                )
            }
            if (cleanUrl != null) {
                require(cleanUrl.length <= 1000 && cleanUrl.startsWith("https://")) {
                    AppLanguageManager.tr(
                        "Pautan gambar mesti bermula dengan https:// (maks 1000 aksara).",
                        "Image URL must start with https:// (max 1000 characters)."
                    )
                }
            }
            if (cleanBase64 != null) {
                require(cleanBase64.length <= 260_000) {
                    AppLanguageManager.tr("Saiz gambar praset terlalu besar.", "Preset image size is too large.")
                }
            }

            val defaults = CoverPreset.defaultPresetItems()
            val existingSnap = db.collection(COLLECTION_NEWS_COVER_PRESETS).get().await()
            if (existingSnap.isEmpty) {
                val batch = db.batch()
                var maxOrder = 0
                var updatedExisting = false
                defaults.forEachIndexed { idx, def ->
                    val code = def.resolvedCode()
                    val docRef = db.collection(COLLECTION_NEWS_COVER_PRESETS).document(code)
                    val isEditedDefault = !existingCode.isNullOrBlank() && code.equals(existingCode, ignoreCase = true)
                    if (isEditedDefault) updatedExisting = true
                    batch.set(
                        docRef,
                        mapOf(
                            "code" to code,
                            "labelMs" to if (isEditedDefault) cleanMs else def.labelMs,
                            "labelEn" to if (isEditedDefault) cleanEn else def.labelEn,
                            "fallbackPreset" to if (isEditedDefault) cleanFallback else def.fallbackPreset,
                            "imageUrl" to if (isEditedDefault) cleanUrl else def.imageUrl,
                            "imageBase64" to if (isEditedDefault) cleanBase64 else def.imageBase64,
                            "sortOrder" to idx,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    maxOrder = idx + 1
                }
                if (existingCode.isNullOrBlank() || !updatedExisting) {
                    val code = existingCode?.trim()?.takeIf { it.isNotBlank() }
                        ?: generateUniqueCategoryCode(cleanMs, defaults.map { it.resolvedCode() }.toSet())
                    val docRef = db.collection(COLLECTION_NEWS_COVER_PRESETS).document(code)
                    docPath = docRef.path
                    batch.set(
                        docRef,
                        mapOf(
                            "code" to code,
                            "labelMs" to cleanMs,
                            "labelEn" to cleanEn,
                            "fallbackPreset" to cleanFallback,
                            "imageUrl" to cleanUrl,
                            "imageBase64" to cleanBase64,
                            "sortOrder" to maxOrder,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            } else if (!existingCode.isNullOrBlank()) {
                val cleanCode = existingCode.trim()
                val docRef = db.collection(COLLECTION_NEWS_COVER_PRESETS).document(cleanCode)
                docPath = docRef.path
                val existingDoc = existingSnap.documents.firstOrNull { it.id == cleanCode }
                if (existingDoc != null) {
                    docRef.update(
                        mapOf(
                            "labelMs" to cleanMs,
                            "labelEn" to cleanEn,
                            "fallbackPreset" to cleanFallback,
                            "imageUrl" to cleanUrl,
                            "imageBase64" to cleanBase64,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    val nextOrder = existingSnap.documents.size
                    docRef.set(
                        mapOf(
                            "code" to cleanCode,
                            "labelMs" to cleanMs,
                            "labelEn" to cleanEn,
                            "fallbackPreset" to cleanFallback,
                            "imageUrl" to cleanUrl,
                            "imageBase64" to cleanBase64,
                            "sortOrder" to nextOrder,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                val existingCodes = existingSnap.documents.map { it.id }.toSet()
                val newCode = generateUniqueCategoryCode(cleanMs, existingCodes)
                val maxSortOrder = existingSnap.documents.maxOfOrNull { doc ->
                    (doc.get("sortOrder") as? Number)?.toInt() ?: 0
                } ?: existingSnap.documents.size
                val docRef = db.collection(COLLECTION_NEWS_COVER_PRESETS).document(newCode)
                docPath = docRef.path
                docRef.set(
                    mapOf(
                        "code" to newCode,
                        "labelMs" to cleanMs,
                        "labelEn" to cleanEn,
                        "fallbackPreset" to cleanFallback,
                        "imageUrl" to cleanUrl,
                        "imageBase64" to cleanBase64,
                        "sortOrder" to (maxSortOrder + 1),
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNewsCoverPreset(code: String): Result<Unit> {
        var docPath = "$COLLECTION_NEWS_COVER_PRESETS/$code"
        return try {
            val uid = requireUserId()
            val cleanCode = code.trim()
            require(cleanCode.isNotBlank()) {
                AppLanguageManager.tr("Kod praset tidak sah.", "Invalid preset code.")
            }

            val defaults = CoverPreset.defaultPresetItems()
            val existingSnap = db.collection(COLLECTION_NEWS_COVER_PRESETS).get().await()
            if (existingSnap.isEmpty) {
                val remaining = defaults.filterNot { it.resolvedCode().equals(cleanCode, ignoreCase = true) }
                require(remaining.isNotEmpty()) {
                    AppLanguageManager.tr(
                        "Sekurang-kurangnya satu praset gambar mesti dikekalkan.",
                        "At least one cover preset must remain."
                    )
                }
                val batch = db.batch()
                remaining.forEachIndexed { idx, def ->
                    val defCode = def.resolvedCode()
                    batch.set(
                        db.collection(COLLECTION_NEWS_COVER_PRESETS).document(defCode),
                        mapOf(
                            "code" to defCode,
                            "labelMs" to def.labelMs,
                            "labelEn" to def.labelEn,
                            "fallbackPreset" to def.fallbackPreset,
                            "imageUrl" to def.imageUrl,
                            "imageBase64" to def.imageBase64,
                            "sortOrder" to idx,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            } else {
                val remainingDocs = existingSnap.documents.filterNot { it.id.equals(cleanCode, ignoreCase = true) }
                require(remainingDocs.isNotEmpty()) {
                    AppLanguageManager.tr(
                        "Sekurang-kurangnya satu praset gambar mesti dikekalkan.",
                        "At least one cover preset must remain."
                    )
                }
                val targetDoc = existingSnap.documents.firstOrNull { it.id.equals(cleanCode, ignoreCase = true) }
                val docRef = targetDoc?.reference ?: db.collection(COLLECTION_NEWS_COVER_PRESETS).document(cleanCode)
                docPath = docRef.path
                docRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- INFO TAB SECTIONS (/info_sections/{sectionId}) & ENTRIES (/info_entries/{entryId}) ---

    fun observeInfoSections(uid: String?): Flow<List<InfoSection>> {
        val defaults = InfoSection.defaultSections()
        return db.collection(COLLECTION_INFO_SECTIONS)
            .snapshots()
            .map { snapshot ->
                if (snapshot.documents.isEmpty()) {
                    defaults
                } else {
                    sortInfoSections(
                        snapshot.toObjects(
                            InfoSection::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).filter { it.resolvedCode().isNotBlank() }
                    ).ifEmpty { defaults }
                }
            }
            .catch { error ->
                logStreamErrorIfActive(uid, error, OperationType.LIST, COLLECTION_INFO_SECTIONS)
                emit(defaults)
            }
    }

    suspend fun saveInfoSection(
        existingCode: String?,
        titleMs: String,
        titleEn: String,
        descriptionMs: String,
        descriptionEn: String,
        sectionType: String = InfoSection.TYPE_LIST
    ): Result<Unit> {
        var docPath = COLLECTION_INFO_SECTIONS
        return try {
            val uid = requireUserId()
            val cleanTitleMs = titleMs.trim().take(80)
            val cleanTitleEn = titleEn.trim().ifBlank { cleanTitleMs }.take(80)
            val cleanDescMs = descriptionMs.trim().take(200)
            val cleanDescEn = descriptionEn.trim().ifBlank { cleanDescMs }.take(200)
            val normalizedType = if (sectionType.equals(InfoSection.TYPE_CHECKLIST, ignoreCase = true)) {
                InfoSection.TYPE_CHECKLIST
            } else {
                InfoSection.TYPE_LIST
            }

            require(cleanTitleMs.length in 1..80) {
                AppLanguageManager.tr(
                    "Tajuk item wajib diisi (1–80 aksara).",
                    "Item title is required (1–80 characters)."
                )
            }
            require(cleanTitleEn.length in 1..80) {
                AppLanguageManager.tr(
                    "Tajuk (Inggeris) mestilah 1–80 aksara.",
                    "English title must be 1–80 characters."
                )
            }

            val defaults = InfoSection.defaultSections()
            val existingSnap = db.collection(COLLECTION_INFO_SECTIONS).get().await()
            if (existingSnap.isEmpty) {
                val batch = db.batch()
                var maxOrder = 0
                var updatedExisting = false
                defaults.forEachIndexed { idx, def ->
                    val code = def.resolvedCode()
                    val docRef = db.collection(COLLECTION_INFO_SECTIONS).document(code)
                    val isEditedDefault = !existingCode.isNullOrBlank() && code.equals(existingCode, ignoreCase = true)
                    if (isEditedDefault) updatedExisting = true
                    batch.set(
                        docRef,
                        mapOf(
                            "code" to code,
                            "titleMs" to if (isEditedDefault) cleanTitleMs else def.titleMs,
                            "titleEn" to if (isEditedDefault) cleanTitleEn else def.titleEn,
                            "descriptionMs" to if (isEditedDefault) cleanDescMs else def.descriptionMs,
                            "descriptionEn" to if (isEditedDefault) cleanDescEn else def.descriptionEn,
                            "sectionType" to def.resolvedSectionType(),
                            "sortOrder" to idx,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    maxOrder = idx + 1
                }
                if (existingCode.isNullOrBlank() || !updatedExisting) {
                    val code = existingCode?.trim()?.takeIf { it.isNotBlank() }
                        ?: generateUniqueCategoryCode(cleanTitleMs, defaults.map { it.resolvedCode() }.toSet())
                    val docRef = db.collection(COLLECTION_INFO_SECTIONS).document(code)
                    docPath = docRef.path
                    batch.set(
                        docRef,
                        mapOf(
                            "code" to code,
                            "titleMs" to cleanTitleMs,
                            "titleEn" to cleanTitleEn,
                            "descriptionMs" to cleanDescMs,
                            "descriptionEn" to cleanDescEn,
                            "sectionType" to normalizedType,
                            "sortOrder" to maxOrder,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            } else if (!existingCode.isNullOrBlank()) {
                val cleanCode = existingCode.trim()
                val docRef = db.collection(COLLECTION_INFO_SECTIONS).document(cleanCode)
                docPath = docRef.path
                val existingDoc = existingSnap.documents.firstOrNull { it.id == cleanCode }
                if (existingDoc != null) {
                    docRef.update(
                        mapOf(
                            "titleMs" to cleanTitleMs,
                            "titleEn" to cleanTitleEn,
                            "descriptionMs" to cleanDescMs,
                            "descriptionEn" to cleanDescEn,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    val nextOrder = existingSnap.documents.size
                    docRef.set(
                        mapOf(
                            "code" to cleanCode,
                            "titleMs" to cleanTitleMs,
                            "titleEn" to cleanTitleEn,
                            "descriptionMs" to cleanDescMs,
                            "descriptionEn" to cleanDescEn,
                            "sectionType" to normalizedType,
                            "sortOrder" to nextOrder,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                val existingCodes = existingSnap.documents.map { it.id }.toSet()
                val newCode = generateUniqueCategoryCode(cleanTitleMs, existingCodes)
                val maxSortOrder = existingSnap.documents.maxOfOrNull { doc ->
                    (doc.get("sortOrder") as? Number)?.toInt() ?: 0
                } ?: existingSnap.documents.size
                val docRef = db.collection(COLLECTION_INFO_SECTIONS).document(newCode)
                docPath = docRef.path
                docRef.set(
                    mapOf(
                        "code" to newCode,
                        "titleMs" to cleanTitleMs,
                        "titleEn" to cleanTitleEn,
                        "descriptionMs" to cleanDescMs,
                        "descriptionEn" to cleanDescEn,
                        "sectionType" to normalizedType,
                        "sortOrder" to (maxSortOrder + 1),
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteInfoSection(code: String): Result<Unit> {
        var docPath = "$COLLECTION_INFO_SECTIONS/$code"
        return try {
            val uid = requireUserId()
            val cleanCode = code.trim()
            require(cleanCode.isNotBlank()) {
                AppLanguageManager.tr("Kod senarai info tidak sah.", "Invalid info list code.")
            }

            val defaults = InfoSection.defaultSections()
            val existingSnap = db.collection(COLLECTION_INFO_SECTIONS).get().await()
            if (existingSnap.isEmpty) {
                val remaining = defaults.filterNot { it.resolvedCode().equals(cleanCode, ignoreCase = true) }
                require(remaining.isNotEmpty()) {
                    AppLanguageManager.tr(
                        "Sekurang-kurangnya satu item senarai info mesti dikekalkan.",
                        "At least one info list item must remain."
                    )
                }
                val batch = db.batch()
                remaining.forEachIndexed { idx, def ->
                    val defCode = def.resolvedCode()
                    batch.set(
                        db.collection(COLLECTION_INFO_SECTIONS).document(defCode),
                        mapOf(
                            "code" to defCode,
                            "titleMs" to def.titleMs,
                            "titleEn" to def.titleEn,
                            "descriptionMs" to def.descriptionMs,
                            "descriptionEn" to def.descriptionEn,
                            "sectionType" to def.resolvedSectionType(),
                            "sortOrder" to idx,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            } else {
                val remainingDocs = existingSnap.documents.filterNot { it.id.equals(cleanCode, ignoreCase = true) }
                require(remainingDocs.isNotEmpty()) {
                    AppLanguageManager.tr(
                        "Sekurang-kurangnya satu item senarai info mesti dikekalkan.",
                        "At least one info list item must remain."
                    )
                }
                val targetDoc = existingSnap.documents.firstOrNull { it.id.equals(cleanCode, ignoreCase = true) }
                val resolvedId = targetDoc?.id ?: cleanCode
                val docRef = targetDoc?.reference ?: db.collection(COLLECTION_INFO_SECTIONS).document(resolvedId)
                docPath = docRef.path
                val childEntries = db.collection(COLLECTION_INFO_ENTRIES)
                    .whereEqualTo("sectionId", resolvedId)
                    .get()
                    .await()
                val childChecklistItems = db.collection(COLLECTION_INFO_CHECKLIST_ITEMS)
                    .whereEqualTo("sectionId", resolvedId)
                    .get()
                    .await()
                val refsToDelete = buildList {
                    add(docRef)
                    childEntries.documents.forEach { add(it.reference) }
                    childChecklistItems.documents.forEach { add(it.reference) }
                }
                refsToDelete.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it) }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reorderInfoSections(orderedCodes: List<String>): Result<Unit> {
        val docPath = COLLECTION_INFO_SECTIONS
        return try {
            val uid = requireUserId()
            val normalizedOrder = orderedCodes.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            if (normalizedOrder.isEmpty()) return Result.success(Unit)

            val orderIndexByCode = normalizedOrder.withIndex().associate { (idx, code) -> code.uppercase() to idx }
            val existingSnap = db.collection(COLLECTION_INFO_SECTIONS).get().await()

            if (existingSnap.isEmpty) {
                val sortedDefaults = InfoSection.defaultSections().sortedWith(
                    compareBy<InfoSection> { orderIndexByCode[it.resolvedCode().uppercase()] ?: Int.MAX_VALUE }
                        .thenBy { it.sortOrder }
                )
                val batch = db.batch()
                sortedDefaults.forEachIndexed { idx, def ->
                    val code = def.resolvedCode()
                    batch.set(
                        db.collection(COLLECTION_INFO_SECTIONS).document(code),
                        mapOf(
                            "code" to code,
                            "titleMs" to def.titleMs,
                            "titleEn" to def.titleEn,
                            "descriptionMs" to def.descriptionMs,
                            "descriptionEn" to def.descriptionEn,
                            "sectionType" to def.resolvedSectionType(),
                            "sortOrder" to idx,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            } else {
                val sortedDocs = existingSnap.documents.sortedWith(
                    compareBy<DocumentSnapshot> { doc ->
                        val docCode = (doc.getString("code")?.takeIf { it.isNotBlank() } ?: doc.id).uppercase()
                        orderIndexByCode[docCode] ?: Int.MAX_VALUE
                    }.thenBy { doc ->
                        (doc.get("sortOrder") as? Number)?.toInt() ?: Int.MAX_VALUE
                    }
                )
                sortedDocs.chunked(400).forEachIndexed { chunkIdx, chunk ->
                    val batch = db.batch()
                    chunk.forEachIndexed { localIdx, doc ->
                        val newOrder = (chunkIdx * 400 + localIdx).coerceIn(0, 100_000)
                        batch.update(
                            doc.reference,
                            mapOf(
                                "sortOrder" to newOrder,
                                "updatedBy" to uid,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeInfoEntries(uid: String?): Flow<List<InfoEntry>> =
        db.collection(COLLECTION_INFO_ENTRIES)
            .snapshots()
            .map { snapshot ->
                sortInfoEntriesOldToNew(
                    snapshot.toObjects(
                        InfoEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                )
            }
            .catch { error ->
                logStreamErrorIfActive(uid, error, OperationType.LIST, COLLECTION_INFO_ENTRIES)
                throw error
            }

    suspend fun saveInfoEntry(
        existingId: String?,
        sectionId: String,
        title: String,
        subtitle: String?,
        content: String,
        pinned: Boolean
    ): Result<Unit> {
        var docPath = COLLECTION_INFO_ENTRIES
        return try {
            val uid = requireUserId()
            val cleanSectionId = sectionId.trim().take(40)
            val cleanTitle = title.trim().take(160)
            val cleanSubtitle = subtitle?.trim()?.take(160)?.takeIf { it.isNotEmpty() }
            val cleanContent = content.trimEnd().take(12000)

            require(cleanSectionId.isNotBlank()) {
                AppLanguageManager.tr("Seksyen info tidak sah.", "Invalid info section.")
            }
            require(cleanTitle.length in 1..160) {
                AppLanguageManager.tr(
                    "Tajuk entri wajib diisi (1–160 aksara).",
                    "Title is required (1–160 characters)."
                )
            }
            require(cleanContent.isNotBlank() && cleanContent.length <= 12000) {
                AppLanguageManager.tr(
                    "Lirik / kandungan wajib diisi (1–12000 aksara).",
                    "Lyrics / content is required (1–12000 characters)."
                )
            }

            if (existingId.isNullOrBlank()) {
                val docRef = db.collection(COLLECTION_INFO_ENTRIES).document()
                docPath = docRef.path
                val batch = db.batch()
                val notifRef = db.collection("notification_events").document()
                batch.set(
                    docRef,
                    mapOf(
                        "sectionId" to cleanSectionId,
                        "title" to cleanTitle,
                        "subtitle" to cleanSubtitle,
                        "content" to cleanContent,
                        "pinned" to pinned,
                        "authorId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    notifRef,
                    buildNotificationEventPayload(
                        title = AppLanguageManager.tr("Info Baharu: $cleanTitle", "New Info: $cleanTitle"),
                        body = cleanSubtitle ?: cleanContent.replace('\n', ' ').trim().take(200),
                        eventType = BulletinNotificationManager.TYPE_INFO,
                        targetId = docRef.id,
                        topic = BulletinNotificationManager.TOPIC_INFO,
                        authorId = uid
                    )
                )
                batch.commit().await()
            } else {
                val docRef = db.collection(COLLECTION_INFO_ENTRIES).document(existingId.trim())
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "subtitle" to cleanSubtitle,
                        "content" to cleanContent,
                        "pinned" to pinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveInfoEntriesBatch(
        sectionId: String,
        entries: List<ParsedLyricDraft>,
        startingSortOrder: Int
    ): Result<Int> {
        val cleanSectionId = sectionId.trim().take(40)
        val docPath = COLLECTION_INFO_ENTRIES
        return try {
            val uid = requireUserId()
            require(cleanSectionId.isNotBlank()) {
                AppLanguageManager.tr("Seksyen info tidak sah.", "Invalid info section.")
            }

            val validEntries = entries.mapNotNull { draft ->
                val cleanTitle = draft.title.trim().take(160)
                val cleanSubtitle = draft.subtitle?.trim()?.take(160)?.takeIf { it.isNotEmpty() }
                val cleanContent = draft.content.trimEnd().take(12000)
                if (cleanTitle.isBlank() || cleanContent.isBlank()) {
                    null
                } else {
                    ParsedLyricDraft(
                        title = cleanTitle,
                        subtitle = cleanSubtitle,
                        content = cleanContent
                    )
                }
            }

            require(validEntries.isNotEmpty()) {
                AppLanguageManager.tr(
                    "Tiada lirik atau kandungan yang sah untuk diimport.",
                    "No valid lyrics or entries to import."
                )
            }

            val baseOrder = startingSortOrder.coerceAtLeast(0)
            validEntries.chunked(400).forEachIndexed { chunkIdx, chunk ->
                val batch = db.batch()
                chunk.forEachIndexed { localIdx, draft ->
                    val docRef = db.collection(COLLECTION_INFO_ENTRIES).document()
                    val sortOrder = (baseOrder + chunkIdx * 400 + localIdx).coerceIn(0, 1_000_000)
                    batch.set(
                        docRef,
                        mapOf(
                            "sectionId" to cleanSectionId,
                            "title" to draft.title,
                            "subtitle" to draft.subtitle,
                            "content" to draft.content,
                            "pinned" to false,
                            "sortOrder" to sortOrder,
                            "authorId" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }

            runCatching {
                val notifRef = db.collection("notification_events").document()
                val firstTitle = validEntries.firstOrNull()?.title.orEmpty()
                val count = validEntries.size
                notifRef.set(
                    buildNotificationEventPayload(
                        title = AppLanguageManager.tr(
                            "$count Info / Lirik Baharu Ditambah",
                            "$count New Info / Lyrics Added"
                        ),
                        body = if (firstTitle.isNotBlank()) firstTitle else cleanSectionId,
                        eventType = BulletinNotificationManager.TYPE_INFO,
                        targetId = cleanSectionId,
                        topic = BulletinNotificationManager.TOPIC_INFO,
                        authorId = uid
                    )
                ).await()
            }

            Result.success(validEntries.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteInfoEntry(entryId: String): Result<Unit> {
        val cleanId = entryId.trim()
        val docPath = "$COLLECTION_INFO_ENTRIES/$cleanId"
        return try {
            requireUserId()
            require(cleanId.isNotBlank()) {
                AppLanguageManager.tr("ID entri tidak sah.", "Invalid entry ID.")
            }
            db.collection(COLLECTION_INFO_ENTRIES).document(cleanId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reorderInfoEntries(sectionId: String, orderedEntryIds: List<String>): Result<Unit> {
        val cleanSectionId = sectionId.trim()
        val docPath = COLLECTION_INFO_ENTRIES
        return try {
            requireUserId()
            require(cleanSectionId.isNotBlank()) {
                AppLanguageManager.tr("Seksyen info tidak sah.", "Invalid info section.")
            }
            val cleanOrder = orderedEntryIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            if (cleanOrder.isEmpty()) return Result.success(Unit)

            val orderIndexById = cleanOrder.withIndex().associate { (idx, id) -> id to idx }
            val sectionDocs = db.collection(COLLECTION_INFO_ENTRIES)
                .whereEqualTo("sectionId", cleanSectionId)
                .get()
                .await()
                .documents
            if (sectionDocs.isEmpty()) return Result.success(Unit)

            val sortedDocs = sectionDocs.sortedWith(
                compareBy<DocumentSnapshot> { orderIndexById[it.id] ?: Int.MAX_VALUE }
                    .thenBy { (it.get("sortOrder") as? Number)?.toInt() ?: Int.MAX_VALUE }
            )
            sortedDocs.chunked(400).forEachIndexed { chunkIdx, chunk ->
                val batch = db.batch()
                chunk.forEachIndexed { localIdx, doc ->
                    val newOrder = (chunkIdx * 400 + localIdx).coerceIn(0, 1_000_000)
                    batch.update(
                        doc.reference,
                        mapOf(
                            "sortOrder" to newOrder,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeChecklistItems(uid: String?): Flow<List<InfoChecklistItem>> =
        db.collection(COLLECTION_INFO_CHECKLIST_ITEMS)
            .snapshots()
            .map { snapshot ->
                sortChecklistItemsOldToNew(
                    snapshot.toObjects(
                        InfoChecklistItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                )
            }
            .catch { error ->
                logStreamErrorIfActive(uid, error, OperationType.LIST, COLLECTION_INFO_CHECKLIST_ITEMS)
                throw error
            }

    suspend fun createChecklistWithItems(
        titleMs: String,
        titleEn: String,
        descriptionMs: String,
        descriptionEn: String,
        items: List<ChecklistDraftItem>
    ): Result<Unit> {
        var docPath = COLLECTION_INFO_SECTIONS
        return try {
            val uid = requireUserId()
            val cleanTitleMs = titleMs.trim().take(80)
            val cleanTitleEn = titleEn.trim().ifBlank { cleanTitleMs }.take(80)
            val cleanDescMs = descriptionMs.trim().take(200)
            val cleanDescEn = descriptionEn.trim().ifBlank { cleanDescMs }.take(200)

            require(cleanTitleMs.length in 1..80) {
                AppLanguageManager.tr(
                    "Tajuk checklist wajib diisi (1–80 aksara).",
                    "Checklist title is required (1–80 characters)."
                )
            }

            val cleanItems = items.mapNotNull { draft ->
                val cleanItemTitle = draft.title.trim().take(160)
                if (cleanItemTitle.isEmpty()) null
                else ChecklistDraftItem(
                    title = cleanItemTitle,
                    note = draft.note?.trim()?.take(300)?.takeIf { it.isNotEmpty() },
                    checked = draft.checked
                )
            }

            val existingSnap = db.collection(COLLECTION_INFO_SECTIONS).get().await()
            val defaults = InfoSection.defaultSections()
            val writes = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any?>>>()

            val newCode: String
            if (existingSnap.isEmpty) {
                defaults.forEachIndexed { idx, def ->
                    val defCode = def.resolvedCode()
                    writes += db.collection(COLLECTION_INFO_SECTIONS).document(defCode) to mapOf(
                        "code" to defCode,
                        "titleMs" to def.titleMs,
                        "titleEn" to def.titleEn,
                        "descriptionMs" to def.descriptionMs,
                        "descriptionEn" to def.descriptionEn,
                        "sectionType" to def.resolvedSectionType(),
                        "sortOrder" to idx,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }
                newCode = generateUniqueCategoryCode(cleanTitleMs, defaults.map { it.resolvedCode() }.toSet())
                val sectionRef = db.collection(COLLECTION_INFO_SECTIONS).document(newCode)
                docPath = sectionRef.path
                writes += sectionRef to mapOf(
                    "code" to newCode,
                    "titleMs" to cleanTitleMs,
                    "titleEn" to cleanTitleEn,
                    "descriptionMs" to cleanDescMs,
                    "descriptionEn" to cleanDescEn,
                    "sectionType" to InfoSection.TYPE_CHECKLIST,
                    "sortOrder" to defaults.size,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                val existingCodes = existingSnap.documents.map { it.id }.toSet()
                newCode = generateUniqueCategoryCode(cleanTitleMs, existingCodes)
                val maxSortOrder = existingSnap.documents.maxOfOrNull { doc ->
                    (doc.get("sortOrder") as? Number)?.toInt() ?: 0
                } ?: existingSnap.documents.size
                val sectionRef = db.collection(COLLECTION_INFO_SECTIONS).document(newCode)
                docPath = sectionRef.path
                writes += sectionRef to mapOf(
                    "code" to newCode,
                    "titleMs" to cleanTitleMs,
                    "titleEn" to cleanTitleEn,
                    "descriptionMs" to cleanDescMs,
                    "descriptionEn" to cleanDescEn,
                    "sectionType" to InfoSection.TYPE_CHECKLIST,
                    "sortOrder" to (maxSortOrder + 1),
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }

            cleanItems.forEachIndexed { idx, draft ->
                val itemRef = db.collection(COLLECTION_INFO_CHECKLIST_ITEMS).document()
                writes += itemRef to mapOf(
                    "sectionId" to newCode,
                    "title" to draft.title,
                    "note" to draft.note,
                    "checked" to draft.checked,
                    "sortOrder" to idx.coerceIn(0, 1_000_000),
                    "authorId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }

            val notifRef = db.collection("notification_events").document()
            writes += notifRef to buildNotificationEventPayload(
                title = AppLanguageManager.tr(
                    "Checklist Baharu: $cleanTitleMs",
                    "New Checklist: $cleanTitleEn"
                ),
                body = cleanDescMs.ifBlank { "${cleanItems.size} item" },
                eventType = BulletinNotificationManager.TYPE_INFO,
                targetId = newCode,
                topic = BulletinNotificationManager.TOPIC_INFO,
                authorId = uid
            )

            writes.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, payload) ->
                    batch.set(ref, payload)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveChecklistItem(
        existingId: String?,
        sectionId: String,
        title: String,
        note: String?,
        checked: Boolean,
        sortOrder: Int = 0
    ): Result<Unit> {
        var docPath = COLLECTION_INFO_CHECKLIST_ITEMS
        return try {
            val uid = requireUserId()
            val cleanSectionId = sectionId.trim().take(40)
            val cleanTitle = title.trim().take(160)
            val cleanNote = note?.trim()?.take(300)?.takeIf { it.isNotEmpty() }

            require(cleanSectionId.isNotBlank()) {
                AppLanguageManager.tr("Seksyen checklist tidak sah.", "Invalid checklist section.")
            }
            require(cleanTitle.length in 1..160) {
                AppLanguageManager.tr(
                    "Tajuk item checklist wajib diisi (1–160 aksara).",
                    "Checklist item title is required (1–160 characters)."
                )
            }

            if (existingId.isNullOrBlank()) {
                val docRef = db.collection(COLLECTION_INFO_CHECKLIST_ITEMS).document()
                docPath = docRef.path
                docRef.set(
                    mapOf(
                        "sectionId" to cleanSectionId,
                        "title" to cleanTitle,
                        "note" to cleanNote,
                        "checked" to checked,
                        "sortOrder" to sortOrder.coerceIn(0, 1_000_000),
                        "authorId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = db.collection(COLLECTION_INFO_CHECKLIST_ITEMS).document(existingId.trim())
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "note" to cleanNote,
                        "checked" to checked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleChecklistItemChecked(itemId: String, checked: Boolean): Result<Unit> {
        val cleanId = itemId.trim()
        val docPath = "$COLLECTION_INFO_CHECKLIST_ITEMS/$cleanId"
        return try {
            requireUserId()
            require(cleanId.isNotBlank()) {
                AppLanguageManager.tr("ID item checklist tidak sah.", "Invalid checklist item ID.")
            }
            db.collection(COLLECTION_INFO_CHECKLIST_ITEMS).document(cleanId)
                .update(
                    mapOf(
                        "checked" to checked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resetChecklistSection(sectionId: String): Result<Unit> {
        val cleanSectionId = sectionId.trim()
        val docPath = COLLECTION_INFO_CHECKLIST_ITEMS
        return try {
            requireUserId()
            require(cleanSectionId.isNotBlank()) {
                AppLanguageManager.tr("Seksyen checklist tidak sah.", "Invalid checklist section.")
            }
            val checkedDocs = db.collection(COLLECTION_INFO_CHECKLIST_ITEMS)
                .whereEqualTo("sectionId", cleanSectionId)
                .get()
                .await()
                .documents
                .filter { it.getBoolean("checked") == true }
            if (checkedDocs.isNotEmpty()) {
                checkedDocs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { doc ->
                        batch.update(
                            doc.reference,
                            mapOf(
                                "checked" to false,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteChecklistItem(itemId: String): Result<Unit> {
        val cleanId = itemId.trim()
        val docPath = "$COLLECTION_INFO_CHECKLIST_ITEMS/$cleanId"
        return try {
            requireUserId()
            require(cleanId.isNotBlank()) {
                AppLanguageManager.tr("ID item checklist tidak sah.", "Invalid checklist item ID.")
            }
            db.collection(COLLECTION_INFO_CHECKLIST_ITEMS).document(cleanId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- PERBINCANGAN KOMUNITI ALA REDDIT (DISCUSSIONS & MULTI-LAYER REPLIES) ---

    fun observeDiscussions(uid: String?, isAdmin: Boolean, isBootstrappedAdmin: Boolean): Flow<List<DiscussionPost>> = flow {
        val path = COLLECTION_DISCUSSIONS
        val sourceFlow: Flow<List<DiscussionPost>> = when {
            !uid.isNullOrBlank() && isAdmin && isBootstrappedAdmin -> {
                db.collection(COLLECTION_DISCUSSIONS).snapshots().map { snapshot ->
                    snapshot.toObjects(
                        DiscussionPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            !uid.isNullOrBlank() -> {
                val publishedFlow = db.collection(COLLECTION_DISCUSSIONS)
                    .whereEqualTo("published", true)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            DiscussionPost::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                val ownFlow = db.collection(COLLECTION_DISCUSSIONS)
                    .whereEqualTo("authorId", uid)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            DiscussionPost::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                combine(publishedFlow, ownFlow) { pub, own ->
                    (pub + own).associateBy { it.id }.values.toList()
                }
            }
            else -> {
                db.collection(COLLECTION_DISCUSSIONS)
                    .whereEqualTo("published", true)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            DiscussionPost::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
            }
        }
        emitAll(
            sourceFlow
                .map { list ->
                    list.sortedByDescending { it.createdAt ?: it.updatedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun getDiscussionReplyCount(discussionId: String): Int? {
        val cleanId = discussionId.trim()
        if (cleanId.isBlank()) return null
        return try {
            db.collection(COLLECTION_DISCUSSIONS)
                .document(cleanId)
                .collection("replies")
                .count()
                .get(AggregateSource.SERVER)
                .await()
                .count
                .toInt()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private val allowedDiscussionFileMimes = setOf(
        "application/pdf",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "text/plain"
    )

    private suspend fun writeDiscussionFileChunks(
        chunksCollection: com.google.firebase.firestore.CollectionReference,
        authorId: String,
        chunks: List<String>
    ) {
        if (chunks.isEmpty()) return
        // Commit small batches (~6 chunks x 650 KB ≈ 3.9 MB) to stay safely under Firestore's 10 MiB WriteBatch HTTP limit
        chunks.chunked(DISCUSSION_CHUNK_WRITE_BATCH_DOCS).forEachIndexed { batchIdx, group ->
            val batch = db.batch()
            group.forEachIndexed { offset, chunkData ->
                val chunkIndex = batchIdx * DISCUSSION_CHUNK_WRITE_BATCH_DOCS + offset
                val docRef = chunksCollection.document(chunkIndex.toString())
                batch.set(
                    docRef,
                    mapOf(
                        "index" to chunkIndex,
                        "data" to chunkData,
                        "authorId" to authorId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }
    }

    private suspend fun deleteDocRefsInBatches(
        refs: List<com.google.firebase.firestore.DocumentReference>
    ) {
        if (refs.isEmpty()) return
        refs.chunked(450).forEach { group ->
            val batch = db.batch()
            group.forEach { batch.delete(it) }
            batch.commit().await()
        }
    }

    private suspend fun clearStaleDiscussionFileChunks(
        chunksCollection: com.google.firebase.firestore.CollectionReference,
        keepCount: Int = 0
    ) {
        val docs = runCatching { chunksCollection.get().await().documents }.getOrDefault(emptyList())
        if (docs.isEmpty()) return
        val toDelete = docs.mapNotNull { doc ->
            val idx = doc.getLong("index")?.toInt() ?: doc.id.toIntOrNull()
            if (keepCount <= 0 || idx == null || idx >= keepCount) doc.reference else null
        }
        deleteDocRefsInBatches(toDelete)
    }

    suspend fun loadDiscussionFileBase64(
        discussionId: String,
        replyId: String? = null
    ): Result<String> {
        val cleanDiscussionId = discussionId.trim()
        val cleanReplyId = replyId?.trim()?.takeIf { it.isNotBlank() }
        val chunksPath = if (cleanReplyId == null) {
            "$COLLECTION_DISCUSSIONS/$cleanDiscussionId/file_chunks"
        } else {
            "$COLLECTION_DISCUSSIONS/$cleanDiscussionId/replies/$cleanReplyId/file_chunks"
        }
        return try {
            require(cleanDiscussionId.isNotBlank()) {
                AppLanguageManager.tr("ID perbincangan tidak sah.", "Invalid discussion ID.")
            }
            val discussionRef = db.collection(COLLECTION_DISCUSSIONS).document(cleanDiscussionId)
            val chunksCollection = if (cleanReplyId == null) {
                discussionRef.collection("file_chunks")
            } else {
                discussionRef.collection("replies").document(cleanReplyId).collection("file_chunks")
            }
            val snapshots = chunksCollection.get().await().documents
            if (snapshots.isEmpty()) {
                return Result.failure(
                    IllegalStateException(
                        AppLanguageManager.tr(
                            "Kandungan fail lampiran tidak dijumpai.",
                            "Attached file content not found."
                        )
                    )
                )
            }
            val ordered = snapshots
                .mapNotNull { doc ->
                    val idx = doc.getLong("index")?.toInt() ?: doc.id.toIntOrNull() ?: return@mapNotNull null
                    val data = doc.getString("data") ?: return@mapNotNull null
                    idx to data
                }
                .sortedBy { it.first }
            val combined = buildString {
                ordered.forEach { append(it.second) }
            }
            if (combined.isBlank()) {
                return Result.failure(
                    IllegalStateException(
                        AppLanguageManager.tr("Fail lampiran kosong.", "Attached file is empty.")
                    )
                )
            }
            Result.success(combined)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, chunksPath)
            Result.failure(e)
        }
    }

    suspend fun createDiscussionPost(
        title: String,
        content: String,
        authorName: String,
        imageBase64: String?,
        fileName: String? = null,
        fileMimeType: String? = null,
        fileSizeBytes: Long? = null,
        fileBase64: String? = null
    ): Result<String> {
        var docPath = COLLECTION_DISCUSSIONS
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanContent = content.trim()
            val cleanAuthor = authorName.trim().ifBlank { "Jemaat SIB Toburon" }.take(80)
            val cleanBase64 = imageBase64?.takeIf { it.isNotBlank() }
            val cleanFileBase64 = fileBase64?.takeIf { it.isNotBlank() }
            val cleanFileName = if (cleanFileBase64 != null) fileName?.trim()?.take(180)?.takeIf { it.isNotBlank() } else null
            val cleanFileMime = if (cleanFileBase64 != null) fileMimeType?.trim()?.takeIf { it in allowedDiscussionFileMimes } else null
            val cleanFileSize = if (cleanFileBase64 != null) fileSizeBytes?.takeIf { it > 0L } else null

            require(cleanTitle.length >= 3) {
                AppLanguageManager.tr(
                    "Tajuk perbincangan mestilah sekurang-kurangnya 3 aksara.",
                    "Discussion title must be at least 3 characters."
                )
            }
            if (cleanFileBase64 != null) {
                require(cleanFileName != null && cleanFileMime != null) {
                    AppLanguageManager.tr(
                        "Hanya fail PDF, DOCX, PPTX, atau TXT dibenarkan.",
                        "Only PDF, DOCX, PPTX, or TXT files are allowed."
                    )
                }
            }
            require(cleanContent.isNotEmpty() || cleanBase64 != null || cleanFileBase64 != null) {
                AppLanguageManager.tr(
                    "Sila masukkan mesej, pautan, gambar, atau fail PDF/DOCX/PPTX/TXT.",
                    "Please enter text, a link, an image, or a PDF/DOCX/PPTX/TXT file."
                )
            }

            val baseInlineBytes = cleanTitle.toByteArray(Charsets.UTF_8).size +
                cleanContent.toByteArray(Charsets.UTF_8).size +
                (cleanBase64?.length ?: 0)
            val shouldChunkFile = cleanFileBase64 != null &&
                (baseInlineBytes + cleanFileBase64.length) > DISCUSSION_INLINE_PAYLOAD_LIMIT
            val fileChunks = if (shouldChunkFile && cleanFileBase64 != null) {
                cleanFileBase64.chunked(DISCUSSION_FILE_CHUNK_SIZE)
            } else {
                emptyList()
            }
            val inlineFileBase64 = if (shouldChunkFile) null else cleanFileBase64
            require(baseInlineBytes + (inlineFileBase64?.length ?: 0) <= DISCUSSION_MAX_SINGLE_DOC_BYTES) {
                AppLanguageManager.tr(
                    "Teks dan gambar terlalu besar untuk satu mesej. Sila pendekkan teks atau gunakan gambar lebih kecil.",
                    "Text and image are too large for a single post. Please shorten the text or use a smaller image."
                )
            }

            val docRef = db.collection(COLLECTION_DISCUSSIONS).document()
            docPath = docRef.path
            val payload = mapOf<String, Any?>(
                "title" to cleanTitle,
                "content" to cleanContent,
                "authorId" to uid,
                "authorName" to cleanAuthor,
                "imageBase64" to cleanBase64,
                "fileName" to cleanFileName,
                "fileMimeType" to cleanFileMime,
                "fileSizeBytes" to cleanFileSize,
                "fileBase64" to inlineFileBase64,
                "fileChunkCount" to fileChunks.size,
                "likesCount" to 0L,
                "edited" to false,
                "published" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val notifRef = db.collection("notification_events").document()
            val postPreview = cleanContent.replace('\n', ' ').trim().ifBlank {
                cleanFileName ?: AppLanguageManager.tr(
                    "Foto baharu dikongsi dalam perbincangan.",
                    "A new photo was shared in the discussion."
                )
            }
            val notifPayload = buildNotificationEventPayload(
                title = AppLanguageManager.tr(
                    "Perbincangan Baharu: $cleanTitle",
                    "New Discussion: $cleanTitle"
                ),
                body = "$cleanAuthor: $postPreview",
                eventType = BulletinNotificationManager.TYPE_DISCUSSION,
                targetId = docRef.id,
                topic = BulletinNotificationManager.TOPIC_DISCUSSIONS,
                authorId = uid
            )

            if (fileChunks.isEmpty()) {
                val batch = db.batch()
                batch.set(docRef, payload)
                batch.set(notifRef, notifPayload)
                batch.commit().await()
            } else {
                docRef.set(payload).await()
                try {
                    writeDiscussionFileChunks(docRef.collection("file_chunks"), uid, fileChunks)
                } catch (chunkErr: Exception) {
                    runCatching {
                        clearStaleDiscussionFileChunks(docRef.collection("file_chunks"), 0)
                        docRef.delete().await()
                    }
                    throw chunkErr
                }
                runCatching { notifRef.set(notifPayload).await() }
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDiscussionPost(
        discussionId: String,
        title: String,
        content: String,
        imageBase64: String?,
        fileName: String? = null,
        fileMimeType: String? = null,
        fileSizeBytes: Long? = null,
        fileBase64: String? = null,
        existingFileChunkCount: Int = 0
    ): Result<Unit> {
        val cleanId = discussionId.trim()
        val docPath = "$COLLECTION_DISCUSSIONS/$cleanId"
        return try {
            val uid = requireUserId()
            require(cleanId.isNotBlank()) {
                AppLanguageManager.tr("ID perbincangan tidak sah.", "Invalid discussion ID.")
            }
            val cleanTitle = title.trim()
            val cleanContent = content.trim()
            val cleanBase64 = imageBase64?.takeIf { it.isNotBlank() }
            val cleanFileBase64 = fileBase64?.takeIf { it.isNotBlank() }
            val keepingExistingChunks = cleanFileBase64 == null &&
                existingFileChunkCount > 0 &&
                !fileName.isNullOrBlank() &&
                fileMimeType?.trim() in allowedDiscussionFileMimes
            val hasFile = cleanFileBase64 != null || keepingExistingChunks
            val cleanFileName = if (hasFile) fileName?.trim()?.take(180)?.takeIf { it.isNotBlank() } else null
            val cleanFileMime = if (hasFile) fileMimeType?.trim()?.takeIf { it in allowedDiscussionFileMimes } else null
            val cleanFileSize = if (hasFile) fileSizeBytes?.takeIf { it > 0L } else null

            require(cleanTitle.length >= 3) {
                AppLanguageManager.tr(
                    "Tajuk perbincangan mestilah sekurang-kurangnya 3 aksara.",
                    "Discussion title must be at least 3 characters."
                )
            }
            if (hasFile) {
                require(cleanFileName != null && cleanFileMime != null) {
                    AppLanguageManager.tr(
                        "Hanya fail PDF, DOCX, PPTX, atau TXT dibenarkan.",
                        "Only PDF, DOCX, PPTX, or TXT files are allowed."
                    )
                }
            }
            require(cleanContent.isNotEmpty() || cleanBase64 != null || hasFile) {
                AppLanguageManager.tr(
                    "Perbincangan mesti mempunyai teks, gambar, atau fail.",
                    "Discussion must contain text, an image, or a file."
                )
            }

            val baseInlineBytes = cleanTitle.toByteArray(Charsets.UTF_8).size +
                cleanContent.toByteArray(Charsets.UTF_8).size +
                (cleanBase64?.length ?: 0)
            val shouldChunkNewFile = cleanFileBase64 != null &&
                (baseInlineBytes + cleanFileBase64.length) > DISCUSSION_INLINE_PAYLOAD_LIMIT
            require(baseInlineBytes + (if (cleanFileBase64 != null && !shouldChunkNewFile) cleanFileBase64.length else 0) <= DISCUSSION_MAX_SINGLE_DOC_BYTES) {
                AppLanguageManager.tr(
                    "Teks dan gambar terlalu besar untuk satu mesej. Sila pendekkan teks atau gunakan gambar lebih kecil.",
                    "Text and image are too large for a single post. Please shorten the text or use a smaller image."
                )
            }

            val docRef = db.collection(COLLECTION_DISCUSSIONS).document(cleanId)
            val chunksCollection = docRef.collection("file_chunks")

            val (inlineFileBase64, newChunkCount) = when {
                cleanFileBase64 != null -> {
                    if (shouldChunkNewFile) {
                        val fileChunks = cleanFileBase64.chunked(DISCUSSION_FILE_CHUNK_SIZE)
                        writeDiscussionFileChunks(chunksCollection, uid, fileChunks)
                        clearStaleDiscussionFileChunks(chunksCollection, fileChunks.size)
                        null to fileChunks.size
                    } else {
                        clearStaleDiscussionFileChunks(chunksCollection, 0)
                        cleanFileBase64 to 0
                    }
                }
                keepingExistingChunks -> null to existingFileChunkCount
                else -> {
                    clearStaleDiscussionFileChunks(chunksCollection, 0)
                    null to 0
                }
            }

            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "content" to cleanContent,
                    "imageBase64" to cleanBase64,
                    "fileName" to cleanFileName,
                    "fileMimeType" to cleanFileMime,
                    "fileSizeBytes" to cleanFileSize,
                    "fileBase64" to inlineFileBase64,
                    "fileChunkCount" to newChunkCount,
                    "edited" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDiscussionPost(discussionId: String): Result<Unit> {
        val cleanId = discussionId.trim()
        val docPath = "$COLLECTION_DISCUSSIONS/$cleanId"
        return try {
            requireUserId()
            require(cleanId.isNotBlank()) {
                AppLanguageManager.tr("ID perbincangan tidak sah.", "Invalid discussion ID.")
            }
            val discussionRef = db.collection(COLLECTION_DISCUSSIONS).document(cleanId)
            val replyDocs = runCatching {
                discussionRef.collection("replies").get().await().documents
            }.getOrDefault(emptyList())
            val postChunkDocs = runCatching {
                discussionRef.collection("file_chunks").get().await().documents
            }.getOrDefault(emptyList())
            val replyChunkDocs = buildList {
                replyDocs.forEach { replyDoc ->
                    val chunkCount = replyDoc.getLong("fileChunkCount") ?: 0L
                    if (chunkCount > 0L) {
                        val chunks = runCatching {
                            replyDoc.reference.collection("file_chunks").get().await().documents
                        }.getOrDefault(emptyList())
                        addAll(chunks)
                    }
                }
            }

            val subRefs = buildList {
                addAll(replyChunkDocs.map { it.reference })
                addAll(replyDocs.map { it.reference })
                addAll(postChunkDocs.map { it.reference })
            }

            // Delete parent discussion + first chunk of subdocs together so !existsAfter(discussion) covers all batches
            val firstGroup = subRefs.take(450)
            val firstBatch = db.batch()
            firstBatch.delete(discussionRef)
            firstGroup.forEach { firstBatch.delete(it) }
            firstBatch.commit().await()

            if (subRefs.size > 450) {
                deleteDocRefsInBatches(subRefs.drop(450))
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeDiscussionReplies(discussionId: String, uid: String?): Flow<List<DiscussionReply>> = flow {
        val cleanId = discussionId.trim()
        if (cleanId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "$COLLECTION_DISCUSSIONS/$cleanId/replies"
        emitAll(
            db.collection(COLLECTION_DISCUSSIONS)
                .document(cleanId)
                .collection("replies")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DiscussionReply::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<DiscussionReply> { (it.createdAt ?: it.updatedAt)?.seconds ?: Long.MAX_VALUE }
                            .thenBy { (it.createdAt ?: it.updatedAt)?.nanoseconds ?: Int.MAX_VALUE }
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createDiscussionReply(
        discussionId: String,
        authorName: String,
        text: String,
        imageBase64: String? = null,
        fileName: String? = null,
        fileMimeType: String? = null,
        fileSizeBytes: Long? = null,
        fileBase64: String? = null,
        parentReplyId: String? = null,
        replyToAuthorName: String? = null,
        discussionTitle: String? = null
    ): Result<Unit> {
        val cleanDiscussionId = discussionId.trim()
        var docPath = "$COLLECTION_DISCUSSIONS/$cleanDiscussionId/replies"
        return try {
            val uid = requireUserId()
            require(cleanDiscussionId.isNotBlank()) {
                AppLanguageManager.tr("ID perbincangan tidak sah.", "Invalid discussion ID.")
            }
            val cleanText = text.trim()
            val cleanAuthor = authorName.trim().ifBlank { "Jemaat SIB Toburon" }.take(80)
            val cleanBase64 = imageBase64?.takeIf { it.isNotBlank() }
            val cleanFileBase64 = fileBase64?.takeIf { it.isNotBlank() }
            val cleanFileName = if (cleanFileBase64 != null) fileName?.trim()?.take(180)?.takeIf { it.isNotBlank() } else null
            val cleanFileMime = if (cleanFileBase64 != null) fileMimeType?.trim()?.takeIf { it in allowedDiscussionFileMimes } else null
            val cleanFileSize = if (cleanFileBase64 != null) fileSizeBytes?.takeIf { it > 0L } else null
            val cleanParentId = parentReplyId?.trim()?.takeIf { it.isNotBlank() }
            val cleanReplyTo = replyToAuthorName?.trim()?.takeIf { it.isNotBlank() }?.take(80)

            if (cleanFileBase64 != null) {
                require(cleanFileName != null && cleanFileMime != null) {
                    AppLanguageManager.tr(
                        "Hanya fail PDF, DOCX, PPTX, atau TXT dibenarkan.",
                        "Only PDF, DOCX, PPTX, or TXT files are allowed."
                    )
                }
            }
            require(cleanText.isNotEmpty() || cleanBase64 != null || cleanFileBase64 != null) {
                AppLanguageManager.tr(
                    "Sila tulis balasan atau lampirkan gambar / fail PDF, DOCX, PPTX, TXT.",
                    "Please enter a reply or attach an image / PDF, DOCX, PPTX, TXT file."
                )
            }

            val baseInlineBytes = cleanText.toByteArray(Charsets.UTF_8).size +
                (cleanBase64?.length ?: 0)
            val shouldChunkFile = cleanFileBase64 != null &&
                (baseInlineBytes + cleanFileBase64.length) > DISCUSSION_INLINE_PAYLOAD_LIMIT
            val fileChunks = if (shouldChunkFile && cleanFileBase64 != null) {
                cleanFileBase64.chunked(DISCUSSION_FILE_CHUNK_SIZE)
            } else {
                emptyList()
            }
            val inlineFileBase64 = if (shouldChunkFile) null else cleanFileBase64
            require(baseInlineBytes + (inlineFileBase64?.length ?: 0) <= DISCUSSION_MAX_SINGLE_DOC_BYTES) {
                AppLanguageManager.tr(
                    "Teks dan gambar terlalu besar untuk satu balasan. Sila pendekkan teks atau gunakan gambar lebih kecil.",
                    "Text and image are too large for a single reply. Please shorten the text or use a smaller image."
                )
            }

            val docRef = db.collection(COLLECTION_DISCUSSIONS)
                .document(cleanDiscussionId)
                .collection("replies")
                .document()
            docPath = docRef.path

            val payload = mapOf<String, Any?>(
                "discussionId" to cleanDiscussionId,
                "authorId" to uid,
                "authorName" to cleanAuthor,
                "text" to cleanText,
                "imageBase64" to cleanBase64,
                "fileName" to cleanFileName,
                "fileMimeType" to cleanFileMime,
                "fileSizeBytes" to cleanFileSize,
                "fileBase64" to inlineFileBase64,
                "fileChunkCount" to fileChunks.size,
                "parentReplyId" to cleanParentId,
                "replyToAuthorName" to cleanReplyTo,
                "likesCount" to 0L,
                "edited" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val cleanDiscTitle = discussionTitle?.trim()?.takeIf { it.isNotBlank() }
            val replyPreview = cleanText.replace('\n', ' ').trim().ifBlank {
                cleanFileName ?: AppLanguageManager.tr(
                    "Menghantar gambar dalam perbincangan.",
                    "Shared an image in the discussion."
                )
            }
            val notifTitle = if (cleanDiscTitle != null) {
                AppLanguageManager.tr(
                    "Balasan Baharu: $cleanDiscTitle",
                    "New Reply: $cleanDiscTitle"
                )
            } else {
                AppLanguageManager.tr(
                    "Balasan Perbincangan: $cleanAuthor",
                    "Discussion Reply: $cleanAuthor"
                )
            }
            val notifRef = db.collection("notification_events").document()
            val notifPayload = buildNotificationEventPayload(
                title = notifTitle,
                body = "$cleanAuthor: $replyPreview",
                eventType = BulletinNotificationManager.TYPE_DISCUSSION,
                targetId = cleanDiscussionId,
                topic = BulletinNotificationManager.TOPIC_DISCUSSIONS,
                authorId = uid,
                replyId = docRef.id
            )

            if (fileChunks.isEmpty()) {
                val batch = db.batch()
                batch.set(docRef, payload)
                batch.set(notifRef, notifPayload)
                batch.commit().await()
            } else {
                docRef.set(payload).await()
                try {
                    writeDiscussionFileChunks(docRef.collection("file_chunks"), uid, fileChunks)
                } catch (chunkErr: Exception) {
                    runCatching {
                        clearStaleDiscussionFileChunks(docRef.collection("file_chunks"), 0)
                        docRef.delete().await()
                    }
                    throw chunkErr
                }
                runCatching { notifRef.set(notifPayload).await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDiscussionReply(
        discussionId: String,
        replyId: String,
        text: String,
        imageBase64: String?,
        fileName: String? = null,
        fileMimeType: String? = null,
        fileSizeBytes: Long? = null,
        fileBase64: String? = null,
        existingFileChunkCount: Int = 0
    ): Result<Unit> {
        val cleanDiscussionId = discussionId.trim()
        val cleanReplyId = replyId.trim()
        val docPath = "$COLLECTION_DISCUSSIONS/$cleanDiscussionId/replies/$cleanReplyId"
        return try {
            val uid = requireUserId()
            require(cleanDiscussionId.isNotBlank() && cleanReplyId.isNotBlank()) {
                AppLanguageManager.tr("ID balasan tidak sah.", "Invalid reply ID.")
            }
            val cleanText = text.trim()
            val cleanBase64 = imageBase64?.takeIf { it.isNotBlank() }
            val cleanFileBase64 = fileBase64?.takeIf { it.isNotBlank() }
            val keepingExistingChunks = cleanFileBase64 == null &&
                existingFileChunkCount > 0 &&
                !fileName.isNullOrBlank() &&
                fileMimeType?.trim() in allowedDiscussionFileMimes
            val hasFile = cleanFileBase64 != null || keepingExistingChunks
            val cleanFileName = if (hasFile) fileName?.trim()?.take(180)?.takeIf { it.isNotBlank() } else null
            val cleanFileMime = if (hasFile) fileMimeType?.trim()?.takeIf { it in allowedDiscussionFileMimes } else null
            val cleanFileSize = if (hasFile) fileSizeBytes?.takeIf { it > 0L } else null

            if (hasFile) {
                require(cleanFileName != null && cleanFileMime != null) {
                    AppLanguageManager.tr(
                        "Hanya fail PDF, DOCX, PPTX, atau TXT dibenarkan.",
                        "Only PDF, DOCX, PPTX, or TXT files are allowed."
                    )
                }
            }
            require(cleanText.isNotEmpty() || cleanBase64 != null || hasFile) {
                AppLanguageManager.tr(
                    "Balasan mesti mempunyai teks, gambar, atau fail.",
                    "Reply must contain text, an image, or a file."
                )
            }

            val baseInlineBytes = cleanText.toByteArray(Charsets.UTF_8).size +
                (cleanBase64?.length ?: 0)
            val shouldChunkNewFile = cleanFileBase64 != null &&
                (baseInlineBytes + cleanFileBase64.length) > DISCUSSION_INLINE_PAYLOAD_LIMIT
            require(baseInlineBytes + (if (cleanFileBase64 != null && !shouldChunkNewFile) cleanFileBase64.length else 0) <= DISCUSSION_MAX_SINGLE_DOC_BYTES) {
                AppLanguageManager.tr(
                    "Teks dan gambar terlalu besar untuk satu balasan. Sila pendekkan teks atau gunakan gambar lebih kecil.",
                    "Text and image are too large for a single reply. Please shorten the text or use a smaller image."
                )
            }

            val replyRef = db.collection(COLLECTION_DISCUSSIONS)
                .document(cleanDiscussionId)
                .collection("replies")
                .document(cleanReplyId)
            val chunksCollection = replyRef.collection("file_chunks")

            val (inlineFileBase64, newChunkCount) = when {
                cleanFileBase64 != null -> {
                    if (shouldChunkNewFile) {
                        val fileChunks = cleanFileBase64.chunked(DISCUSSION_FILE_CHUNK_SIZE)
                        writeDiscussionFileChunks(chunksCollection, uid, fileChunks)
                        clearStaleDiscussionFileChunks(chunksCollection, fileChunks.size)
                        null to fileChunks.size
                    } else {
                        clearStaleDiscussionFileChunks(chunksCollection, 0)
                        cleanFileBase64 to 0
                    }
                }
                keepingExistingChunks -> null to existingFileChunkCount
                else -> {
                    clearStaleDiscussionFileChunks(chunksCollection, 0)
                    null to 0
                }
            }

            replyRef.update(
                mapOf(
                    "text" to cleanText,
                    "imageBase64" to cleanBase64,
                    "fileName" to cleanFileName,
                    "fileMimeType" to cleanFileMime,
                    "fileSizeBytes" to cleanFileSize,
                    "fileBase64" to inlineFileBase64,
                    "fileChunkCount" to newChunkCount,
                    "edited" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDiscussionReply(discussionId: String, replyId: String): Result<Unit> {
        val cleanDiscussionId = discussionId.trim()
        val cleanReplyId = replyId.trim()
        val docPath = "$COLLECTION_DISCUSSIONS/$cleanDiscussionId/replies/$cleanReplyId"
        return try {
            requireUserId()
            require(cleanDiscussionId.isNotBlank() && cleanReplyId.isNotBlank()) {
                AppLanguageManager.tr("ID balasan tidak sah.", "Invalid reply ID.")
            }
            val replyRef = db.collection(COLLECTION_DISCUSSIONS)
                .document(cleanDiscussionId)
                .collection("replies")
                .document(cleanReplyId)
            val chunkDocs = runCatching {
                replyRef.collection("file_chunks").get().await().documents
            }.getOrDefault(emptyList())
            val firstBatch = db.batch()
            firstBatch.delete(replyRef)
            chunkDocs.take(450).forEach { firstBatch.delete(it.reference) }
            firstBatch.commit().await()
            if (chunkDocs.size > 450) {
                deleteDocRefsInBatches(chunkDocs.drop(450).map { it.reference })
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleDiscussionPostLike(discussionId: String, currentlyLiked: Boolean): Result<Unit> {
        val cleanId = discussionId.trim()
        val docPath = "$COLLECTION_DISCUSSIONS/$cleanId"
        return try {
            val uid = requireUserId()
            require(cleanId.isNotBlank()) {
                AppLanguageManager.tr("ID perbincangan tidak sah.", "Invalid discussion ID.")
            }
            val postRef = db.collection(COLLECTION_DISCUSSIONS).document(cleanId)
            val likeRef = db.collection("users").document(uid).collection("liked_discussions").document(cleanId)
            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "discussionId" to cleanId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleDiscussionReplyLike(
        discussionId: String,
        replyId: String,
        currentlyLiked: Boolean
    ): Result<Unit> {
        val cleanDiscussionId = discussionId.trim()
        val cleanReplyId = replyId.trim()
        val docPath = "$COLLECTION_DISCUSSIONS/$cleanDiscussionId/replies/$cleanReplyId"
        return try {
            val uid = requireUserId()
            require(cleanDiscussionId.isNotBlank() && cleanReplyId.isNotBlank()) {
                AppLanguageManager.tr("ID balasan tidak sah.", "Invalid reply ID.")
            }
            val compositeId = "${cleanDiscussionId}__${cleanReplyId}"
            val replyRef = db.collection(COLLECTION_DISCUSSIONS)
                .document(cleanDiscussionId)
                .collection("replies")
                .document(cleanReplyId)
            val likeRef = db.collection("users")
                .document(uid)
                .collection("liked_discussion_replies")
                .document(compositeId)
            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                batch.update(
                    replyRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "discussionId" to cleanDiscussionId,
                        "replyId" to cleanReplyId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    replyRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- DEV TELEMETRY & ADMIN AUDIT LOGS (Owner raxxon47@gmail.com read/delete) ---

    fun observeDevInstalls(uid: String?, isBootstrappedAdmin: Boolean): Flow<List<DevInstallRecord>> = flow {
        if (uid.isNullOrBlank() || !isBootstrappedAdmin) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(COLLECTION_DEV_INSTALLS)
                .orderBy("lastActiveAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(300)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DevInstallRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, COLLECTION_DEV_INSTALLS)
                    throw error
                }
        )
    }

    fun observeAdminAuditLogs(uid: String?, isBootstrappedAdmin: Boolean): Flow<List<AdminAuditLog>> = flow {
        if (uid.isNullOrBlank() || !isBootstrappedAdmin) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(COLLECTION_ADMIN_AUDIT_LOGS)
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(300)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AdminAuditLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, COLLECTION_ADMIN_AUDIT_LOGS)
                    throw error
                }
        )
    }

    suspend fun upsertDevInstallSessionStart(
        snapshot: DevDeviceSnapshot,
        displayName: String?,
        email: String?,
        currentScreen: String,
        isGuestDocCreated: Boolean = false,
        onGuestDocCreated: (Boolean) -> Unit = {}
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val isGuestSession = uid.isNullOrBlank()
        val docId = if (isGuestSession) {
            DevTelemetryManager.buildGuestInstallDocId(snapshot.installUuid)
        } else {
            DevTelemetryManager.buildInstallDocId(uid, snapshot.installUuid)
        }
        val docRef = db.collection(COLLECTION_DEV_INSTALLS).document(docId)
        val cleanName = if (isGuestSession) {
            "Guest"
        } else {
            (displayName?.trim().takeUnless { it.isNullOrBlank() }
                ?: email?.substringBefore('@')?.trim().takeUnless { it.isNullOrBlank() }
                ?: "Pengguna")
                .take(80)
        }
        val cleanEmail = if (isGuestSession) {
            null
        } else {
            email?.trim()?.takeIf { it.isNotBlank() }?.take(160)
        }
        val cleanScreen = currentScreen.trim().ifBlank { "main" }.take(40)

        fun buildCreatePayload(): MutableMap<String, Any> {
            val payload = mutableMapOf<String, Any>(
                "userId" to (if (isGuestSession) DevTelemetryManager.GUEST_USER_ID else uid!!),
                "userName" to cleanName,
                "installSource" to snapshot.installSource.code,
                "appVersionName" to snapshot.appVersionName,
                "appVersionCode" to snapshot.appVersionCode,
                "deviceModel" to snapshot.deviceModel,
                "osVersion" to snapshot.osVersion,
                "firstInstallTimeMs" to snapshot.firstInstallTimeMs,
                "sessionCount" to 1L,
                "totalActiveSeconds" to 0L,
                "lastSessionSeconds" to 0L,
                "activeNow" to true,
                "lastScreen" to cleanScreen,
                "lastActiveAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanEmail != null) payload["userEmail"] = cleanEmail
            snapshot.installerPackage?.let { payload["installerPackage"] = it }
            snapshot.initiatingPackage?.let { payload["initiatingPackage"] = it }
            return payload
        }

        fun buildSessionUpdatePayload(): MutableMap<String, Any> {
            val payload = mutableMapOf<String, Any>(
                "userName" to cleanName,
                "installSource" to snapshot.installSource.code,
                "appVersionName" to snapshot.appVersionName,
                "appVersionCode" to snapshot.appVersionCode,
                "deviceModel" to snapshot.deviceModel,
                "osVersion" to snapshot.osVersion,
                "firstInstallTimeMs" to snapshot.firstInstallTimeMs,
                "sessionCount" to FieldValue.increment(1L),
                "activeNow" to true,
                "lastScreen" to cleanScreen,
                "lastActiveAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanEmail != null) payload["userEmail"] = cleanEmail
            snapshot.installerPackage?.let { payload["installerPackage"] = it }
            snapshot.initiatingPackage?.let { payload["initiatingPackage"] = it }
            return payload
        }

        return try {
            if (isGuestSession) {
                if (isGuestDocCreated) {
                    try {
                        docRef.update(buildSessionUpdatePayload()).await()
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        if (unwrapFirestoreException(e)?.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                            docRef.set(buildCreatePayload()).await()
                            onGuestDocCreated(true)
                        } else {
                            throw e
                        }
                    }
                } else {
                    docRef.set(buildCreatePayload()).await()
                    onGuestDocCreated(true)
                }
            } else {
                val existing = try {
                    docRef.get().await()
                } catch (_: Exception) {
                    null
                }
                if (existing != null && existing.exists()) {
                    docRef.update(buildSessionUpdatePayload()).await()
                } else {
                    docRef.set(buildCreatePayload()).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Silent best-effort telemetry so it never disrupts normal user experience
            Result.failure(e)
        }
    }

    suspend fun updateDevInstallActivity(
        snapshot: DevDeviceSnapshot,
        deltaSeconds: Long,
        sessionSecondsSoFar: Long,
        activeNow: Boolean,
        currentScreen: String,
        onGuestDocCreated: (Boolean) -> Unit = {}
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val isGuestSession = uid.isNullOrBlank()
        val docId = if (isGuestSession) {
            DevTelemetryManager.buildGuestInstallDocId(snapshot.installUuid)
        } else {
            DevTelemetryManager.buildInstallDocId(uid, snapshot.installUuid)
        }
        val docRef = db.collection(COLLECTION_DEV_INSTALLS).document(docId)
        val safeDelta = deltaSeconds.coerceIn(0L, 3_600L)
        val safeSession = sessionSecondsSoFar.coerceIn(0L, 86_400L)
        val cleanScreen = currentScreen.trim().ifBlank { "main" }.take(40)
        return try {
            val payload = mutableMapOf<String, Any>(
                "activeNow" to activeNow,
                "lastScreen" to cleanScreen,
                "lastSessionSeconds" to safeSession,
                "lastActiveAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (safeDelta > 0L) {
                payload["totalActiveSeconds"] = FieldValue.increment(safeDelta)
            }
            try {
                docRef.update(payload).await()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (isGuestSession && unwrapFirestoreException(e)?.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    val recreatePayload = mutableMapOf<String, Any>(
                        "userId" to DevTelemetryManager.GUEST_USER_ID,
                        "userName" to "Guest",
                        "installSource" to snapshot.installSource.code,
                        "appVersionName" to snapshot.appVersionName,
                        "appVersionCode" to snapshot.appVersionCode,
                        "deviceModel" to snapshot.deviceModel,
                        "osVersion" to snapshot.osVersion,
                        "firstInstallTimeMs" to snapshot.firstInstallTimeMs,
                        "sessionCount" to 1L,
                        "totalActiveSeconds" to 0L,
                        "lastSessionSeconds" to 0L,
                        "activeNow" to activeNow,
                        "lastScreen" to cleanScreen,
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    snapshot.installerPackage?.let { recreatePayload["installerPackage"] = it }
                    snapshot.initiatingPackage?.let { recreatePayload["initiatingPackage"] = it }
                    docRef.set(recreatePayload).await()
                    onGuestDocCreated(true)
                } else {
                    throw e
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logAdminAuditQuietly(
        action: AdminAuditAction,
        entityType: AdminAuditEntityType,
        entityId: String,
        entityTitle: String,
        details: String? = null,
        actorDisplayName: String? = null,
        actorEmail: String? = null
    ) {
        val user = auth.currentUser ?: return
        val uid = user.uid
        if (uid.isBlank()) return
        val resolvedName = (actorDisplayName?.trim().takeUnless { it.isNullOrBlank() }
            ?: user.displayName?.trim().takeUnless { it.isNullOrBlank() }
            ?: actorEmail?.substringBefore('@')?.trim().takeUnless { it.isNullOrBlank() }
            ?: user.email?.substringBefore('@')?.trim().takeUnless { it.isNullOrBlank() }
            ?: "Admin").take(80)
        val resolvedEmail = (actorEmail?.trim().takeUnless { it.isNullOrBlank() }
            ?: user.email?.trim().takeUnless { it.isNullOrBlank() })?.take(160)
        val safeEntityId = DevTelemetryManager.sanitizeEntityId(entityId)
        val safeTitle = entityTitle.trim().ifBlank { entityType.code }.take(160)
        val safeDetails = details?.trim()?.takeIf { it.isNotBlank() }?.take(400)

        val payload = mutableMapOf<String, Any>(
            "actorUid" to uid,
            "actorName" to resolvedName,
            "action" to action.code,
            "entityType" to entityType.code,
            "entityId" to safeEntityId,
            "entityTitle" to safeTitle,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (resolvedEmail != null) payload["actorEmail"] = resolvedEmail
        if (safeDetails != null) payload["details"] = safeDetails

        try {
            db.collection(COLLECTION_ADMIN_AUDIT_LOGS).document().set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Never block or fail primary admin mutations due to audit logging errors
        }
    }

    suspend fun deleteAdminAuditLog(logId: String): Result<Unit> {
        val cleanId = logId.trim()
        if (cleanId.isBlank()) return Result.success(Unit)
        val docPath = "$COLLECTION_ADMIN_AUDIT_LOGS/$cleanId"
        return try {
            db.collection(COLLECTION_ADMIN_AUDIT_LOGS).document(cleanId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearAllAdminAuditLogs(logIds: List<String>): Result<Unit> {
        val cleanIds = logIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleanIds.isEmpty()) return Result.success(Unit)
        return try {
            val refs = cleanIds.map { db.collection(COLLECTION_ADMIN_AUDIT_LOGS).document(it) }
            deleteDocRefsInBatches(refs)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, COLLECTION_ADMIN_AUDIT_LOGS)
            Result.failure(e)
        }
    }

    suspend fun deleteDevInstallRecord(installDocId: String): Result<Unit> {
        val cleanId = installDocId.trim()
        if (cleanId.isBlank()) return Result.success(Unit)
        val docPath = "$COLLECTION_DEV_INSTALLS/$cleanId"
        return try {
            db.collection(COLLECTION_DEV_INSTALLS).document(cleanId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private fun logStreamErrorIfActive(
        uid: String?,
        error: Throwable,
        op: OperationType,
        path: String
    ) {
        val firestoreError = unwrapFirestoreException(error)
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (uid == null || auth.currentUser?.uid == uid)) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "Raxxon47@gmail.com"
        const val COLLECTION_NEWS_CATEGORIES = "news_categories"
        const val COLLECTION_SCHEDULE_CATEGORIES = "schedule_categories"
        const val COLLECTION_GALLERY_CATEGORIES = "gallery_categories"
        const val COLLECTION_NEWS_COVER_PRESETS = "news_cover_presets"
        const val COLLECTION_INFO_SECTIONS = "info_sections"
        const val COLLECTION_INFO_ENTRIES = "info_entries"
        const val COLLECTION_INFO_CHECKLIST_ITEMS = "info_checklist_items"
        const val COLLECTION_DISCUSSIONS = "discussions"
        const val COLLECTION_DEV_INSTALLS = "dev_installs"
        const val COLLECTION_ADMIN_AUDIT_LOGS = "admin_audit_logs"
        const val COLLECTION_UI_THEME_PRESETS = "ui_theme_presets"
        private const val DISCUSSION_FILE_CHUNK_SIZE = 650_000
        private const val DISCUSSION_INLINE_PAYLOAD_LIMIT = 700_000
        private const val DISCUSSION_MAX_SINGLE_DOC_BYTES = 920_000
        private const val DISCUSSION_CHUNK_WRITE_BATCH_DOCS = 6
    }
}
