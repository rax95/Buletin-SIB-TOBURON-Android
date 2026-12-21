package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.ui.components.PinchToZoomTextContainer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import com.example.ui.components.ChurchAdminViewDropdownPill
import com.example.ui.components.QuickHeaderImageThemeDialog
import com.example.ui.components.QuickHeaderTextThemeDialog
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.example.data.ChurchSchedule
import com.example.data.CoverPreset
import com.example.data.DynamicCategoryItem
import com.example.data.MainThemeConfig
import com.example.data.NewsArticle
import com.example.data.NewsCategory
import com.example.data.NewsComment
import com.example.data.PedomanDevotional
import com.example.data.PedomanFetchResult
import com.example.data.PedomanHarianCache
import com.example.data.PedomanHarianRepository
import com.example.data.PedomanKuchingClock
import com.example.data.UiState
import com.example.data.resolveNewsCategoryLabel
import com.example.data.resolveScheduleCategoryLabel
import com.example.ui.components.AdminCategoryManagerDialog
import com.example.ui.components.BulletinCoverImage
import com.example.ui.components.CategoryChooserActionPill
import com.example.ui.components.CategoryFilterRow
import com.example.ui.components.CommentReplyTarget
import com.example.ui.components.EditorialSearchBar
import com.example.ui.components.EmptyBulletinState
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LinkifiedText
import com.example.ui.components.NewsBodyBlock
import com.example.ui.components.NewsCardFormatMetadataStrip
import com.example.ui.components.NewsCommentComposerBar
import com.example.ui.components.NewsCommentsSection
import com.example.ui.components.NewsDetailFormattedContent
import com.example.ui.components.NewsPostFormatBadge
import com.example.ui.components.NewsPostFormatType
import com.example.ui.components.UserReorderCategoriesDialog
import com.example.ui.components.ZoomableNewsImageDialog
import com.example.ui.components.accentColor
import com.example.ui.components.buildNewsFullContentExcerpt
import com.example.ui.components.buildNewsShareText
import com.example.ui.components.containerColor
import com.example.ui.components.extractReadableNewsContent
import com.example.ui.components.formatIndonesianTimestamp
import com.example.ui.components.formatScheduleTimeDisplay
import com.example.ui.components.parseNewsPostFormat
import com.example.ui.components.resolveNewsSummaryPreview
import com.example.ui.i18n.AppLanguageManager
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalIsChristmasTheme
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.expressivePressScale
import com.example.viewmodel.ArticleAiMode
import com.example.viewmodel.ArticleAiUiState
import com.example.viewmodel.PedomanAiUiState
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private const val PEDOMAN_ARTICLE_ID_PREFIX = "pedoman_"

private fun PedomanDevotional.toRenunganFeedArticle(categoryCode: String): NewsArticle {
    val epochMillis = PedomanKuchingClock.dateKeyToEpochMillis6Am(dateKey)
    val ts = Timestamp(Date(epochMillis))
    val summaryText = buildString {
        if (bibleReading.isNotBlank()) {
            append(bibleReading)
            if (bodyParagraphs.isNotEmpty()) append(" • ")
        }
        append(bodyParagraphs.firstOrNull().orEmpty())
    }
    val searchableContent = buildString {
        if (bibleReading.isNotBlank()) appendLine(bibleReading)
        if (bibleVerseQuote.isNotBlank()) appendLine(bibleVerseQuote)
        bodyParagraphs.forEach { appendLine(it) }
        if (prayerOrInsight.isNotBlank()) appendLine(prayerOrInsight)
        if (ilhamParagraphs.isNotEmpty()) {
            appendLine(ilhamHeading)
            ilhamParagraphs.forEach { appendLine(it) }
        }
        if (author.isNotBlank()) appendLine(author)
    }
    return NewsArticle(
        id = "$PEDOMAN_ARTICLE_ID_PREFIX$dateKey",
        title = title,
        summary = summaryText.ifBlank { displayDate },
        content = searchableContent,
        category = categoryCode,
        coverPreset = CoverPreset.WORSHIP.code,
        imageUrl = imageUrl,
        authorName = author.ifBlank { "Pedoman Harian" },
        createdAt = ts,
        updatedAt = ts,
        published = true,
        pinned = false
    )
}

