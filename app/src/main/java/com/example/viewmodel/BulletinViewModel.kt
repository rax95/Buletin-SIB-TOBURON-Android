package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminMember
import com.example.data.AppVersionConfig
import com.example.data.BaptismStatus
import com.example.data.BulletinAlert
import com.example.data.BulletinRepository
import com.example.data.ChurchMemberDetail
import com.example.data.ChurchMemberPublic
import com.example.data.ChurchSchedule
import com.example.data.CoverPreset
import com.example.data.DiscussionPost
import com.example.data.DiscussionReply
import com.example.data.DynamicCategoryItem
import com.example.data.FellowshipGroup
import com.example.data.GalleryCategory
import com.example.data.GalleryComment
import com.example.data.GalleryPhoto
import com.example.data.ChecklistDraftItem
import com.example.data.InfoChecklistItem
import com.example.data.InfoEntry
import com.example.data.InfoSection
import com.example.data.MainThemeConfig
import com.example.data.MaritalStatus
import com.example.data.MemberGender
import com.example.data.MemberQrUtils
import com.example.data.MemberRegistrationConfig
import com.example.data.NewsArticle
import com.example.data.NewsCategory
import com.example.data.NewsComment
import com.example.data.NewsCoverPresetItem
import com.example.data.OwnMemberStatus
import com.example.data.ParsedLyricDraft
import com.example.data.ScheduleCategory
import com.example.data.UiState
import com.example.data.UserBookmark
import com.example.data.UserProfile
import com.example.notifications.BulletinNotificationManager
import com.example.ui.i18n.AppLanguageManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class BulletinViewModel(
    private val repository: BulletinRepository,
    val currentUserId: String?,
    val userEmail: String?,
    val userDisplayName: String?,
    val emailVerified: Boolean,
    private val appContext: Context? = null
) : ViewModel() {

    val isGuest: Boolean = currentUserId.isNullOrBlank()

    val isBootstrappedAdmin: Boolean =
        !isGuest && emailVerified && userEmail?.equals(BulletinRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val _liveAlerts = MutableSharedFlow<BulletinAlert>(extraBufferCapacity = 8)
    val liveAlerts: SharedFlow<BulletinAlert> = _liveAlerts.asSharedFlow()

    private val _unreadNewMemberCount = MutableStateFlow(0)
    val unreadNewMemberCount: StateFlow<Int> = _unreadNewMemberCount.asStateFlow()

    private val seenNotificationEventIds = mutableSetOf<String>()

    // Live admin privilege stream
    val isAdmin: StateFlow<Boolean> = repository
        .observeAdminAccess(currentUserId, userEmail, emailVerified)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = isBootstrappedAdmin
        )

    private val _viewAsNormalUser = MutableStateFlow(false)
    val viewAsNormalUser: StateFlow<Boolean> = _viewAsNormalUser.asStateFlow()

    val effectiveIsAdmin: StateFlow<Boolean> = combine(isAdmin, _viewAsNormalUser) { admin, previewUser ->
        admin && !previewUser
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = isBootstrappedAdmin
    )

    fun setViewAsNormalUser(enabled: Boolean) {
        _viewAsNormalUser.value = isAdmin.value && enabled
    }

    init {
        if (!isGuest && !currentUserId.isNullOrBlank()) {
            viewModelScope.launch {
                repository.recordSignedInUser(userDisplayName, userEmail)
                    .onFailure { err ->
                        Log.w(TAG, "Rekod log masuk pengguna Google gagal: ${err.message}")
                    }
            }
        }
        viewModelScope.launch {
            appContext?.let { ctx ->
                withContext(Dispatchers.IO) {
                    BulletinNotificationManager.prepareSessionForUser(ctx, currentUserId)
                }
            }
            isAdmin.flatMapLatest { admin ->
                var hydratedForStream = false
                repository.observeNotificationEventsWithMetadata(currentUserId, admin)
                    .filter { !it.isFromCache }
                    .map { snapshot ->
                        val events = snapshot.events
                        val ctx = appContext
                        val result = if (ctx != null) {
                            val publicEvents = events.filter {
                                !it.eventType.equals(
                                    BulletinNotificationManager.TYPE_MEMBER_REGISTERED,
                                    ignoreCase = true
                                )
                            }
                            val memberEvents = events.filter {
                                it.eventType.equals(
                                    BulletinNotificationManager.TYPE_MEMBER_REGISTERED,
                                    ignoreCase = true
                                )
                            }
                            val newlySeen = mutableListOf<com.example.data.NotificationEvent>()

                            if (!BulletinNotificationManager.isBaselineInitialized(ctx)) {
                                BulletinNotificationManager.seedBaselineIfNeeded(
                                    ctx,
                                    publicEvents.map { it.id to (it.createdAt?.toDate()?.time ?: 0L) }
                                )
                                seenNotificationEventIds.addAll(publicEvents.map { it.id })
                            } else {
                                publicEvents.forEach { event ->
                                    val ts = event.createdAt?.toDate()?.time ?: 0L
                                    if (event.id.isNotBlank() &&
                                        BulletinNotificationManager.tryMarkEventAsNewAndSeen(
                                            ctx,
                                            event.id,
                                            ts,
                                            isMemberRegistration = false
                                        ) &&
                                        seenNotificationEventIds.add(event.id)
                                    ) {
                                        newlySeen.add(event)
                                    }
                                }
                            }

                            if (admin) {
                                if (!BulletinNotificationManager.isAdminBaselineInitialized(ctx)) {
                                    BulletinNotificationManager.seedAdminBaselineIfNeeded(
                                        ctx,
                                        memberEvents.map { it.id to (it.createdAt?.toDate()?.time ?: 0L) }
                                    )
                                    seenNotificationEventIds.addAll(memberEvents.map { it.id })
                                } else {
                                    for (event in memberEvents) {
                                        val ts = event.createdAt?.toDate()?.time ?: 0L
                                        if (event.id.isBlank()) continue
                                        if (!BulletinNotificationManager.shouldCheckNewEvent(
                                                ctx,
                                                event.id,
                                                ts,
                                                isMemberRegistration = true
                                            )
                                        ) {
                                            continue
                                        }
                                        val memberExists = repository.doesChurchMemberExist(event.targetId)
                                        when (memberExists) {
                                            false -> {
                                                // Member was already deleted; suppress notification and clean up orphan
                                                BulletinNotificationManager.markEventSeen(
                                                    ctx,
                                                    event.id,
                                                    isMemberRegistration = true
                                                )
                                                seenNotificationEventIds.add(event.id)
                                                viewModelScope.launch {
                                                    repository.deleteNotificationEventQuietly(event.id)
                                                }
                                            }
                                            true -> {
                                                if (BulletinNotificationManager.tryMarkEventAsNewAndSeen(
                                                        ctx,
                                                        event.id,
                                                        ts,
                                                        isMemberRegistration = true
                                                    ) &&
                                                    seenNotificationEventIds.add(event.id)
                                                ) {
                                                    newlySeen.add(event)
                                                }
                                            }
                                            null -> Unit
                                        }
                                    }
                                }
                            }
                            newlySeen
                        } else if (!hydratedForStream) {
                            seenNotificationEventIds.addAll(events.map { it.id })
                            hydratedForStream = true
                            emptyList()
                        } else {
                            events.filter { it.id.isNotBlank() && seenNotificationEventIds.add(it.id) }
                        }
                        admin to result
                    }
                    .catch { error ->
                        unwrapOrRethrow("notification_events", error)
                    }
            }.collect { (admin, newlyPublished) ->
                newlyPublished.forEach { event ->
                    val isMemberRegistration = event.eventType.equals(
                        BulletinNotificationManager.TYPE_MEMBER_REGISTERED,
                        ignoreCase = true
                    )
                    if (isMemberRegistration) {
                        if (admin) {
                            _unreadNewMemberCount.value = _unreadNewMemberCount.value + 1
                            _liveAlerts.tryEmit(
                                BulletinAlert(
                                    eventId = event.id,
                                    type = event.eventType,
                                    itemId = event.targetId,
                                    title = event.title,
                                    body = event.body,
                                    authorId = event.authorId
                                )
                            )
                        }
                    } else if (currentUserId == null || event.authorId != currentUserId) {
                        // Skip pinging the publishing admin's own active device for NEWS/SCHEDULE
                        _liveAlerts.tryEmit(
                            BulletinAlert(
                                eventId = event.id,
                                type = event.eventType,
                                itemId = event.targetId,
                                title = event.title,
                                body = event.body,
                                authorId = event.authorId
                            )
                        )
                    }
                }
            }
        }
    }

    // Search & filter UI states
    private val _newsSearchQuery = MutableStateFlow("")
    val newsSearchQuery: StateFlow<String> = _newsSearchQuery.asStateFlow()

    private val _selectedNewsCategory = MutableStateFlow<String?>(null)
    val selectedNewsCategory: StateFlow<String?> = _selectedNewsCategory.asStateFlow()

    private val _scheduleSearchQuery = MutableStateFlow("")
    val scheduleSearchQuery: StateFlow<String> = _scheduleSearchQuery.asStateFlow()

    private val _selectedScheduleCategory = MutableStateFlow<String?>(null)
    val selectedScheduleCategory: StateFlow<String?> = _selectedScheduleCategory.asStateFlow()

    private val _selectedGalleryCategory = MutableStateFlow<String?>(null)
    val selectedGalleryCategory: StateFlow<String?> = _selectedGalleryCategory.asStateFlow()

    private val _memberSearchQuery = MutableStateFlow("")
    val memberSearchQuery: StateFlow<String> = _memberSearchQuery.asStateFlow()

    private val _selectedMemberDetail = MutableStateFlow<ChurchMemberDetail?>(null)
    val selectedMemberDetail: StateFlow<ChurchMemberDetail?> = _selectedMemberDetail.asStateFlow()

    private val _isLoadingMemberDetail = MutableStateFlow(false)
    val isLoadingMemberDetail: StateFlow<Boolean> = _isLoadingMemberDetail.asStateFlow()

    private val _activeGalleryPhotoId = MutableStateFlow<String?>(null)
    private val _isPostingComment = MutableStateFlow(false)
    val isPostingComment: StateFlow<Boolean> = _isPostingComment.asStateFlow()

    private val _activeNewsArticleId = MutableStateFlow<String?>(null)
    private val _isPostingNewsComment = MutableStateFlow(false)
    val isPostingNewsComment: StateFlow<Boolean> = _isPostingNewsComment.asStateFlow()

    private val _discussionSearchQuery = MutableStateFlow("")
    val discussionSearchQuery: StateFlow<String> = _discussionSearchQuery.asStateFlow()

    private val _activeDiscussionId = MutableStateFlow<String?>(null)
    private val _isPostingDiscussionReply = MutableStateFlow(false)
    val isPostingDiscussionReply: StateFlow<Boolean> = _isPostingDiscussionReply.asStateFlow()

    private val _discussionReplyCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val discussionReplyCounts: StateFlow<Map<String, Int>> = _discussionReplyCounts.asStateFlow()

    // Real-time News stream with two-tier Flow error unwrapping
    val newsState: StateFlow<UiState<List<NewsArticle>>> = effectiveIsAdmin
        .flatMapLatest { admin ->
            repository.observeNews(currentUserId, admin, isBootstrappedAdmin)
                .map<List<NewsArticle>, UiState<List<NewsArticle>>> { UiState.Success(it) }
                .catch { error ->
                    emit(toErrorState(AppLanguageManager.tr("Gagal memuat berita terkini", "Failed to load latest news"), error))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    // Real-time Schedules stream
    val schedulesState: StateFlow<UiState<List<ChurchSchedule>>> = effectiveIsAdmin
        .flatMapLatest { admin ->
            repository.observeSchedules(currentUserId, admin, isBootstrappedAdmin)
                .map<List<ChurchSchedule>, UiState<List<ChurchSchedule>>> { UiState.Success(it) }
                .catch { error ->
                    emit(toErrorState(AppLanguageManager.tr("Gagal memuat jadual kegiatan", "Failed to load activity schedules"), error))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    // Real-time Gallery stream
    val galleryState: StateFlow<UiState<List<GalleryPhoto>>> = effectiveIsAdmin
        .flatMapLatest { admin ->
            repository.observeGallery(currentUserId, admin, isBootstrappedAdmin)
                .map<List<GalleryPhoto>, UiState<List<GalleryPhoto>>> { UiState.Success(it) }
                .catch { error ->
                    emit(toErrorState(AppLanguageManager.tr("Gagal memuat galeri foto", "Failed to load photo gallery"), error))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    // Real-time App Version Config (/app_config/version) for automatic in-app update notice
    val appVersionConfig: StateFlow<AppVersionConfig?> = repository.observeAppVersionConfig(currentUserId)
        .catch { error ->
            unwrapOrRethrow("appVersionConfig", error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    // Real-time Member Web Registration QR & Link Config (/app_config/member_registration, Admin-only)
    val memberRegistrationConfig: StateFlow<MemberRegistrationConfig?> = isAdmin
        .flatMapLatest { admin ->
            repository.observeMemberRegistrationConfig(currentUserId, admin)
        }
        .catch { error ->
            unwrapOrRethrow("memberRegistrationConfig", error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    // Dynamic News & Schedule Categories (real-time synced from Firestore with enum defaults)
    val newsCategories: StateFlow<List<DynamicCategoryItem>> = repository
        .observeNewsCategories(currentUserId)
        .catch { error ->
            unwrapOrRethrow("newsCategories", error)
            emit(NewsCategory.defaultCategoryItems())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = NewsCategory.defaultCategoryItems()
        )

    val scheduleCategories: StateFlow<List<DynamicCategoryItem>> = repository
        .observeScheduleCategories(currentUserId)
        .catch { error ->
            unwrapOrRethrow("scheduleCategories", error)
            emit(ScheduleCategory.defaultCategoryItems())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ScheduleCategory.defaultCategoryItems()
        )

    val galleryCategories: StateFlow<List<DynamicCategoryItem>> = repository
        .observeGalleryCategories(currentUserId)
        .catch { error ->
            unwrapOrRethrow("galleryCategories", error)
            emit(GalleryCategory.defaultCategoryItems())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = GalleryCategory.defaultCategoryItems()
        )

    // Main Tab Hero Theme Config (/app_config/main_theme)
    val mainThemeConfig: StateFlow<MainThemeConfig?> = repository
        .observeMainThemeConfig(currentUserId)
        .catch { error ->
            unwrapOrRethrow("mainThemeConfig", error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    // Dynamic News Cover Presets (/news_cover_presets/{presetId})
    val newsCoverPresets: StateFlow<List<NewsCoverPresetItem>> = repository
        .observeNewsCoverPresets(currentUserId)
        .catch { error ->
            unwrapOrRethrow("newsCoverPresets", error)
            emit(CoverPreset.defaultPresetItems())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CoverPreset.defaultPresetItems()
        )

    // Info Tab Sections (/info_sections/{sectionId}) & Entries (/info_entries/{entryId})
    val infoSections: StateFlow<List<InfoSection>> = repository
        .observeInfoSections(currentUserId)
        .catch { error ->
            unwrapOrRethrow("infoSections", error)
            emit(InfoSection.defaultSections())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = InfoSection.defaultSections()
        )

    val infoEntriesState: StateFlow<UiState<List<InfoEntry>>> = repository
        .observeInfoEntries(currentUserId)
        .map<List<InfoEntry>, UiState<List<InfoEntry>>> { UiState.Success(it) }
        .catch { error ->
            emit(
                toErrorState(
                    AppLanguageManager.tr("Gagal memuat kandungan Info", "Failed to load Info content"),
                    error
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val infoChecklistItemsState: StateFlow<UiState<List<InfoChecklistItem>>> = repository
        .observeChecklistItems(currentUserId)
        .map<List<InfoChecklistItem>, UiState<List<InfoChecklistItem>>> { UiState.Success(it) }
        .catch { error ->
            emit(
                toErrorState(
                    AppLanguageManager.tr("Gagal memuat checklist Info", "Failed to load Info checklist"),
                    error
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    // Real-time Gallery Comments stream for the currently opened gallery post
    val activePhotoComments: StateFlow<UiState<List<GalleryComment>>> = _activeGalleryPhotoId
        .flatMapLatest { photoId ->
            if (photoId.isNullOrBlank()) {
                flowOf<UiState<List<GalleryComment>>>(UiState.Success(emptyList()))
            } else {
                repository.observeGalleryComments(photoId, currentUserId)
                    .map<List<GalleryComment>, UiState<List<GalleryComment>>> { UiState.Success(it) }
                    .catch { error ->
                        emit(
                            toErrorState(
                                AppLanguageManager.tr("Gagal memuat komen foto", "Failed to load photo comments"),
                                error
                            )
                        )
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(emptyList())
        )

    // Real-time News Comments stream for the currently opened news article
    val activeNewsComments: StateFlow<UiState<List<NewsComment>>> = _activeNewsArticleId
        .flatMapLatest { newsId ->
            if (newsId.isNullOrBlank()) {
                flowOf<UiState<List<NewsComment>>>(UiState.Success(emptyList()))
            } else {
                repository.observeNewsComments(newsId, currentUserId)
                    .map<List<NewsComment>, UiState<List<NewsComment>>> { UiState.Success(it) }
                    .catch { error ->
                        emit(
                            toErrorState(
                                AppLanguageManager.tr("Gagal memuat komen berita", "Failed to load news comments"),
                                error
                            )
                        )
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(emptyList())
        )

    // Real-time Community Discussions stream (/discussions)
    val discussionsState: StateFlow<UiState<List<DiscussionPost>>> = effectiveIsAdmin
        .flatMapLatest { admin ->
            repository.observeDiscussions(currentUserId, admin, isBootstrappedAdmin)
                .map<List<DiscussionPost>, UiState<List<DiscussionPost>>> { UiState.Success(it) }
                .catch { error ->
                    emit(
                        toErrorState(
                            AppLanguageManager.tr(
                                "Gagal memuat senarai perbincangan",
                                "Failed to load discussions"
                            ),
                            error
                        )
                    )
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    // Real-time Multi-layer Replies stream for the currently opened discussion thread
    val activeDiscussionReplies: StateFlow<UiState<List<DiscussionReply>>> = _activeDiscussionId
        .flatMapLatest { discussionId ->
            if (discussionId.isNullOrBlank()) {
                flowOf<UiState<List<DiscussionReply>>>(UiState.Success(emptyList()))
            } else {
                repository.observeDiscussionReplies(discussionId, currentUserId)
                    .map<List<DiscussionReply>, UiState<List<DiscussionReply>>> { replies ->
                        _discussionReplyCounts.value =
                            _discussionReplyCounts.value + (discussionId to replies.size)
                        UiState.Success(replies)
                    }
                    .catch { error ->
                        emit(
                            toErrorState(
                                AppLanguageManager.tr(
                                    "Gagal memuat balasan perbincangan",
                                    "Failed to load discussion replies"
                                ),
                                error
                            )
                        )
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(emptyList())
        )

    // Real-time Church Members directory stream (Admin-only tab)
    val membersState: StateFlow<UiState<List<ChurchMemberPublic>>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf<UiState<List<ChurchMemberPublic>>>(UiState.Success(emptyList()))
            else repository.observeChurchMembers(currentUserId)
                .map<List<ChurchMemberPublic>, UiState<List<ChurchMemberPublic>>> { UiState.Success(it) }
                .catch { error ->
                    emit(toErrorState(AppLanguageManager.tr("Gagal memuat senarai ahli jemaat", "Failed to load congregation members list"), error))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    // User private profile stream
    val userProfile: StateFlow<UserProfile?> = repository
        .observeUserProfile(currentUserId)
        .catch { error ->
            unwrapOrRethrow("user_profile", error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    // Signed-in user's own member card + members-list membership status
    val ownMemberStatus: StateFlow<OwnMemberStatus> = repository
        .observeOwnMemberStatus(
            uid = currentUserId,
            email = userEmail,
            candidateNamesFlow = userProfile.map { profile ->
                listOfNotNull(profile?.displayName, userDisplayName)
            }
        )
        .catch { error ->
            unwrapOrRethrow("own_member_status", error)
            emit(OwnMemberStatus(detail = null, isInMembersList = false, isLoaded = true))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = OwnMemberStatus()
        )

    // Signed-in Jemaat's own linked full member record (matched by verified Google email)
    val ownMemberDetail: StateFlow<ChurchMemberDetail?> = ownMemberStatus
        .map { it.detail }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    // User bookmarks stream
    val bookmarks: StateFlow<List<UserBookmark>> = repository
        .observeUserBookmarks(currentUserId)
        .catch { error ->
            unwrapOrRethrow("bookmarks", error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    // User liked photo IDs stream
    val likedPhotoIds: StateFlow<Set<String>> = repository
        .observeLikedPhotoIds(currentUserId)
        .catch { error ->
            unwrapOrRethrow("liked_photos", error)
            emit(emptySet())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptySet()
        )

    // User liked discussion post IDs stream
    val likedDiscussionPostIds: StateFlow<Set<String>> = repository
        .observeLikedDiscussionPostIds(currentUserId)
        .catch { error ->
            unwrapOrRethrow("liked_discussions", error)
            emit(emptySet())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptySet()
        )

    // User liked discussion reply composite keys ("${discussionId}__${replyId}") stream
    val likedDiscussionReplyKeys: StateFlow<Set<String>> = repository
        .observeLikedDiscussionReplyKeys(currentUserId)
        .catch { error ->
            unwrapOrRethrow("liked_discussion_replies", error)
            emit(emptySet())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptySet()
        )

    // Delegated admins stream (only queried when user is admin)
    val adminMembers: StateFlow<List<AdminMember>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else repository.observeAdminMembers(currentUserId, isBootstrappedAdmin)
                .catch { error ->
                    unwrapOrRethrow("admins", error)
                    emit(emptyList())
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    // Signed-in Google users stream (strictly admin-only)
    val registeredUsers: StateFlow<List<UserProfile>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else repository.observeRegisteredUsers(currentUserId)
                .catch { error ->
                    unwrapOrRethrow("registered_users", error)
                    emit(emptyList())
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    // --- FILTER ACTIONS ---

    fun setNewsSearchQuery(query: String) {
        _newsSearchQuery.value = query
    }

    fun selectNewsCategory(categoryCode: String?) {
        _selectedNewsCategory.value = categoryCode
    }

    fun setScheduleSearchQuery(query: String) {
        _scheduleSearchQuery.value = query
    }

    fun selectScheduleCategory(categoryCode: String?) {
        _selectedScheduleCategory.value = categoryCode
    }

    fun selectGalleryCategory(categoryCode: String?) {
        _selectedGalleryCategory.value = categoryCode
    }

    fun setMemberSearchQuery(query: String) {
        _memberSearchQuery.value = query
    }

    fun clearUnreadNewMemberCount() {
        _unreadNewMemberCount.value = 0
    }

    fun loadMemberDetail(memberId: String) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            _isLoadingMemberDetail.value = true
            try {
                val result = repository.getChurchMemberDetail(memberId)
                result.onSuccess { detail ->
                    if (detail != null) {
                        _selectedMemberDetail.value = detail
                    } else {
                        _snackbarMessage.tryEmit(
                            AppLanguageManager.tr(
                                "Maklumat lengkap ahli tidak dijumpai.",
                                "Full member details were not found."
                            )
                        )
                    }
                }.onFailure { err ->
                    _snackbarMessage.tryEmit(
                        err.localizedMessage ?: AppLanguageManager.tr(
                            "Gagal memuat maklumat ahli.",
                            "Failed to load member details."
                        )
                    )
                }
            } finally {
                _isLoadingMemberDetail.value = false
            }
        }
    }

    fun loadMemberDetailFromQr(rawQrValue: String) {
        if (!isAdmin.value) return
        val parsed = MemberQrUtils.parseMemberQrPayload(rawQrValue)
        if (parsed == null) {
            _snackbarMessage.tryEmit(
                AppLanguageManager.tr(
                    "Kod QR ini bukan Kad Ahli SIB Toburon yang sah.",
                    "This QR code is not a valid SIB Toburon Member Card."
                )
            )
            return
        }

        if (!parsed.memberId.isNullOrBlank()) {
            loadMemberDetail(parsed.memberId)
            return
        }

        // Fallback when member had not linked a record yet when QR was generated: look up by email
        val targetEmail = parsed.email
        if (targetEmail.isNullOrBlank()) {
            _snackbarMessage.tryEmit(
                AppLanguageManager.tr(
                    "Ahli ini belum melengkapkan pendaftaran maklumat Kad Ahli.",
                    "This member has not completed their Member Card registration yet."
                )
            )
            return
        }

        val memberIds = (membersState.value as? UiState.Success)?.data?.map { it.id }.orEmpty()
        viewModelScope.launch {
            _isLoadingMemberDetail.value = true
            try {
                val result = repository.getAllChurchMemberDetails(memberIds, isBootstrappedAdmin)
                result.onSuccess { details ->
                    val matched = details.firstOrNull {
                        it.memberEmail.equals(targetEmail, ignoreCase = true)
                    }
                    if (matched != null) {
                        _selectedMemberDetail.value = matched
                    } else {
                        _snackbarMessage.tryEmit(
                            AppLanguageManager.tr(
                                "Ahli ($targetEmail) belum melengkapkan pendaftaran maklumat ahli.",
                                "Member ($targetEmail) has not completed member details registration yet."
                            )
                        )
                    }
                }.onFailure { err ->
                    _snackbarMessage.tryEmit(
                        err.localizedMessage ?: AppLanguageManager.tr(
                            "Gagal memuat maklumat ahli daripada Kod QR.",
                            "Failed to load member details from QR Code."
                        )
                    )
                }
            } finally {
                _isLoadingMemberDetail.value = false
            }
        }
    }

    fun clearSelectedMemberDetail() {
        _selectedMemberDetail.value = null
    }

    fun prepareMembersForExport(onReady: (List<ChurchMemberDetail>) -> Unit) {
        if (!isAdmin.value) return
        val memberIds = (membersState.value as? UiState.Success)?.data?.map { it.id }.orEmpty()
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = repository.getAllChurchMemberDetails(memberIds, isBootstrappedAdmin)
                result.onSuccess { details ->
                    if (details.isEmpty()) {
                        _snackbarMessage.tryEmit(
                            AppLanguageManager.tr(
                                "Tiada senarai ahli untuk dieksport.",
                                "No members available to export."
                            )
                        )
                    } else {
                        onReady(details)
                    }
                }.onFailure { err ->
                    _snackbarMessage.tryEmit(
                        err.localizedMessage ?: AppLanguageManager.tr(
                            "Gagal menyediakan data eksport ahli.",
                            "Failed to prepare member export data."
                        )
                    )
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun showSnackbar(message: String) {
        _snackbarMessage.tryEmit(message)
    }

    // --- MUTATIONS ---

    fun saveNews(
        existingId: String?,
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
        notifyOnUpdate: Boolean = false,
        onComplete: () -> Unit = {}
    ) {
        val previouslyDraft = existingId != null &&
            (newsState.value as? UiState.Success)?.data
                ?.firstOrNull { it.id == existingId }?.published == false
        val isUpdateAlert = existingId != null && !previouslyDraft && published && notifyOnUpdate
        val willNotify = published && (existingId == null || previouslyDraft || notifyOnUpdate)
        val message = when {
            isUpdateAlert -> AppLanguageManager.tr(
                "Berita dikemas kini & notifikasi dihantar kepada jemaat.",
                "News updated & notification sent to the congregation."
            )
            willNotify -> AppLanguageManager.tr(
                "Berita diterbitkan & notifikasi dihantar kepada jemaat.",
                "News published & notification sent to the congregation."
            )
            existingId == null -> AppLanguageManager.tr(
                "Draf berita berjaya disimpan.",
                "News draft saved successfully."
            )
            else -> AppLanguageManager.tr(
                "Berita berjaya dikemas kini.",
                "News updated successfully."
            )
        }
        runMutation(
            successMessage = message,
            onComplete = onComplete
        ) {
            if (existingId == null) {
                repository.createNews(
                    title, summary, content, categoryCode, authorName,
                    coverPreset, imageUrl, imageBase64, pinned, published
                )
            } else {
                repository.updateNews(
                    existingId, title, summary, content, categoryCode, authorName,
                    coverPreset, imageUrl, imageBase64, pinned, published,
                    notifyOnPublish = published && (previouslyDraft || notifyOnUpdate),
                    isUpdateAlert = isUpdateAlert
                )
            }
        }
    }

    fun deleteNews(newsId: String, onComplete: () -> Unit = {}) {
        if (!isAdmin.value) return
        runMutation(
            successMessage = AppLanguageManager.tr("Berita telah dipadam.", "News item deleted."),
            onComplete = {
                if (_activeNewsArticleId.value == newsId) {
                    _activeNewsArticleId.value = null
                }
                onComplete()
            }
        ) {
            repository.deleteNews(newsId)
        }
    }

    fun toggleNewsPinned(article: NewsArticle) {
        if (!isAdmin.value) return
        val nextPinned = !article.pinned
        val message = if (nextPinned) {
            AppLanguageManager.tr(
                "Berita disematkan sebagai Berita Utama.",
                "News pinned as Featured News."
            )
        } else {
            AppLanguageManager.tr(
                "Berita dikeluarkan daripada Berita Utama.",
                "News unpinned from Featured News."
            )
        }
        runMutation(message) {
            repository.setNewsPinned(article.id, nextPinned)
        }
    }

    fun observeCommentsForNews(newsId: String?) {
        _activeNewsArticleId.value = newsId
    }

    fun postNewsComment(
        newsId: String,
        text: String,
        parentCommentId: String? = null,
        replyToAuthorName: String? = null,
        onComplete: () -> Unit = {}
    ) {
        if (isGuest) {
            _snackbarMessage.tryEmit(
                AppLanguageManager.tr(
                    "Log masuk dengan akaun Google di tab Akaun untuk menulis komen atau membalas.",
                    "Sign in with Google in the Account tab to comment or reply."
                )
            )
            return
        }
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return
        val resolvedAuthor = userProfile.value?.displayName?.trim()?.takeIf { it.isNotBlank() }
            ?: userDisplayName?.trim()?.takeIf { it.isNotBlank() }
            ?: userEmail?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "Jemaat SIB Toburon"

        viewModelScope.launch {
            _isPostingNewsComment.value = true
            try {
                val result = repository.addNewsComment(
                    newsId = newsId,
                    authorName = resolvedAuthor,
                    text = cleanText,
                    parentCommentId = parentCommentId,
                    replyToAuthorName = replyToAuthorName
                )
                result.onSuccess {
                    onComplete()
                }.onFailure { err ->
                    _snackbarMessage.tryEmit(
                        err.localizedMessage ?: AppLanguageManager.tr(
                            "Gagal menghantar komen.",
                            "Failed to post comment."
                        )
                    )
                }
            } finally {
                _isPostingNewsComment.value = false
            }
        }
    }

    fun deleteNewsComment(newsId: String, commentId: String, onComplete: () -> Unit = {}) {
        if (isGuest) return
        runMutation(
            successMessage = AppLanguageManager.tr("Komen telah dipadam.", "Comment deleted."),
            onComplete = onComplete
        ) {
            repository.deleteNewsComment(newsId, commentId)
        }
    }

    fun saveSchedule(
        existingId: String?,
        title: String,
        description: String,
        categoryCode: String,
        dateLabel: String,
        timeLabel: String,
        location: String,
        speaker: String,
        recurring: Boolean,
        published: Boolean,
        pinned: Boolean = false,
        notifyOnUpdate: Boolean = false,
        onComplete: () -> Unit = {}
    ) {
        val existingSchedule = existingId?.let { id ->
            (schedulesState.value as? UiState.Success)?.data?.firstOrNull { it.id == id }
        }
        val previouslyDraft = existingSchedule?.published == false
        val resolvedSortOrder = existingSchedule?.sortOrder?.coerceIn(0L, 9_999_999_999_999L)
            ?: System.currentTimeMillis().coerceIn(0L, 9_999_999_999_999L)
        val isUpdateAlert = existingId != null && !previouslyDraft && published && notifyOnUpdate
        val willNotify = published && (existingId == null || previouslyDraft || notifyOnUpdate)
        val message = when {
            isUpdateAlert -> AppLanguageManager.tr(
                "Jadual dikemas kini & notifikasi dihantar kepada jemaat.",
                "Schedule updated & notification sent to the congregation."
            )
            willNotify -> AppLanguageManager.tr(
                "Jadual diterbitkan & notifikasi dihantar kepada jemaat.",
                "Schedule published & notification sent to the congregation."
            )
            existingId == null -> AppLanguageManager.tr(
                "Draf jadual kegiatan berjaya disimpan.",
                "Activity schedule draft saved."
            )
            else -> AppLanguageManager.tr(
                "Jadual kegiatan berjaya dikemas kini.",
                "Activity schedule updated successfully."
            )
        }
        runMutation(
            successMessage = message,
            onComplete = onComplete
        ) {
            if (existingId == null) {
                repository.createSchedule(
                    title, description, categoryCode, dateLabel, timeLabel,
                    location, speaker, resolvedSortOrder, recurring, published, pinned
                )
            } else {
                repository.updateSchedule(
                    existingId, title, description, categoryCode, dateLabel, timeLabel,
                    location, speaker, resolvedSortOrder, recurring, published, pinned,
                    notifyOnPublish = published && (previouslyDraft || notifyOnUpdate),
                    isUpdateAlert = isUpdateAlert
                )
            }
        }
    }

    fun deleteSchedule(scheduleId: String, onComplete: () -> Unit = {}) {
        if (!isAdmin.value) return
        runMutation(
            successMessage = AppLanguageManager.tr("Jadual kegiatan telah dipadam.", "Activity schedule deleted."),
            onComplete = onComplete
        ) {
            repository.deleteSchedule(scheduleId)
        }
    }

    fun toggleSchedulePinned(schedule: ChurchSchedule) {
        if (!isAdmin.value) return
        val nextPinned = !schedule.pinned
        val message = if (nextPinned) {
            AppLanguageManager.tr(
                "Jadual disematkan di bahagian atas.",
                "Schedule pinned to the top."
            )
        } else {
            AppLanguageManager.tr(
                "Semat jadual dikeluarkan.",
                "Schedule unpinned."
            )
        }
        runMutation(message) {
            repository.setSchedulePinned(schedule.id, nextPinned)
        }
    }

    fun toggleScheduleFeaturedInNews(schedule: ChurchSchedule, onComplete: () -> Unit = {}) {
        if (!isAdmin.value) return
        val nextFeatured = !schedule.featuredInNews
        val message = if (nextFeatured) {
            AppLanguageManager.tr(
                "Kegiatan ditambah ke menu Utama (Penanda Penting).",
                "Activity pinned to the Main tab (Important Highlight)."
            )
        } else {
            AppLanguageManager.tr(
                "Kegiatan dikeluarkan daripada menu Utama.",
                "Activity removed from the Main tab."
            )
        }
        runMutation(message, onComplete = onComplete) {
            repository.setScheduleFeaturedInNews(schedule.id, nextFeatured)
        }
    }

    fun saveGalleryPhoto(
        existingId: String?,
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
        notifyOnUpdate: Boolean = false,
        onComplete: () -> Unit = {}
    ) {
        val existingPhoto = existingId?.let { id ->
            (galleryState.value as? UiState.Success)?.data?.firstOrNull { it.id == id }
        }
        val previouslyDraft = existingPhoto?.published == false
        val isUpdateAlert = existingId != null && !previouslyDraft && published && notifyOnUpdate
        val willNotify = published && (existingId == null || previouslyDraft || notifyOnUpdate)
        val totalCount = (if (!imageBase64.isNullOrBlank()) 1 else 0) + extraImagesBase64.count { it.isNotBlank() }
        val message = when {
            isUpdateAlert -> AppLanguageManager.tr(
                "Album galeri dikemas kini & notifikasi dihantar kepada jemaat.",
                "Gallery album updated & notification sent to the congregation."
            )
            willNotify && existingId == null && totalCount > 1 -> AppLanguageManager.tr(
                "$totalCount foto dimuat naik & notifikasi dihantar kepada jemaat.",
                "$totalCount photos uploaded & notification sent to the congregation."
            )
            willNotify -> AppLanguageManager.tr(
                "Foto galeri diterbitkan & notifikasi dihantar kepada jemaat.",
                "Gallery album published & notification sent to the congregation."
            )
            existingId == null -> AppLanguageManager.tr(
                "Draf foto galeri berjaya disimpan.",
                "Gallery draft saved."
            )
            else -> AppLanguageManager.tr(
                "Maklumat foto berjaya dikemas kini.",
                "Photo details updated successfully."
            )
        }
        runMutation(
            successMessage = message,
            onComplete = onComplete
        ) {
            if (existingId == null) {
                repository.createGalleryPhoto(
                    title, caption, categoryCode, eventDate, coverPreset,
                    imageUrl, imageBase64, extraImagesBase64, photographerName, published
                )
            } else {
                repository.updateGalleryPhoto(
                    existingId, title, caption, categoryCode, eventDate, coverPreset,
                    imageUrl, imageBase64, extraImagesBase64, photographerName, published,
                    notifyOnPublish = published && (previouslyDraft || notifyOnUpdate),
                    isUpdateAlert = isUpdateAlert
                )
            }
        }
    }

    fun deleteGalleryPhoto(photoId: String, onComplete: () -> Unit = {}) {
        if (!isAdmin.value) return
        runMutation(
            successMessage = AppLanguageManager.tr("Foto telah dipadam daripada galeri.", "Photo deleted from gallery."),
            onComplete = {
                if (_activeGalleryPhotoId.value == photoId) {
                    _activeGalleryPhotoId.value = null
                }
                onComplete()
            }
        ) {
            repository.deleteGalleryPhoto(photoId)
        }
    }

    fun togglePhotoLike(photoId: String) {
        if (isGuest) {
            _snackbarMessage.tryEmit(
                AppLanguageManager.tr(
                    "Log masuk dengan akaun Google di tab Akaun untuk memberi tanda suka pada foto.",
                    "Sign in with Google in the Account tab to like photos."
                )
            )
            return
        }
        val alreadyLiked = likedPhotoIds.value.contains(photoId)
        viewModelScope.launch {
            val result = repository.togglePhotoLike(photoId, alreadyLiked)
            result.onFailure { err ->
                _snackbarMessage.tryEmit(
                    err.localizedMessage ?: AppLanguageManager.tr(
                        "Gagal mengemas kini tanda suka foto.",
                        "Failed to update photo like."
                    )
                )
            }
        }
    }

    fun observeCommentsForPhoto(photoId: String?) {
        _activeGalleryPhotoId.value = photoId
    }

    fun postGalleryComment(
        photoId: String,
        text: String,
        parentCommentId: String? = null,
        replyToAuthorName: String? = null,
        onComplete: () -> Unit = {}
    ) {
        if (isGuest) {
            _snackbarMessage.tryEmit(
                AppLanguageManager.tr(
                    "Log masuk dengan akaun Google di tab Akaun untuk menulis komen atau membalas.",
                    "Sign in with Google in the Account tab to comment or reply."
                )
            )
            return
        }
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return
        val resolvedAuthor = userProfile.value?.displayName?.trim()?.takeIf { it.isNotBlank() }
            ?: userDisplayName?.trim()?.takeIf { it.isNotBlank() }
            ?: userEmail?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "Jemaat SIB Toburon"

        viewModelScope.launch {
            _isPostingComment.value = true
            try {
                val result = repository.addGalleryComment(
                    photoId = photoId,
                    authorName = resolvedAuthor,
                    text = cleanText,
                    parentCommentId = parentCommentId,
                    replyToAuthorName = replyToAuthorName
                )
                result.onSuccess {
                    onComplete()
                }.onFailure { err ->
                    _snackbarMessage.tryEmit(
                        err.localizedMessage ?: AppLanguageManager.tr(
                            "Gagal menghantar komen.",
                            "Failed to post comment."
                        )
                    )
                }
            } finally {
                _isPostingComment.value = false
            }
        }
    }

    fun deleteGalleryComment(photoId: String, commentId: String, onComplete: () -> Unit = {}) {
        if (isGuest) return
        runMutation(
            successMessage = AppLanguageManager.tr("Komen telah dipadam.", "Comment deleted."),
            onComplete = onComplete
        ) {
            repository.deleteGalleryComment(photoId, commentId)
        }
    }

    fun toggleBookmark(
        itemId: String,
        itemType: String,
        title: String,
        onComplete: () -> Unit = {}
    ) {
        if (isGuest) {
            _snackbarMessage.tryEmit(
                AppLanguageManager.tr(
                    "Log masuk dengan akaun Google di tab Akaun untuk menyimpan warta & jadual.",
                    "Sign in with Google in the Account tab to bookmark news & schedules."
                )
            )
            return
        }
        val alreadyBookmarked = bookmarks.value.any { it.itemId == itemId && it.itemType == itemType }
        viewModelScope.launch {
            val result = repository.toggleBookmark(itemId, itemType, title, alreadyBookmarked)
            result.onSuccess {
                _snackbarMessage.tryEmit(
                    if (alreadyBookmarked) {
                        AppLanguageManager.tr(
                            "Dibuang daripada senarai tersimpan.",
                            "Removed from your saved list."
                        )
                    } else {
                        AppLanguageManager.tr(
                            "Disimpan ke senarai peribadi anda.",
                            "Saved to your personal bookmarks."
                        )
                    }
                )
                onComplete()
            }.onFailure { err ->
                _snackbarMessage.tryEmit(
                    err.localizedMessage ?: AppLanguageManager.tr(
                        "Gagal mengemas kini senarai simpanan.",
                        "Failed to update bookmarks."
                    )
                )
            }
        }
    }

    fun saveProfile(
        displayName: String,
        fellowshipGroup: FellowshipGroup,
        onComplete: () -> Unit = {}
    ) {
        runMutation(
            successMessage = AppLanguageManager.tr("Profil jemaat berjaya disimpan.", "Member profile saved successfully."),
            onComplete = onComplete
        ) {
            repository.saveUserProfile(displayName, fellowshipGroup, userProfile.value, userEmail)
        }
    }

    fun updateProfilePhoto(
        photoBase64: String?,
        onComplete: () -> Unit = {}
    ) {
        val message = if (photoBase64.isNullOrBlank()) {
            AppLanguageManager.tr("Gambar profil telah dipadam.", "Profile photo removed.")
        } else {
            AppLanguageManager.tr("Gambar profil berjaya dikemas kini.", "Profile photo updated successfully.")
        }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = repository.updateUserProfilePhoto(
                    photoBase64 = photoBase64,
                    existingProfile = userProfile.value,
                    defaultDisplayName = userDisplayName,
                    userEmail = userEmail
                )
                result.onSuccess {
                    _snackbarMessage.tryEmit(message)
                }.onFailure { err ->
                    _snackbarMessage.tryEmit(
                        err.localizedMessage ?: AppLanguageManager.tr(
                            "Ralat berlaku semasa menyimpan gambar profil.",
                            "An error occurred while saving profile photo."
                        )
                    )
                }
            } finally {
                _isBusy.value = false
                onComplete()
            }
        }
    }

    fun addAdminMember(targetUid: String, displayName: String, roleTitle: String, onComplete: () -> Unit = {}) {
        runMutation(
            AppLanguageManager.tr("Pengurus admin berjaya ditambah.", "Admin member added successfully."),
            onComplete
        ) {
            repository.addAdminMember(targetUid, displayName, roleTitle)
        }
    }

    fun removeAdminMember(targetUid: String, onComplete: () -> Unit = {}) {
        if (!isAdmin.value) return
        runMutation(
            successMessage = AppLanguageManager.tr("Akses admin pengurus telah ditarik balik.", "Admin access revoked."),
            onComplete = onComplete
        ) {
            repository.removeAdminMember(targetUid)
        }
    }

    fun saveChurchMember(
        existingId: String?,
        fullName: String,
        myKadNumber: String?,
        phoneNumber: String? = null,
        gender: MemberGender,
        birthDateIso: String,
        baptismStatus: BaptismStatus,
        denomination: String,
        maritalStatus: MaritalStatus,
        spouseName: String?,
        sibMembershipNumber: String?,
        passportPhotoBase64: String? = null,
        memberEmail: String? = null,
        onComplete: () -> Unit = {}
    ) {
        val cleanMyKad = myKadNumber?.trim()?.takeIf { it.isNotEmpty() }
        val cleanPhone = phoneNumber?.trim()?.takeIf { it.isNotEmpty() }
        val cleanDenom = if (baptismStatus == BaptismStatus.DIBAPTIS) denomination.trim() else ""
        val cleanSpouse = if (maritalStatus == MaritalStatus.BERKAHWIN) {
            spouseName?.trim()?.takeIf { it.isNotEmpty() }
        } else {
            null
        }
        val cleanSibNo = sibMembershipNumber?.trim()?.takeIf { it.isNotEmpty() }
        val cleanPhoto = passportPhotoBase64?.trim()?.takeIf { it.isNotEmpty() }
        val cleanEmail = memberEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        runMutation(
            successMessage = if (existingId == null) {
                AppLanguageManager.tr("Ahli jemaat berjaya didaftarkan.", "Congregation member registered successfully.")
            } else {
                AppLanguageManager.tr("Maklumat ahli berjaya dikemas kini.", "Member information updated successfully.")
            },
            onComplete = {
                if (existingId != null && _selectedMemberDetail.value?.id == existingId) {
                    _selectedMemberDetail.value = _selectedMemberDetail.value?.copy(
                        fullName = fullName.trim(),
                        myKadNumber = cleanMyKad,
                        phoneNumber = cleanPhone,
                        gender = gender.code,
                        birthDate = birthDateIso.trim(),
                        baptismStatus = baptismStatus.code,
                        denomination = cleanDenom,
                        maritalStatus = maritalStatus.code,
                        spouseName = cleanSpouse,
                        sibMembershipNumber = cleanSibNo,
                        passportPhotoBase64 = cleanPhoto,
                        memberEmail = cleanEmail
                    )
                }
                onComplete()
            }
        ) {
            if (existingId == null) {
                repository.createChurchMember(
                    fullName = fullName,
                    myKadNumber = cleanMyKad,
                    phoneNumber = cleanPhone,
                    gender = gender,
                    birthDateIso = birthDateIso,
                    baptismStatus = baptismStatus,
                    denomination = cleanDenom,
                    maritalStatus = maritalStatus,
                    spouseName = cleanSpouse,
                    sibMembershipNumber = cleanSibNo,
                    passportPhotoBase64 = cleanPhoto,
                    memberEmail = cleanEmail
                )
            } else {
                repository.updateChurchMember(
                    memberId = existingId,
                    fullName = fullName,
                    myKadNumber = cleanMyKad,
                    phoneNumber = cleanPhone,
                    gender = gender,
                    birthDateIso = birthDateIso,
                    baptismStatus = baptismStatus,
                    denomination = cleanDenom,
                    maritalStatus = maritalStatus,
                    spouseName = cleanSpouse,
                    sibMembershipNumber = cleanSibNo,
                    passportPhotoBase64 = cleanPhoto,
                    memberEmail = cleanEmail
                )
            }
        }
    }

    fun saveOwnChurchMember(
        fullName: String,
        myKadNumber: String?,
        phoneNumber: String? = null,
        gender: MemberGender,
        birthDateIso: String,
        baptismStatus: BaptismStatus,
        denomination: String,
        maritalStatus: MaritalStatus,
        spouseName: String?,
        sibMembershipNumber: String?,
        passportPhotoBase64: String? = null,
        onComplete: () -> Unit = {}
    ) {
        val verifiedEmail = userEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        if (isGuest || verifiedEmail == null) {
            _snackbarMessage.tryEmit(
                AppLanguageManager.tr(
                    "Sila log masuk dengan akaun Google untuk mengisi maklumat ahli.",
                    "Please sign in with Google to fill in your member details."
                )
            )
            return
        }
        val existingOwnId = ownMemberDetail.value?.id
        val cleanMyKad = myKadNumber?.trim()?.takeIf { it.isNotEmpty() }
        val cleanPhone = phoneNumber?.trim()?.takeIf { it.isNotEmpty() }
        val cleanDenom = if (baptismStatus == BaptismStatus.DIBAPTIS) denomination.trim() else ""
        val cleanSpouse = if (maritalStatus == MaritalStatus.BERKAHWIN) {
            spouseName?.trim()?.takeIf { it.isNotEmpty() }
        } else {
            null
        }
        val cleanSibNo = sibMembershipNumber?.trim()?.takeIf { it.isNotEmpty() }
        val cleanPhoto = passportPhotoBase64?.trim()?.takeIf { it.isNotEmpty() }

        runMutation(
            successMessage = if (existingOwnId == null) {
                AppLanguageManager.tr(
                    "Kad Ahli dilengkapkan & ditambah secara automatik ke senarai ahli Admin.",
                    "Member Card completed & automatically added to the Admin members list."
                )
            } else {
                AppLanguageManager.tr(
                    "Maklumat Kad Ahli dikemas kini & disegerakkan secara automatik ke senarai ahli Admin.",
                    "Member Card updated & automatically synced to the Admin members list."
                )
            },
            onComplete = onComplete
        ) {
            if (existingOwnId == null) {
                repository.registerOwnChurchMember(
                    fullName = fullName,
                    myKadNumber = cleanMyKad,
                    phoneNumber = cleanPhone,
                    gender = gender,
                    birthDateIso = birthDateIso,
                    baptismStatus = baptismStatus,
                    denomination = cleanDenom,
                    maritalStatus = maritalStatus,
                    spouseName = cleanSpouse,
                    sibMembershipNumber = cleanSibNo,
                    passportPhotoBase64 = cleanPhoto,
                    verifiedMemberEmail = verifiedEmail
                )
            } else {
                repository.updateChurchMember(
                    memberId = existingOwnId,
                    fullName = fullName,
                    myKadNumber = cleanMyKad,
                    phoneNumber = cleanPhone,
                    gender = gender,
                    birthDateIso = birthDateIso,
                    baptismStatus = baptismStatus,
                    denomination = cleanDenom,
                    maritalStatus = maritalStatus,
                    spouseName = cleanSpouse,
                    sibMembershipNumber = cleanSibNo,
                    passportPhotoBase64 = cleanPhoto,
                    memberEmail = verifiedEmail
                )
            }
        }
    }

    fun deleteChurchMember(memberId: String, onComplete: () -> Unit = {}) {
        runMutation(
            successMessage = AppLanguageManager.tr(
                "Ahli jemaat telah dipadam daripada senarai.",
                "Member removed from the directory."
            ),
            onComplete = {
                if (_selectedMemberDetail.value?.id == memberId) {
                    _selectedMemberDetail.value = null
                }
                onComplete()
            }
        ) {
            repository.deleteChurchMember(memberId)
        }
    }

    fun saveAppVersionConfig(
        latestVersionCode: Int,
        latestVersionName: String,
        releaseNotes: String,
        updateUrl: String,
        forceUpdate: Boolean,
        onComplete: () -> Unit = {}
    ) {
        if (!isAdmin.value) return
        runMutation(
            successMessage = AppLanguageManager.tr(
                "Tetapan versi aplikasi v$latestVersionName (Kod $latestVersionCode) berjaya dikemas kini.",
                "App version config v$latestVersionName (Build $latestVersionCode) updated."
            ),
            onComplete = onComplete
        ) {
            repository.saveAppVersionConfig(
                latestVersionCode = latestVersionCode,
                latestVersionName = latestVersionName,
                releaseNotes = releaseNotes,
                updateUrl = updateUrl,
                forceUpdate = forceUpdate
            )
        }
    }

    fun ensureMemberRegistrationConfig() {
        if (!isAdmin.value) return
        viewModelScope.launch {
            repository.ensureMemberRegistrationConfig()
                .onFailure { err ->
                    _snackbarMessage.tryEmit(
                        err.localizedMessage ?: AppLanguageManager.tr(
                            "Gagal menyediakan pautan pendaftaran ahli.",
                            "Failed to initialize member registration link."
                        )
                    )
                }
        }
    }

    fun saveMemberRegistrationConfig(
        portalUrl: String,
        accessToken: String,
        enabled: Boolean,
        successMessage: String? = null,
        onComplete: () -> Unit = {}
    ) {
        if (!isAdmin.value) return
        val resolvedMsg = successMessage ?: AppLanguageManager.tr(
            if (enabled) "Pautan & QR pendaftaran ahli dikemas kini."
            else "Pendaftaran ahli melalui pautan web dijeda.",
            if (enabled) "Member registration QR & link updated."
            else "Web member registration paused."
        )
        runMutation(
            successMessage = resolvedMsg,
            onComplete = onComplete
        ) {
            repository.saveMemberRegistrationConfig(
                portalUrl = portalUrl,
                accessToken = accessToken,
                enabled = enabled
            )
        }
    }

    fun regenerateMemberRegistrationToken(onComplete: () -> Unit = {}) {
        if (!isAdmin.value) return
        val current = memberRegistrationConfig.value
        val portal = current?.portalUrl?.takeIf { it.startsWith("https://") }
            ?: MemberRegistrationConfig.DEFAULT_PORTAL_URL
        val newToken = MemberQrUtils.generateRegistrationAccessToken()
        runMutation(
            successMessage = AppLanguageManager.tr(
                "Kod QR & pautan pendaftaran baharu berjaya dijana.",
                "New registration QR code & link generated."
            ),
            onComplete = onComplete
        ) {
            repository.saveMemberRegistrationConfig(
                portalUrl = portal,
                accessToken = newToken,
                enabled = true
            )
        }
    }

    fun saveNewsCategory(
        existingCode: String?,
        labelMs: String,
        labelEn: String,
        onComplete: () -> Unit = {}
    ) {
        if (!isAdmin.value) return
        val message = if (existingCode.isNullOrBlank()) {
            AppLanguageManager.tr("Kategori berita baharu ditambah.", "News category added.")
        } else {
            AppLanguageManager.tr("Kategori berita dikemas kini.", "News category updated.")
        }
        runMutation(successMessage = message, onComplete = onComplete) {
            repository.saveCategoryItem(
                collection = BulletinRepository.COLLECTION_NEWS_CATEGORIES,
                defaults = NewsCategory.defaultCategoryItems(),
                existingCode = existingCode,
                labelMs = labelMs,
                labelEn = labelEn
            )
        }
    }

    fun deleteNewsCategory(code: String, onComplete: () -> Unit = {}) {
        if (!isAdmin.value) return
        runMutation(
            successMessage = AppLanguageManager.tr("Kategori berita dipadam.", "News category deleted."),
            onComplete = {
                if (_selectedNewsCategory.value.equals(code, ignoreCase = true)) {
                    _selectedNewsCategory.value = null
                }
                onComplete()
            }
        ) {
            repository.deleteCategoryItem(
                collection = BulletinRepository.COLLECTION_NEWS_CATEGORIES,
                defaults = NewsCategory.defaultCategoryItems(),
                code = code
            )
        }
    }

    fun saveScheduleCategory(
        existingCode: String?,
        labelMs: String,
        labelEn: String,
        onComplete: () -> Unit = {}
    ) {
        if (!isAdmin.value) return
        val message = if (existingCode.isNullOrBlank()) {
            AppLanguageManager.tr("Kategori jadual baharu ditambah.", "Schedule category added.")
        } else {
            AppLanguageManager.tr("Kategori jadual dikemas kini.", "Schedule category updated.")
        }
        runMutation(successMessage = message, onComplete = onComplete) {
            repository.saveCategoryItem(
                collection = BulletinRepository.COLLECTION_SCHEDULE_CATEGORIES,
                defaults = ScheduleCategory.defaultCategoryItems(),
                existingCode = existingCode,
                labelMs = labelMs,
                labelEn = labelEn
            )
        }
    }

    fun deleteScheduleCategory(code: String, onComplete: () -> Unit = {}) {
        if (!isAdmin.value) return
        runMutation(
            successMessage = AppLanguageManager.tr("Kategori jadual dipadam.", "Schedule category deleted."),
            onComplete = {
                if (_selectedScheduleCategory.value.equals(code, ignoreCase = true)) {
                    _selectedScheduleCategory.value = null
                }
                onComplete()
            }
        ) {
            repository.deleteCategoryItem(
                collection = BulletinRepository.COLLECTION_SCHEDULE_CATEGORIES,
                defaults = ScheduleCategory.defaultCategoryItems(),
                code = code
            )
        }
    }

    fun saveGalleryCategory(
        existingCode: String?,
        labelMs: String,
        labelEn: String,
        onComplete: () -> Unit = {}
    ) {
        if (!isAdmin.value) return
        val message = if (existingCode.isNullOrBlank()) {
            AppLanguageManager.tr("Kategori galeri baharu ditambah.", "Photo gallery category added.")
        } else {
            AppLanguageManager.tr("Kategori galeri dikemas kini.", "Photo gallery category updated.")
        }
        runMutation(successMessage = message, onComplete = onComplete) {
            repository.saveCategoryItem(
                collection = BulletinRepository.COLLECTION_GALLERY_CATEGORIES,
                defaults = GalleryCategory.defaultCategoryItems(),
                existingCode = existingCode,
                labelMs = labelMs,
                labelEn = labelEn
            )
        }
    }

    fun deleteGalleryCategory(code: String, onComplete: () -> Unit = {}) {
        if (!isAdmin.value) return
        runMutation(
            successMessage = AppLanguageManager.tr("Kategori galeri dipadam.", "Photo gallery category deleted."),
            onComplete = {
                if (_selectedGalleryCategory.value.equals(code, ignoreCase = true)) {
                    _selectedGalleryCategory.value = null
                }
                onComplete()
            }
        ) {
            repository.deleteCategoryItem(
                collection = BulletinRepository.COLLECTION_GALLERY_CATEGORIES,
                defaults = GalleryCategory.defaultCategoryItems(),
                code = code
            )
        }
    }

    fun reorderNewsCategories(orderedCodes: List<String>) {
        if (!isAdmin.value || orderedCodes.isEmpty()) return
        viewModelScope.launch {
            repository.reorderCategories(
                collection = BulletinRepository.COLLECTION_NEWS_CATEGORIES,
                defaults = NewsCategory.defaultCategoryItems(),
                orderedCodes = orderedCodes
            ).onFailure { err ->
                _snackbarMessage.tryEmit(
                    err.localizedMessage ?: AppLanguageManager.tr(
                        "Gagal mengemas kini susunan kategori Utama.",
                        "Failed to update Main category order."
                    )
                )
            }
        }
    }

    fun reorderScheduleCategories(orderedCodes: List<String>) {
        if (!isAdmin.value || orderedCodes.isEmpty()) return
        viewModelScope.launch {
            repository.reorderCategories(
                collection = BulletinRepository.COLLECTION_SCHEDULE_CATEGORIES,
                defaults = ScheduleCategory.defaultCategoryItems(),
                orderedCodes = orderedCodes
            ).onFailure { err ->
                _snackbarMessage.tryEmit(
                    err.localizedMessage ?: AppLanguageManager.tr(
                        "Gagal mengemas kini susunan kategori Jadual.",
                        "Failed to update Schedule category order."
                    )
                )
            }
        }
    }

    fun reorderGalleryCategories(orderedCodes: List<String>) {
        if (!isAdmin.value || orderedCodes.isEmpty()) return
        viewModelScope.launch {
            repository.reorderCategories(
                collection = BulletinRepository.COLLECTION_GALLERY_CATEGORIES,
                defaults = GalleryCategory.defaultCategoryItems(),
                orderedCodes = orderedCodes
            ).onFailure { err ->
                _snackbarMessage.tryEmit(
                    err.localizedMessage ?: AppLanguageManager.tr(
                        "Gagal mengemas kini susunan kategori Galeri.",
                        "Failed to update Gallery category order."
                    )
                )
            }
        }
    }

    fun saveMainThemeConfig(
        imageUrl: String?,
        imageBase64: String?,
        taglineMs: String?,
        taglineEn: String?,
        christmasMode: Boolean = false,
        onComplete: () -> Unit = {}
    ) {
        if (!isAdmin.value) return
        runMutation(
            successMessage = AppLanguageManager.tr(
                "Tema berjaya dikemas kini.",
                "Theme updated successfully."
            ),
            onComplete = onComplete
        ) {
            repository.saveMainThemeConfig(
                imageUrl = imageUrl,
                imageBase64 = imageBase64,
                taglineMs = taglineMs,
                taglineEn = taglineEn,
                christmasMode = christmasMode
            )
        }
    }

    fun setChristmasThemeMode(enabled: Boolean) {
        if (!isAdmin.value) return
        val current = mainThemeConfig.value
        runMutation(
            successMessage = if (enabled) {
                AppLanguageManager.tr(
                    "Tema Krismas diaktifkan di seluruh aplikasi.",
                    "Christmas theme activated across the app."
                )
            } else {
                AppLanguageManager.tr(
                    "Tema Krismas dimatikan.",
                    "Christmas theme turned off."
                )
            }
        ) {
            repository.saveMainThemeConfig(
                imageUrl = current?.imageUrl,
                imageBase64 = current?.imageBase64,
                taglineMs = current?.taglineMs,
                taglineEn = current?.taglineEn,
                christmasMode = enabled
            )
        }
    }

    fun resetMainThemeConfig(onComplete: () -> Unit = {}) {
        if (!isAdmin.value) return
        runMutation(
            successMessage = AppLanguageManager.tr(
                "Tema dikembalikan kepada asal.",
                "Theme reset to default."
            ),
            onComplete = onComplete
        ) {
            repository.resetMainThemeConfig()
        }
    }

    fun saveNewsCoverPreset(
        existingCode: String?,
        labelMs: String,
        labelEn: String,
        fallbackPreset: CoverPreset,
        imageUrl: String?,
        imageBase64: String?,
        onComplete: () -> Unit = {}
    ) {
        if (!isAdmin.value) return
        val message = if (existingCode.isNullOrBlank()) {
            AppLanguageManager.tr("Praset gambar berita baharu ditambah.", "News cover preset added.")
        } else {
            AppLanguageManager.tr("Praset gambar berita dikemas kini.", "News cover preset updated.")
        }
        runMutation(successMessage = message, onComplete = onComplete) {
            repository.saveNewsCoverPreset(
                existingCode = existingCode,
                labelMs = labelMs,
                labelEn = labelEn,
                fallbackPreset = fallbackPreset,
                imageUrl = imageUrl,
                imageBase64 = imageBase64
            )
        }
    }

    fun deleteNewsCoverPreset(code: String, onComplete: () -> Unit = {}) {
        if (!isAdmin.value) return
        runMutation(
            successMessage = AppLanguageManager.tr("Praset gambar berita dipadam.", "News cover preset deleted."),
            onComplete = onComplete
        ) {
            repository.deleteNewsCoverPreset(code)
        }
    }

    fun saveInfoSection(
        existingCode: String?,
        titleMs: String,
        titleEn: String,
        descriptionMs: String,
        descriptionEn: String,
        sectionType: String = InfoSection.TYPE_LIST,
        onComplete: () -> Unit = {}
    ) {
        if (!isAdmin.value) return
        val isChecklist = sectionType.equals(InfoSection.TYPE_CHECKLIST, ignoreCase = true)
        val message = when {
            existingCode.isNullOrBlank() && isChecklist -> AppLanguageManager.tr(
                "Checklist Info baharu ditambah.",
                "Info checklist added."
            )
            !existingCode.isNullOrBlank() && isChecklist -> AppLanguageManager.tr(
                "Checklist Info dikemas kini.",
                "Info checklist updated."
            )
            existingCode.isNullOrBlank() -> AppLanguageManager.tr(
                "Item senarai Info ditambah.",
                "Info list item added."
            )
            else -> AppLanguageManager.tr(
                "Item senarai Info dikemas kini.",
                "Info list item updated."
            )
        }
        runMutation(successMessage = message, onComplete = onComplete) {
            repository.saveInfoSection(
                existingCode = existingCode,
                titleMs = titleMs,
                titleEn = titleEn,
                descriptionMs = descriptionMs,
                descriptionEn = descriptionEn,
                sectionType = sectionType
            )
        }
    }

    fun deleteInfoSection(code: String, onComplete: () -> Unit = {}) {
        if (!isAdmin.value) return
        runMutation(
            successMessage = AppLanguageManager.tr("Item senarai Info dipadam.", "Info list item deleted."),
            onComplete = onComplete
        ) {
            repository.deleteInfoSection(code)
        }
    }

    fun reorderInfoSections(orderedCodes: List<String>) {
        if (!isAdmin.value || orderedCodes.isEmpty()) return
        viewModelScope.launch {
            repository.reorderInfoSections(orderedCodes)
                .onFailure { err ->
                    _snackbarMessage.tryEmit(
                        err.localizedMessage ?: AppLanguageManager.tr(
                            "Gagal mengemas kini susunan senarai Info.",
                            "Failed to update Info list order."
                        )
                    )
                }
        }
    }

    fun saveInfoEntry(
        existingId: String?,
        sectionId: String,
        title: String,
        subtitle: String?,
        content: String,
        pinned: Boolean,
        onComplete: () -> Unit = {}
    ) {
        if (!isAdmin.value) return
        val message = if (existingId.isNullOrBlank()) {
            AppLanguageManager.tr("Kandungan / lirik berjaya ditambah.", "Entry / lyrics added successfully.")
        } else {
            AppLanguageManager.tr("Kandungan / lirik berjaya dikemas kini.", "Entry / lyrics updated successfully.")
        }
        runMutation(successMessage = message, onComplete = onComplete) {
            repository.saveInfoEntry(
                existingId = existingId,
                sectionId = sectionId,
                title = title,
                subtitle = subtitle,
                content = content,
                pinned = pinned
            )
        }
    }

    fun importInfoEntries(
        sectionId: String,
        entries: List<ParsedLyricDraft>,
        startingSortOrder: Int,
        isLyricsSection: Boolean,
        onComplete: () -> Unit = {}
    ) {
        if (!isAdmin.value || entries.isEmpty()) return
        val count = entries.size
        val message = if (isLyricsSection) {
            AppLanguageManager.tr(
                "$count lirik berjaya diimport daripada fail.",
                "$count lyrics imported from file."
            )
        } else {
            AppLanguageManager.tr(
                "$count kandungan berjaya diimport daripada fail.",
                "$count entries imported from file."
            )
        }
        runMutation(successMessage = message, onComplete = onComplete) {
            repository.saveInfoEntriesBatch(
                sectionId = sectionId,
                entries = entries,
                startingSortOrder = startingSortOrder
            ).map { }
        }
    }

    fun toggleInfoEntryPinned(entry: InfoEntry) {
        if (!isAdmin.value) return
        val nextPinned = !entry.pinned
        val msg = if (nextPinned) {
            AppLanguageManager.tr("Tajuk disematkan di bahagian atas.", "Title pinned to top.")
        } else {
            AppLanguageManager.tr("Semat tajuk dibatalkan.", "Title unpinned.")
        }
        runMutation(successMessage = msg) {
            repository.saveInfoEntry(
                existingId = entry.id,
                sectionId = entry.sectionId,
                title = entry.title,
                subtitle = entry.subtitle,
                content = entry.content,
                pinned = nextPinned
            )
        }
    }

    fun reorderInfoEntries(sectionId: String, orderedEntryIds: List<String>) {
        if (!isAdmin.value || sectionId.isBlank() || orderedEntryIds.isEmpty()) return
        viewModelScope.launch {
            repository.reorderInfoEntries(sectionId, orderedEntryIds)
                .onFailure { err ->
                    _snackbarMessage.tryEmit(
                        err.localizedMessage ?: AppLanguageManager.tr(
                            "Gagal mengemas kini susunan kandungan Info.",
                            "Failed to update Info entry order."
                        )
                    )
                }
        }
    }

    fun deleteInfoEntry(entryId: String, onComplete: () -> Unit = {}) {
        if (!isAdmin.value) return
        runMutation(
            successMessage = AppLanguageManager.tr("Tajuk & kandungan telah dipadam.", "Title & content deleted."),
            onComplete = onComplete
        ) {
            repository.deleteInfoEntry(entryId)
        }
    }

    fun createChecklistWithItems(
        titleMs: String,
        descriptionMs: String,
        items: List<ChecklistDraftItem>,
        onComplete: () -> Unit = {}
    ) {
        if (!isAdmin.value) return
        val cleanTitle = titleMs.trim()
        runMutation(
            successMessage = AppLanguageManager.tr(
                "Checklist Info berjaya disimpan.",
                "Info checklist saved successfully."
            ),
            onComplete = onComplete
        ) {
            repository.createChecklistWithItems(
                titleMs = cleanTitle,
                titleEn = cleanTitle,
                descriptionMs = descriptionMs.trim(),
                descriptionEn = descriptionMs.trim(),
                items = items
            )
        }
    }

    fun saveChecklistItem(
        existingId: String?,
        sectionId: String,
        title: String,
        note: String?,
        checked: Boolean,
        sortOrder: Int = 0,
        onComplete: () -> Unit = {}
    ) {
        if (!isAdmin.value) return
        val message = if (existingId.isNullOrBlank()) {
            AppLanguageManager.tr("Item checklist berjaya ditambah.", "Checklist item added successfully.")
        } else {
            AppLanguageManager.tr("Item checklist berjaya dikemas kini.", "Checklist item updated successfully.")
        }
        runMutation(successMessage = message, onComplete = onComplete) {
            repository.saveChecklistItem(
                existingId = existingId,
                sectionId = sectionId,
                title = title,
                note = note,
                checked = checked,
                sortOrder = sortOrder
            )
        }
    }

    fun toggleChecklistItemChecked(item: InfoChecklistItem) {
        if (!isAdmin.value) return
        val nextChecked = !item.checked
        viewModelScope.launch {
            repository.toggleChecklistItemChecked(item.id, nextChecked)
                .onFailure { err ->
                    _snackbarMessage.tryEmit(
                        err.localizedMessage ?: AppLanguageManager.tr(
                            "Gagal mengemas kini status checklist.",
                            "Failed to update checklist item status."
                        )
                    )
                }
        }
    }

    fun resetChecklistSection(sectionId: String, onComplete: () -> Unit = {}) {
        if (!isAdmin.value) return
        runMutation(
            successMessage = AppLanguageManager.tr(
                "Semua tanda checklist telah ditetapkan semula.",
                "All checklist marks have been reset."
            ),
            onComplete = onComplete
        ) {
            repository.resetChecklistSection(sectionId)
        }
    }

    fun deleteChecklistItem(itemId: String, onComplete: () -> Unit = {}) {
        if (!isAdmin.value) return
        runMutation(
            successMessage = AppLanguageManager.tr("Item checklist telah dipadam.", "Checklist item deleted."),
            onComplete = onComplete
        ) {
            repository.deleteChecklistItem(itemId)
        }
    }

    // --- PERBINCANGAN (DISCUSSIONS) ACTIONS ---

    private fun resolveDiscussionAuthorName(): String =
        userProfile.value?.displayName?.trim()?.takeIf { it.isNotBlank() }
            ?: userDisplayName?.trim()?.takeIf { it.isNotBlank() }
            ?: userEmail?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "Jemaat SIB Toburon"

    fun setDiscussionSearchQuery(query: String) {
        _discussionSearchQuery.value = query
    }

    fun observeRepliesForDiscussion(discussionId: String?) {
        _activeDiscussionId.value = discussionId
    }

    fun refreshDiscussionReplyCounts(discussionIds: List<String>) {
        if (discussionIds.isEmpty()) return
        viewModelScope.launch {
            val updates = mutableMapOf<String, Int>()
            discussionIds.take(40).forEach { id ->
                val count = repository.getDiscussionReplyCount(id)
                if (count != null) {
                    updates[id] = count
                }
            }
            if (updates.isNotEmpty()) {
                _discussionReplyCounts.value = _discussionReplyCounts.value + updates
            }
        }
    }

    suspend fun loadDiscussionFileBase64(
        discussionId: String,
        replyId: String? = null
    ): Result<String> = repository.loadDiscussionFileBase64(discussionId, replyId)

    fun saveDiscussionPost(
        existingId: String?,
        title: String,
        content: String,
        imageBase64: String?,
        fileName: String? = null,
        fileMimeType: String? = null,
        fileSizeBytes: Long? = null,
        fileBase64: String? = null,
        existingFileChunkCount: Int = 0,
        onComplete: (String?) -> Unit = {}
    ) {
        if (isGuest) {
            _snackbarMessage.tryEmit(
                AppLanguageManager.tr(
                    "Log masuk dengan akaun Google di tab Akaun untuk mencipta atau mengedit perbincangan.",
                    "Sign in with Google in the Account tab to create or edit discussions."
                )
            )
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                if (existingId.isNullOrBlank()) {
                    val result = repository.createDiscussionPost(
                        title = title,
                        content = content,
                        authorName = resolveDiscussionAuthorName(),
                        imageBase64 = imageBase64,
                        fileName = fileName,
                        fileMimeType = fileMimeType,
                        fileSizeBytes = fileSizeBytes,
                        fileBase64 = fileBase64
                    )
                    result.onSuccess { newId ->
                        _discussionReplyCounts.value = _discussionReplyCounts.value + (newId to 0)
                        _snackbarMessage.tryEmit(
                            AppLanguageManager.tr(
                                "Perbincangan baharu diterbitkan.",
                                "New discussion posted."
                            )
                        )
                        onComplete(newId)
                    }.onFailure { err ->
                        _snackbarMessage.tryEmit(
                            err.localizedMessage ?: AppLanguageManager.tr(
                                "Gagal menerbitkan perbincangan.",
                                "Failed to post discussion."
                            )
                        )
                    }
                } else {
                    val result = repository.updateDiscussionPost(
                        discussionId = existingId,
                        title = title,
                        content = content,
                        imageBase64 = imageBase64,
                        fileName = fileName,
                        fileMimeType = fileMimeType,
                        fileSizeBytes = fileSizeBytes,
                        fileBase64 = fileBase64,
                        existingFileChunkCount = existingFileChunkCount
                    )
                    result.onSuccess {
                        _snackbarMessage.tryEmit(
                            AppLanguageManager.tr(
                                "Perbincangan berjaya dikemas kini.",
                                "Discussion updated successfully."
                            )
                        )
                        onComplete(existingId)
                    }.onFailure { err ->
                        _snackbarMessage.tryEmit(
                            err.localizedMessage ?: AppLanguageManager.tr(
                                "Gagal mengemas kini perbincangan.",
                                "Failed to update discussion."
                            )
                        )
                    }
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun deleteDiscussionPost(discussionId: String, onComplete: () -> Unit = {}) {
        if (isGuest) return
        runMutation(
            successMessage = AppLanguageManager.tr(
                "Perbincangan telah dipadam.",
                "Discussion deleted."
            ),
            onComplete = {
                _discussionReplyCounts.value = _discussionReplyCounts.value - discussionId
                if (_activeDiscussionId.value == discussionId) {
                    _activeDiscussionId.value = null
                }
                onComplete()
            }
        ) {
            repository.deleteDiscussionPost(discussionId)
        }
    }

    fun postDiscussionReply(
        discussionId: String,
        text: String,
        imageBase64: String? = null,
        fileName: String? = null,
        fileMimeType: String? = null,
        fileSizeBytes: Long? = null,
        fileBase64: String? = null,
        parentReplyId: String? = null,
        replyToAuthorName: String? = null,
        onComplete: () -> Unit = {}
    ) {
        if (isGuest) {
            _snackbarMessage.tryEmit(
                AppLanguageManager.tr(
                    "Log masuk dengan akaun Google di tab Akaun untuk membalas perbincangan.",
                    "Sign in with Google in the Account tab to reply to discussions."
                )
            )
            return
        }
        val cleanText = text.trim()
        val cleanImage = imageBase64?.takeIf { it.isNotBlank() }
        val cleanFile = fileBase64?.takeIf { it.isNotBlank() }
        if (cleanText.isEmpty() && cleanImage == null && cleanFile == null) return

        viewModelScope.launch {
            _isPostingDiscussionReply.value = true
            try {
                val discussionTitle = (discussionsState.value as? UiState.Success)
                    ?.data
                    ?.firstOrNull { it.id == discussionId }
                    ?.title
                val result = repository.createDiscussionReply(
                    discussionId = discussionId,
                    authorName = resolveDiscussionAuthorName(),
                    text = cleanText,
                    imageBase64 = cleanImage,
                    fileName = fileName,
                    fileMimeType = fileMimeType,
                    fileSizeBytes = fileSizeBytes,
                    fileBase64 = cleanFile,
                    parentReplyId = parentReplyId,
                    replyToAuthorName = replyToAuthorName,
                    discussionTitle = discussionTitle
                )
                result.onSuccess {
                    onComplete()
                }.onFailure { err ->
                    _snackbarMessage.tryEmit(
                        err.localizedMessage ?: AppLanguageManager.tr(
                            "Gagal menghantar balasan.",
                            "Failed to post reply."
                        )
                    )
                }
            } finally {
                _isPostingDiscussionReply.value = false
            }
        }
    }

    fun updateDiscussionReply(
        discussionId: String,
        replyId: String,
        text: String,
        imageBase64: String?,
        fileName: String? = null,
        fileMimeType: String? = null,
        fileSizeBytes: Long? = null,
        fileBase64: String? = null,
        existingFileChunkCount: Int = 0,
        onComplete: () -> Unit = {}
    ) {
        if (isGuest) return
        viewModelScope.launch {
            _isPostingDiscussionReply.value = true
            try {
                val result = repository.updateDiscussionReply(
                    discussionId = discussionId,
                    replyId = replyId,
                    text = text,
                    imageBase64 = imageBase64,
                    fileName = fileName,
                    fileMimeType = fileMimeType,
                    fileSizeBytes = fileSizeBytes,
                    fileBase64 = fileBase64,
                    existingFileChunkCount = existingFileChunkCount
                )
                result.onSuccess {
                    _snackbarMessage.tryEmit(
                        AppLanguageManager.tr(
                            "Balasan berjaya dikemas kini.",
                            "Reply updated successfully."
                        )
                    )
                    onComplete()
                }.onFailure { err ->
                    _snackbarMessage.tryEmit(
                        err.localizedMessage ?: AppLanguageManager.tr(
                            "Gagal mengemas kini balasan.",
                            "Failed to update reply."
                        )
                    )
                }
            } finally {
                _isPostingDiscussionReply.value = false
            }
        }
    }

    fun deleteDiscussionReply(discussionId: String, replyId: String, onComplete: () -> Unit = {}) {
        if (isGuest) return
        runMutation(
            successMessage = AppLanguageManager.tr("Balasan telah dipadam.", "Reply deleted."),
            onComplete = onComplete
        ) {
            repository.deleteDiscussionReply(discussionId, replyId)
        }
    }

    fun toggleDiscussionPostLike(discussionId: String) {
        if (isGuest) {
            _snackbarMessage.tryEmit(
                AppLanguageManager.tr(
                    "Log masuk dengan akaun Google di tab Akaun untuk memberi tanda suka pada perbincangan.",
                    "Sign in with Google in the Account tab to like discussions."
                )
            )
            return
        }
        val alreadyLiked = likedDiscussionPostIds.value.contains(discussionId)
        viewModelScope.launch {
            val result = repository.toggleDiscussionPostLike(discussionId, alreadyLiked)
            result.onFailure { err ->
                _snackbarMessage.tryEmit(
                    err.localizedMessage ?: AppLanguageManager.tr(
                        "Gagal mengemas kini tanda suka perbincangan.",
                        "Failed to update discussion like."
                    )
                )
            }
        }
    }

    fun toggleDiscussionReplyLike(discussionId: String, replyId: String) {
        if (isGuest) {
            _snackbarMessage.tryEmit(
                AppLanguageManager.tr(
                    "Log masuk dengan akaun Google di tab Akaun untuk memberi tanda suka pada balasan.",
                    "Sign in with Google in the Account tab to like replies."
                )
            )
            return
        }
        val compositeKey = "${discussionId}__${replyId}"
        val alreadyLiked = likedDiscussionReplyKeys.value.contains(compositeKey)
        viewModelScope.launch {
            val result = repository.toggleDiscussionReplyLike(discussionId, replyId, alreadyLiked)
            result.onFailure { err ->
                _snackbarMessage.tryEmit(
                    err.localizedMessage ?: AppLanguageManager.tr(
                        "Gagal mengemas kini tanda suka balasan.",
                        "Failed to update reply like."
                    )
                )
            }
        }
    }

    fun syncFcmToken(token: String, newsEnabled: Boolean, schedulesEnabled: Boolean) {
        if (isGuest || token.isBlank()) return
        viewModelScope.launch {
            repository.saveFcmToken(token, newsEnabled, schedulesEnabled)
                .onFailure { err ->
                    Log.w(TAG, "Sinkronisasi token FCM gagal: ${err.message}")
                }
        }
    }

    private fun runMutation(
        successMessage: String,
        onComplete: () -> Unit = {},
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = block()
                result.onSuccess {
                    _snackbarMessage.tryEmit(successMessage)
                    onComplete()
                }.onFailure { err ->
                    _snackbarMessage.tryEmit(
                        err.localizedMessage ?: AppLanguageManager.tr(
                            "Ralat berlaku semasa menyimpan data.",
                            "An error occurred while saving data."
                        )
                    )
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    private fun toErrorState(fallback: String, error: Throwable): UiState.Error {
        val rootError = unwrapOrRethrow(fallback, error)
        return UiState.Error(rootError.localizedMessage ?: fallback)
    }

    private fun unwrapOrRethrow(contextLabel: String, error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Stream error ($contextLabel): ${rootError.message}", rootError)
        return rootError
    }

    companion object {
        private const val TAG = "BulletinVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
