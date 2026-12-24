package com.example

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.data.ApkDriveBackupManager
import com.example.data.ApkDriveBackupState
import com.example.data.BulletinRepository
import com.example.data.ChurchMemberDetail
import com.example.data.ChurchSchedule
import com.example.data.GalleryPhoto
import com.example.data.InfoChecklistItem
import com.example.data.InfoEntry
import com.example.data.InfoSection
import com.example.data.MemberExportField
import com.example.data.MemberExportFormat
import com.example.data.MemberExportUtils
import com.example.data.MemberOnboardingPrefs
import com.example.data.NewsArticle
import com.example.data.UiState
import com.example.data.formatApkByteSize
import com.example.data.isApkBackupAvailableForSession
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.example.notifications.BulletinNotificationManager
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.AdminAppVersionDialog
import com.example.ui.components.AdminChecklistItemEditorDialog
import com.example.ui.components.AdminInfoEntryEditorDialog
import com.example.ui.components.AdminInfoSectionEditorDialog
import com.example.ui.components.AdminLyricsFileImportDialog
import com.example.ui.components.AdminMemberAddDialog
import com.example.ui.components.AdminMemberEditorDialog
import com.example.ui.components.AdminMemberExportDialog
import com.example.ui.components.AdminNewsEditorScreen
import com.example.ui.components.AdminPhotoEditorDialog
import com.example.ui.components.AdminScheduleEditorScreen
import com.example.ui.components.AppUpdateAvailableDialog
import com.example.ui.components.ExpressiveFloatingNavBar
import com.example.ui.components.ExpressiveFloatingNavRail
import com.example.ui.components.ExpressiveNavItem
import com.example.ui.components.GeminiAssistantOverlay
import com.example.ui.components.KeepChecklistComposerScreen
import com.example.ui.components.MemberQrScannerDialog
import com.example.ui.components.NewsAdminFabWithMenu
import com.example.ui.components.NewsCreateFabState
import com.example.ui.components.NewsPostFormatType
import com.example.ui.components.OwnMemberFullDetailsOverlay
import com.example.ui.components.PushNotificationOptInDialog
import com.example.ui.components.ScheduleFormatType
import com.example.ui.components.SibMemberOnboardingPromptDialog
import com.example.ui.components.SnowfallOverlay
import com.example.ui.components.formatScheduleForShareCopy
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppLanguageManager
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.DevDashboardScreen
import com.example.ui.screens.DiscussionsScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.InfoScreen
import com.example.ui.screens.NewsScreen
import com.example.ui.screens.PedomanHarianScreen
import com.example.ui.screens.ProfileAdminScreen
import com.example.ui.screens.SchedulesScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.BuletinSibTheme
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.expressivePressScale
import com.example.viewmodel.BulletinViewModel
import com.example.viewmodel.GeminiAssistantViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class BulletinTab(
    val route: String,
    val labelMs: String,
    val labelEn: String,
    val selectedIcon: ImageVector? = null,
    val unselectedIcon: ImageVector? = null,
    @DrawableRes val selectedDrawableRes: Int? = null,
    @DrawableRes val unselectedDrawableRes: Int? = null
) {
    NEWS("news", "Utama", "Main", Icons.Filled.Home, Icons.Outlined.Home),
    PEDOMAN("pedoman", "Pedoman", "Pedoman", Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
    SCHEDULES("schedules", "Jadual", "Schedule", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    INFO(
        route = "info",
        labelMs = "Info",
        labelEn = "Info",
        selectedDrawableRes = R.drawable.ic_tab_cross_filled,
        unselectedDrawableRes = R.drawable.ic_tab_cross_outlined
    ),
    GALLERY("gallery", "Galeri", "Gallery", Icons.Filled.PhotoLibrary, Icons.Outlined.PhotoLibrary),
    DISCUSSIONS("discussions", "Perbincangan", "Discussions", Icons.Filled.Forum, Icons.Outlined.Forum),
    ADMIN("admin", "Admin", "Admin", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings),
    DEV("dev", "dev/", "dev/", Icons.Filled.Terminal, Icons.Outlined.Terminal),
    ACCOUNT("account", "Akaun", "Account", Icons.Filled.Person, Icons.Outlined.Person);

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.EN) labelEn else labelMs
}

@Composable
private fun BulletinTabIcon(
    tab: BulletinTab,
    selected: Boolean,
    contentDescription: String
) {
    val drawableRes = if (selected) tab.selectedDrawableRes else tab.unselectedDrawableRes
    if (drawableRes != null) {
        Icon(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            modifier = Modifier.size(24.dp)
        )
    } else {
        val vector = if (selected) tab.selectedIcon else tab.unselectedIcon
        if (vector != null) {
            Icon(
                imageVector = vector,
                contentDescription = contentDescription
            )
        }
    }
}

private const val THEME_PREFS_NAME = "bulletin_theme_prefs"
private const val KEY_CHRISTMAS_MODE = "christmas_mode"
private const val KEY_SERVER_CHRISTMAS_MODE = "server_christmas_mode"

class MainActivity : ComponentActivity() {
    private var pendingNotificationDeepLink by mutableStateOf<Pair<String, String>?>(null)
    private val prewarmedFirestore = CompletableDeferred<FirebaseFirestore?>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences(THEME_PREFS_NAME, MODE_PRIVATE)
        val initialChristmasMode = prefs.getBoolean(KEY_CHRISTMAS_MODE, false)
        applyEdgeToEdgeTheme()

        AppLanguageManager.init(this)
        pendingNotificationDeepLink = extractNotificationDeepLink(intent)
        val appCtx = applicationContext
        val launchIntent = intent
        lifecycleScope.launch(Dispatchers.IO) {
            configureAppCheck(appCtx, launchIntent)
            runCatching {
                val databaseId = appCtx.getString(R.string.firestore_database_id)
                FirebaseFirestore.getInstance(databaseId)
            }.onSuccess { db ->
                prewarmedFirestore.complete(db)
            }.onFailure {
                prewarmedFirestore.complete(null)
            }
            // Warm up SharedPreferences on background IO thread so subsequent reads are instant memory hits
            runCatching {
                val uid = Firebase.auth.currentUser?.uid
                com.example.ui.screens.NewsReaderPreferences.getFontScale(appCtx)
                com.example.ui.screens.MainCategoryOrderPreferences.warmUp(appCtx, uid)
                com.example.data.PedomanHarianCache.warmUp(appCtx)
                com.example.data.BibleVerseRepository.ensureTranslationLoaded(appCtx)
                com.example.notifications.PedomanDailyScheduler.ensureScheduled(appCtx)
                BulletinNotificationManager.syncBackgroundAndPublicTopicsOnLaunch(
                    context = appCtx,
                    userId = uid
                )
            }
            // If past 6:00 AM GMT+8 (Kuching) cycle and today's devotional isn't fresh yet, pre-fetch silently
            launch(Dispatchers.IO) {
                runCatching {
                    val todayKey = com.example.data.PedomanKuchingClock.todayDateKey()
                    if (com.example.data.PedomanHarianCache.needsRefreshForDate(appCtx, todayKey)) {
                        com.example.data.PedomanHarianRepository.fetchDevotional(
                            context = appCtx,
                            dateKey = todayKey,
                            lang = AppLanguageManager.current(),
                            forceRefresh = false
                        )
                    }
                }
            }
        }

        val initialGlobalUiTheme = com.example.ui.theme.GlobalUiThemePrefs.load(this)
        setContent {
            val currentLanguage by AppLanguageManager.language.collectAsStateWithLifecycle()
            var isChristmasTheme by remember { mutableStateOf(initialChristmasMode) }
            var globalUiTheme by remember { mutableStateOf(initialGlobalUiTheme) }

            CompositionLocalProvider(LocalAppLanguage provides currentLanguage) {
                BuletinSibTheme(
                    darkTheme = isSystemInDarkTheme(),
                    christmasMode = isChristmasTheme,
                    customTheme = globalUiTheme
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AppContent(
                            pendingDeepLink = pendingNotificationDeepLink,
                            onConsumeDeepLink = { pendingNotificationDeepLink = null },
                            awaitPrewarmedFirestore = { prewarmedFirestore.await() },
                            onChristmasThemeChange = { serverEnabled ->
                                val hasLastServer = prefs.contains(KEY_SERVER_CHRISTMAS_MODE)
                                val lastServer = prefs.getBoolean(KEY_SERVER_CHRISTMAS_MODE, false)
                                if (!hasLastServer || lastServer != serverEnabled) {
                                    prefs.edit()
                                        .putBoolean(KEY_SERVER_CHRISTMAS_MODE, serverEnabled)
                                        .putBoolean(KEY_CHRISTMAS_MODE, serverEnabled)
                                        .apply()
                                    isChristmasTheme = serverEnabled
                                }
                            },
                            onGlobalUiThemeChange = { serverTheme ->
                                globalUiTheme = serverTheme
                                com.example.ui.theme.GlobalUiThemePrefs.save(appCtx, serverTheme)
                            },
                            onUserToggleChristmasTheme = { enabled ->
                                isChristmasTheme = enabled
                                prefs.edit().putBoolean(KEY_CHRISTMAS_MODE, enabled).apply()
                            }
                        )
                        SnowfallOverlay(
                            enabled = isChristmasTheme,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasExtra("FIREBASE_APPCHECK_DEBUG_TOKEN")) {
            val appCtx = applicationContext
            lifecycleScope.launch(Dispatchers.IO) {
                configureAppCheck(appCtx, intent)
            }
        }
        extractNotificationDeepLink(intent)?.let { deepLink ->
            pendingNotificationDeepLink = deepLink
        }
    }

    private fun applyEdgeToEdgeTheme() {
        val barStyle = SystemBarStyle.auto(
            android.graphics.Color.TRANSPARENT,
            android.graphics.Color.TRANSPARENT
        )
        enableEdgeToEdge(
            statusBarStyle = barStyle,
            navigationBarStyle = barStyle
        )
    }

    private fun extractNotificationDeepLink(intent: Intent?): Pair<String, String>? {
        val extras = intent?.extras ?: return null
        val type = extras.getString(BulletinNotificationManager.EXTRA_NAV_TYPE)
            ?: extras.getString("eventType")
            ?: extras.getString("type")
            ?: return null
        val itemId = extras.getString(BulletinNotificationManager.EXTRA_NAV_ITEM_ID)
            ?: extras.getString("targetId")
            ?: extras.getString("itemId")
            ?: ""
        return type to itemId
    }
}

@Composable
fun AppContent(
    pendingDeepLink: Pair<String, String>? = null,
    onConsumeDeepLink: () -> Unit = {},
    awaitPrewarmedFirestore: suspend () -> FirebaseFirestore? = { null },
    onChristmasThemeChange: (Boolean) -> Unit = {},
    onGlobalUiThemeChange: (com.example.data.GlobalUiThemeConfig) -> Unit = {},
    onUserToggleChristmasTheme: (Boolean) -> Unit = {}
) {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var isGuestMode by rememberSaveable { mutableStateOf(false) }
    var showSplash by rememberSaveable { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isGuestMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // If user taps a push notification while signed out, enter Guest read-only view directly
    LaunchedEffect(pendingDeepLink, currentUser) {
        if (pendingDeepLink != null && currentUser == null) {
            isGuestMode = true
        }
    }

    var isShellReady by remember { mutableStateOf(false) }
    var warmedDb by remember { mutableStateOf<FirebaseFirestore?>(null) }

    LaunchedEffect(Unit) {
        // Allow initial WindowManager SurfaceSyncGroup (#2/#3) transactions to complete cleanly
        // on lightweight SplashScreen frames while AppCheck and Firestore warm up on Dispatchers.IO.
        withFrameNanos { }
        withFrameNanos { }
        delay(if (pendingDeepLink != null) 420L else 1080L)
        warmedDb = awaitPrewarmedFirestore()
        isShellReady = true
    }

    LaunchedEffect(showSplash) {
        if (!showSplash && !isShellReady) {
            warmedDb = awaitPrewarmedFirestore()
            isShellReady = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (isShellReady) {
            val user = currentUser
            if (user == null && !isGuestMode) {
                AuthScreen(
                    onAuthSuccess = {
                        currentUser = Firebase.auth.currentUser
                        isGuestMode = false
                    },
                    onContinueAsGuest = {
                        isGuestMode = true
                    },
                    isSplashVisible = showSplash
                )
            } else {
                // Key by uid (or guest session key) so account switches cleanly tear down & recreate ViewModel/listeners
                val sessionKey = user?.uid ?: "guest_readonly_session"
                key(sessionKey) {
                    val appContext = LocalContext.current.applicationContext
                    BuletinMainShell(
                        currentUser = user,
                        sessionKey = sessionKey,
                        prewarmedDb = warmedDb,
                        isSplashVisible = showSplash,
                        pendingDeepLink = pendingDeepLink,
                        onConsumeDeepLink = onConsumeDeepLink,
                        onChristmasThemeChange = onChristmasThemeChange,
                        onGlobalUiThemeChange = onGlobalUiThemeChange,
                        onUserToggleChristmasTheme = onUserToggleChristmasTheme,
                        onGoogleSignInSuccess = {
                            currentUser = Firebase.auth.currentUser
                            isGuestMode = false
                        },
                        onExitGuestMode = {
                            isGuestMode = false
                        },
                        onSignedOut = {
                            BulletinNotificationManager.clearSessionOnSignOut(appContext)
                            currentUser = null
                            isGuestMode = false
                        }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut(animationSpec = tween(durationMillis = 360))
        ) {
            SplashScreen(
                onFinished = { showSplash = false },
                durationMillis = if (pendingDeepLink != null) 900L else 2200L
            )
        }
    }
}

@Composable
private fun BuletinMainShell(
    currentUser: FirebaseUser?,
    sessionKey: String,
    prewarmedDb: FirebaseFirestore?,
    isSplashVisible: Boolean,
    pendingDeepLink: Pair<String, String>?,
    onConsumeDeepLink: () -> Unit,
    onChristmasThemeChange: (Boolean) -> Unit,
    onGlobalUiThemeChange: (com.example.data.GlobalUiThemeConfig) -> Unit,
    onUserToggleChristmasTheme: (Boolean) -> Unit,
    onGoogleSignInSuccess: () -> Unit,
    onExitGuestMode: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val credentialManagerLazy = remember(context) { lazy { CredentialManager.create(context) } }

    val viewModel: BulletinViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = prewarmedDb ?: FirebaseFirestore.getInstance(
                    app.getString(R.string.firestore_database_id)
                )
                BulletinViewModel(
                    repository = BulletinRepository(db),
                    currentUserId = currentUser?.uid,
                    userEmail = currentUser?.email,
                    userDisplayName = currentUser?.displayName,
                    emailVerified = currentUser?.isEmailVerified ?: false,
                    appContext = app.applicationContext
                )
            }
        }
    )
    val geminiViewModel: GeminiAssistantViewModel = viewModel(key = "gemini_$sessionKey")
    val geminiMessages by geminiViewModel.messages.collectAsStateWithLifecycle()
    val geminiStreamState by geminiViewModel.chatStreamState.collectAsStateWithLifecycle()
    val articleAiState by geminiViewModel.articleAiState.collectAsStateWithLifecycle()
    val discussionAiState by geminiViewModel.discussionAiState.collectAsStateWithLifecycle()
    val pedomanAiState by geminiViewModel.pedomanAiState.collectAsStateWithLifecycle()
    val documentAiState by geminiViewModel.documentAiState.collectAsStateWithLifecycle()

    val newsState by viewModel.newsState.collectAsStateWithLifecycle()
    val schedulesState by viewModel.schedulesState.collectAsStateWithLifecycle()
    val galleryState by viewModel.galleryState.collectAsStateWithLifecycle()
    val membersState by viewModel.membersState.collectAsStateWithLifecycle()
    val isRealAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val viewAsNormalUser by viewModel.viewAsNormalUser.collectAsStateWithLifecycle()
    val isAdmin by viewModel.effectiveIsAdmin.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val likedPhotoIds by viewModel.likedPhotoIds.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val adminMembers by viewModel.adminMembers.collectAsStateWithLifecycle()
    val registeredUsers by viewModel.registeredUsers.collectAsStateWithLifecycle()
    val devInstallsState by viewModel.devInstallsState.collectAsStateWithLifecycle()
    val adminAuditLogsState by viewModel.adminAuditLogsState.collectAsStateWithLifecycle()
    val appVersionConfig by viewModel.appVersionConfig.collectAsStateWithLifecycle()
    val memberRegistrationConfig by viewModel.memberRegistrationConfig.collectAsStateWithLifecycle()
    val newsCategories by viewModel.newsCategories.collectAsStateWithLifecycle()
    val scheduleCategories by viewModel.scheduleCategories.collectAsStateWithLifecycle()
    val galleryCategories by viewModel.galleryCategories.collectAsStateWithLifecycle()
    val mainThemeConfig by viewModel.mainThemeConfig.collectAsStateWithLifecycle()
    val globalUiThemeConfig by viewModel.globalUiThemeConfig.collectAsStateWithLifecycle()
    val uiThemePresets by viewModel.uiThemePresets.collectAsStateWithLifecycle()
    LaunchedEffect(mainThemeConfig) {
        if (mainThemeConfig != null) {
            onChristmasThemeChange(mainThemeConfig?.christmasMode == true)
        }
    }
    LaunchedEffect(globalUiThemeConfig) {
        globalUiThemeConfig?.let { onGlobalUiThemeChange(it) }
    }
    val newsCoverPresets by viewModel.newsCoverPresets.collectAsStateWithLifecycle()
    val infoSections by viewModel.infoSections.collectAsStateWithLifecycle()
    val infoEntriesState by viewModel.infoEntriesState.collectAsStateWithLifecycle()
    val infoChecklistItemsState by viewModel.infoChecklistItemsState.collectAsStateWithLifecycle()

    val newsSearchQuery by viewModel.newsSearchQuery.collectAsStateWithLifecycle()
    val selectedNewsCategory by viewModel.selectedNewsCategory.collectAsStateWithLifecycle()
    val selectedScheduleCategory by viewModel.selectedScheduleCategory.collectAsStateWithLifecycle()
    val selectedGalleryCategory by viewModel.selectedGalleryCategory.collectAsStateWithLifecycle()
    val memberSearchQuery by viewModel.memberSearchQuery.collectAsStateWithLifecycle()
    val selectedMemberDetail by viewModel.selectedMemberDetail.collectAsStateWithLifecycle()
    val ownMemberStatus by viewModel.ownMemberStatus.collectAsStateWithLifecycle()
    val ownMemberDetail by viewModel.ownMemberDetail.collectAsStateWithLifecycle()
    val unreadNewMemberCount by viewModel.unreadNewMemberCount.collectAsStateWithLifecycle()
    val unreadDiscussionCount by viewModel.unreadDiscussionCount.collectAsStateWithLifecycle()
    val isLoadingMemberDetail by viewModel.isLoadingMemberDetail.collectAsStateWithLifecycle()
    val activePhotoComments by viewModel.activePhotoComments.collectAsStateWithLifecycle()
    val isPostingComment by viewModel.isPostingComment.collectAsStateWithLifecycle()
    val activeNewsComments by viewModel.activeNewsComments.collectAsStateWithLifecycle()
    val isPostingNewsComment by viewModel.isPostingNewsComment.collectAsStateWithLifecycle()
    val discussionsState by viewModel.discussionsState.collectAsStateWithLifecycle()
    val discussionSearchQuery by viewModel.discussionSearchQuery.collectAsStateWithLifecycle()
    val discussionReplyCounts by viewModel.discussionReplyCounts.collectAsStateWithLifecycle()
    val activeDiscussionReplies by viewModel.activeDiscussionReplies.collectAsStateWithLifecycle()
    val likedDiscussionPostIds by viewModel.likedDiscussionPostIds.collectAsStateWithLifecycle()
    val likedDiscussionReplyKeys by viewModel.likedDiscussionReplyKeys.collectAsStateWithLifecycle()
    val isPostingDiscussionReply by viewModel.isPostingDiscussionReply.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(BulletinTab.NEWS) }
    val newsCreateFabState = remember { NewsCreateFabState() }
    var isScheduleFabMenuExpanded by remember { mutableStateOf(false) }
    var isInfoFabMenuExpanded by remember { mutableStateOf(false) }
    var isInfoEntriesFabMenuExpanded by remember { mutableStateOf(false) }
    var isViewingNewsDetail by remember { mutableStateOf(false) }
    var isViewingGalleryDetail by remember { mutableStateOf(false) }
    var activeInfoSectionCode by remember { mutableStateOf<String?>(null) }
    var isActiveInfoSectionChecklist by remember { mutableStateOf(false) }
    var isViewingInfoDetail by remember { mutableStateOf(false) }
    val isGuest = currentUser == null
    val isDevOwner = viewModel.isBootstrappedAdmin && !viewAsNormalUser
    val visibleTabs = remember(isAdmin, isDevOwner) {
        BulletinTab.entries.filter { tab ->
            when (tab) {
                BulletinTab.ADMIN -> isAdmin
                BulletinTab.DEV -> isDevOwner
                else -> true
            }
        }
    }
    LaunchedEffect(isAdmin, isDevOwner, currentTab, activeInfoSectionCode, isActiveInfoSectionChecklist) {
        if (currentTab != BulletinTab.NEWS) {
            newsCreateFabState.isMenuExpanded = false
        }
        if (currentTab != BulletinTab.SCHEDULES) {
            isScheduleFabMenuExpanded = false
        }
        if (currentTab != BulletinTab.INFO || activeInfoSectionCode != null) {
            isInfoFabMenuExpanded = false
        }
        if (currentTab != BulletinTab.INFO || activeInfoSectionCode == null || isActiveInfoSectionChecklist) {
            isInfoEntriesFabMenuExpanded = false
        }
        if (!isAdmin && currentTab == BulletinTab.ADMIN) {
            currentTab = BulletinTab.NEWS
        }
        if (!isDevOwner && currentTab == BulletinTab.DEV) {
            currentTab = BulletinTab.NEWS
        }
        if (currentTab == BulletinTab.ADMIN) {
            viewModel.clearUnreadNewMemberCount()
        }
        if (currentTab == BulletinTab.DISCUSSIONS) {
            viewModel.clearUnreadDiscussionCount()
        }
    }
    var focusedNewsId by remember { mutableStateOf<String?>(null) }
    var focusedScheduleId by remember { mutableStateOf<String?>(null) }
    var focusedDiscussionId by remember { mutableStateOf<String?>(null) }

    // Admin & Self-Registration Editor Modal States
    var showNewsEditor by remember { mutableStateOf(false) }
    var editingNews by remember { mutableStateOf<NewsArticle?>(null) }
    var showScheduleEditor by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<ChurchSchedule?>(null) }
    var scheduleFormatToCreate by remember { mutableStateOf(ScheduleFormatType.STANDARD) }
    var showPhotoEditor by remember { mutableStateOf(false) }
    var editingPhoto by remember { mutableStateOf<GalleryPhoto?>(null) }
    var showInfoSectionEditor by remember { mutableStateOf(false) }
    var editingInfoSection by remember { mutableStateOf<InfoSection?>(null) }
    var infoSectionTypeToCreate by remember { mutableStateOf(InfoSection.TYPE_LIST) }
    var showKeepChecklistComposer by rememberSaveable { mutableStateOf(false) }
    var showInfoEntryEditor by remember { mutableStateOf(false) }
    var editingInfoEntry by remember { mutableStateOf<InfoEntry?>(null) }
    var infoEntryTargetSectionId by remember { mutableStateOf(InfoSection.CODE_LYRICS) }
    var showInfoEntriesImporter by remember { mutableStateOf(false) }
    var infoImportTargetSectionId by remember { mutableStateOf(InfoSection.CODE_LYRICS) }
    var showChecklistItemEditor by remember { mutableStateOf(false) }
    var editingChecklistItem by remember { mutableStateOf<InfoChecklistItem?>(null) }
    var checklistTargetSectionId by remember { mutableStateOf("") }
    var showMemberEditor by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<ChurchMemberDetail?>(null) }
    var showSelfMemberEditor by remember { mutableStateOf(false) }
    var showOwnFullMemberDetails by remember { mutableStateOf(false) }
    var showGeminiAssistant by rememberSaveable { mutableStateOf(false) }
    var showMemberExportDialog by remember { mutableStateOf(false) }
    var isExportingFile by remember { mutableStateOf(false) }
    var pendingExportMembers by remember { mutableStateOf<List<ChurchMemberDetail>>(emptyList()) }
    var pendingExportFields by remember { mutableStateOf<Set<MemberExportField>>(MemberExportField.defaultSet()) }
    var pendingSingleMemberCv by remember { mutableStateOf<ChurchMemberDetail?>(null) }
    var showAddAdminDialog by remember { mutableStateOf(false) }
    var showMemberQrScanner by remember { mutableStateOf(false) }
    var showVersionManagerDialog by remember { mutableStateOf(false) }
    var apkBackupState by remember { mutableStateOf<ApkDriveBackupState>(ApkDriveBackupState.Idle) }

    LaunchedEffect(isAdmin) {
        if (!isAdmin) {
            showKeepChecklistComposer = false
            showNewsEditor = false
            showScheduleEditor = false
            showPhotoEditor = false
            showInfoSectionEditor = false
            showInfoEntryEditor = false
            showInfoEntriesImporter = false
            showChecklistItemEditor = false
            showMemberEditor = false
            showMemberExportDialog = false
            showAddAdminDialog = false
            showMemberQrScanner = false
            showVersionManagerDialog = false
        }
    }
    var dismissedUpdateVersionCode by rememberSaveable { mutableStateOf(0) }
    var forceShowUpdateDialog by remember { mutableStateOf(false) }
    var dismissedPushOptInThisSession by rememberSaveable { mutableStateOf(false) }
    var shouldPromptPushOptIn by remember { mutableStateOf(false) }
    var dismissedMemberPromptThisColdLaunch by rememberSaveable(sessionKey) { mutableStateOf(false) }
    var neverAskMemberPrompt by remember(sessionKey) { mutableStateOf(true) }
    var memberCooldownElapsed by remember(sessionKey) { mutableStateOf(false) }

    LaunchedEffect(sessionKey, currentUser?.uid) {
        val uid = currentUser?.uid
        val (neverAsk, cooldownElapsed) = withContext(Dispatchers.IO) {
            MemberOnboardingPrefs.isNeverAsk(context, uid) to
                MemberOnboardingPrefs.isCooldownElapsed(context, uid)
        }
        neverAskMemberPrompt = neverAsk
        memberCooldownElapsed = cooldownElapsed
    }

    LaunchedEffect(currentUser?.uid, ownMemberStatus.detail, ownMemberStatus.isInMembersList) {
        if (ownMemberStatus.detail != null || ownMemberStatus.isInMembersList) {
            MemberOnboardingPrefs.clearForMemberCompleted(context, currentUser?.uid)
            neverAskMemberPrompt = false
        }
    }

    LaunchedEffect(context) {
        shouldPromptPushOptIn = withContext(Dispatchers.IO) {
            BulletinNotificationManager.shouldShowOptInPopup(context)
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val currentTabRouteState = androidx.compose.runtime.rememberUpdatedState(currentTab.route)
    LaunchedEffect(currentUser?.uid, currentTab) {
        viewModel.recordDevHeartbeat(context, currentTab.route)
        while (true) {
            delay(60_000L)
            viewModel.recordDevHeartbeat(context, currentTabRouteState.value)
        }
    }
    DisposableEffect(lifecycleOwner, context, currentUser?.uid) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                    shouldPromptPushOptIn = BulletinNotificationManager.shouldShowOptInPopup(context)
                    memberCooldownElapsed = MemberOnboardingPrefs.isCooldownElapsed(context, currentUser?.uid)
                    viewModel.recordDevSessionStart(context, currentTabRouteState.value)
                }
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> {
                    viewModel.recordDevSessionEnd(context, currentTabRouteState.value)
                    BulletinNotificationManager.triggerImmediateBackgroundSync(
                        context = context,
                        delaySeconds = 90L
                    )
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val excelExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(MemberExportFormat.EXCEL.mimeType)
    ) { uri ->
        val membersToExport = pendingExportMembers
        val fieldsToExport = pendingExportFields
        if (uri != null && membersToExport.isNotEmpty()) {
            scope.launch {
                isExportingFile = true
                val res = MemberExportUtils.exportMembersToUri(
                    context = context,
                    uri = uri,
                    members = membersToExport,
                    format = MemberExportFormat.EXCEL,
                    selectedFields = fieldsToExport
                )
                isExportingFile = false
                pendingExportMembers = emptyList()
                pendingExportFields = MemberExportField.defaultSet()
                res.onSuccess { count ->
                    viewModel.showSnackbar(
                        AppLanguageManager.tr(
                            "Fail Excel ($count ahli) berjaya disimpan ke storan peranti.",
                            "Excel file ($count members) saved to device storage."
                        )
                    )
                }.onFailure { err ->
                    viewModel.showSnackbar(
                        err.localizedMessage ?: AppLanguageManager.tr(
                            "Gagal menyimpan fail Excel.",
                            "Failed to save Excel file."
                        )
                    )
                }
            }
        } else {
            pendingExportMembers = emptyList()
            pendingExportFields = MemberExportField.defaultSet()
        }
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(MemberExportFormat.PDF.mimeType)
    ) { uri ->
        val membersToExport = pendingExportMembers
        val fieldsToExport = pendingExportFields
        if (uri != null && membersToExport.isNotEmpty()) {
            scope.launch {
                isExportingFile = true
                val res = MemberExportUtils.exportMembersToUri(
                    context = context,
                    uri = uri,
                    members = membersToExport,
                    format = MemberExportFormat.PDF,
                    selectedFields = fieldsToExport
                )
                isExportingFile = false
                pendingExportMembers = emptyList()
                pendingExportFields = MemberExportField.defaultSet()
                res.onSuccess { count ->
                    viewModel.showSnackbar(
                        AppLanguageManager.tr(
                            "Fail PDF ($count ahli) berjaya disimpan ke storan peranti.",
                            "PDF file ($count members) saved to device storage."
                        )
                    )
                }.onFailure { err ->
                    viewModel.showSnackbar(
                        err.localizedMessage ?: AppLanguageManager.tr(
                            "Gagal menyimpan fail PDF.",
                            "Failed to save PDF file."
                        )
                    )
                }
            }
        } else {
            pendingExportMembers = emptyList()
            pendingExportFields = MemberExportField.defaultSet()
        }
    }

    val singleMemberCvPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(MemberExportFormat.PDF.mimeType)
    ) { uri ->
        val memberToExport = pendingSingleMemberCv
        if (uri != null && memberToExport != null) {
            scope.launch {
                isExportingFile = true
                val res = MemberExportUtils.exportMemberCvPdfToUri(
                    context = context,
                    uri = uri,
                    member = memberToExport
                )
                isExportingFile = false
                pendingSingleMemberCv = null
                res.onSuccess {
                    viewModel.showSnackbar(
                        AppLanguageManager.tr(
                            "Fail PDF maklumat untuk ${memberToExport.fullName} berjaya disimpan.",
                            "Individual PDF for ${memberToExport.fullName} saved successfully."
                        )
                    )
                }.onFailure { err ->
                    viewModel.showSnackbar(
                        err.localizedMessage ?: AppLanguageManager.tr(
                            "Gagal menyimpan fail PDF maklumat ahli.",
                            "Failed to save individual member PDF."
                        )
                    )
                }
            }
        } else {
            pendingSingleMemberCv = null
        }
    }

    fun startApkDriveUploadWithToken(accessToken: String) {
        if (!isApkBackupAvailableForSession(
                isGuest = currentUser == null,
                uid = currentUser?.uid,
                email = currentUser?.email
            )
        ) {
            val deniedMsg = AppLanguageManager.tr(
                "Akses sandaran APK hanya dibenarkan untuk mod tetamu atau pentadbir yang ditetapkan.",
                "APK backup is restricted to Guest Mode or the authorized administrator account."
            )
            apkBackupState = ApkDriveBackupState.Error(deniedMsg)
            viewModel.showSnackbar(deniedMsg)
            return
        }

        val apkRes = ApkDriveBackupManager.resolveInstalledApkInfo(context)
        val apkInfo = apkRes.getOrElse { err ->
            val errMsg = err.localizedMessage ?: AppLanguageManager.tr(
                "Gagal membaca fail APK.",
                "Failed to read APK file."
            )
            apkBackupState = ApkDriveBackupState.Error(errMsg)
            viewModel.showSnackbar(errMsg)
            return
        }

        scope.launch {
            apkBackupState = ApkDriveBackupState.Uploading(
                fileName = apkInfo.fileName,
                bytesUploaded = 0L,
                totalBytes = apkInfo.sizeBytes
            )
            val uploadRes = ApkDriveBackupManager.uploadApkToGoogleDrive(
                accessToken = accessToken,
                apkInfo = apkInfo,
                onProgress = { uploaded, total ->
                    apkBackupState = ApkDriveBackupState.Uploading(
                        fileName = apkInfo.fileName,
                        bytesUploaded = uploaded,
                        totalBytes = total
                    )
                }
            )
            uploadRes.onSuccess { success ->
                apkBackupState = success
                viewModel.showSnackbar(
                    AppLanguageManager.tr(
                        "APK berjaya disandarkan ke Google Drive (${formatApkByteSize(success.sizeBytes)}).",
                        "APK backed up to Google Drive (${formatApkByteSize(success.sizeBytes)})."
                    )
                )
            }.onFailure { err ->
                val msg = err.localizedMessage ?: AppLanguageManager.tr(
                    "Gagal memuat naik APK ke Google Drive.",
                    "Failed to upload APK to Google Drive."
                )
                apkBackupState = ApkDriveBackupState.Error(msg)
                viewModel.showSnackbar(msg)
            }
        }
    }

    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        val data = activityResult.data
        if (activityResult.resultCode != Activity.RESULT_OK || data == null) {
            apkBackupState = ApkDriveBackupState.Idle
            viewModel.showSnackbar(
                AppLanguageManager.tr(
                    "Kebenaran Google Drive dibatalkan.",
                    "Google Drive authorization cancelled."
                )
            )
            return@rememberLauncherForActivityResult
        }
        try {
            val authResult = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = authResult.accessToken
            if (!token.isNullOrBlank()) {
                startApkDriveUploadWithToken(token)
            } else {
                val msg = AppLanguageManager.tr(
                    "Token Google Drive tidak ditemui.",
                    "Google Drive access token missing."
                )
                apkBackupState = ApkDriveBackupState.Error(msg)
                viewModel.showSnackbar(msg)
            }
        } catch (err: ApiException) {
            val msg = err.localizedMessage ?: AppLanguageManager.tr(
                "Pengesahan Google Drive gagal (${err.statusCode}).",
                "Google Drive authorization failed (${err.statusCode})."
            )
            apkBackupState = ApkDriveBackupState.Error(msg)
            viewModel.showSnackbar(msg)
        }
    }

    fun triggerApkDriveBackup() {
        if (apkBackupState is ApkDriveBackupState.Authorizing || apkBackupState is ApkDriveBackupState.Uploading) {
            return
        }
        if (!isApkBackupAvailableForSession(
                isGuest = currentUser == null,
                uid = currentUser?.uid,
                email = currentUser?.email
            )
        ) {
            val deniedMsg = AppLanguageManager.tr(
                "Akses sandaran APK hanya dibenarkan untuk mod tetamu atau pentadbir yang ditetapkan.",
                "APK backup is restricted to Guest Mode or the authorized administrator account."
            )
            apkBackupState = ApkDriveBackupState.Error(deniedMsg)
            viewModel.showSnackbar(deniedMsg)
            return
        }
        val activity = ApkDriveBackupManager.findActivity(context)
        if (activity == null) {
            val msg = AppLanguageManager.tr(
                "Tidak dapat memulakan kebenaran Google Drive daripada konteks semasa.",
                "Unable to start Google Drive authorization from the current context."
            )
            apkBackupState = ApkDriveBackupState.Error(msg)
            viewModel.showSnackbar(msg)
            return
        }
        apkBackupState = ApkDriveBackupState.Authorizing
        ApkDriveBackupManager.requestDriveAuthorization(
            activity = activity,
            onAuthorized = { token -> startApkDriveUploadWithToken(token) },
            onResolutionRequired = { pendingIntent ->
                driveAuthLauncher.launch(
                    IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                )
            },
            onError = { msg ->
                apkBackupState = ApkDriveBackupState.Error(msg)
                viewModel.showSnackbar(msg)
            }
        )
    }

    fun openDriveBackupLink(driveUrl: String) {
        if (driveUrl.startsWith("https://", ignoreCase = true)) {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(driveUrl))
                )
            }.onFailure {
                viewModel.showSnackbar(
                    AppLanguageManager.tr(
                        "Tiada pelayar ditemui untuk membuka pautan Google Drive.",
                        "No browser found to open the Google Drive link."
                    )
                )
            }
        }
    }

    fun copyDriveBackupLink(driveUrl: String) {
        clipboard.setText(AnnotatedString(driveUrl))
        viewModel.showSnackbar(
            AppLanguageManager.tr(
                "Pautan APK Google Drive disalin ke papan klip.",
                "Google Drive APK link copied to clipboard."
            )
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Notify user whenever a newer app version is published in /app_config/version
    LaunchedEffect(appVersionConfig) {
        val config = appVersionConfig ?: return@LaunchedEffect
        if (config.isUpdateAvailable(BuildConfig.VERSION_CODE)) {
            BulletinNotificationManager.notifyAppUpdateAvailable(context, config)
        }
    }

    // Apply deep-link from tapped push notification
    LaunchedEffect(pendingDeepLink, isRealAdmin) {
        val deepLink = pendingDeepLink ?: return@LaunchedEffect
        val (type, itemId) = deepLink
        when {
            type.equals(BulletinNotificationManager.TYPE_APP_UPDATE, ignoreCase = true) -> {
                forceShowUpdateDialog = true
            }
            type.equals(BulletinNotificationManager.TYPE_MEMBER_REGISTERED, ignoreCase = true) -> {
                if (isRealAdmin) {
                    viewModel.setViewAsNormalUser(false)
                    currentTab = BulletinTab.ADMIN
                    viewModel.clearUnreadNewMemberCount()
                    if (itemId.isNotBlank()) viewModel.loadMemberDetail(itemId)
                }
            }
            type.equals(BulletinNotificationManager.TYPE_SCHEDULE, ignoreCase = true) -> {
                if (itemId.isNotBlank()) focusedScheduleId = itemId
                currentTab = BulletinTab.SCHEDULES
            }
            type.equals(BulletinNotificationManager.TYPE_GALLERY, ignoreCase = true) -> {
                currentTab = BulletinTab.GALLERY
            }
            type.equals(BulletinNotificationManager.TYPE_INFO, ignoreCase = true) -> {
                currentTab = BulletinTab.INFO
            }
            type.equals(BulletinNotificationManager.TYPE_DISCUSSION, ignoreCase = true) -> {
                if (itemId.isNotBlank()) focusedDiscussionId = itemId
                currentTab = BulletinTab.DISCUSSIONS
            }
            else -> {
                if (itemId.isNotBlank()) focusedNewsId = itemId
                currentTab = BulletinTab.NEWS
            }
        }
        onConsumeDeepLink()
    }

    // Sync FCM topic subscriptions & register token for this session (including Admin topic)
    LaunchedEffect(sessionKey, isRealAdmin) {
        val masterEnabled = BulletinNotificationManager.isMasterPushEnabled(context)
        val newsEnabled = BulletinNotificationManager.isNewsNotificationsEnabled(context)
        val schedulesEnabled = BulletinNotificationManager.isScheduleNotificationsEnabled(context)
        val galleryEnabled = BulletinNotificationManager.isGalleryNotificationsEnabled(context)
        val infoEnabled = BulletinNotificationManager.isInfoNotificationsEnabled(context)
        val discussionsEnabled = BulletinNotificationManager.isDiscussionNotificationsEnabled(context)
        withContext(Dispatchers.IO) {
            BulletinNotificationManager.setAdminCached(context, isRealAdmin)
            BulletinNotificationManager.syncTopicSubscriptions(
                context = context,
                newsEnabled = newsEnabled,
                schedulesEnabled = schedulesEnabled,
                galleryEnabled = galleryEnabled,
                infoEnabled = infoEnabled,
                discussionsEnabled = discussionsEnabled,
                isAdmin = isRealAdmin,
                masterEnabled = masterEnabled
            )
        }
        BulletinNotificationManager.fetchAndSyncFcmToken(context) { token, news, sched ->
            viewModel.syncFcmToken(token, news, sched)
        }
    }

    // Receive live real-time published news/schedule/gallery/info/member-registration alerts and dispatch Android push notifications + snackbar
    LaunchedEffect(viewModel) {
        viewModel.liveAlerts.collect { alert ->
            if (!BulletinNotificationManager.isAlertEnabledForType(context, alert.type)) {
                return@collect
            }
            BulletinNotificationManager.showBulletinNotification(
                context = context,
                type = alert.type,
                itemId = alert.itemId,
                title = alert.title,
                body = alert.body
            )
            if (alert.type.equals(BulletinNotificationManager.TYPE_DISCUSSION, ignoreCase = true) &&
                currentTab == BulletinTab.DISCUSSIONS
            ) {
                viewModel.clearUnreadDiscussionCount()
            }
            scope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = "${alert.title} — ${alert.body}",
                    actionLabel = AppLanguageManager.tr("Buka", "Open"),
                    duration = SnackbarDuration.Long
                )
                if (result == SnackbarResult.ActionPerformed) {
                    when {
                        alert.type.equals(BulletinNotificationManager.TYPE_MEMBER_REGISTERED, ignoreCase = true) -> {
                            if (isRealAdmin) {
                                viewModel.setViewAsNormalUser(false)
                                currentTab = BulletinTab.ADMIN
                                viewModel.clearUnreadNewMemberCount()
                                if (alert.itemId.isNotBlank()) viewModel.loadMemberDetail(alert.itemId)
                            }
                        }
                        alert.type.equals(BulletinNotificationManager.TYPE_SCHEDULE, ignoreCase = true) -> {
                            if (alert.itemId.isNotBlank()) focusedScheduleId = alert.itemId
                            currentTab = BulletinTab.SCHEDULES
                        }
                        alert.type.equals(BulletinNotificationManager.TYPE_GALLERY, ignoreCase = true) -> {
                            currentTab = BulletinTab.GALLERY
                        }
                        alert.type.equals(BulletinNotificationManager.TYPE_INFO, ignoreCase = true) -> {
                            currentTab = BulletinTab.INFO
                        }
                        alert.type.equals(BulletinNotificationManager.TYPE_DISCUSSION, ignoreCase = true) -> {
                            if (alert.itemId.isNotBlank()) focusedDiscussionId = alert.itemId
                            currentTab = BulletinTab.DISCUSSIONS
                            viewModel.clearUnreadDiscussionCount()
                        }
                        else -> {
                            if (alert.itemId.isNotBlank()) focusedNewsId = alert.itemId
                            currentTab = BulletinTab.NEWS
                        }
                    }
                }
            }
        }
    }

    val bookmarkedNewsIds = remember(bookmarks) {
        bookmarks.filter { it.itemType == "NEWS" }.map { it.itemId }.toSet()
    }
    val bookmarkedScheduleIds = remember(bookmarks) {
        bookmarks.filter { it.itemType == "SCHEDULE" }.map { it.itemId }.toSet()
    }
    val featuredSchedules = remember(schedulesState, isAdmin) {
        (schedulesState as? UiState.Success)?.data.orEmpty().filter { schedule ->
            schedule.featuredInNews && (schedule.published || isAdmin)
        }
    }

    val appLang = LocalAppLanguage.current
    val navItems = remember(visibleTabs, appLang, unreadNewMemberCount, unreadDiscussionCount) {
        visibleTabs.map { tab ->
            ExpressiveNavItem(
                id = tab,
                route = tab.route,
                label = tab.label(appLang),
                badgeCount = when (tab) {
                    BulletinTab.ADMIN -> unreadNewMemberCount
                    BulletinTab.DISCUSSIONS -> unreadDiscussionCount
                    else -> 0
                },
                icon = { selected, contentDesc ->
                    BulletinTabIcon(
                        tab = tab,
                        selected = selected,
                        contentDescription = contentDesc
                    )
                }
            )
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp
        val isExpandedScreen = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    ExpressiveFloatingNavBar(
                        items = navItems,
                        selectedId = currentTab,
                        onSelect = { tab ->
                            showMemberEditor = false
                            showSelfMemberEditor = false
                            showOwnFullMemberDetails = false
                            showGeminiAssistant = false
                            showKeepChecklistComposer = false
                            showNewsEditor = false
                            showScheduleEditor = false
                            currentTab = tab
                        }
                    )
                }
            },
            floatingActionButton = {
                val hideNewsDetailFab = currentTab == BulletinTab.NEWS && ((isViewingNewsDetail && !isExpandedScreen) || showNewsEditor)
                val hideScheduleEditorFab = currentTab == BulletinTab.SCHEDULES && showScheduleEditor
                val hideGalleryDetailFab = currentTab == BulletinTab.GALLERY && isViewingGalleryDetail
                val hideInfoDetailFab = currentTab == BulletinTab.INFO && (isViewingInfoDetail || showKeepChecklistComposer)
                if (isAdmin && currentTab != BulletinTab.ACCOUNT && currentTab != BulletinTab.ADMIN && currentTab != BulletinTab.DEV && currentTab != BulletinTab.DISCUSSIONS && currentTab != BulletinTab.PEDOMAN && !hideNewsDetailFab && !hideScheduleEditorFab && !hideGalleryDetailFab && !hideInfoDetailFab && !showMemberEditor && !showSelfMemberEditor && !showGeminiAssistant) {
                    if (currentTab == BulletinTab.NEWS) {
                        NewsAdminFabWithMenu(
                            fabState = newsCreateFabState,
                            onCreatePost = {
                                editingNews = null
                                showNewsEditor = true
                            }
                        )
                    } else if (currentTab == BulletinTab.INFO && activeInfoSectionCode == null) {
                        val infoFabRotation by animateFloatAsState(
                            targetValue = if (isInfoFabMenuExpanded) 45f else 0f,
                            animationSpec = ExpressiveMotion.spatialFast(),
                            label = "infoFabIconRotation"
                        )
                        Box {
                            FloatingActionButton(
                                onClick = { isInfoFabMenuExpanded = !isInfoFabMenuExpanded },
                                shape = RoundedCornerShape(20.dp),
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier
                                    .expressivePressScale()
                                    .testTag("admin_fab_info")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = if (isInfoFabMenuExpanded) {
                                        tr("Tutup menu info", "Close info menu")
                                    } else {
                                        tr("Menu tambah info", "Add info menu")
                                    },
                                    modifier = Modifier.rotate(infoFabRotation)
                                )
                            }

                            DropdownMenu(
                                expanded = isInfoFabMenuExpanded,
                                onDismissRequest = { isInfoFabMenuExpanded = false },
                                shape = MaterialTheme.shapes.large,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.testTag("admin_fab_info_menu")
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = tr("Tambah Senarai", "Add List"),
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        isInfoFabMenuExpanded = false
                                        editingInfoSection = null
                                        infoSectionTypeToCreate = InfoSection.TYPE_LIST
                                        showInfoSectionEditor = true
                                    },
                                    modifier = Modifier.testTag("admin_fab_info_list")
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = tr("Tambah Checklist", "Add Checklist"),
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Checklist,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        isInfoFabMenuExpanded = false
                                        showKeepChecklistComposer = true
                                    },
                                    modifier = Modifier.testTag("admin_fab_info_checklist")
                                )
                            }
                        }
                    } else if (currentTab == BulletinTab.SCHEDULES) {
                        val fabIconRotation by animateFloatAsState(
                            targetValue = if (isScheduleFabMenuExpanded) 45f else 0f,
                            animationSpec = ExpressiveMotion.spatialFast(),
                            label = "scheduleFabIconRotation"
                        )
                        Box {
                            FloatingActionButton(
                                onClick = { isScheduleFabMenuExpanded = !isScheduleFabMenuExpanded },
                                shape = RoundedCornerShape(20.dp),
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier
                                    .expressivePressScale()
                                    .testTag("admin_fab_schedules")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = if (isScheduleFabMenuExpanded) {
                                        tr("Tutup menu jadual", "Close schedule menu")
                                    } else {
                                        tr("Menu tambah jadual", "Add schedule menu")
                                    },
                                    modifier = Modifier.rotate(fabIconRotation)
                                )
                            }

                            DropdownMenu(
                                expanded = isScheduleFabMenuExpanded,
                                onDismissRequest = { isScheduleFabMenuExpanded = false },
                                shape = MaterialTheme.shapes.large,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.testTag("admin_fab_schedules_menu")
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = tr("Tambah Jadual", "Add Schedule"),
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        isScheduleFabMenuExpanded = false
                                        editingSchedule = null
                                        scheduleFormatToCreate = ScheduleFormatType.STANDARD
                                        showScheduleEditor = true
                                    },
                                    modifier = Modifier.testTag("admin_fab_schedule_standard")
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = tr("Tambah Ibadah Ahad", "Add Sunday Worship"),
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.EventNote,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        isScheduleFabMenuExpanded = false
                                        editingSchedule = null
                                        scheduleFormatToCreate = ScheduleFormatType.IBADAH_AHAD_SIBTT
                                        showScheduleEditor = true
                                    },
                                    modifier = Modifier.testTag("admin_fab_schedule_ibadah_ahad")
                                )
                            }
                        }
                    } else if (currentTab == BulletinTab.INFO && activeInfoSectionCode != null && !isActiveInfoSectionChecklist) {
                        val sectionCode = activeInfoSectionCode.orEmpty()
                        val entriesFabRotation by animateFloatAsState(
                            targetValue = if (isInfoEntriesFabMenuExpanded) 45f else 0f,
                            animationSpec = ExpressiveMotion.spatialFast(),
                            label = "infoEntriesFabIconRotation"
                        )
                        Box {
                            FloatingActionButton(
                                onClick = { isInfoEntriesFabMenuExpanded = !isInfoEntriesFabMenuExpanded },
                                shape = RoundedCornerShape(20.dp),
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier
                                    .expressivePressScale()
                                    .testTag("admin_fab_${currentTab.route}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = if (isInfoEntriesFabMenuExpanded) {
                                        tr("Tutup menu kandungan", "Close entries menu")
                                    } else {
                                        tr("Menu tambah kandungan", "Add entries menu")
                                    },
                                    modifier = Modifier.rotate(entriesFabRotation)
                                )
                            }

                            DropdownMenu(
                                expanded = isInfoEntriesFabMenuExpanded,
                                onDismissRequest = { isInfoEntriesFabMenuExpanded = false },
                                shape = MaterialTheme.shapes.large,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.testTag("admin_fab_info_entries_menu")
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = tr("Tambah Tajuk", "Add Title"),
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        isInfoEntriesFabMenuExpanded = false
                                        editingInfoEntry = null
                                        infoEntryTargetSectionId = sectionCode
                                        showInfoEntryEditor = true
                                    },
                                    modifier = Modifier.testTag("admin_fab_info_add_entry")
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = tr("Import Fail", "Import File"),
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.UploadFile,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        isInfoEntriesFabMenuExpanded = false
                                        infoImportTargetSectionId = sectionCode
                                        showInfoEntriesImporter = true
                                    },
                                    modifier = Modifier.testTag("admin_fab_info_import")
                                )
                            }
                        }
                    } else {
                        val (fabLabel, onFabClick) = when (currentTab) {
                            BulletinTab.NEWS -> Pair("", {})
                            BulletinTab.SCHEDULES -> Pair(tr("Tambah Jadual", "Add Schedule")) {
                                editingSchedule = null
                                scheduleFormatToCreate = ScheduleFormatType.STANDARD
                                showScheduleEditor = true
                            }
                            BulletinTab.INFO -> {
                                val sectionCode = activeInfoSectionCode.orEmpty()
                                if (isActiveInfoSectionChecklist) {
                                    Pair(tr("Tambah Item", "Add Item")) {
                                        editingChecklistItem = null
                                        checklistTargetSectionId = sectionCode
                                        showChecklistItemEditor = true
                                    }
                                } else {
                                    Pair(tr("Tambah Tajuk", "Add Title")) {
                                        editingInfoEntry = null
                                        infoEntryTargetSectionId = sectionCode
                                        showInfoEntryEditor = true
                                    }
                                }
                            }
                            BulletinTab.GALLERY -> Pair(tr("Muat Naik Foto", "Upload Photo")) {
                                editingPhoto = null
                                showPhotoEditor = true
                            }
                            BulletinTab.PEDOMAN, BulletinTab.DISCUSSIONS, BulletinTab.ADMIN, BulletinTab.DEV, BulletinTab.ACCOUNT -> Pair("", {})
                        }
                        if (currentTab == BulletinTab.GALLERY) {
                            Surface(
                                onClick = onFabClick,
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.88f),
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.28f)
                                ),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 56.dp)
                                    .expressivePressScale()
                                    .testTag("admin_fab_${currentTab.route}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = fabLabel,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        } else {
                            ExtendedFloatingActionButton(
                                onClick = onFabClick,
                                shape = RoundedCornerShape(20.dp),
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                                text = { Text(fabLabel) },
                                modifier = Modifier
                                    .expressivePressScale()
                                    .testTag("admin_fab_${currentTab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                if (useNavRail) {
                    ExpressiveFloatingNavRail(
                        items = navItems,
                        selectedId = currentTab,
                        appName = stringResource(R.string.app_name),
                        onSelect = { tab ->
                            showMemberEditor = false
                            showSelfMemberEditor = false
                            showOwnFullMemberDetails = false
                            showGeminiAssistant = false
                            showKeepChecklistComposer = false
                            showNewsEditor = false
                            showScheduleEditor = false
                            currentTab = tab
                        }
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .imePadding()
                ) {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            (fadeIn(ExpressiveMotion.effectsDefault()) +
                                slideInVertically(ExpressiveMotion.spatialFast()) { it / 28 }) togetherWith
                                fadeOut(tween(durationMillis = 120))
                        },
                        label = "main_tab_transition",
                        modifier = Modifier.fillMaxSize()
                    ) { activeTab ->
                    when (activeTab) {
                        BulletinTab.NEWS -> {
                            AnimatedContent(
                                targetState = showNewsEditor && isAdmin && currentUser != null,
                                transitionSpec = { fadeIn(tween(durationMillis = 180)) togetherWith fadeOut(tween(durationMillis = 140)) },
                                label = "news_tab_editor_transition",
                                modifier = Modifier.fillMaxSize()
                            ) { editingInTab ->
                                if (editingInTab && currentUser != null) {
                                    AdminNewsEditorScreen(
                                        initial = editingNews,
                                        initialFormatType = newsCreateFabState.formatToCreate,
                                        categories = newsCategories,
                                        coverPresets = newsCoverPresets,
                                        defaultAuthorName = userProfile?.displayName ?: currentUser.displayName ?: tr("Sekretariat SIB Toburon", "SIB Toburon Secretariat"),
                                        isBusy = isBusy,
                                        onBack = { showNewsEditor = false },
                                        onSave = { title, summary, content, categoryCode, author, preset, url, b64, pinned, published, notifyOnUpdate ->
                                            viewModel.saveNews(
                                                existingId = editingNews?.id,
                                                title = title,
                                                summary = summary,
                                                content = content,
                                                categoryCode = categoryCode,
                                                authorName = author,
                                                coverPreset = preset,
                                                imageUrl = url,
                                                imageBase64 = b64,
                                                pinned = pinned,
                                                published = published,
                                                notifyOnUpdate = notifyOnUpdate,
                                                onComplete = { showNewsEditor = false }
                                            )
                                        }
                                    )
                                } else {
                                    NewsScreen(
                                        newsState = newsState,
                                        featuredSchedules = featuredSchedules,
                                        newsCategories = newsCategories,
                                        scheduleCategories = scheduleCategories,
                                        mainThemeConfig = mainThemeConfig,
                                        searchQuery = newsSearchQuery,
                                        selectedCategory = selectedNewsCategory,
                                        bookmarkedIds = bookmarkedNewsIds,
                                        commentsState = activeNewsComments,
                                        isPostingComment = isPostingNewsComment,
                                        currentUserId = currentUser?.uid,
                                        isGuest = isGuest,
                                        isAdmin = isAdmin,
                                        isBusy = isBusy,
                                        isExpandedScreen = isExpandedScreen,
                                        focusedNewsId = focusedNewsId,
                                        onConsumeFocusedNews = { focusedNewsId = null },
                                        onSearchQueryChange = viewModel::setNewsSearchQuery,
                                        onSelectCategory = viewModel::selectNewsCategory,
                                        onSaveCategory = viewModel::saveNewsCategory,
                                        onDeleteCategory = viewModel::deleteNewsCategory,
                                        onReorderCategories = viewModel::reorderNewsCategories,
                                        onToggleBookmark = { article ->
                                            viewModel.toggleBookmark(article.id, "NEWS", article.title)
                                        },
                                        onObserveComments = viewModel::observeCommentsForNews,
                                        onPostComment = { newsId, text, parentId, replyToName, onDone ->
                                            viewModel.postNewsComment(newsId, text, parentId, replyToName, onDone)
                                        },
                                        onDeleteComment = { newsId, commentId, onDone ->
                                            viewModel.deleteNewsComment(newsId, commentId, onDone)
                                        },
                                        onDetailVisibilityChange = { visible ->
                                            isViewingNewsDetail = visible
                                        },
                                        onOpenFeaturedSchedule = { schedule ->
                                            focusedScheduleId = schedule.id
                                            currentTab = BulletinTab.SCHEDULES
                                        },
                                        onRemoveFeaturedSchedule = { schedule, onDone ->
                                            viewModel.toggleScheduleFeaturedInNews(schedule, onDone)
                                        },
                                        onTogglePinNews = viewModel::toggleNewsPinned,
                                        onEditNews = { article ->
                                            editingNews = article
                                            showNewsEditor = true
                                        },
                                        onDeleteNews = { article, onDone ->
                                            viewModel.deleteNews(article.id, onDone)
                                        },
                                        onAddNews = {
                                            editingNews = null
                                            newsCreateFabState.formatToCreate = NewsPostFormatType.NEWS_ANNOUNCEMENT
                                            showNewsEditor = true
                                        },
                                        articleAiState = articleAiState,
                                        pedomanAiState = pedomanAiState,
                                        onOpenGeminiAssistant = { showGeminiAssistant = true },
                                        onRunArticleAi = geminiViewModel::runArticleAiHelper,
                                        onClearArticleAi = geminiViewModel::clearArticleAiState,
                                        onSummarizePedoman = geminiViewModel::summarizePedoman,
                                        onClearPedomanAi = geminiViewModel::clearPedomanAiState,
                                        onOpenPedomanTab = { currentTab = BulletinTab.PEDOMAN },
                                        onShowMessage = viewModel::showSnackbar,
                                        isViewingAsNormalUser = viewAsNormalUser,
                                        onSwitchToAdminView = { viewModel.setViewAsNormalUser(false) },
                                        onSwitchToUserView = {
                                            viewModel.setViewAsNormalUser(true)
                                            scope.launch {
                                                val result = snackbarHostState.showSnackbar(
                                                    message = AppLanguageManager.tr(
                                                        "Paparan pengguna biasa aktif. Tukar semula di tab Akaun.",
                                                        "Viewing as normal user. Switch back in the Account tab."
                                                    ),
                                                    actionLabel = AppLanguageManager.tr("Kembali", "Back"),
                                                    duration = SnackbarDuration.Long
                                                )
                                                if (result == SnackbarResult.ActionPerformed) {
                                                    viewModel.setViewAsNormalUser(false)
                                                }
                                            }
                                        },
                                        onSaveMainTheme = { imageUrl, imageBase64, taglineMs, taglineEn, christmasMode, onDone ->
                                            viewModel.saveMainThemeConfig(
                                                imageUrl = imageUrl,
                                                imageBase64 = imageBase64,
                                                taglineMs = taglineMs,
                                                taglineEn = taglineEn,
                                                christmasMode = christmasMode,
                                                onComplete = onDone
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        BulletinTab.PEDOMAN -> {
                            PedomanHarianScreen(
                                pedomanAiState = pedomanAiState,
                                onSummarizePedoman = geminiViewModel::summarizePedoman,
                                onClearPedomanAi = geminiViewModel::clearPedomanAiState,
                                onShowMessage = viewModel::showSnackbar
                            )
                        }

                        BulletinTab.SCHEDULES -> {
                            AnimatedContent(
                                targetState = showScheduleEditor && isAdmin && currentUser != null,
                                transitionSpec = { fadeIn(tween(durationMillis = 180)) togetherWith fadeOut(tween(durationMillis = 140)) },
                                label = "schedules_tab_editor_transition",
                                modifier = Modifier.fillMaxSize()
                            ) { editingInTab ->
                                if (editingInTab && currentUser != null) {
                                    val existingSchedulesList = (schedulesState as? UiState.Success)?.data.orEmpty()
                                    val congregationMemberNames = remember(membersState) {
                                        (membersState as? UiState.Success)?.data
                                            ?.mapNotNull { it.fullName.trim().takeIf { name -> name.isNotBlank() } }
                                            .orEmpty()
                                    }
                                    AdminScheduleEditorScreen(
                                        initial = editingSchedule,
                                        initialFormatType = scheduleFormatToCreate,
                                        categories = scheduleCategories,
                                        existingSchedules = existingSchedulesList,
                                        memberNames = congregationMemberNames,
                                        isBusy = isBusy,
                                        onBack = { showScheduleEditor = false },
                                        onSave = { title, desc, catCode, date, time, loc, speaker, recurring, published, pinned, notifyOnUpdate ->
                                            viewModel.saveSchedule(
                                                existingId = editingSchedule?.id,
                                                title = title,
                                                description = desc,
                                                categoryCode = catCode,
                                                dateLabel = date,
                                                timeLabel = time,
                                                location = loc,
                                                speaker = speaker,
                                                recurring = recurring,
                                                published = published,
                                                pinned = pinned,
                                                notifyOnUpdate = notifyOnUpdate,
                                                onComplete = { showScheduleEditor = false }
                                            )
                                        }
                                    )
                                } else {
                                    SchedulesScreen(
                                        schedulesState = schedulesState,
                                        categories = scheduleCategories,
                                        selectedCategory = selectedScheduleCategory,
                                        bookmarkedIds = bookmarkedScheduleIds,
                                        isAdmin = isAdmin,
                                        isBusy = isBusy,
                                        isExpandedScreen = isExpandedScreen,
                                        focusedScheduleId = focusedScheduleId,
                                        onConsumeFocusedSchedule = { focusedScheduleId = null },
                                        onSelectCategory = viewModel::selectScheduleCategory,
                                        onSaveCategory = viewModel::saveScheduleCategory,
                                        onDeleteCategory = viewModel::deleteScheduleCategory,
                                        onReorderCategories = viewModel::reorderScheduleCategories,
                                        onToggleBookmark = { schedule ->
                                            viewModel.toggleBookmark(schedule.id, "SCHEDULE", schedule.title)
                                        },
                                        onCopySchedule = { schedule ->
                                            clipboard.setText(AnnotatedString(formatScheduleForShareCopy(schedule)))
                                            viewModel.showSnackbar(
                                                AppLanguageManager.tr(
                                                    "Jadual disalin untuk dikongsi.",
                                                    "Schedule copied for sharing."
                                                )
                                            )
                                        },
                                        onTogglePinSchedule = viewModel::toggleSchedulePinned,
                                        onToggleFeaturedInNews = viewModel::toggleScheduleFeaturedInNews,
                                        onEditSchedule = { schedule ->
                                            editingSchedule = schedule
                                            showScheduleEditor = true
                                        },
                                        onDeleteSchedule = { schedule, onDone ->
                                            viewModel.deleteSchedule(schedule.id, onDone)
                                        },
                                        onAddSchedule = {
                                            editingSchedule = null
                                            scheduleFormatToCreate = ScheduleFormatType.STANDARD
                                            showScheduleEditor = true
                                        }
                                    )
                                }
                            }
                        }

                        BulletinTab.INFO -> {
                            if (showKeepChecklistComposer && isAdmin) {
                                KeepChecklistComposerScreen(
                                    isBusy = isBusy,
                                    onBack = { showKeepChecklistComposer = false },
                                    onSave = { title, desc, items ->
                                        viewModel.createChecklistWithItems(
                                            titleMs = title,
                                            descriptionMs = desc,
                                            items = items,
                                            onComplete = { showKeepChecklistComposer = false }
                                        )
                                    }
                                )
                            } else {
                                InfoScreen(
                                    sections = infoSections,
                                    entriesState = infoEntriesState,
                                    checklistItemsState = infoChecklistItemsState,
                                    isAdmin = isAdmin,
                                    isBusy = isBusy,
                                    onActiveContextChange = { sectionCode, isChecklistSection, viewingDetail ->
                                        activeInfoSectionCode = sectionCode
                                        isActiveInfoSectionChecklist = isChecklistSection
                                        isViewingInfoDetail = viewingDetail
                                    },
                                    onShowMessage = viewModel::showSnackbar,
                                    onEditSection = { section ->
                                        editingInfoSection = section
                                        infoSectionTypeToCreate = section.resolvedSectionType()
                                        showInfoSectionEditor = true
                                    },
                                    onDeleteSection = { section, onDone ->
                                        viewModel.deleteInfoSection(section.resolvedCode(), onDone)
                                    },
                                    onAddEntry = { sectionId ->
                                        editingInfoEntry = null
                                        infoEntryTargetSectionId = sectionId
                                        showInfoEntryEditor = true
                                    },
                                    onEditEntry = { entry ->
                                        editingInfoEntry = entry
                                        infoEntryTargetSectionId = entry.sectionId
                                        showInfoEntryEditor = true
                                    },
                                    onTogglePinEntry = viewModel::toggleInfoEntryPinned,
                                    onDeleteEntry = { entry, onDone ->
                                        viewModel.deleteInfoEntry(entry.id, onDone)
                                    },
                                    onAddChecklistItem = { sectionId ->
                                        editingChecklistItem = null
                                        checklistTargetSectionId = sectionId
                                        showChecklistItemEditor = true
                                    },
                                    onQuickAddChecklistItem = { sectionId, itemTitle, sortOrder ->
                                        viewModel.saveChecklistItem(
                                            existingId = null,
                                            sectionId = sectionId,
                                            title = itemTitle,
                                            note = null,
                                            checked = false,
                                            sortOrder = sortOrder
                                        )
                                    },
                                    onEditChecklistItem = { item ->
                                        editingChecklistItem = item
                                        checklistTargetSectionId = item.sectionId
                                        showChecklistItemEditor = true
                                    },
                                    onToggleChecklistItem = viewModel::toggleChecklistItemChecked,
                                    onResetChecklistSection = { sectionId, onDone ->
                                        viewModel.resetChecklistSection(sectionId, onDone)
                                    },
                                    onDeleteChecklistItem = { item, onDone ->
                                        viewModel.deleteChecklistItem(item.id, onDone)
                                    },
                                    onReorderSections = viewModel::reorderInfoSections,
                                    onReorderEntries = viewModel::reorderInfoEntries,
                                    onImportEntries = { sectionId ->
                                        infoImportTargetSectionId = sectionId
                                        showInfoEntriesImporter = true
                                    }
                                )
                            }
                        }

                        BulletinTab.GALLERY -> {
                            GalleryScreen(
                                galleryState = galleryState,
                                categories = galleryCategories,
                                selectedCategory = selectedGalleryCategory,
                                likedPhotoIds = likedPhotoIds,
                                commentsState = activePhotoComments,
                                isPostingComment = isPostingComment,
                                currentUserId = currentUser?.uid,
                                isGuest = isGuest,
                                isAdmin = isAdmin,
                                isBusy = isBusy,
                                onSelectCategory = viewModel::selectGalleryCategory,
                                onSaveCategory = viewModel::saveGalleryCategory,
                                onDeleteCategory = viewModel::deleteGalleryCategory,
                                onReorderCategories = viewModel::reorderGalleryCategories,
                                onToggleLike = { photo ->
                                    viewModel.togglePhotoLike(photo.id)
                                },
                                onObserveComments = viewModel::observeCommentsForPhoto,
                                onPostComment = { photoId, text, parentId, replyToName, onDone ->
                                    viewModel.postGalleryComment(photoId, text, parentId, replyToName, onDone)
                                },
                                onDeleteComment = { photoId, commentId, onDone ->
                                    viewModel.deleteGalleryComment(photoId, commentId, onDone)
                                },
                                onDetailVisibilityChange = { visible ->
                                    isViewingGalleryDetail = visible
                                },
                                onEditPhoto = { photo ->
                                    editingPhoto = photo
                                    showPhotoEditor = true
                                },
                                onDeletePhoto = { photo, onDone ->
                                    viewModel.deleteGalleryPhoto(photo.id, onDone)
                                },
                                onAddPhoto = {
                                    editingPhoto = null
                                    showPhotoEditor = true
                                }
                            )
                        }

                        BulletinTab.DISCUSSIONS -> {
                            DiscussionsScreen(
                                discussionsState = discussionsState,
                                searchQuery = discussionSearchQuery,
                                replyCounts = discussionReplyCounts,
                                repliesState = activeDiscussionReplies,
                                likedPostIds = likedDiscussionPostIds,
                                likedReplyKeys = likedDiscussionReplyKeys,
                                isBusy = isBusy,
                                isPostingReply = isPostingDiscussionReply,
                                currentUserId = currentUser?.uid,
                                isGuest = isGuest,
                                isAdmin = isAdmin,
                                adminIds = remember(adminMembers, isAdmin, currentUser?.uid) {
                                    buildSet {
                                        adminMembers.forEach { add(it.id) }
                                        if (isAdmin && currentUser != null) add(currentUser.uid)
                                    }
                                },
                                isExpandedScreen = isExpandedScreen,
                                onSearchQueryChange = viewModel::setDiscussionSearchQuery,
                                onRefreshReplyCounts = viewModel::refreshDiscussionReplyCounts,
                                onObserveReplies = viewModel::observeRepliesForDiscussion,
                                onTogglePostLike = viewModel::toggleDiscussionPostLike,
                                onToggleReplyLike = viewModel::toggleDiscussionReplyLike,
                                onSaveDiscussion = viewModel::saveDiscussionPost,
                                onDeleteDiscussion = viewModel::deleteDiscussionPost,
                                onPostReply = viewModel::postDiscussionReply,
                                onUpdateReply = viewModel::updateDiscussionReply,
                                onDeleteReply = viewModel::deleteDiscussionReply,
                                onLoadFileBase64 = viewModel::loadDiscussionFileBase64,
                                onShowMessage = viewModel::showSnackbar,
                                discussionAiState = discussionAiState,
                                onSummarizeDiscussion = geminiViewModel::summarizeDiscussion,
                                onClearDiscussionAi = geminiViewModel::clearDiscussionAiState,
                                documentAiState = documentAiState,
                                onSummarizeDocument = geminiViewModel::summarizeDocument,
                                onClearDocumentAi = geminiViewModel::clearDocumentAiState,
                                focusedDiscussionId = focusedDiscussionId,
                                onConsumeFocusedDiscussion = { focusedDiscussionId = null }
                            )
                        }

                        BulletinTab.ADMIN -> {
                            if (isAdmin) {
                                AdminScreen(
                                    newsCount = (newsState as? UiState.Success)?.data?.size ?: 0,
                                    schedulesCount = (schedulesState as? UiState.Success)?.data?.size ?: 0,
                                    galleryCount = (galleryState as? UiState.Success)?.data?.size ?: 0,
                                    membersCount = (membersState as? UiState.Success)?.data?.size ?: 0,
                                    membersState = membersState,
                                    searchQuery = memberSearchQuery,
                                    isBusy = isBusy || isExportingFile,
                                    selectedMemberDetail = selectedMemberDetail,
                                    isLoadingDetail = isLoadingMemberDetail,
                                    adminMembers = adminMembers,
                                    registeredUsers = registeredUsers,
                                    currentAdminUid = currentUser?.uid.orEmpty(),
                                    appVersionConfig = appVersionConfig,
                                    memberRegistrationConfig = memberRegistrationConfig,
                                    mainThemeConfig = mainThemeConfig,
                                    newsCoverPresets = newsCoverPresets,
                                    onSearchQueryChange = viewModel::setMemberSearchQuery,
                                    onMemberClick = viewModel::loadMemberDetail,
                                    onDismissMemberDetail = viewModel::clearSelectedMemberDetail,
                                    onAddMember = {
                                        editingMember = null
                                        showMemberEditor = true
                                    },
                                    onEditMember = { detail ->
                                        viewModel.clearSelectedMemberDetail()
                                        editingMember = detail
                                        showMemberEditor = true
                                    },
                                    onDeleteMember = { memberId ->
                                        viewModel.deleteChurchMember(memberId)
                                    },
                                    onExportMemberCvPdf = { detail ->
                                        pendingSingleMemberCv = detail
                                        singleMemberCvPdfLauncher.launch(
                                            MemberExportUtils.suggestedMemberCvFileName(detail)
                                        )
                                    },
                                    onScanMemberQrClick = {
                                        showMemberQrScanner = true
                                    },
                                    onExportMembersClick = {
                                        showMemberExportDialog = true
                                    },
                                    onSaveMainTheme = { imageUrl, imageBase64, taglineMs, taglineEn, christmasMode ->
                                        viewModel.saveMainThemeConfig(
                                            imageUrl = imageUrl,
                                            imageBase64 = imageBase64,
                                            taglineMs = taglineMs,
                                            taglineEn = taglineEn,
                                            christmasMode = christmasMode
                                        )
                                    },
                                    onToggleChristmasMode = viewModel::setChristmasThemeMode,
                                    onResetMainTheme = { onDone ->
                                        viewModel.resetMainThemeConfig(onDone)
                                    },
                                    onSaveNewsCoverPreset = viewModel::saveNewsCoverPreset,
                                    onDeleteNewsCoverPreset = viewModel::deleteNewsCoverPreset,
                                    onOpenAddAdminDialog = {
                                        showAddAdminDialog = true
                                    },
                                    onRemoveAdminMember = { uid, onDone ->
                                        viewModel.removeAdminMember(uid, onDone)
                                    },
                                    onCopyUid = { targetUid ->
                                        clipboard.setText(AnnotatedString(targetUid))
                                        viewModel.showSnackbar(
                                            AppLanguageManager.tr(
                                                "UID pengguna disalin ke papan klip.",
                                                "User UID copied to clipboard."
                                            )
                                        )
                                    },
                                    onManageAppVersionClick = {
                                        showVersionManagerDialog = true
                                    },
                                    onEnsureMemberRegistrationConfig = viewModel::ensureMemberRegistrationConfig,
                                    onSaveMemberRegistrationConfig = { portalUrl, accessToken, enabled ->
                                        viewModel.saveMemberRegistrationConfig(
                                            portalUrl = portalUrl,
                                            accessToken = accessToken,
                                            enabled = enabled
                                        )
                                    },
                                    onRegenerateMemberRegistrationToken = {
                                        viewModel.regenerateMemberRegistrationToken()
                                    },
                                    onCopyRegistrationLink = { url ->
                                        clipboard.setText(AnnotatedString(url))
                                        viewModel.showSnackbar(
                                            AppLanguageManager.tr(
                                                "Pautan pendaftaran ahli disalin ke papan klip.",
                                                "Member registration link copied to clipboard."
                                            )
                                        )
                                    },
                                    onSwitchToUserView = {
                                        viewModel.setViewAsNormalUser(true)
                                        currentTab = BulletinTab.NEWS
                                        scope.launch {
                                            val result = snackbarHostState.showSnackbar(
                                                message = AppLanguageManager.tr(
                                                    "Paparan pengguna biasa aktif. Tukar semula di tab Akaun.",
                                                    "Viewing as normal user. Switch back in the Account tab."
                                                ),
                                                actionLabel = AppLanguageManager.tr("Kembali", "Back"),
                                                duration = SnackbarDuration.Long
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                viewModel.setViewAsNormalUser(false)
                                                currentTab = BulletinTab.ADMIN
                                            }
                                        }
                                    },
                                    currentAdminEmail = currentUser?.email.orEmpty(),
                                    apkBackupState = apkBackupState,
                                    onBackupApkToDrive = { triggerApkDriveBackup() },
                                    onOpenDriveBackupLink = ::openDriveBackupLink,
                                    onCopyDriveBackupLink = ::copyDriveBackupLink
                                )
                            }
                        }

                        BulletinTab.DEV -> {
                            if (isDevOwner) {
                                DevDashboardScreen(
                                    ownerEmail = currentUser?.email.orEmpty(),
                                    ownerUid = currentUser?.uid.orEmpty(),
                                    adminMembers = adminMembers,
                                    registeredUsers = registeredUsers,
                                    installsState = devInstallsState,
                                    auditLogsState = adminAuditLogsState,
                                    registeredUsersCount = registeredUsers.size,
                                    onDeleteInstallRecord = { installId ->
                                        viewModel.deleteDevInstallRecord(installId)
                                    },
                                    onDeleteAuditLog = { logId ->
                                        viewModel.deleteAdminAuditLog(logId)
                                    },
                                    onClearAllAuditLogs = { logIds ->
                                        viewModel.clearAllAdminAuditLogs(logIds)
                                    },
                                    activeGlobalTheme = globalUiThemeConfig,
                                    savedThemePresets = uiThemePresets,
                                    isChristmasModeActive = mainThemeConfig?.christmasMode == true,
                                    isBusy = isBusy,
                                    onPushGlobalTheme = { themeConfig ->
                                        viewModel.pushGlobalUiTheme(themeConfig)
                                    },
                                    onResetGlobalTheme = {
                                        viewModel.resetGlobalUiTheme()
                                    },
                                    onSaveThemePreset = { preset, alsoPushGlobally ->
                                        viewModel.saveUiThemePreset(preset, alsoPushGlobally)
                                    },
                                    onDeleteThemePreset = { preset ->
                                        viewModel.deleteUiThemePreset(preset)
                                    }
                                )
                            }
                        }

                        BulletinTab.ACCOUNT -> {
                            ProfileAdminScreen(
                                isGuest = currentUser == null,
                                uid = currentUser?.uid,
                                email = currentUser?.email,
                                googleDisplayName = currentUser?.displayName,
                                userProfile = userProfile,
                                ownMemberDetail = ownMemberDetail,
                                bookmarks = bookmarks,
                                isAdmin = isAdmin,
                                appVersionConfig = appVersionConfig,
                                newsCount = (newsState as? UiState.Success)?.data?.size ?: 0,
                                schedulesCount = (schedulesState as? UiState.Success)?.data?.size ?: 0,
                                galleryCount = (galleryState as? UiState.Success)?.data?.size ?: 0,
                                isBusy = isBusy,
                                onSaveProfile = viewModel::saveProfile,
                                onFillOrEditMemberDetails = { showSelfMemberEditor = true },
                                onViewFullMemberDetails = { showOwnFullMemberDetails = true },
                                onUpdateProfilePhoto = viewModel::updateProfilePhoto,
                                onProfilePhotoError = viewModel::showSnackbar,
                                onOpenBookmark = { bm ->
                                    if (bm.itemType == "SCHEDULE") {
                                        focusedScheduleId = bm.itemId
                                        currentTab = BulletinTab.SCHEDULES
                                    } else {
                                        focusedNewsId = bm.itemId
                                        currentTab = BulletinTab.NEWS
                                    }
                                },
                                onRemoveBookmark = { bm, onDone ->
                                    viewModel.toggleBookmark(bm.itemId, bm.itemType, bm.title, onDone)
                                },
                                onOpenUpdateNotice = { forceShowUpdateDialog = true },
                                onUidCopied = {
                                    viewModel.showSnackbar(
                                        AppLanguageManager.tr(
                                            "UID pengguna disalin ke papan klip.",
                                            "User UID copied to clipboard."
                                        )
                                    )
                                },
                                onNotificationPrefsUpdated = { newsEnabled, schedulesEnabled, galleryEnabled, infoEnabled ->
                                    shouldPromptPushOptIn = BulletinNotificationManager.shouldShowOptInPopup(context)
                                    scope.launch {
                                        BulletinNotificationManager.fetchAndSyncFcmToken(context) { token, _, _ ->
                                            viewModel.syncFcmToken(token, newsEnabled, schedulesEnabled)
                                        }
                                        val noneEnabled = !BulletinNotificationManager.anyPublicCategoryEnabled(
                                            newsEnabled = newsEnabled,
                                            schedulesEnabled = schedulesEnabled,
                                            galleryEnabled = galleryEnabled,
                                            infoEnabled = infoEnabled,
                                            discussionsEnabled = BulletinNotificationManager.isDiscussionNotificationsEnabled(context)
                                        ) && (!isAdmin || !BulletinNotificationManager.isAdminMemberNotificationsEnabled(context))
                                        val message = if (noneEnabled || !BulletinNotificationManager.isMasterPushEnabled(context)) {
                                            AppLanguageManager.tr(
                                                "Notifikasi tolak telah dimatikan. Anda boleh hidupkannya semula bila-bila masa.",
                                                "Push notifications turned off. You can re-enable them anytime here."
                                            )
                                        } else {
                                            AppLanguageManager.tr(
                                                "Keutamaan notifikasi disimpan & disegerakkan.",
                                                "Notification preferences saved & synced."
                                            )
                                        }
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar(message)
                                    }
                                },
                                onToggleChristmasTheme = { enabled ->
                                    onUserToggleChristmasTheme(enabled)
                                    viewModel.showSnackbar(
                                        if (enabled) {
                                            AppLanguageManager.tr(
                                                "Tema Krismas diaktifkan.",
                                                "Christmas theme turned on."
                                            )
                                        } else {
                                            AppLanguageManager.tr(
                                                "Tema Krismas dimatikan.",
                                                "Christmas theme turned off."
                                            )
                                        }
                                    )
                                },
                                canSwitchToUserView = isRealAdmin,
                                isViewingAsNormalUser = viewAsNormalUser,
                                onToggleViewAsNormalUser = { enabled ->
                                    viewModel.setViewAsNormalUser(enabled)
                                    viewModel.showSnackbar(
                                        if (enabled) {
                                            AppLanguageManager.tr(
                                                "Paparan pengguna biasa aktif.",
                                                "Viewing as normal user."
                                            )
                                        } else {
                                            AppLanguageManager.tr(
                                                "Kembali ke paparan Admin.",
                                                "Switched back to Admin view."
                                            )
                                        }
                                    )
                                },
                                onGoogleSignInSuccess = onGoogleSignInSuccess,
                                onExitGuestMode = onExitGuestMode,
                                onSignOutClick = {
                                    signOutUser(
                                        credentialManager = credentialManagerLazy.value,
                                        scope = scope,
                                        onSignOutComplete = onSignedOut
                                    )
                                },
                                apkBackupState = apkBackupState,
                                onBackupApkToDrive = { triggerApkDriveBackup() },
                                onOpenDriveBackupLink = ::openDriveBackupLink,
                                onCopyDriveBackupLink = ::copyDriveBackupLink
                            )
                        }
                    }
                    }

                    if (showMemberEditor && currentUser != null) {
                        AdminMemberEditorDialog(
                            initial = editingMember,
                            isBusy = isBusy,
                            onDismiss = { showMemberEditor = false },
                            onSave = { fullName, myKadNumber, phoneNumber, gender, birthDateIso, baptismStatus, maritalStatus, spouseName, sibMembershipNumber, passportPhotoBase64, memberEmail ->
                                viewModel.saveChurchMember(
                                    existingId = editingMember?.id,
                                    fullName = fullName,
                                    myKadNumber = myKadNumber,
                                    phoneNumber = phoneNumber,
                                    gender = gender,
                                    birthDateIso = birthDateIso,
                                    baptismStatus = baptismStatus,
                                    maritalStatus = maritalStatus,
                                    spouseName = spouseName,
                                    sibMembershipNumber = sibMembershipNumber,
                                    passportPhotoBase64 = passportPhotoBase64,
                                    memberEmail = memberEmail,
                                    onComplete = { showMemberEditor = false }
                                )
                            }
                        )
                    }

                    if (showSelfMemberEditor && currentUser != null) {
                        AdminMemberEditorDialog(
                            initial = ownMemberDetail,
                            isSelfRegistration = true,
                            defaultFullName = userProfile?.displayName?.takeIf { it.isNotBlank() } ?: currentUser.displayName,
                            defaultEmail = currentUser.email,
                            isBusy = isBusy,
                            onDismiss = { showSelfMemberEditor = false },
                            onSave = { fullName, myKadNumber, phoneNumber, gender, birthDateIso, baptismStatus, maritalStatus, spouseName, sibMembershipNumber, passportPhotoBase64, _ ->
                                viewModel.saveOwnChurchMember(
                                    fullName = fullName,
                                    myKadNumber = myKadNumber,
                                    phoneNumber = phoneNumber,
                                    gender = gender,
                                    birthDateIso = birthDateIso,
                                    baptismStatus = baptismStatus,
                                    maritalStatus = maritalStatus,
                                    spouseName = spouseName,
                                    sibMembershipNumber = sibMembershipNumber,
                                    passportPhotoBase64 = passportPhotoBase64,
                                    onComplete = {
                                        showSelfMemberEditor = false
                                        MemberOnboardingPrefs.clearForMemberCompleted(context, currentUser.uid)
                                    }
                                )
                            }
                        )
                    }

                    if (showOwnFullMemberDetails && currentUser != null) {
                        OwnMemberFullDetailsOverlay(
                            ownMemberDetail = ownMemberDetail,
                            userProfile = userProfile,
                            currentUserDisplayName = currentUser.displayName,
                            currentUserEmail = currentUser.email,
                            onDismiss = { showOwnFullMemberDetails = false },
                            onFillOrEditDetails = {
                                showOwnFullMemberDetails = false
                                showSelfMemberEditor = true
                            }
                        )
                    }

                    if (showGeminiAssistant) {
                        GeminiAssistantOverlay(
                            messages = geminiMessages,
                            streamState = geminiStreamState,
                            news = (newsState as? UiState.Success)?.data.orEmpty(),
                            schedules = (schedulesState as? UiState.Success)?.data.orEmpty(),
                            infoEntries = (infoEntriesState as? UiState.Success)?.data.orEmpty(),
                            onSendMessage = { prompt, attachedBitmap ->
                                geminiViewModel.sendMessage(
                                    prompt = prompt,
                                    attachedImage = attachedBitmap,
                                    news = (newsState as? UiState.Success)?.data.orEmpty(),
                                    schedules = (schedulesState as? UiState.Success)?.data.orEmpty(),
                                    infoEntries = (infoEntriesState as? UiState.Success)?.data.orEmpty()
                                )
                            },
                            onRetryLast = geminiViewModel::retryLastMessage,
                            onClearChat = geminiViewModel::clearConversation,
                            onShowMessage = viewModel::showSnackbar,
                            onDismiss = { showGeminiAssistant = false }
                        )
                    }
                }
            }
        }
    }

    // --- ADMIN EDITOR DIALOGS ---
    if (showPhotoEditor && currentUser != null) {
        AdminPhotoEditorDialog(
            initial = editingPhoto,
            categories = galleryCategories,
            defaultPhotographer = userProfile?.displayName ?: currentUser.displayName ?: tr("Pasukan Multimedia SIB Toburon", "SIB Toburon Media Team"),
            isBusy = isBusy,
            onDismiss = { showPhotoEditor = false },
            onSave = { title, caption, catCode, date, preset, url, b64, extraB64, photographer, published, notifyOnUpdate ->
                viewModel.saveGalleryPhoto(
                    existingId = editingPhoto?.id,
                    title = title,
                    caption = caption,
                    categoryCode = catCode,
                    eventDate = date,
                    coverPreset = preset,
                    imageUrl = url,
                    imageBase64 = b64,
                    extraImagesBase64 = extraB64,
                    photographerName = photographer,
                    published = published,
                    notifyOnUpdate = notifyOnUpdate,
                    onComplete = { showPhotoEditor = false }
                )
            }
        )
    }

    if (showInfoSectionEditor && currentUser != null) {
        val resolvedType = editingInfoSection?.resolvedSectionType() ?: infoSectionTypeToCreate
        AdminInfoSectionEditorDialog(
            initial = editingInfoSection,
            isChecklist = resolvedType == InfoSection.TYPE_CHECKLIST,
            isBusy = isBusy,
            onDismiss = { showInfoSectionEditor = false },
            onSave = { titleMs, titleEn, descMs, descEn ->
                viewModel.saveInfoSection(
                    existingCode = editingInfoSection?.resolvedCode(),
                    titleMs = titleMs,
                    titleEn = titleEn,
                    descriptionMs = descMs,
                    descriptionEn = descEn,
                    sectionType = resolvedType,
                    onComplete = { showInfoSectionEditor = false }
                )
            }
        )
    }

    if (showInfoEntryEditor && currentUser != null) {
        val targetSection = infoSections.firstOrNull {
            it.resolvedCode().equals(infoEntryTargetSectionId, ignoreCase = true)
        }
        val targetTitle = targetSection?.localizedTitle(appLang)
            ?: tr("Maklumat Info", "Info")
        val isLyricsSection = infoEntryTargetSectionId.equals(InfoSection.CODE_LYRICS, ignoreCase = true) ||
            targetTitle.contains("lirik", ignoreCase = true) ||
            targetTitle.contains("lyric", ignoreCase = true)
        AdminInfoEntryEditorDialog(
            initial = editingInfoEntry,
            sectionTitle = targetTitle,
            isLyricsSection = isLyricsSection,
            isBusy = isBusy,
            onDismiss = { showInfoEntryEditor = false },
            onSave = { title, subtitle, content, pinned ->
                viewModel.saveInfoEntry(
                    existingId = editingInfoEntry?.id,
                    sectionId = editingInfoEntry?.sectionId ?: infoEntryTargetSectionId,
                    title = title,
                    subtitle = subtitle,
                    content = content,
                    pinned = pinned,
                    onComplete = { showInfoEntryEditor = false }
                )
            }
        )
    }

    if (showInfoEntriesImporter && currentUser != null) {
        val targetSection = infoSections.firstOrNull {
            it.resolvedCode().equals(infoImportTargetSectionId, ignoreCase = true)
        }
        val targetTitle = targetSection?.localizedTitle(appLang)
            ?: tr("Maklumat Info", "Info")
        val isLyricsSection = infoImportTargetSectionId.equals(InfoSection.CODE_LYRICS, ignoreCase = true) ||
            targetTitle.contains("lirik", ignoreCase = true) ||
            targetTitle.contains("lyric", ignoreCase = true)
        val existingEntries = (infoEntriesState as? UiState.Success)?.data.orEmpty()
            .filter { it.sectionId.equals(infoImportTargetSectionId, ignoreCase = true) }
        val nextSortOrder = (existingEntries.maxOfOrNull { it.sortOrder ?: -1 } ?: (existingEntries.size - 1)) + 1
        AdminLyricsFileImportDialog(
            sectionTitle = targetTitle,
            isLyricsSection = isLyricsSection,
            isBusy = isBusy,
            onDismiss = { showInfoEntriesImporter = false },
            onImport = { drafts ->
                viewModel.importInfoEntries(
                    sectionId = infoImportTargetSectionId,
                    entries = drafts,
                    startingSortOrder = nextSortOrder,
                    isLyricsSection = isLyricsSection,
                    onComplete = { showInfoEntriesImporter = false }
                )
            }
        )
    }

    if (showChecklistItemEditor && currentUser != null) {
        val targetSectionId = editingChecklistItem?.sectionId ?: checklistTargetSectionId
        val targetSection = infoSections.firstOrNull {
            it.resolvedCode().equals(targetSectionId, ignoreCase = true)
        }
        val targetTitle = targetSection?.localizedTitle(appLang)
            ?: tr("Checklist Info", "Info Checklist")
        val existingItems = (infoChecklistItemsState as? UiState.Success)?.data.orEmpty()
            .filter { it.sectionId.equals(targetSectionId, ignoreCase = true) }
        val resolvedSortOrder = editingChecklistItem?.sortOrder
            ?: ((existingItems.maxOfOrNull { it.sortOrder } ?: -1) + 1)
        AdminChecklistItemEditorDialog(
            initial = editingChecklistItem,
            sectionTitle = targetTitle,
            isBusy = isBusy,
            onDismiss = { showChecklistItemEditor = false },
            onSave = { title, note, checked ->
                viewModel.saveChecklistItem(
                    existingId = editingChecklistItem?.id,
                    sectionId = targetSectionId,
                    title = title,
                    note = note,
                    checked = checked,
                    sortOrder = resolvedSortOrder,
                    onComplete = { showChecklistItemEditor = false }
                )
            }
        )
    }

    if (showMemberExportDialog && isAdmin && currentUser != null) {
        val currentMembersCount = (membersState as? UiState.Success)?.data?.size ?: 0
        AdminMemberExportDialog(
            membersCount = currentMembersCount,
            isBusy = isBusy || isExportingFile,
            onDismiss = { showMemberExportDialog = false },
            onSelectFormat = { format, selectedFields ->
                pendingExportFields = selectedFields
                viewModel.prepareMembersForExport { details ->
                    showMemberExportDialog = false
                    pendingExportMembers = details
                    val fileName = MemberExportUtils.suggestedFileName(format)
                    when (format) {
                        MemberExportFormat.EXCEL -> excelExportLauncher.launch(fileName)
                        MemberExportFormat.PDF -> pdfExportLauncher.launch(fileName)
                    }
                }
            }
        )
    }

    if (showAddAdminDialog && isAdmin && currentUser != null) {
        AdminMemberAddDialog(
            isBusy = isBusy,
            onDismiss = { showAddAdminDialog = false },
            onAdd = { targetUid, name, role ->
                viewModel.addAdminMember(targetUid, name, role) {
                    showAddAdminDialog = false
                }
            }
        )
    }

    if (showMemberQrScanner && isAdmin && currentUser != null) {
        MemberQrScannerDialog(
            onDismiss = { showMemberQrScanner = false },
            onValidMemberQrScanned = { rawQr ->
                showMemberQrScanner = false
                viewModel.loadMemberDetailFromQr(rawQr)
            }
        )
    }

    if (showVersionManagerDialog && isAdmin && currentUser != null) {
        AdminAppVersionDialog(
            currentConfig = appVersionConfig,
            isBusy = isBusy,
            onDismiss = { showVersionManagerDialog = false },
            onSave = { code, name, notes, url, force ->
                viewModel.saveAppVersionConfig(
                    latestVersionCode = code,
                    latestVersionName = name,
                    releaseNotes = notes,
                    updateUrl = url,
                    forceUpdate = force,
                    onComplete = { showVersionManagerDialog = false }
                )
            }
        )
    }

    val versionNotice = appVersionConfig
    val shouldShowUpdatePrompt = !isSplashVisible &&
        versionNotice != null &&
        versionNotice.isUpdateAvailable(BuildConfig.VERSION_CODE) &&
        (versionNotice.forceUpdate || forceShowUpdateDialog || dismissedUpdateVersionCode < versionNotice.latestVersionCode)

    val signedInUser = currentUser
    val shouldShowPushOptInNow = !isSplashVisible && shouldPromptPushOptIn && !dismissedPushOptInThisSession
    val shouldShowMemberOnboardingPrompt = !isSplashVisible &&
        signedInUser != null &&
        !shouldShowUpdatePrompt &&
        !shouldShowPushOptInNow &&
        !showSelfMemberEditor &&
        !showMemberEditor &&
        ownMemberStatus.isLoaded &&
        ownMemberStatus.detail == null &&
        !ownMemberStatus.isInMembersList &&
        !neverAskMemberPrompt &&
        (!dismissedMemberPromptThisColdLaunch || memberCooldownElapsed)

    if (shouldShowUpdatePrompt) {
        AppUpdateAvailableDialog(
            config = versionNotice,
            onDismiss = {
                forceShowUpdateDialog = false
                dismissedUpdateVersionCode = versionNotice.latestVersionCode
            },
            onOpenUrlError = viewModel::showSnackbar
        )
    } else if (shouldShowPushOptInNow) {
        PushNotificationOptInDialog(
            isAdmin = isAdmin,
            onEnabled = { newsEnabled, schedulesEnabled, _, _ ->
                shouldPromptPushOptIn = false
                dismissedPushOptInThisSession = true
                scope.launch {
                    BulletinNotificationManager.fetchAndSyncFcmToken(context) { token, _, _ ->
                        viewModel.syncFcmToken(token, newsEnabled, schedulesEnabled)
                    }
                    snackbarHostState.showSnackbar(
                        AppLanguageManager.tr(
                            "Notifikasi masa nyata SIB Toburon berjaya diaktifkan!",
                            "Real-time SIB Toburon push notifications enabled!"
                        )
                    )
                }
            },
            onOptOut = {
                shouldPromptPushOptIn = false
                dismissedPushOptInThisSession = true
                scope.launch {
                    BulletinNotificationManager.fetchAndSyncFcmToken(context) { token, _, _ ->
                        viewModel.syncFcmToken(token, false, false)
                    }
                    snackbarHostState.showSnackbar(
                        AppLanguageManager.tr(
                            "Notifikasi dimatikan. Anda boleh mengaktifkannya di tab Akaun.",
                            "Notifications opted out. You can enable them anytime in the Account tab."
                        )
                    )
                }
            },
            onDismissForNow = {
                dismissedPushOptInThisSession = true
            }
        )
    } else if (shouldShowMemberOnboardingPrompt && signedInUser != null) {
        SibMemberOnboardingPromptDialog(
            memberDisplayName = userProfile?.displayName?.takeIf { it.isNotBlank() } ?: signedInUser.displayName,
            isBusy = isBusy,
            onMemberFillNow = {
                dismissedMemberPromptThisColdLaunch = true
                memberCooldownElapsed = false
                MemberOnboardingPrefs.recordDismissedForLater(context, signedInUser.uid)
                showSelfMemberEditor = true
            },
            onDismissForLater = {
                dismissedMemberPromptThisColdLaunch = true
                memberCooldownElapsed = false
                MemberOnboardingPrefs.recordDismissedForLater(context, signedInUser.uid)
            },
            onNotMemberDontAskAgain = {
                neverAskMemberPrompt = true
                dismissedMemberPromptThisColdLaunch = true
                memberCooldownElapsed = false
                MemberOnboardingPrefs.markNeverAsk(context, signedInUser.uid)
            }
        )
    }
}