@Composable
fun NewsScreen(
    newsState: UiState<List<NewsArticle>>,
    featuredSchedules: List<ChurchSchedule>,
    newsCategories: List<DynamicCategoryItem>,
    scheduleCategories: List<DynamicCategoryItem>,
    mainThemeConfig: MainThemeConfig?,
    searchQuery: String,
    selectedCategory: String?,
    bookmarkedIds: Set<String>,
    commentsState: UiState<List<NewsComment>>,
    isPostingComment: Boolean,
    currentUserId: String?,
    isGuest: Boolean,
    isAdmin: Boolean,
    isBusy: Boolean = false,
    isExpandedScreen: Boolean,
    focusedNewsId: String?,
    onConsumeFocusedNews: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onSaveCategory: (existingCode: String?, labelMs: String, labelEn: String, onDone: () -> Unit) -> Unit = { _, _, _, onDone -> onDone() },
    onDeleteCategory: (code: String, onDone: () -> Unit) -> Unit = { _, onDone -> onDone() },
    onReorderCategories: (orderedCodes: List<String>) -> Unit = {},
    onToggleBookmark: (NewsArticle) -> Unit,
    onObserveComments: (String?) -> Unit,
    onPostComment: (newsId: String, text: String, parentCommentId: String?, replyToAuthorName: String?, onComplete: () -> Unit) -> Unit,
    onDeleteComment: (newsId: String, commentId: String, onDone: () -> Unit) -> Unit,
    onDetailVisibilityChange: (Boolean) -> Unit,
    onOpenFeaturedSchedule: (ChurchSchedule) -> Unit,
    onRemoveFeaturedSchedule: (ChurchSchedule, onDone: () -> Unit) -> Unit,
    onTogglePinNews: (NewsArticle) -> Unit,
    onEditNews: (NewsArticle) -> Unit,
    onDeleteNews: (NewsArticle, onDone: () -> Unit) -> Unit,
    onAddNews: () -> Unit,
    articleAiState: ArticleAiUiState = ArticleAiUiState(),
    pedomanAiState: PedomanAiUiState = PedomanAiUiState(),
    onOpenGeminiAssistant: () -> Unit = {},
    onRunArticleAi: (NewsArticle, ArticleAiMode) -> Unit = { _, _ -> },
    onClearArticleAi: () -> Unit = {},
    onSummarizePedoman: (PedomanDevotional) -> Unit = {},
    onClearPedomanAi: () -> Unit = {},
    onOpenPedomanTab: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    isViewingAsNormalUser: Boolean = false,
    onSwitchToAdminView: () -> Unit = {},
    onSwitchToUserView: () -> Unit = {},
    onSaveMainTheme: (
        imageUrl: String?,
        imageBase64: String?,
        taglineMs: String?,
        taglineEn: String?,
        christmasMode: Boolean,
        onDone: () -> Unit
    ) -> Unit = { _, _, _, _, _, onDone -> onDone() },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    var selectedArticleId by remember { mutableStateOf<String?>(null) }
    var viewAllCategoryCode by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDeleteArticle by remember { mutableStateOf<NewsArticle?>(null) }
    var pendingDeleteComment by remember { mutableStateOf<Pair<String, com.example.data.NewsComment>?>(null) }
    var pendingRemoveFeaturedSchedule by remember { mutableStateOf<ChurchSchedule?>(null) }
    var fontScale by rememberSaveable {
        mutableFloatStateOf(NewsReaderPreferences.getFontScale(context))
    }
    var isBoldText by rememberSaveable {
        mutableStateOf(NewsReaderPreferences.isBoldTextEnabled(context))
    }
    LaunchedEffect(Unit) {
        fontScale = NewsReaderPreferences.getFontScale(context)
        isBoldText = NewsReaderPreferences.isBoldTextEnabled(context)
    }
    val updateFontScale: (Float) -> Unit = { nextScale ->
        fontScale = nextScale.coerceIn(
            NewsReaderPreferences.MIN_FONT_SCALE,
            NewsReaderPreferences.MAX_FONT_SCALE
        )
    }
    val persistFontScale: (Float) -> Unit = { nextScale ->
        val clamped = nextScale.coerceIn(
            NewsReaderPreferences.MIN_FONT_SCALE,
            NewsReaderPreferences.MAX_FONT_SCALE
        )
        fontScale = clamped
        NewsReaderPreferences.setFontScale(context, clamped)
    }

    var pedomanCycleKey by remember { mutableStateOf(PedomanKuchingClock.current6AmCycleKey()) }
    var pedomanDevotionals by remember {
        mutableStateOf<List<PedomanDevotional>>(emptyList())
    }

    LaunchedEffect(Unit) {
        val cached = withContext(Dispatchers.IO) {
            PedomanHarianCache.getAllCachedDevotionals(context, limit = 7)
        }
        if (cached.isNotEmpty() && pedomanDevotionals.isEmpty()) {
            pedomanDevotionals = cached
        }
        while (true) {
            val delayMs = PedomanKuchingClock.millisUntilNext6AmKuching()
            delay(delayMs.coerceAtMost(30 * 60 * 1000L))
            val latestCycle = PedomanKuchingClock.current6AmCycleKey()
            if (latestCycle != pedomanCycleKey) {
                pedomanCycleKey = latestCycle
            }
        }
    }

    LaunchedEffect(lang, pedomanCycleKey) {
        val freshList = PedomanHarianRepository.fetchRecentDevotionals(
            context = context,
            lang = lang,
            maxItems = 7
        )
        if (freshList.isNotEmpty()) {
            pedomanDevotionals = freshList
        }
    }

    val renunganCategoryCode = remember(newsCategories) {
        newsCategories.firstOrNull {
            it.resolvedCode().equals(NewsCategory.RENUNGAN.code, ignoreCase = true) ||
                it.labelMs.equals("Renungan", ignoreCase = true) ||
                it.labelEn.equals("Devotional", ignoreCase = true)
        }?.resolvedCode() ?: NewsCategory.RENUNGAN.code
    }

    val pedomanArticles = remember(pedomanDevotionals, renunganCategoryCode) {
        pedomanDevotionals.map { it.toRenunganFeedArticle(renunganCategoryCode) }
    }
    val pedomanByArticleId = remember(pedomanDevotionals) {
        pedomanDevotionals.associateBy { "$PEDOMAN_ARTICLE_ID_PREFIX${it.dateKey}" }
    }

    val firestoreArticles = (newsState as? UiState.Success)?.data ?: emptyList()
    val allArticles = remember(firestoreArticles, pedomanArticles) {
        firestoreArticles + pedomanArticles
    }

    LaunchedEffect(focusedNewsId, allArticles) {
        if (focusedNewsId != null && allArticles.any { it.id == focusedNewsId }) {
            selectedArticleId = focusedNewsId
            onConsumeFocusedNews()
        }
    }

    val filteredArticles = remember(allArticles, searchQuery, selectedCategory) {
        allArticles
            .filter { article ->
                val matchesCat = selectedCategory == null ||
                    article.category.equals(selectedCategory, ignoreCase = true)
                val q = searchQuery.trim()
                val matchesQuery = q.isEmpty() ||
                    article.title.contains(q, ignoreCase = true) ||
                    article.summary.contains(q, ignoreCase = true) ||
                    extractReadableNewsContent(article).contains(q, ignoreCase = true)
                matchesCat && matchesQuery
            }
            .sortedWith(
                compareByDescending<NewsArticle> { it.pinned }
                    .thenByDescending { it.createdAt ?: it.updatedAt ?: Timestamp(0, 0) }
                    .thenByDescending { it.updatedAt ?: Timestamp(0, 0) }
            )
    }

    val activeArticle = remember(allArticles, selectedArticleId, isExpandedScreen, filteredArticles) {
        allArticles.firstOrNull { it.id == selectedArticleId }
            ?: if (isExpandedScreen) filteredArticles.firstOrNull() else null
    }
    val activePedoman = activeArticle?.let { pedomanByArticleId[it.id] }

    val compactDetailArticle = if (!isExpandedScreen && selectedArticleId != null) activeArticle else null
    val compactPedoman = compactDetailArticle?.let { pedomanByArticleId[it.id] }
    val isCompactDetailVisible = compactDetailArticle != null

    LaunchedEffect(activeArticle?.id) {
        val observedId = activeArticle?.id?.takeUnless { it.startsWith(PEDOMAN_ARTICLE_ID_PREFIX) }
        onObserveComments(observedId)
    }
    LaunchedEffect(isCompactDetailVisible) {
        onDetailVisibilityChange(isCompactDetailVisible)
    }
    DisposableEffect(Unit) {
        onDispose {
            onObserveComments(null)
            onDetailVisibilityChange(false)
        }
    }

    PinchToZoomTextContainer(
        fontScale = fontScale,
        minScale = NewsReaderPreferences.MIN_FONT_SCALE,
        maxScale = NewsReaderPreferences.MAX_FONT_SCALE,
        defaultScale = NewsReaderPreferences.DEFAULT_FONT_SCALE,
        onScaleChange = updateFontScale,
        onScaleCommit = persistFontScale,
        indicatorTopPadding = if (isCompactDetailVisible) 64.dp else 16.dp,
        indicatorTag = "news_pinch_zoom_indicator",
        modifier = modifier.fillMaxSize()
    ) {
    // BackHandler on compact/medium detail view
    if (compactDetailArticle != null) {
        BackHandler { selectedArticleId = null }
        if (compactPedoman != null) {
            NewsPedomanDetailPane(
                initialDevotional = compactPedoman,
                isBookmarked = bookmarkedIds.contains(compactDetailArticle.id),
                showBackButton = true,
                fontScale = fontScale,
                isBoldText = isBoldText,
                pedomanAiState = pedomanAiState,
                onFontScaleChange = persistFontScale,
                onToggleBoldText = {
                    val nextBold = !isBoldText
                    isBoldText = nextBold
                    NewsReaderPreferences.setBoldTextEnabled(context, nextBold)
                },
                onBack = { selectedArticleId = null },
                onToggleBookmark = { onToggleBookmark(compactDetailArticle) },
                onSummarizePedoman = onSummarizePedoman,
                onClearPedomanAi = onClearPedomanAi,
                onOpenPedomanTab = onOpenPedomanTab,
                onUpdatedDevotional = { updated ->
                    pedomanDevotionals = pedomanDevotionals.map {
                        if (it.dateKey == updated.dateKey) updated else it
                    }
                },
                onShowMessage = onShowMessage,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            NewsDetailPane(
                article = compactDetailArticle,
                newsCategories = newsCategories,
                isBookmarked = bookmarkedIds.contains(compactDetailArticle.id),
                commentsState = commentsState,
                isPostingComment = isPostingComment,
                currentUserId = currentUserId,
                isGuest = isGuest,
                isAdmin = isAdmin,
                showBackButton = true,
                fontScale = fontScale,
                isBoldText = isBoldText,
                onFontScaleChange = persistFontScale,
                onToggleBoldText = {
                    val nextBold = !isBoldText
                    isBoldText = nextBold
                    NewsReaderPreferences.setBoldTextEnabled(context, nextBold)
                },
                onBack = { selectedArticleId = null },
                onToggleBookmark = { onToggleBookmark(compactDetailArticle) },
                onTogglePin = { onTogglePinNews(compactDetailArticle) },
                onPostComment = { text, parentId, replyToName, onDone ->
                    onPostComment(compactDetailArticle.id, text, parentId, replyToName, onDone)
                },
                onDeleteComment = { comment ->
                    pendingDeleteComment = compactDetailArticle.id to comment
                },
                onEdit = { onEditNews(compactDetailArticle) },
                onDelete = {
                    pendingDeleteArticle = compactDetailArticle
                },
                articleAiState = articleAiState,
                onRunArticleAi = { mode -> onRunArticleAi(compactDetailArticle, mode) },
                onClearArticleAi = onClearArticleAi,
                onShowMessage = onShowMessage,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else if (isExpandedScreen) {
        // Canonical List-Detail split pane for Tablets / Foldables
        Row(modifier = Modifier.fillMaxSize()) {
            NewsListPane(
                newsState = newsState,
                featuredSchedules = featuredSchedules,
                newsCategories = newsCategories,
                scheduleCategories = scheduleCategories,
                mainThemeConfig = mainThemeConfig,
                filteredArticles = filteredArticles,
                allArticles = allArticles,
                searchQuery = searchQuery,
                selectedCategory = selectedCategory,
                viewAllCategoryCode = viewAllCategoryCode,
                selectedArticleId = activeArticle?.id,
                bookmarkedIds = bookmarkedIds,
                fontScale = fontScale,
                isBoldText = isBoldText,
                currentUserId = currentUserId,
                isAdmin = isAdmin,
                isBusy = isBusy,
                onSearchQueryChange = onSearchQueryChange,
                onSelectCategory = onSelectCategory,
                onSaveCategory = onSaveCategory,
                onDeleteCategory = onDeleteCategory,
                onReorderCategories = onReorderCategories,
                onOpenCategoryViewAll = { code -> viewAllCategoryCode = code },
                onCloseCategoryViewAll = { viewAllCategoryCode = null },
                onArticleClick = { selectedArticleId = it.id },
                onToggleBookmark = onToggleBookmark,
                onTogglePinNews = onTogglePinNews,
                onOpenFeaturedSchedule = onOpenFeaturedSchedule,
                onRemoveFeaturedSchedule = { schedule -> pendingRemoveFeaturedSchedule = schedule },
                onAddNews = onAddNews,
                onOpenGeminiAssistant = onOpenGeminiAssistant,
                onShowMessage = onShowMessage,
                isViewingAsNormalUser = isViewingAsNormalUser,
                onSwitchToAdminView = onSwitchToAdminView,
                onSwitchToUserView = onSwitchToUserView,
                onSaveMainTheme = onSaveMainTheme,
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxHeight()
            )
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Box(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight()
            ) {
                if (activeArticle != null && activePedoman != null) {
                    NewsPedomanDetailPane(
                        initialDevotional = activePedoman,
                        isBookmarked = bookmarkedIds.contains(activeArticle.id),
                        showBackButton = false,
                        fontScale = fontScale,
                        isBoldText = isBoldText,
                        pedomanAiState = pedomanAiState,
                        onFontScaleChange = { nextScale ->
                            val clamped = nextScale.coerceIn(
                                NewsReaderPreferences.MIN_FONT_SCALE,
                                NewsReaderPreferences.MAX_FONT_SCALE
                            )
                            fontScale = clamped
                            NewsReaderPreferences.setFontScale(context, clamped)
                        },
                        onToggleBoldText = {
                            val nextBold = !isBoldText
                            isBoldText = nextBold
                            NewsReaderPreferences.setBoldTextEnabled(context, nextBold)
                        },
                        onBack = {},
                        onToggleBookmark = { onToggleBookmark(activeArticle) },
                        onSummarizePedoman = onSummarizePedoman,
                        onClearPedomanAi = onClearPedomanAi,
                        onOpenPedomanTab = onOpenPedomanTab,
                        onUpdatedDevotional = { updated ->
                            pedomanDevotionals = pedomanDevotionals.map {
                                if (it.dateKey == updated.dateKey) updated else it
                            }
                        },
                        onShowMessage = onShowMessage,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (activeArticle != null) {
                    NewsDetailPane(
                        article = activeArticle,
                        newsCategories = newsCategories,
                        isBookmarked = bookmarkedIds.contains(activeArticle.id),
                        commentsState = commentsState,
                        isPostingComment = isPostingComment,
                        currentUserId = currentUserId,
                        isGuest = isGuest,
                        isAdmin = isAdmin,
                        showBackButton = false,
                        fontScale = fontScale,
                        isBoldText = isBoldText,
                        onFontScaleChange = { nextScale ->
                            val clamped = nextScale.coerceIn(
                                NewsReaderPreferences.MIN_FONT_SCALE,
                                NewsReaderPreferences.MAX_FONT_SCALE
                            )
                            fontScale = clamped
                            NewsReaderPreferences.setFontScale(context, clamped)
                        },
                        onToggleBoldText = {
                            val nextBold = !isBoldText
                            isBoldText = nextBold
                            NewsReaderPreferences.setBoldTextEnabled(context, nextBold)
                        },
                        onBack = {},
                        onToggleBookmark = { onToggleBookmark(activeArticle) },
                        onTogglePin = { onTogglePinNews(activeArticle) },
                        onPostComment = { text, parentId, replyToName, onDone ->
                            onPostComment(activeArticle.id, text, parentId, replyToName, onDone)
                        },
                        onDeleteComment = { comment ->
                            pendingDeleteComment = activeArticle.id to comment
                        },
                        onEdit = { onEditNews(activeArticle) },
                        onDelete = {
                            pendingDeleteArticle = activeArticle
                        },
                        articleAiState = articleAiState,
                        onRunArticleAi = { mode -> onRunArticleAi(activeArticle, mode) },
                        onClearArticleAi = onClearArticleAi,
                        onShowMessage = onShowMessage,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    EmptyBulletinState(
                        icon = Icons.Filled.Newspaper,
                        title = tr("Pilih Berita untuk Membaca", "Select News to Read"),
                        description = tr(
                            "Ketik salah satu warta di panel kiri untuk membaca berita lengkap SIB Toburon.",
                            "Tap any bulletin article on the left panel to read the full SIB Toburon news."
                        ),
                        isAdmin = false
                    )
                }
            }
        }
    } else {
        NewsListPane(
            newsState = newsState,
            featuredSchedules = featuredSchedules,
            newsCategories = newsCategories,
            scheduleCategories = scheduleCategories,
            mainThemeConfig = mainThemeConfig,
            filteredArticles = filteredArticles,
            allArticles = allArticles,
            searchQuery = searchQuery,
            selectedCategory = selectedCategory,
            viewAllCategoryCode = viewAllCategoryCode,
            selectedArticleId = null,
            bookmarkedIds = bookmarkedIds,
            fontScale = fontScale,
            isBoldText = isBoldText,
            currentUserId = currentUserId,
            isAdmin = isAdmin,
            isBusy = isBusy,
            onSearchQueryChange = onSearchQueryChange,
            onSelectCategory = onSelectCategory,
            onSaveCategory = onSaveCategory,
            onDeleteCategory = onDeleteCategory,
            onReorderCategories = onReorderCategories,
            onOpenCategoryViewAll = { code -> viewAllCategoryCode = code },
            onCloseCategoryViewAll = { viewAllCategoryCode = null },
            onArticleClick = { selectedArticleId = it.id },
            onToggleBookmark = onToggleBookmark,
            onTogglePinNews = onTogglePinNews,
            onOpenFeaturedSchedule = onOpenFeaturedSchedule,
            onRemoveFeaturedSchedule = { schedule -> pendingRemoveFeaturedSchedule = schedule },
            onAddNews = onAddNews,
            onOpenGeminiAssistant = onOpenGeminiAssistant,
            onShowMessage = onShowMessage,
            isViewingAsNormalUser = isViewingAsNormalUser,
            onSwitchToAdminView = onSwitchToAdminView,
            onSwitchToUserView = onSwitchToUserView,
            onSaveMainTheme = onSaveMainTheme,
            modifier = Modifier.fillMaxSize()
        )
    }
    }

    pendingDeleteArticle?.let { articleToDelete ->
        AlertDialog(
            onDismissRequest = { if (!isBusy) pendingDeleteArticle = null },
            title = { Text(tr("Padam Berita?", "Delete News?")) },
            text = {
                Text(
                    tr(
                        "Adakah anda pasti mahu memadam berita \"${articleToDelete.title}\" beserta semua komennya? Tindakan ini tidak boleh dibatalkan.",
                        "Are you sure you want to delete \"${articleToDelete.title}\" and all its comments? This action cannot be undone."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteNews(articleToDelete) {
                            pendingDeleteArticle = null
                            if (selectedArticleId == articleToDelete.id) {
                                selectedArticleId = null
                            }
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_news_button")
                ) {
                    Text(tr("Padam", "Delete"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteArticle = null },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("cancel_delete_news_button")
                ) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }

    pendingDeleteComment?.let { (newsId, commentToDelete) ->
        AlertDialog(
            onDismissRequest = { if (!isBusy) pendingDeleteComment = null },
            title = { Text(tr("Padam Komen?", "Delete Comment?")) },
            text = {
                Text(
                    tr(
                        "Anda pasti mahu memadam komen oleh ${commentToDelete.authorName.ifBlank { "Jemaat" }} ini?",
                        "Are you sure you want to delete this comment by ${commentToDelete.authorName.ifBlank { "Member" }}?"
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteComment(newsId, commentToDelete.id) {
                            pendingDeleteComment = null
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_news_comment_button")
                ) {
                    Text(tr("Padam", "Delete"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteComment = null },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("cancel_delete_news_comment_button")
                ) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }

    pendingRemoveFeaturedSchedule?.let { scheduleToRemove ->
        AlertDialog(
            onDismissRequest = { if (!isBusy) pendingRemoveFeaturedSchedule = null },
            title = { Text(tr("Keluarkan daripada Utama?", "Remove from Main?")) },
            text = {
                Text(
                    tr(
                        "Keluarkan \"${scheduleToRemove.title}\" daripada sorotan Utama? Jadual asal di tab Jadual tidak akan dipadam.",
                        "Remove \"${scheduleToRemove.title}\" from Main highlights? The schedule in the Schedules tab will not be deleted."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveFeaturedSchedule(scheduleToRemove) {
                            pendingRemoveFeaturedSchedule = null
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_remove_featured_schedule_button")
                ) {
                    Text(tr("Keluarkan", "Remove"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingRemoveFeaturedSchedule = null },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("cancel_remove_featured_schedule_button")
                ) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }
}

private data class NewsCategoryGroup(
    val code: String,
    val label: String,
    val articles: List<NewsArticle>
)

@Composable
private fun NewsListPane(
    newsState: UiState<List<NewsArticle>>,
    featuredSchedules: List<ChurchSchedule>,
    newsCategories: List<DynamicCategoryItem>,
    scheduleCategories: List<DynamicCategoryItem>,
    mainThemeConfig: MainThemeConfig?,
    filteredArticles: List<NewsArticle>,
    allArticles: List<NewsArticle>,
    searchQuery: String,
    selectedCategory: String?,
    viewAllCategoryCode: String?,
    selectedArticleId: String?,
    bookmarkedIds: Set<String>,
    fontScale: Float,
    isBoldText: Boolean,
    currentUserId: String?,
    isAdmin: Boolean,
    isBusy: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onSaveCategory: (existingCode: String?, labelMs: String, labelEn: String, onDone: () -> Unit) -> Unit,
    onDeleteCategory: (code: String, onDone: () -> Unit) -> Unit,
    onReorderCategories: (orderedCodes: List<String>) -> Unit,
    onOpenCategoryViewAll: (String) -> Unit,
    onCloseCategoryViewAll: () -> Unit,
    onArticleClick: (NewsArticle) -> Unit,
    onToggleBookmark: (NewsArticle) -> Unit,
    onTogglePinNews: (NewsArticle) -> Unit,
    onOpenFeaturedSchedule: (ChurchSchedule) -> Unit,
    onRemoveFeaturedSchedule: (ChurchSchedule) -> Unit,
    onAddNews: () -> Unit,
    onOpenGeminiAssistant: () -> Unit,
    onShowMessage: (String) -> Unit,
    isViewingAsNormalUser: Boolean = false,
    onSwitchToAdminView: () -> Unit = {},
    onSwitchToUserView: () -> Unit = {},
    onSaveMainTheme: (
        imageUrl: String?,
        imageBase64: String?,
        taglineMs: String?,
        taglineEn: String?,
        christmasMode: Boolean,
        onDone: () -> Unit
    ) -> Unit = { _, _, _, _, _, onDone -> onDone() },
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = viewAllCategoryCode,
        transitionSpec = {
            (fadeIn(ExpressiveMotion.effectsDefault()) +
                slideInHorizontally(ExpressiveMotion.spatialFast()) {
                    if (targetState != null) it / 8 else -it / 8
                }) togetherWith fadeOut(tween(120))
        },
        label = "news_view_all_transition",
        modifier = modifier
    ) { activeGridCategory ->
    if (activeGridCategory != null) {
        BackHandler(onBack = onCloseCategoryViewAll)
        NewsCategoryGridPane(
            categoryCode = activeGridCategory,
            allArticles = allArticles,
            newsCategories = newsCategories,
            selectedArticleId = selectedArticleId,
            bookmarkedIds = bookmarkedIds,
            fontScale = fontScale,
            isBoldText = isBoldText,
            isAdmin = isAdmin,
            onBack = onCloseCategoryViewAll,
            onArticleClick = onArticleClick,
            onToggleBookmark = onToggleBookmark,
            onTogglePinNews = onTogglePinNews,
            modifier = Modifier.fillMaxSize()
        )
    } else {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val expandedHeroHeight = 210.dp
    val collapsedHeroHeight = 62.dp
    val maxCollapsePx = with(density) { (expandedHeroHeight - collapsedHeroHeight).toPx() }.coerceAtLeast(1f)
    var collapseOffsetPx by rememberSaveable { mutableFloatStateOf(0f) }
    val clampedCollapsePx = collapseOffsetPx.coerceIn(0f, maxCollapsePx)
    val collapseFraction = (clampedCollapsePx / maxCollapsePx).coerceIn(0f, 1f)

    val context = LocalContext.current
    var isSearchExpanded by rememberSaveable { mutableStateOf(searchQuery.isNotBlank()) }
    var showAdminCategoryDialog by remember { mutableStateOf(false) }
    var showUserReorderDialog by remember { mutableStateOf(false) }
    var customOrderCodes by remember(currentUserId) {
        mutableStateOf<List<String>>(emptyList())
    }
    LaunchedEffect(currentUserId) {
        val loaded = withContext(Dispatchers.IO) {
            MainCategoryOrderPreferences.getOrderedCodes(context, currentUserId)
        }
        customOrderCodes = loaded
    }

    val orderedNewsCategories = remember(newsCategories, customOrderCodes) {
        MainCategoryOrderPreferences.applyOrder(newsCategories, customOrderCodes)
    }

    val lang = LocalAppLanguage.current

    val groupedCategories = remember(filteredArticles, orderedNewsCategories, lang) {
        if (filteredArticles.isEmpty()) {
            emptyList()
        } else {
            val articlesByNormalizedCode = LinkedHashMap<String, MutableList<NewsArticle>>()
            filteredArticles.forEach { article ->
                val rawCode = article.category.trim().ifBlank { NewsCategory.WARTA.code }
                val matchedConfigured = orderedNewsCategories.firstOrNull {
                    it.resolvedCode().equals(rawCode, ignoreCase = true)
                }
                val canonicalCode = matchedConfigured?.resolvedCode() ?: rawCode
                val key = canonicalCode.uppercase(Locale.ROOT)
                articlesByNormalizedCode.getOrPut(key) { mutableListOf() }.add(article)
            }

            val orderedGroups = mutableListOf<NewsCategoryGroup>()
            val consumedKeys = mutableSetOf<String>()

            orderedNewsCategories.forEach { cat ->
                val code = cat.resolvedCode()
                val key = code.uppercase(Locale.ROOT)
                val groupArticles = articlesByNormalizedCode[key]
                if (!groupArticles.isNullOrEmpty() && consumedKeys.add(key)) {
                    orderedGroups.add(
                        NewsCategoryGroup(
                            code = code,
                            label = cat.localizedLabel(lang),
                            articles = groupArticles
                        )
                    )
                }
            }

            articlesByNormalizedCode.forEach { (key, groupArticles) ->
                if (key !in consumedKeys && groupArticles.isNotEmpty()) {
                    val rawCode = groupArticles.first().category.trim().ifBlank { NewsCategory.WARTA.code }
                    orderedGroups.add(
                        NewsCategoryGroup(
                            code = rawCode,
                            label = resolveNewsCategoryLabel(rawCode, orderedNewsCategories, lang),
                            articles = groupArticles
                        )
                    )
                }
            }

            orderedGroups
        }
    }

    val nestedScrollConnection = remember(maxCollapsePx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f && collapseOffsetPx < maxCollapsePx) {
                    val delta = -available.y
                    val newOffset = (collapseOffsetPx + delta).coerceIn(0f, maxCollapsePx)
                    val consumed = newOffset - collapseOffsetPx
                    collapseOffsetPx = newOffset
                    return Offset(0f, -consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f && collapseOffsetPx > 0f) {
                    val newOffset = (collapseOffsetPx - available.y).coerceIn(0f, maxCollapsePx)
                    val unconsumedHandled = collapseOffsetPx - newOffset
                    collapseOffsetPx = newOffset
                    return Offset(0f, unconsumedHandled)
                }
                return Offset.Zero
            }
        }
    }

    BoxWithConstraints(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        val availablePaneWidth = maxWidth.coerceAtMost(760.dp)
        val singleCardWidth = (availablePaneWidth - 32.dp).coerceAtLeast(240.dp)
        val multiCarouselCardWidth = (availablePaneWidth - 56.dp).coerceIn(256.dp, 320.dp)
        val featuredCarouselCardWidth = (availablePaneWidth - 48.dp).coerceIn(272.dp, 360.dp)

        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .nestedScroll(nestedScrollConnection)
        ) {
            SanctuaryHeroHeader(
                isAdmin = isAdmin,
                isBusy = isBusy,
                isViewingAsNormalUser = isViewingAsNormalUser,
                mainThemeConfig = mainThemeConfig,
                collapseFraction = collapseFraction,
                onOpenGeminiAssistant = onOpenGeminiAssistant,
                onSwitchToAdminView = onSwitchToAdminView,
                onSwitchToUserView = onSwitchToUserView,
                onSaveMainTheme = onSaveMainTheme,
                onExpandRequested = {
                    scope.launch {
                        val start = collapseOffsetPx
                        animate(initialValue = start, targetValue = 0f) { value, _ ->
                            collapseOffsetPx = value
                        }
                    }
                }
            )

            LazyColumn(
                contentPadding = PaddingValues(
                    top = 6.dp,
                    bottom = if (isAdmin) 112.dp else 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("news_feed_lazy_column")
            ) {
                // Featured Important Church Schedules displayed right above the Category + Search row
                if (featuredSchedules.isNotEmpty()) {
                    item(key = "featured_schedules_group") {
                        if (featuredSchedules.size == 1) {
                            val schedule = featuredSchedules.first()
                            FeaturedImportantScheduleCard(
                                schedule = schedule,
                                scheduleCategories = scheduleCategories,
                                isAdmin = isAdmin,
                                onClick = { onOpenFeaturedSchedule(schedule) },
                                onRemove = { onRemoveFeaturedSchedule(schedule) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        } else {
                            val featuredRowState = rememberLazyListState()
                            val featuredSnap = rememberSnapFlingBehavior(lazyListState = featuredRowState)
                            LazyRow(
                                state = featuredRowState,
                                flingBehavior = featuredSnap,
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(featuredSchedules, key = { "featured_schedule_${it.id}" }) { schedule ->
                                    FeaturedImportantScheduleCard(
                                        schedule = schedule,
                                        scheduleCategories = scheduleCategories,
                                        isAdmin = isAdmin,
                                        onClick = { onOpenFeaturedSchedule(schedule) },
                                        onRemove = { onRemoveFeaturedSchedule(schedule) },
                                        modifier = Modifier.width(featuredCarouselCardWidth)
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "category_chips") {
                    val selectedItem = remember(orderedNewsCategories, selectedCategory) {
                        selectedCategory?.let { code ->
                            orderedNewsCategories.firstOrNull { it.resolvedCode().equals(code, ignoreCase = true) }
                        }
                    }
                    val hasChooserAction = isAdmin || orderedNewsCategories.size > 1
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val searchActive = isSearchExpanded || searchQuery.isNotBlank()
                            IconButton(
                                onClick = { isSearchExpanded = !isSearchExpanded },
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .size(48.dp)
                                    .testTag("news_search_toggle_button")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (searchActive) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (searchActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.size(FilterChipDefaults.Height)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = tr("Cari warta", "Search news"),
                                            tint = if (searchActive) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            CategoryFilterRow(
                                items = orderedNewsCategories,
                                selected = selectedItem,
                                labelProvider = { it.localizedLabel(lang) },
                                keyProvider = { it.resolvedCode() },
                                onSelect = { item -> onSelectCategory(item?.resolvedCode()) },
                                contentPadding = if (hasChooserAction) {
                                    PaddingValues(start = 0.dp, end = 4.dp)
                                } else {
                                    PaddingValues(start = 0.dp, end = 16.dp)
                                },
                                trailingContent = if (hasChooserAction) {
                                    {
                                        if (isAdmin) {
                                            CategoryChooserActionPill(
                                                icon = Icons.Filled.Tune,
                                                label = tr("Urus", "Manage"),
                                                contentDescription = tr("Urus kategori utama", "Manage main categories"),
                                                onClick = { showAdminCategoryDialog = true },
                                                testTagName = "news_manage_categories_button",
                                                emphasized = true,
                                                modifier = Modifier.padding(end = 12.dp)
                                            )
                                        } else {
                                            CategoryChooserActionPill(
                                                icon = Icons.Filled.SwapVert,
                                                label = tr("Susun", "Reorder"),
                                                contentDescription = tr("Susun susunan kategori utama", "Reorder main categories"),
                                                onClick = { showUserReorderDialog = true },
                                                testTagName = "news_reorder_categories_button",
                                                emphasized = customOrderCodes.isNotEmpty(),
                                                modifier = Modifier.padding(end = 12.dp)
                                            )
                                        }
                                    }
                                } else null,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        AnimatedVisibility(visible = isSearchExpanded) {
                            EditorialSearchBar(
                                query = searchQuery,
                                onQueryChange = onSearchQueryChange,
                                placeholder = tr("Cari warta atau pengumuman...", "Search news or announcements..."),
                                testTagName = "news_search_input",
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }

                if (newsState is UiState.Loading && groupedCategories.isEmpty()) {
                    item(key = "loading_news") {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp)
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                } else {
                    if (newsState is UiState.Loading) {
                        item(key = "loading_news_inline") {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }
                    }
                    if (newsState is UiState.Error) {
                        item(key = "error_news") {
                            ErrorStateCard(message = newsState.message)
                        }
                    }
                    if (groupedCategories.isEmpty() && newsState is UiState.Success) {
                        item(key = "empty_news") {
                            EmptyBulletinState(
                                icon = Icons.Filled.Newspaper,
                                title = if (allArticles.isEmpty()) {
                                    tr("Belum Ada Berita Gereja", "No Church News Yet")
                                } else {
                                    tr("Berita Tidak Dijumpai", "No News Found")
                                },
                                description = if (allArticles.isEmpty()) {
                                    tr(
                                        "Warta jemaat SIB Toburon akan dipaparkan secara automatik di sini sebaik sahaja diterbitkan oleh Admin.",
                                        "SIB Toburon church news will appear here automatically once published by an Admin."
                                    )
                                } else {
                                    tr(
                                        "Cuba ubah kata kunci carian atau pilih kategori lain.",
                                        "Try changing your search keywords or selecting another category."
                                    )
                                },
                                isAdmin = isAdmin && allArticles.isEmpty(),
                                primaryActionLabel = tr("Tambah Siaran", "Add Post"),
                                onPrimaryAction = onAddNews
                            )
                        }
                    } else {
                        items(
                            items = groupedCategories,
                            key = { "category_group_${it.code}" }
                        ) { group ->
                            val cardWidth = if (group.articles.size == 1) {
                                singleCardWidth
                            } else {
                                multiCarouselCardWidth
                            }
                            NewsCategorySection(
                                group = group,
                                cardWidth = cardWidth,
                                selectedArticleId = selectedArticleId,
                                bookmarkedIds = bookmarkedIds,
                                fontScale = fontScale,
                                isBoldText = isBoldText,
                                isAdmin = isAdmin,
                                onViewAllClick = { onOpenCategoryViewAll(group.code) },
                                onArticleClick = onArticleClick,
                                onToggleBookmark = onToggleBookmark,
                                onTogglePinNews = onTogglePinNews
                            )
                        }
                    }
                }
            }
        }

        if (isAdmin && showAdminCategoryDialog) {
            AdminCategoryManagerDialog(
                title = tr("Kategori Utama", "Main Categories"),
                subtitle = tr(
                    "Tambah, edit atau padam kategori untuk tab Utama",
                    "Add, edit, or delete categories for the Main tab"
                ),
                categories = newsCategories,
                isBusy = isBusy,
                dialogTestTag = "news_category_manager_dialog",
                onDismiss = { showAdminCategoryDialog = false },
                onSaveCategory = onSaveCategory,
                onDeleteCategory = onDeleteCategory,
                onReorderCategories = { orderedCodes ->
                    if (customOrderCodes.isNotEmpty()) {
                        customOrderCodes = emptyList()
                        scope.launch(Dispatchers.IO) {
                            MainCategoryOrderPreferences.clearOrderedCodes(context, currentUserId)
                        }
                    }
                    onReorderCategories(orderedCodes)
                },
                onOpenPersonalReorder = if (orderedNewsCategories.size > 1) {
                    { showUserReorderDialog = true }
                } else null
            )
        }

        if (showUserReorderDialog) {
            UserReorderCategoriesDialog(
                currentCategories = orderedNewsCategories,
                defaultCategories = newsCategories,
                onDismiss = { showUserReorderDialog = false },
                onSaveOrder = { orderedCodes ->
                    customOrderCodes = orderedCodes
                    scope.launch(Dispatchers.IO) {
                        MainCategoryOrderPreferences.saveOrderedCodes(context, currentUserId, orderedCodes)
                    }
                    showUserReorderDialog = false
                    onShowMessage(
                        AppLanguageManager.tr(
                            "Susunan kategori tab Utama disimpan.",
                            "Main tab category order saved."
                        )
                    )
                },
                onResetOrder = {
                    customOrderCodes = emptyList()
                    scope.launch(Dispatchers.IO) {
                        MainCategoryOrderPreferences.clearOrderedCodes(context, currentUserId)
                    }
                    showUserReorderDialog = false
                    onShowMessage(
                        AppLanguageManager.tr(
                            "Susunan kategori ditetapkan semula ke asal.",
                            "Category order reset to default."
                        )
                    )
                }
            )
        }
    }
    }
    }
}

@Composable
private fun NewsCategorySection(
    group: NewsCategoryGroup,
    cardWidth: androidx.compose.ui.unit.Dp,
    selectedArticleId: String?,
    bookmarkedIds: Set<String>,
    fontScale: Float,
    isBoldText: Boolean,
    isAdmin: Boolean,
    onViewAllClick: () -> Unit,
    onArticleClick: (NewsArticle) -> Unit,
    onToggleBookmark: (NewsArticle) -> Unit,
    onTogglePinNews: (NewsArticle) -> Unit,
    modifier: Modifier = Modifier
) {
    val rowState = rememberLazyListState()
    val snapFlingBehavior = rememberSnapFlingBehavior(lazyListState = rowState)

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("news_category_section_${group.code}")
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("news_category_header_${group.code}")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primary)
                )
                Text(
                    text = group.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                ) {
                    Text(
                        text = "${group.articles.size}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            if (group.articles.isNotEmpty()) {
                TextButton(
                    onClick = onViewAllClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("news_category_action_${group.code}")
                ) {
                    Text(
                        text = tr("Lihat Semua", "View All"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        LazyRow(
            state = rowState,
            flingBehavior = snapFlingBehavior,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("news_category_row_${group.code}")
        ) {
            items(
                items = group.articles,
                key = { it.id }
            ) { article ->
                NewsArticleCard(
                    article = article,
                    isSelected = article.id == selectedArticleId,
                    isBookmarked = bookmarkedIds.contains(article.id),
                    fontScale = fontScale,
                    isBoldText = isBoldText,
                    isAdmin = isAdmin,
                    isCarouselCard = true,
                    onClick = { onArticleClick(article) },
                    onToggleBookmark = { onToggleBookmark(article) },
                    onTogglePin = { onTogglePinNews(article) },
                    modifier = Modifier.width(cardWidth)
                )
            }
        }
    }
}

@Composable
private fun NewsCategoryGridPane(
    categoryCode: String,
    allArticles: List<NewsArticle>,
    newsCategories: List<DynamicCategoryItem>,
    selectedArticleId: String?,
    bookmarkedIds: Set<String>,
    fontScale: Float,
    isBoldText: Boolean,
    isAdmin: Boolean,
    onBack: () -> Unit,
    onArticleClick: (NewsArticle) -> Unit,
    onToggleBookmark: (NewsArticle) -> Unit,
    onTogglePinNews: (NewsArticle) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val categoryLabel = remember(categoryCode, newsCategories, lang) {
        resolveNewsCategoryLabel(categoryCode, newsCategories, lang)
    }
    var localSearchQuery by rememberSaveable(categoryCode) { mutableStateOf("") }
    var isSearchOpen by rememberSaveable(categoryCode) { mutableStateOf(false) }

    val categoryArticles = remember(allArticles, categoryCode, localSearchQuery) {
        val q = localSearchQuery.trim()
        allArticles
            .filter { article ->
                val rawCode = article.category.trim().ifBlank { NewsCategory.WARTA.code }
                val matchesCategory = rawCode.equals(categoryCode, ignoreCase = true)
                val matchesQuery = q.isEmpty() ||
                    article.title.contains(q, ignoreCase = true) ||
                    article.summary.contains(q, ignoreCase = true) ||
                    extractReadableNewsContent(article).contains(q, ignoreCase = true)
                matchesCategory && matchesQuery
            }
            .sortedWith(
                compareByDescending<NewsArticle> { it.pinned }
                    .thenByDescending { it.createdAt ?: it.updatedAt ?: Timestamp(0, 0) }
                    .thenByDescending { it.updatedAt ?: Timestamp(0, 0) }
            )
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("news_category_grid_pane_$categoryCode")
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 12.dp, top = 8.dp, bottom = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("news_category_grid_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = tr("Kembali ke Utama", "Back to Main")
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(20.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = categoryLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                        ) {
                            Text(
                                text = "${categoryArticles.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = {
                                if (isSearchOpen) {
                                    localSearchQuery = ""
                                    isSearchOpen = false
                                } else {
                                    isSearchOpen = true
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("news_category_grid_search_button")
                        ) {
                            Icon(
                                imageVector = if (isSearchOpen) Icons.Filled.Close else Icons.Filled.Search,
                                contentDescription = tr("Cari dalam kategori", "Search in category"),
                                tint = if (isSearchOpen) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }

                    AnimatedVisibility(visible = isSearchOpen) {
                        EditorialSearchBar(
                            query = localSearchQuery,
                            onQueryChange = { localSearchQuery = it },
                            placeholder = tr("Cari dalam $categoryLabel…", "Search in $categoryLabel…"),
                            testTagName = "news_category_grid_search_input",
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

            if (categoryArticles.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    EmptyBulletinState(
                        icon = Icons.Filled.Newspaper,
                        title = tr("Tiada Berita Dijumpai", "No News Found"),
                        description = if (localSearchQuery.isNotBlank()) {
                            tr(
                                "Cuba kata kunci lain dalam kategori $categoryLabel.",
                                "Try another keyword in $categoryLabel."
                            )
                        } else {
                            tr(
                                "Belum ada berita dalam kategori $categoryLabel.",
                                "No news articles in $categoryLabel yet."
                            )
                        },
                        isAdmin = false
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 12.dp,
                        bottom = if (isAdmin) 112.dp else 96.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("news_category_vertical_grid_$categoryCode")
                ) {
                    gridItems(
                        items = categoryArticles,
                        key = { it.id }
                    ) { article ->
                        NewsArticleCard(
                            article = article,
                            isSelected = article.id == selectedArticleId,
                            isBookmarked = bookmarkedIds.contains(article.id),
                            fontScale = fontScale,
                            isBoldText = isBoldText,
                            isAdmin = isAdmin,
                            isGridCard = true,
                            onClick = { onArticleClick(article) },
                            onToggleBookmark = { onToggleBookmark(article) },
                            onTogglePin = { onTogglePinNews(article) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedImportantScheduleCard(
    schedule: ChurchSchedule,
    scheduleCategories: List<DynamicCategoryItem>,
    isAdmin: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .expressivePressScale(pressedScale = 0.985f)
            .clickable(onClick = onClick)
            .testTag("featured_schedule_card_${schedule.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = resolveScheduleCategoryLabel(schedule.category, scheduleCategories, LocalAppLanguage.current),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (!schedule.published) {
                        Icon(
                            imageVector = Icons.Filled.VisibilityOff,
                            contentDescription = tr("Draf", "Draft"),
                            tint = DangerCrimson,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Inline crimson status pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = DangerCrimson,
                    modifier = Modifier.testTag("featured_schedule_status_pill_${schedule.id}")
                ) {
                    Text(
                        text = tr("PENTING", "IMPORTANT"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            SelectionContainer {
                Column {
                    Text(
                        text = schedule.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${schedule.dateLabel} • ${formatScheduleTimeDisplay(schedule.timeLabel)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        LinkifiedText(
                            text = schedule.location,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = tr("Lihat butiran kegiatan", "View event details"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (isAdmin) {
                    TextButton(
                        onClick = onRemove,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("remove_featured_schedule_${schedule.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = tr("Keluarkan dari Utama", "Remove from Main"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = tr("Keluarkan", "Remove"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SanctuaryHeroHeader(
    isAdmin: Boolean,
    isBusy: Boolean = false,
    isViewingAsNormalUser: Boolean = false,
    mainThemeConfig: MainThemeConfig?,
    collapseFraction: Float,
    onOpenGeminiAssistant: () -> Unit,
    onSwitchToAdminView: () -> Unit = {},
    onSwitchToUserView: () -> Unit = {},
    onSaveMainTheme: (
        imageUrl: String?,
        imageBase64: String?,
        taglineMs: String?,
        taglineEn: String?,
        christmasMode: Boolean,
        onDone: () -> Unit
    ) -> Unit = { _, _, _, _, _, onDone -> onDone() },
    onExpandRequested: () -> Unit
) {
    val currentHeight = lerp(210.dp, 62.dp, collapseFraction)
    val verticalPadding = lerp(8.dp, 6.dp, collapseFraction)
    val expandedAlpha = (1f - collapseFraction * 1.85f).coerceIn(0f, 1f)
    val retractedAlpha = ((collapseFraction - 0.35f) / 0.65f).coerceIn(0f, 1f)
    val appLang = LocalAppLanguage.current
    val taglineText = mainThemeConfig?.resolvedTagline(appLang)
        ?: MainThemeConfig.defaultTagline(appLang)
    var showImageThemeDialog by remember { mutableStateOf(false) }
    var showTextThemeDialog by remember { mutableStateOf(false) }
    val heroTextShadow = remember {
        Shadow(
            color = Color.Black.copy(alpha = 0.72f),
            offset = Offset(0f, 1.5f),
            blurRadius = 8f
        )
    }

    val blurFraction = ((collapseFraction - 0.08f) / 0.92f).coerceIn(0f, 1f)
    val imageBlurRadius = lerp(0.dp, 18.dp, blurFraction)
    val supportsNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val collapsedScrimAlpha = blurFraction * if (supportsNativeBlur) 0.34f else 0.54f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = verticalPadding)
            .height(currentHeight)
            .clip(MaterialTheme.shapes.large)
            .then(
                if (collapseFraction > 0.5f) {
                    Modifier.clickable(onClick = onExpandRequested)
                } else {
                    Modifier
                }
            )
            .testTag("main_hero_header")
    ) {
        // Untinted true-color header image when expanded; smoothly blurs on swipe-up
        BulletinCoverImage(
            coverPreset = CoverPreset.SANCTUARY,
            imageUrl = mainThemeConfig?.imageUrl,
            imageBase64 = mainThemeConfig?.imageBase64,
            contentDescription = tr("Ilustrasi Gereja SIB Toburon", "SIB Toburon Church Illustration"),
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (imageBlurRadius > 0.1.dp) {
                        Modifier.blur(
                            radius = imageBlurRadius,
                            edgeTreatment = BlurredEdgeTreatment.Rectangle
                        )
                    } else {
                        Modifier
                    }
                )
        )

        if (collapsedScrimAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = collapsedScrimAlpha))
                    .testTag("main_hero_collapse_scrim")
            )
        }

        if (expandedAlpha > 0.01f) {
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(expandedAlpha)
                    .padding(start = 18.dp, top = 14.dp, end = 12.dp, bottom = 12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.42f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .expressivePressScale(pressedScale = 0.94f)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenGeminiAssistant)
                            .testTag("open_gemini_assistant_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = tr("Tanya AI", "Ask AI"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }

                    if (isAdmin) {
                        ChurchAdminViewDropdownPill(
                            isViewingAsNormalUser = isViewingAsNormalUser,
                            testTag = "main_hero_admin_badge",
                            onSelectAdminView = onSwitchToAdminView,
                            onSelectUserView = onSwitchToUserView
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = if (isAdmin) 4.dp else 6.dp, bottom = 4.dp)
                    ) {
                        Text(
                            text = tr("SIB Toburon", "SIB Toburon"),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                shadow = heroTextShadow
                            ),
                            color = Color.White,
                            modifier = Modifier.testTag("main_hero_title")
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = taglineText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                shadow = heroTextShadow
                            ),
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("main_hero_tagline")
                        )
                    }

                    if (isAdmin) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            IconButton(
                                onClick = { showImageThemeDialog = true },
                                modifier = Modifier.testTag("main_hero_edit_image_theme_btn")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.48f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.48f)),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Image,
                                            contentDescription = tr("Tukar tema gambar pengepala", "Change header image theme"),
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { showTextThemeDialog = true },
                                modifier = Modifier.testTag("main_hero_edit_text_theme_btn")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.48f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.48f)),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Title,
                                            contentDescription = tr("Tukar tema teks pengepala", "Change header text theme"),
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (retractedAlpha > 0.01f) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(retractedAlpha)
                    .padding(start = 16.dp, end = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = tr("SIB Toburon", "SIB Toburon"),
                        style = MaterialTheme.typography.titleMedium.copy(shadow = heroTextShadow),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.testTag("main_hero_retracted_title")
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelMedium.copy(shadow = heroTextShadow),
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = taglineText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            lineHeight = 14.sp,
                            shadow = heroTextShadow
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("main_hero_retracted_tagline")
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (isAdmin) {
                        ChurchAdminViewDropdownPill(
                            isViewingAsNormalUser = isViewingAsNormalUser,
                            testTag = "main_hero_retracted_admin_badge",
                            onSelectAdminView = onSwitchToAdminView,
                            onSelectUserView = onSwitchToUserView
                        )
                    }
                    IconButton(
                        onClick = onOpenGeminiAssistant,
                        modifier = Modifier.testTag("retracted_open_gemini_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = tr("Buka Pembantu Gemini AI", "Open Gemini AI Assistant"),
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showImageThemeDialog) {
        QuickHeaderImageThemeDialog(
            mainThemeConfig = mainThemeConfig,
            isBusy = isBusy,
            onDismiss = { showImageThemeDialog = false },
            onSave = onSaveMainTheme
        )
    }

    if (showTextThemeDialog) {
        QuickHeaderTextThemeDialog(
            mainThemeConfig = mainThemeConfig,
            isBusy = isBusy,
            onDismiss = { showTextThemeDialog = false },
            onSave = onSaveMainTheme
        )
    }
}

@Composable
private fun NewsArticleCard(
    article: NewsArticle,
    isSelected: Boolean,
    isBookmarked: Boolean,
    fontScale: Float,
    isBoldText: Boolean,
    isAdmin: Boolean,
    isCarouselCard: Boolean = false,
    isGridCard: Boolean = false,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    onTogglePin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val parsedFormat = remember(article.id, article.content, article.category) {
        parseNewsPostFormat(article)
    }
    val customBadgeTag = when (parsedFormat.formatType) {
        NewsPostFormatType.NEWS_ANNOUNCEMENT -> parsedFormat.highlightTag
        NewsPostFormatType.OTHERS -> parsedFormat.topicTag
        NewsPostFormatType.DEVOTIONAL -> ""
    }
    val formatAccent = parsedFormat.formatType.accentColor()
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val cardScale = fontScale.coerceIn(0.85f, 1.35f)
    val cardTitleScale = 1f + (cardScale - 1f) * 0.5f
    val fixedCardHeight = when {
        isGridCard -> (304f + ((cardScale - 1f).coerceAtLeast(0f) * 76f)).dp
        else -> null
    }
    val hasBoundedCardSize = isGridCard || isCarouselCard

    val hasHeaderImage = article.hasCustomHeaderImage()
    val isPedomanCard = article.id.startsWith(PEDOMAN_ARTICLE_ID_PREFIX)
    val cardSummaryWeight = if (isBoldText) FontWeight.Bold else FontWeight.Normal
    val headerTitleWeight = if (isBoldText) FontWeight.Bold else MaterialTheme.typography.titleLarge.fontWeight
    val cardTitleStyle = MaterialTheme.typography.titleLarge.copy(
        fontFamily = if (isBoldText) {
            FontFamily.SansSerif
        } else if (parsedFormat.formatType == NewsPostFormatType.DEVOTIONAL) {
            PlayfairDisplayFontFamily
        } else {
            MaterialTheme.typography.titleLarge.fontFamily
        },
        fontSize = (
            when {
                isGridCard -> 14.5f
                isCarouselCard -> 16.5f
                else -> 19f
            } * cardTitleScale
        ).sp,
        lineHeight = (
            when {
                isGridCard -> 19f
                isCarouselCard -> 20.5f
                else -> 26f
            } * cardTitleScale
        ).sp,
        fontWeight = headerTitleWeight
    )
    val cardExcerptText = remember(article.id, article.content, article.summary, hasHeaderImage) {
        if (hasHeaderImage) {
            resolveNewsSummaryPreview(article)
        } else {
            buildNewsFullContentExcerpt(article)
        }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) formatAccent.copy(alpha = 0.6f) else formatAccent.copy(alpha = 0.24f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .then(
                when {
                    fixedCardHeight != null -> Modifier.height(fixedCardHeight)
                    isCarouselCard -> Modifier.aspectRatio(4f / 3f)
                    else -> Modifier.fillMaxWidth()
                }
            )
            .expressivePressScale(pressedScale = 0.98f)
            .clickable(onClick = onClick)
            .testTag("news_card_${article.id}")
    ) {
        BoxWithConstraints(
            modifier = if (hasBoundedCardSize) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
        ) {
            val carouselHeaderHeight = (maxHeight * 0.43f).coerceIn(88.dp, 148.dp)
            Column(modifier = if (hasBoundedCardSize) Modifier.fillMaxSize() else Modifier.fillMaxWidth()) {
                if (hasHeaderImage) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(
                                when {
                                    isGridCard -> 108.dp
                                    isCarouselCard -> carouselHeaderHeight
                                    article.pinned -> 185.dp
                                    else -> 156.dp
                                }
                            )
                            .testTag("news_card_header_image_${article.id}")
                    ) {
                        BulletinCoverImage(
                            coverPreset = CoverPreset.CUSTOM,
                            imageUrl = article.imageUrl,
                            imageBase64 = article.imageBase64,
                            contentDescription = article.title,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (article.pinned) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                                modifier = Modifier
                                    .align(if (isGridCard) Alignment.BottomStart else Alignment.TopStart)
                                    .padding(if (isGridCard) 8.dp else 10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(
                                        horizontal = if (isGridCard) 7.dp else 9.dp,
                                        vertical = if (isGridCard) 3.dp else 4.dp
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PushPin,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(if (isGridCard) 10.dp else 12.dp)
                                    )
                                    Text(
                                        text = tr("Utama", "Featured"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        } else if (isPedomanCard) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.94f),
                                modifier = Modifier
                                    .align(if (isGridCard) Alignment.BottomStart else Alignment.TopStart)
                                    .padding(if (isGridCard) 8.dp else 10.dp)
                                    .testTag("pedoman_feed_badge_${article.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(
                                        horizontal = if (isGridCard) 7.dp else 9.dp,
                                        vertical = if (isGridCard) 3.dp else 4.dp
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoStories,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(if (isGridCard) 10.dp else 12.dp)
                                    )
                                    Text(
                                        text = tr("Pedoman Harian", "Pedoman Harian"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (!isPedomanCard) {
                            NewsPostFormatBadge(
                                formatType = parsedFormat.formatType,
                                customTag = customBadgeTag,
                                compact = isGridCard,
                                modifier = Modifier
                                    .align(if (article.pinned && isGridCard) Alignment.TopStart else Alignment.BottomStart)
                                    .padding(if (isGridCard) 8.dp else 10.dp)
                                    .testTag("news_card_format_badge_${article.id}")
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(horizontal = if (isGridCard) 4.dp else 6.dp, vertical = if (isGridCard) 4.dp else 6.dp)
                        ) {
                            if (isAdmin && !isPedomanCard) {
                                IconButton(
                                    onClick = onTogglePin,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("pin_news_button_${article.id}")
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.88f),
                                        shadowElevation = 2.dp,
                                        border = BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.08f)),
                                        modifier = Modifier.size(if (isGridCard) 34.dp else 38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (article.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                                contentDescription = if (article.pinned) {
                                                    tr("Nyahsemat berita utama", "Unpin featured news")
                                                } else {
                                                    tr("Semat sebagai berita utama", "Pin as featured news")
                                                },
                                                tint = if (article.pinned) MaterialTheme.colorScheme.primary else EspressoInk,
                                                modifier = Modifier.size(if (isGridCard) 17.dp else 19.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            IconButton(
                                onClick = onToggleBookmark,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.88f),
                                    shadowElevation = 2.dp,
                                    border = BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.08f)),
                                    modifier = Modifier.size(if (isGridCard) 34.dp else 38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                            contentDescription = tr("Simpan penanda buku", "Toggle bookmark"),
                                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else EspressoInk,
                                            modifier = Modifier.size(if (isGridCard) 17.dp else 19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val headerTint = parsedFormat.formatType.containerColor().copy(alpha = 0.56f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(headerTint, containerColor)
                                )
                            )
                            .testTag("news_card_title_header_${article.id}")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = if (isGridCard) 8.dp else 14.dp,
                                        end = if (isGridCard) 2.dp else 4.dp,
                                        top = 4.dp
                                    )
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 4.dp)
                                ) {
                                    if (article.pinned) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                modifier = Modifier.padding(
                                                    horizontal = if (isGridCard) 6.dp else 8.dp,
                                                    vertical = 3.dp
                                                )
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.PushPin,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(10.dp)
                                                )
                                                Text(
                                                    text = tr("Utama", "Featured"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    } else if (isPedomanCard) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.94f),
                                            modifier = Modifier.testTag("pedoman_feed_badge_${article.id}")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.padding(
                                                    horizontal = if (isGridCard) 6.dp else 8.dp,
                                                    vertical = 3.dp
                                                )
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.AutoStories,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.size(10.dp)
                                                )
                                                Text(
                                                    text = tr("Pedoman Harian", "Pedoman Harian"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    if (!isPedomanCard) {
                                        NewsPostFormatBadge(
                                            formatType = parsedFormat.formatType,
                                            customTag = customBadgeTag,
                                            compact = isGridCard,
                                            modifier = Modifier.testTag("news_card_format_badge_${article.id}")
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isAdmin && !isPedomanCard) {
                                        IconButton(
                                            onClick = onTogglePin,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("pin_news_button_${article.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (article.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                                contentDescription = if (article.pinned) {
                                                    tr("Nyahsemat berita utama", "Unpin featured news")
                                                } else {
                                                    tr("Semat sebagai berita utama", "Pin as featured news")
                                                },
                                                tint = if (article.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(if (isGridCard) 17.dp else 19.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = onToggleBookmark,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                            contentDescription = tr("Simpan penanda buku", "Toggle bookmark"),
                                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(if (isGridCard) 17.dp else 19.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = article.title,
                                style = cardTitleStyle.copy(
                                    fontWeight = if (isBoldText) FontWeight.Bold else FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = if (isGridCard) 10.dp else 14.dp,
                                        end = if (isGridCard) 10.dp else 14.dp,
                                        top = 2.dp,
                                        bottom = 8.dp
                                    )
                            )
                            HorizontalDivider(
                                color = formatAccent.copy(alpha = 0.22f)
                            )
                        }
                    }
                }

                Box(
                    modifier = if (hasBoundedCardSize) {
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    } else {
                        Modifier.fillMaxWidth()
                    }
                ) {
                    SelectionContainer(
                        modifier = if (hasBoundedCardSize) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = when {
                                isGridCard -> Modifier
                                    .fillMaxSize()
                                    .padding(10.dp)
                                isCarouselCard -> Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                else -> Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            }
                        ) {
                            if (!article.published) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = DangerCrimson,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.VisibilityOff,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = tr("Draf", "Draft"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            if (hasHeaderImage) {
                                Text(
                                    text = article.title,
                                    style = cardTitleStyle,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(if (isGridCard || isCarouselCard) 4.dp else 6.dp))
                            }
                            LinkifiedText(
                                text = cardExcerptText,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = cardSummaryWeight,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = FontFamily.SansSerif,
                                    fontSize = (
                                        when {
                                            isGridCard -> 12f
                                            isCarouselCard -> 12.5f
                                            else -> 14f
                                        } * cardScale
                                    ).sp,
                                    lineHeight = (
                                        when {
                                            isGridCard -> 16.5f
                                            isCarouselCard -> 17f
                                            else -> 21f
                                        } * cardScale
                                    ).sp,
                                    fontWeight = cardSummaryWeight
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = when {
                                    !hasHeaderImage && (isGridCard || isCarouselCard) -> 4
                                    !hasHeaderImage -> 5
                                    isGridCard -> 2
                                    isCarouselCard -> 2
                                    else -> 3
                                },
                                overflow = TextOverflow.Ellipsis
                            )
                    if (parsedFormat.isStructured) {
                        NewsCardFormatMetadataStrip(
                            parsed = parsedFormat,
                            cardScale = cardScale,
                            isGridCard = isGridCard,
                            modifier = Modifier.padding(top = if (isGridCard || isCarouselCard) 5.dp else 8.dp)
                        )
                    }
                    if (hasBoundedCardSize) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    if (isGridCard) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = article.authorName.ifBlank { "SIB Toburon" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatIndonesianTimestamp(article.createdAt ?: article.updatedAt, LocalAppLanguage.current),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = article.authorName.ifBlank { "SIB Toburon" },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            )
                            Text(
                                text = formatIndonesianTimestamp(article.createdAt ?: article.updatedAt, LocalAppLanguage.current),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewsDetailPane(
    article: NewsArticle,
    newsCategories: List<DynamicCategoryItem>,
    isBookmarked: Boolean,
    commentsState: UiState<List<NewsComment>>,
    isPostingComment: Boolean,
    currentUserId: String?,
    isGuest: Boolean,
    isAdmin: Boolean,
    showBackButton: Boolean,
    fontScale: Float,
    isBoldText: Boolean,
    onFontScaleChange: (Float) -> Unit,
    onToggleBoldText: () -> Unit,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onTogglePin: () -> Unit,
    onPostComment: (text: String, parentCommentId: String?, replyToAuthorName: String?, onComplete: () -> Unit) -> Unit,
    onDeleteComment: (com.example.data.NewsComment) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    articleAiState: ArticleAiUiState = ArticleAiUiState(),
    onRunArticleAi: (ArticleAiMode) -> Unit = {},
    onClearArticleAi: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val commentFocusRequester = remember { FocusRequester() }
    var commentDraft by remember(article.id) { mutableStateOf("") }
    var replyTarget by remember(article.id) { mutableStateOf<CommentReplyTarget?>(null) }
    val parsedFormat = remember(article.id, article.content, article.category) {
        parseNewsPostFormat(article)
    }
    val customBadgeTag = when (parsedFormat.formatType) {
        NewsPostFormatType.NEWS_ANNOUNCEMENT -> parsedFormat.highlightTag
        NewsPostFormatType.OTHERS -> parsedFormat.topicTag
        NewsPostFormatType.DEVOTIONAL -> ""
    }

    LaunchedEffect(article.id) {
        if (articleAiState.articleId != null && articleAiState.articleId != article.id) {
            onClearArticleAi()
        }
    }

    val commentCount = (commentsState as? UiState.Success)?.data?.size ?: 0
    val usePinnedComposer = showBackButton
    val hasHeaderImage = article.hasCustomHeaderImage()
    val lang = LocalAppLanguage.current
    var showZoomedHeaderImage by remember(article.id) { mutableStateOf(false) }

    val titleScale = 1f + (fontScale - 1f) * 0.55f
    val titleWeight = if (isBoldText) {
        FontWeight.Bold
    } else if (!hasHeaderImage) {
        FontWeight.Bold
    } else {
        MaterialTheme.typography.headlineMedium.fontWeight
    }
    val defaultAuthor = tr("Setiausaha SIB Toburon", "SIB Toburon Secretariat")
    val byPrefix = tr("Oleh", "By")
    val authorByline = "$byPrefix ${article.authorName.ifBlank { defaultAuthor }} • ${formatIndonesianTimestamp(article.createdAt ?: article.updatedAt, lang)}"

    @Composable
    fun DetailActionBarRow(onSurfaceIcons: Boolean) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            if (showBackButton) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    if (onSurfaceIcons) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = tr("Kembali", "Back"),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.88f),
                            shadowElevation = 2.dp,
                            border = BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.08f)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = tr("Kembali", "Back"),
                                    tint = EspressoInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Spacer(Modifier.width(1.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (isAdmin) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("detail_pin_news_button_${article.id}")
                    ) {
                        if (onSurfaceIcons) {
                            Icon(
                                imageVector = if (article.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (article.pinned) {
                                    tr("Nyahsemat berita utama", "Unpin featured news")
                                } else {
                                    tr("Semat sebagai berita utama", "Pin as featured news")
                                },
                                tint = if (article.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.88f),
                                shadowElevation = 2.dp,
                                border = BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.08f)),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (article.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = if (article.pinned) {
                                            tr("Nyahsemat berita utama", "Unpin featured news")
                                        } else {
                                            tr("Semat sebagai berita utama", "Pin as featured news")
                                        },
                                        tint = if (article.pinned) MaterialTheme.colorScheme.primary else EspressoInk,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                IconButton(onClick = onToggleBookmark, modifier = Modifier.size(48.dp)) {
                    if (onSurfaceIcons) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = tr("Simpan penanda buku", "Toggle bookmark"),
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp)
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.88f),
                            shadowElevation = 2.dp,
                            border = BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.08f)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = tr("Simpan penanda buku", "Toggle bookmark"),
                                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else EspressoInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(buildNewsShareText(article)))
                        onShowMessage(AppLanguageManager.tr("Siaran disalin.", "Post copied."))
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("news_detail_copy_button")
                ) {
                    if (onSurfaceIcons) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = tr("Salin siaran", "Copy post"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.88f),
                            shadowElevation = 2.dp,
                            border = BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.08f)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = tr("Salin siaran", "Copy post"),
                                    tint = EspressoInk,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
                if (isAdmin) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                        if (onSurfaceIcons) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = tr("Edit", "Edit"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.88f),
                                shadowElevation = 2.dp,
                                border = BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.08f)),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = tr("Edit", "Edit"),
                                        tint = EspressoInk,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        if (onSurfaceIcons) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = tr("Padam", "Delete"),
                                tint = DangerCrimson,
                                modifier = Modifier.size(21.dp)
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.90f),
                                shadowElevation = 2.dp,
                                border = BorderStroke(0.5.dp, DangerCrimson.copy(alpha = 0.25f)),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = tr("Padam", "Delete"),
                                        tint = DangerCrimson,
                                        modifier = Modifier.size(20.dp)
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
    fun DetailMetadataBadgesRow() {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NewsPostFormatBadge(
                formatType = parsedFormat.formatType,
                customTag = customBadgeTag,
                modifier = Modifier.testTag("news_detail_format_badge")
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = resolveNewsCategoryLabel(article.category, newsCategories, lang),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        scope.launch {
                            scrollState.animateScrollTo(scrollState.maxValue)
                        }
                    }
                    .testTag("news_comment_count_chip")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ChatBubbleOutline,
                        contentDescription = tr("Pergi ke komen", "Jump to comments"),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = tr("$commentCount Komen", "$commentCount Comments"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            if (!article.published) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = tr("Belum Diterbitkan (Draf)", "Unpublished (Draft)"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(bottom = if (usePinnedComposer) 20.dp else 96.dp)
        ) {
            if (hasHeaderImage) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                ) {
                    BulletinCoverImage(
                        coverPreset = CoverPreset.CUSTOM,
                        imageUrl = article.imageUrl,
                        imageBase64 = article.imageBase64,
                        contentDescription = article.title,
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable { showZoomedHeaderImage = true }
                    )
                    DetailActionBarRow(onSurfaceIcons = false)
                }
            } else {
                // No header image chosen -> convert Title into hero typographic header
                val headerTint = parsedFormat.formatType.containerColor().copy(alpha = 0.62f)
                val headerBottom = MaterialTheme.colorScheme.surface
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(headerTint, headerBottom)
                            )
                        )
                        .testTag("news_detail_title_header")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        DetailActionBarRow(onSurfaceIcons = true)
                        SelectionContainer {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 8.dp)
                            ) {
                                DetailMetadataBadgesRow()
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = article.title,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = if (isBoldText) {
                                            FontFamily.SansSerif
                                        } else if (parsedFormat.formatType == NewsPostFormatType.DEVOTIONAL) {
                                            PlayfairDisplayFontFamily
                                        } else {
                                            MaterialTheme.typography.headlineMedium.fontFamily
                                        },
                                        fontSize = (26f * titleScale).sp,
                                        lineHeight = (33f * titleScale).sp,
                                        fontWeight = titleWeight
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("news_detail_title_text")
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = authorByline,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(
                            color = parsedFormat.formatType.accentColor().copy(alpha = 0.24f)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(20.dp)) {
                if (hasHeaderImage) {
                    DetailMetadataBadgesRow()
                    Spacer(modifier = Modifier.height(12.dp))
                }
                NewsReaderControlsBar(
                    fontScale = fontScale,
                    isBoldText = isBoldText,
                    onDecreaseFont = {
                        onFontScaleChange(fontScale - NewsReaderPreferences.FONT_SCALE_STEP)
                    },
                    onIncreaseFont = {
                        onFontScaleChange(fontScale + NewsReaderPreferences.FONT_SCALE_STEP)
                    },
                    onToggleBold = onToggleBoldText
                )

                Spacer(modifier = Modifier.height(10.dp))
                NewsArticleAiActionsRow(
                    articleId = article.id,
                    aiState = articleAiState,
                    onSummarize = { onRunArticleAi(ArticleAiMode.SUMMARY) },
                    onTranslate = { onRunArticleAi(ArticleAiMode.TRANSLATE) },
                    onClear = onClearArticleAi,
                    onCopyResult = { text ->
                        clipboard.setText(AnnotatedString(text))
                        onShowMessage(AppLanguageManager.tr("Teks AI disalin.", "AI text copied."))
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))
                SelectionContainer {
                    Column {
                        if (hasHeaderImage) {
                            Text(
                                text = article.title,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = if (isBoldText) {
                                        FontFamily.SansSerif
                                    } else if (parsedFormat.formatType == NewsPostFormatType.DEVOTIONAL) {
                                        PlayfairDisplayFontFamily
                                    } else {
                                        MaterialTheme.typography.headlineMedium.fontFamily
                                    },
                                    fontSize = (24f * titleScale).sp,
                                    lineHeight = (30f * titleScale).sp,
                                    fontWeight = titleWeight
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("news_detail_title_text")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = authorByline,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                        NewsDetailFormattedContent(
                            article = article,
                            parsed = parsedFormat,
                            fontScale = fontScale,
                            isBoldText = isBoldText,
                            onCopyVerse = { verse ->
                                clipboard.setText(AnnotatedString(verse))
                                onShowMessage(AppLanguageManager.tr("Ayat kunci disalin.", "Key verse copied."))
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // On expanded split-pane, place inline composer right above comments so it never collides with the Admin FAB
                if (!usePinnedComposer) {
                    NewsCommentComposerBar(
                        commentText = commentDraft,
                        onCommentTextChange = { commentDraft = it },
                        replyTarget = replyTarget,
                        onClearReplyTarget = { replyTarget = null },
                        isGuest = isGuest,
                        isPosting = isPostingComment,
                        onSendClick = {
                            onPostComment(
                                commentDraft,
                                replyTarget?.rootParentCommentId,
                                replyTarget?.replyToAuthorName
                            ) {
                                commentDraft = ""
                                replyTarget = null
                            }
                        },
                        inputFocusRequester = commentFocusRequester,
                        isInline = true
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                NewsCommentsSection(
                    commentsState = commentsState,
                    currentUserId = currentUserId,
                    isGuest = isGuest,
                    isAdmin = isAdmin,
                    onReplyClick = { target ->
                        replyTarget = target
                        runCatching { commentFocusRequester.requestFocus() }
                    },
                    onDeleteComment = { comment ->
                        onDeleteComment(comment)
                    }
                )
            }
        }

        // On compact phones, pin the comment composer cleanly at the bottom (with keyboard inset padding)
        if (usePinnedComposer) {
            NewsCommentComposerBar(
                commentText = commentDraft,
                onCommentTextChange = { commentDraft = it },
                replyTarget = replyTarget,
                onClearReplyTarget = { replyTarget = null },
                isGuest = isGuest,
                isPosting = isPostingComment,
                onSendClick = {
                    onPostComment(
                        commentDraft,
                        replyTarget?.rootParentCommentId,
                        replyTarget?.replyToAuthorName
                    ) {
                        commentDraft = ""
                        replyTarget = null
                        scope.launch {
                            scrollState.animateScrollTo(scrollState.maxValue)
                        }
                    }
                },
                inputFocusRequester = commentFocusRequester,
                isInline = false
            )
        }
    }

    if (showZoomedHeaderImage) {
        ZoomableNewsImageDialog(
            imageUrl = article.imageUrl,
            imageBase64 = article.imageBase64,
            caption = article.title,
            onDismiss = { showZoomedHeaderImage = false }
        )
    }
}

@Composable
private fun NewsReaderControlsBar(
    fontScale: Float,
    isBoldText: Boolean,
    onDecreaseFont: () -> Unit,
    onIncreaseFont: () -> Unit,
    onToggleBold: () -> Unit,
    modifier: Modifier = Modifier
) {
    val decreaseDesc = tr("Kecilkan saiz teks", "Decrease text size")
    val increaseDesc = tr("Besarkan saiz teks", "Increase text size")
    val boldDesc = tr("Tebalkan teks", "Bold text")
    val canDecrease = fontScale > NewsReaderPreferences.MIN_FONT_SCALE + 0.005f
    val canIncrease = fontScale < NewsReaderPreferences.MAX_FONT_SCALE - 0.005f
    val scalePercent = (fontScale * 100f).roundToInt()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("news_reader_controls_bar")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.FormatSize,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = tr("Teks", "Text"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = "$scalePercent%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onDecreaseFont,
                    enabled = canDecrease,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = decreaseDesc }
                        .testTag("news_detail_font_decrease")
                ) {
                    Text(
                        text = "A-",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (canDecrease) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        }
                    )
                }
                IconButton(
                    onClick = onIncreaseFont,
                    enabled = canIncrease,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = increaseDesc }
                        .testTag("news_detail_font_increase")
                ) {
                    Text(
                        text = "A+",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (canIncrease) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        }
                    )
                }
                IconButton(
                    onClick = onToggleBold,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("news_detail_bold_toggle")
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isBoldText) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.FormatBold,
                                contentDescription = boldDesc,
                                tint = if (isBoldText) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewsArticleAiActionsRow(
    articleId: String,
    aiState: ArticleAiUiState,
    onSummarize: () -> Unit,
    onTranslate: () -> Unit,
    onClear: () -> Unit,
    onCopyResult: (String) -> Unit
) {
    val isActiveForThisArticle = aiState.articleId == articleId && aiState.mode != null

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            val summaryActive = isActiveForThisArticle && aiState.mode == ArticleAiMode.SUMMARY
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (summaryActive) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    1.dp,
                    if (summaryActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !aiState.isLoading) { onSummarize() }
                    .testTag("news_ai_summary_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tr("Ringkas AI", "AI Summary"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val translateActive = isActiveForThisArticle && aiState.mode == ArticleAiMode.TRANSLATE
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (translateActive) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    1.dp,
                    if (translateActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !aiState.isLoading) { onTranslate() }
                    .testTag("news_ai_translate_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Translate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tr("Terjemah AI", "AI Translate"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        AnimatedVisibility(visible = isActiveForThisArticle) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (aiState.errorMessage != null) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f)
                },
                border = BorderStroke(
                    1.dp,
                    if (aiState.errorMessage != null) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("news_ai_result_card")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (aiState.errorMessage != null) {
                                    Icons.Filled.ErrorOutline
                                } else {
                                    Icons.Filled.AutoAwesome
                                },
                                contentDescription = null,
                                tint = if (aiState.errorMessage != null) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = when (aiState.mode) {
                                    ArticleAiMode.SUMMARY -> tr("Ringkasan Gemini AI", "Gemini AI Summary")
                                    ArticleAiMode.TRANSLATE -> tr("Terjemahan Gemini AI", "Gemini AI Translation")
                                    null -> ""
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (aiState.errorMessage != null) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (aiState.text.isNotBlank() && !aiState.isLoading) {
                                IconButton(
                                    onClick = { onCopyResult(aiState.text) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = tr("Salin hasil AI", "Copy AI result"),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onClear,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = tr("Tutup hasil AI", "Close AI result"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    if (aiState.isLoading && aiState.text.isBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = tr("Memproses dengan Gemini…", "Processing with Gemini…"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else if (aiState.errorMessage != null) {
                        Text(
                            text = aiState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    } else if (aiState.text.isNotBlank()) {
                        SelectionContainer {
                            LinkifiedText(
                                text = aiState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewsPedomanDetailPane(
    initialDevotional: PedomanDevotional,
    isBookmarked: Boolean,
    showBackButton: Boolean,
    fontScale: Float,
    isBoldText: Boolean,
    pedomanAiState: PedomanAiUiState,
    onFontScaleChange: (Float) -> Unit,
    onToggleBoldText: () -> Unit,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onSummarizePedoman: (PedomanDevotional) -> Unit,
    onClearPedomanAi: () -> Unit,
    onOpenPedomanTab: () -> Unit,
    onUpdatedDevotional: (PedomanDevotional) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val scrollState = rememberScrollState()

    var currentDevotional by remember(initialDevotional.dateKey) {
        mutableStateOf(initialDevotional)
    }

    LaunchedEffect(initialDevotional) {
        currentDevotional = initialDevotional
    }

    LaunchedEffect(initialDevotional.dateKey, lang) {
        if (currentDevotional.ilhamParagraphs.isEmpty() || currentDevotional.prayerOrInsight.isBlank()) {
            val result = PedomanHarianRepository.fetchDevotional(
                context = context,
                dateKey = initialDevotional.dateKey,
                lang = lang,
                forceRefresh = true
            )
            if (result is PedomanFetchResult.Success) {
                currentDevotional = result.devotional
                onUpdatedDevotional(result.devotional)
            }
        }
    }

    val isToday = currentDevotional.dateKey == PedomanKuchingClock.todayDateKey()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("news_pedoman_detail_pane")
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("news_pedoman_detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = tr("Kembali", "Back")
                            )
                        }
                    } else {
                        Spacer(Modifier.width(8.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoStories,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = tr("Pedoman Harian", "Pedoman Harian"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("news_pedoman_detail_bookmark_button")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = tr("Simpan penanda buku", "Toggle bookmark"),
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(buildPedomanCopyText(currentDevotional)))
                            onShowMessage(
                                AppLanguageManager.tr(
                                    "Renungan disalin ke papan klip.",
                                    "Devotional copied to clipboard."
                                )
                            )
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("news_pedoman_detail_copy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = tr("Salin renungan", "Copy devotional"),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onOpenPedomanTab,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("news_pedoman_detail_calendar_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = tr("Buka Kalendar Pedoman", "Open Pedoman Calendar"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            NewsReaderControlsBar(
                fontScale = fontScale,
                isBoldText = isBoldText,
                onDecreaseFont = { onFontScaleChange(fontScale - NewsReaderPreferences.FONT_SCALE_STEP) },
                onIncreaseFont = { onFontScaleChange(fontScale + NewsReaderPreferences.FONT_SCALE_STEP) },
                onToggleBold = onToggleBoldText
            )

            PedomanAiSummarySection(
                devotional = currentDevotional,
                aiState = pedomanAiState,
                onSummarize = { onSummarizePedoman(currentDevotional) },
                onClear = onClearPedomanAi,
                onCopyResult = { text ->
                    clipboard.setText(AnnotatedString(text))
                    onShowMessage(
                        AppLanguageManager.tr(
                            "Ringkasan AI disalin ke papan klip.",
                            "AI summary copied to clipboard."
                        )
                    )
                }
            )

            PedomanDevotionalContentCard(
                devotional = currentDevotional,
                isViewingToday = isToday,
                fontScale = fontScale,
                isBoldText = isBoldText,
                onJumpToToday = onOpenPedomanTab,
                onOpenWebsite = {
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(currentDevotional.sourceUrl))
                        context.startActivity(intent)
                    }.onFailure {
                        onShowMessage(
                            AppLanguageManager.tr(
                                "Tidak dapat membuka pelayar web.",
                                "Unable to open web browser."
                            )
                        )
                    }
                }
            )

            FilledTonalButton(
                onClick = onOpenPedomanTab,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("news_pedoman_open_archive_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = tr(
                        "Pilih Tarikh Lain di Tab Pedoman",
                        "Browse Past Dates in Pedoman Tab"
                    ),
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(72.dp))
        }
    }
}
