package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.BibleVerseRepository
import com.example.data.ChurchSchedule
import com.example.data.DiscussionDocumentType
import com.example.data.DiscussionPost
import com.example.data.DiscussionReply
import com.example.data.InfoEntry
import com.example.data.NewsArticle
import com.example.data.ParsedDiscussionDocument
import com.example.data.PedomanDevotional
import com.example.ui.components.extractReadableNewsContent
import com.example.ui.components.resolveNewsSummaryPreview
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppLanguageManager
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAssistantVM"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface GeminiChatStreamState {
    data object Idle : GeminiChatStreamState
    data object Loading : GeminiChatStreamState
    data class Streaming(val text: String) : GeminiChatStreamState
    data class Success(val text: String) : GeminiChatStreamState
    data class Error(val message: String) : GeminiChatStreamState
}

enum class ArticleAiMode {
    SUMMARY,
    TRANSLATE
}

data class ArticleAiUiState(
    val articleId: String? = null,
    val mode: ArticleAiMode? = null,
    val isLoading: Boolean = false,
    val text: String = "",
    val errorMessage: String? = null
)

data class DiscussionAiUiState(
    val discussionId: String? = null,
    val isLoading: Boolean = false,
    val text: String = "",
    val replyCountSnapshot: Int = 0,
    val errorMessage: String? = null
)

data class PedomanAiUiState(
    val dateKey: String? = null,
    val isLoading: Boolean = false,
    val text: String = "",
    val errorMessage: String? = null
)

data class DocumentAiUiState(
    val documentKey: String? = null,
    val isLoading: Boolean = false,
    val text: String = "",
    val errorMessage: String? = null
)

data class GeminiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val attachedImage: Bitmap? = null
)

class GeminiAssistantViewModel : ViewModel() {

    private val assistantSystemInstruction: Content by lazy {
        content {
            text(
                """
                You are Pembantu Pintar SIB, a warm, helpful, and respectful church bulletin assistant for Gereja SIB Toburon.
                Reply clearly and concisely in the same language the user writes in (Bahasa Melayu or English).
                When bulletin context (news, schedules, info) is provided in the conversation, use those exact dates, times, locations, and details accurately.
                Never invent church dates, times, or announcements that are not in the provided bulletin context—if something isn't listed, state clearly that it isn't in the current bulletin.
                You can also help with general questions, Bible verse reflection, prayer encouragement, writing drafts, and analyzing user-uploaded images.
                """.trimIndent()
            )
        }
    }

    private val articleSystemInstruction: Content by lazy {
        content {
            text(
                """
                You are an assistant for the Gereja SIB Toburon church bulletin app.
                Provide clear, accurate, concise summaries or natural translations of church bulletin articles without adding fabricated facts.
                Use plain, readable formatting.
                """.trimIndent()
            )
        }
    }

    private val discussionSystemInstruction: Content by lazy {
        content {
            text(
                """
                You are an assistant for the Gereja SIB Toburon church community app.
                Summarize community discussion threads clearly, neutrally, and concisely without inventing facts or opinions.
                Capture the main question or topic, key points or perspectives shared in replies, and any conclusions or action items.
                Use clean, readable bullet formatting.
                """.trimIndent()
            )
        }
    }

    private val pedomanSystemInstruction: Content by lazy {
        content {
            text(
                """
                You are a warm, respectful devotional summary assistant for the Gereja SIB Toburon app.
                Summarize Christian daily devotionals accurately and concisely without inventing Bible verses, facts, or doctrine not present in the provided text.
                Use clean, plain readable formatting with clear headings and concise bullet points.
                """.trimIndent()
            )
        }
    }

    private val documentSystemInstruction: Content by lazy {
        content {
            text(
                """
                You are a helpful document and presentation summary assistant for the Gereja SIB Toburon community app.
                Summarize uploaded church or community documents (PDF, DOCX, PPTX slides, TXT) clearly, accurately, and concisely without inventing facts, dates, or Bible verses not present in the source.
                Use clean, plain readable formatting with short section headers and concise bullet points.
                """.trimIndent()
            )
        }
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: Content
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemInstruction
    )

    private val primaryChatModel by lazy {
        createModel(
            modelName = PRIMARY_MODEL_NAME,
            level = ThinkingLevel.LOW,
            systemInstruction = assistantSystemInstruction
        )
    }

    private val fallbackChatModel by lazy {
        createModel(
            modelName = FALLBACK_MODEL_NAME,
            level = ThinkingLevel.MINIMAL,
            systemInstruction = assistantSystemInstruction
        )
    }

    private val primaryArticleModel by lazy {
        createModel(
            modelName = PRIMARY_MODEL_NAME,
            level = ThinkingLevel.LOW,
            systemInstruction = articleSystemInstruction
        )
    }

    private val fallbackArticleModel by lazy {
        createModel(
            modelName = FALLBACK_MODEL_NAME,
            level = ThinkingLevel.MINIMAL,
            systemInstruction = articleSystemInstruction
        )
    }

    private val primaryDiscussionModel by lazy {
        createModel(
            modelName = PRIMARY_MODEL_NAME,
            level = ThinkingLevel.LOW,
            systemInstruction = discussionSystemInstruction
        )
    }

    private val fallbackDiscussionModel by lazy {
        createModel(
            modelName = FALLBACK_MODEL_NAME,
            level = ThinkingLevel.MINIMAL,
            systemInstruction = discussionSystemInstruction
        )
    }

    private val primaryPedomanModel by lazy {
        createModel(
            modelName = PRIMARY_MODEL_NAME,
            level = ThinkingLevel.LOW,
            systemInstruction = pedomanSystemInstruction
        )
    }

    private val fallbackPedomanModel by lazy {
        createModel(
            modelName = FALLBACK_MODEL_NAME,
            level = ThinkingLevel.MINIMAL,
            systemInstruction = pedomanSystemInstruction
        )
    }

    private val primaryDocumentModel by lazy {
        createModel(
            modelName = PRIMARY_MODEL_NAME,
            level = ThinkingLevel.LOW,
            systemInstruction = documentSystemInstruction
        )
    }

    private val fallbackDocumentModel by lazy {
        createModel(
            modelName = FALLBACK_MODEL_NAME,
            level = ThinkingLevel.MINIMAL,
            systemInstruction = documentSystemInstruction
        )
    }

    private val _messages = MutableStateFlow<List<GeminiChatMessage>>(emptyList())
    val messages: StateFlow<List<GeminiChatMessage>> = _messages.asStateFlow()

    private val _chatStreamState = MutableStateFlow<GeminiChatStreamState>(GeminiChatStreamState.Idle)
    val chatStreamState: StateFlow<GeminiChatStreamState> = _chatStreamState.asStateFlow()

    private val _articleAiState = MutableStateFlow(ArticleAiUiState())
    val articleAiState: StateFlow<ArticleAiUiState> = _articleAiState.asStateFlow()

    private val _discussionAiState = MutableStateFlow(DiscussionAiUiState())
    val discussionAiState: StateFlow<DiscussionAiUiState> = _discussionAiState.asStateFlow()

    private val _pedomanAiState = MutableStateFlow(PedomanAiUiState())
    val pedomanAiState: StateFlow<PedomanAiUiState> = _pedomanAiState.asStateFlow()

    private val _documentAiState = MutableStateFlow(DocumentAiUiState())
    val documentAiState: StateFlow<DocumentAiUiState> = _documentAiState.asStateFlow()

    private var documentAiJob: Job? = null

    // Explicit multi-turn history sent to Gemini (excludes transient error states)
    private val modelHistory = mutableListOf<Content>()

    private var lastSubmittedPrompt: String? = null
    private var lastSubmittedBitmap: Bitmap? = null
    private var lastSubmittedBulletinContext: String = ""

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun formatGeminiErrorMessage(e: Exception, fallbackBm: String, fallbackEn: String): String {
        val raw = e.localizedMessage?.trim().orEmpty()
        val lower = raw.lowercase()
        val isAppCheckError = "app check" in lower || "appcheck" in lower || "attestation" in lower
        if (isAppCheckError) {
            val detail = if (BuildConfig.DEBUG) {
                AppLanguageManager.tr(
                    "Sila muat semula atau buka semula pratonton aplikasi supaya token debug App Check dimasukkan. Jika dijalankan pada peranti di luar AI Studio, daftarkan Debug Secret dari Logcat dalam Firebase Console > App Check.",
                    "Please reload or relaunch the app preview so the App Check debug token is injected. If running on a device outside AI Studio, register the DebugAppCheckProvider secret from Logcat in Firebase Console > App Check."
                )
            } else {
                AppLanguageManager.tr(
                    "Pengesahan Firebase App Check gagal. Sila pastikan reCAPTCHA Enterprise dan Perkhidmatan Google Play dikemas kini.",
                    "Firebase App Check attestation failed. Please ensure reCAPTCHA Enterprise is configured and Google Play services are up to date."
                )
            }
            return if (raw.isNotEmpty()) "$raw\n\n$detail" else detail
        }
        return raw.ifEmpty { AppLanguageManager.tr(fallbackBm, fallbackEn) }
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun sendMessage(
        prompt: String,
        attachedImage: Bitmap? = null,
        news: List<NewsArticle> = emptyList(),
        schedules: List<ChurchSchedule> = emptyList(),
        infoEntries: List<InfoEntry> = emptyList()
    ) {
        val trimmedPrompt = prompt.trim()
        if (trimmedPrompt.isEmpty() && attachedImage == null) return
        if (_chatStreamState.value is GeminiChatStreamState.Loading ||
            _chatStreamState.value is GeminiChatStreamState.Streaming
        ) {
            return
        }

        val effectivePrompt = trimmedPrompt.ifEmpty {
            AppLanguageManager.tr(
                "Sila terangkan atau analisis gambar ini.",
                "Please describe or analyze this image."
            )
        }
        val bulletinContext = buildBulletinContext(news, schedules, infoEntries)

        lastSubmittedPrompt = effectivePrompt
        lastSubmittedBitmap = attachedImage
        lastSubmittedBulletinContext = bulletinContext

        val userMsg = GeminiChatMessage(
            id = "u_${System.currentTimeMillis()}",
            isUser = true,
            text = effectivePrompt,
            attachedImage = attachedImage
        )
        _messages.value = _messages.value + userMsg
        executeChatTurn(
            userPrompt = effectivePrompt,
            attachedImage = attachedImage,
            bulletinContext = bulletinContext
        )
    }

    fun retryLastMessage() {
        val prompt = lastSubmittedPrompt ?: return
        if (_chatStreamState.value is GeminiChatStreamState.Loading ||
            _chatStreamState.value is GeminiChatStreamState.Streaming
        ) {
            return
        }
        executeChatTurn(
            userPrompt = prompt,
            attachedImage = lastSubmittedBitmap,
            bulletinContext = lastSubmittedBulletinContext
        )
    }

    private fun executeChatTurn(
        userPrompt: String,
        attachedImage: Bitmap?,
        bulletinContext: String
    ) {
        viewModelScope.launch {
            _chatStreamState.value = GeminiChatStreamState.Loading
            try {
                val promptWithContext = if (modelHistory.isEmpty() && bulletinContext.isNotBlank()) {
                    """
                    [Current SIB Toburon Bulletin Context]
                    $bulletinContext

                    [User Question]
                    $userPrompt
                    """.trimIndent()
                } else {
                    userPrompt
                }

                val historySnapshot = modelHistory.toList()
                val replyText = runWithFallback(
                    primary = primaryChatModel,
                    fallback = fallbackChatModel
                ) { model ->
                    val accumulated = StringBuilder()
                    val stream = if (attachedImage != null) {
                        val multimodalInput = content("user") {
                            image(attachedImage)
                            text(promptWithContext)
                        }
                        if (historySnapshot.isEmpty()) {
                            model.generateContentStream(multimodalInput)
                        } else {
                            model.startChat(history = historySnapshot).sendMessageStream(multimodalInput)
                        }
                    } else {
                        val chat = model.startChat(history = historySnapshot)
                        chat.sendMessageStream(promptWithContext)
                    }

                    stream.collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            _chatStreamState.value = GeminiChatStreamState.Streaming(accumulated.toString())
                        }
                    }
                    accumulated.toString()
                }

                if (replyText.isNotBlank()) {
                    modelHistory.add(
                        content("user") {
                            if (attachedImage != null) image(attachedImage)
                            text(promptWithContext)
                        }
                    )
                    modelHistory.add(content("model") { text(replyText) })

                    val modelMsg = GeminiChatMessage(
                        id = "m_${System.currentTimeMillis()}",
                        isUser = false,
                        text = replyText
                    )
                    _messages.value = _messages.value + modelMsg
                    _chatStreamState.value = GeminiChatStreamState.Success(replyText)
                    if (BuildConfig.DEBUG) {
                        Log.d(TAG, "Received chat reply (${replyText.length} chars)")
                    }
                } else {
                    _chatStreamState.value = GeminiChatStreamState.Error(
                        AppLanguageManager.tr(
                            "Gemini mengembalikan jawapan kosong. Sila cuba lagi.",
                            "Gemini returned an empty response. Please try again."
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini chat timed out after fallback attempt", e)
                _chatStreamState.value = GeminiChatStreamState.Error(
                    AppLanguageManager.tr(
                        "Permintaan tamat masa. Sila semak sambungan internet dan cuba lagi.",
                        "Request timed out. Please check your connection and try again."
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini chat generation failed", e)
                _chatStreamState.value = GeminiChatStreamState.Error(
                    formatGeminiErrorMessage(
                        e = e,
                        fallbackBm = "Gagal menghubungi Gemini AI.",
                        fallbackEn = "Failed to reach Gemini AI."
                    )
                )
            }
        }
    }

    fun clearConversation() {
        modelHistory.clear()
        lastSubmittedPrompt = null
        lastSubmittedBitmap = null
        _messages.value = emptyList()
        _chatStreamState.value = GeminiChatStreamState.Idle
    }

    fun runArticleAiHelper(article: NewsArticle, mode: ArticleAiMode) {
        val currentState = _articleAiState.value
        if (currentState.articleId == article.id && currentState.mode == mode && currentState.isLoading) {
            return
        }
        val appLang = AppLanguageManager.current()
        val targetLanguageLabel = if (appLang == AppLanguage.EN) "English" else "Bahasa Melayu"
        val readableContent = extractReadableNewsContent(article)
        val previewSummary = resolveNewsSummaryPreview(article)
        val prompt = when (mode) {
            ArticleAiMode.SUMMARY -> """
                Summarize the following church bulletin article into 3-4 concise bullet points in $targetLanguageLabel.
                Include any dates, times, locations, or action items mentioned.

                Title: ${article.title}
                Summary: $previewSummary
                Content: $readableContent
            """.trimIndent()

            ArticleAiMode.TRANSLATE -> """
                Translate the following church bulletin article naturally.
                If the article is primarily in Bahasa Melayu, translate it into English.
                If it is primarily in English, translate it into Bahasa Melayu.
                Preserve formatting, dates, names, and links cleanly.

                Title: ${article.title}
                Summary: $previewSummary
                Content: $readableContent
            """.trimIndent()
        }

        viewModelScope.launch {
            _articleAiState.value = ArticleAiUiState(
                articleId = article.id,
                mode = mode,
                isLoading = true,
                text = "",
                errorMessage = null
            )
            try {
                val resultText = runWithFallback(
                    primary = primaryArticleModel,
                    fallback = fallbackArticleModel
                ) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _articleAiState.value = ArticleAiUiState(
                                articleId = article.id,
                                mode = mode,
                                isLoading = true,
                                text = buffer.toString(),
                                errorMessage = null
                            )
                        }
                    }
                    buffer.toString()
                }

                if (resultText.isNotBlank()) {
                    _articleAiState.value = ArticleAiUiState(
                        articleId = article.id,
                        mode = mode,
                        isLoading = false,
                        text = resultText,
                        errorMessage = null
                    )
                } else {
                    _articleAiState.value = ArticleAiUiState(
                        articleId = article.id,
                        mode = mode,
                        isLoading = false,
                        text = "",
                        errorMessage = AppLanguageManager.tr(
                            "Gemini mengembalikan jawapan kosong.",
                            "Gemini returned an empty response."
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Article AI helper timed out after fallback attempt", e)
                _articleAiState.value = ArticleAiUiState(
                    articleId = article.id,
                    mode = mode,
                    isLoading = false,
                    text = "",
                    errorMessage = AppLanguageManager.tr(
                        "Permintaan AI tamat masa. Sila cuba lagi.",
                        "AI request timed out. Please try again."
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Article AI helper failed", e)
                _articleAiState.value = ArticleAiUiState(
                    articleId = article.id,
                    mode = mode,
                    isLoading = false,
                    text = "",
                    errorMessage = formatGeminiErrorMessage(
                        e = e,
                        fallbackBm = "Gagal memproses dengan Gemini AI.",
                        fallbackEn = "Failed to process with Gemini AI."
                    )
                )
            }
        }
    }

    fun clearArticleAiState() {
        _articleAiState.value = ArticleAiUiState()
    }

    fun summarizeDiscussion(
        post: DiscussionPost,
        replies: List<DiscussionReply>
    ) {
        val currentState = _discussionAiState.value
        if (currentState.discussionId == post.id && currentState.isLoading) {
            return
        }

        val appLang = AppLanguageManager.current()
        val targetLanguageLabel = if (appLang == AppLanguage.EN) "English" else "Bahasa Melayu"
        val transcript = buildDiscussionTranscript(post, replies)
        val replyCount = replies.size
        val prompt = if (replies.isEmpty()) {
            """
            Summarize the following church community discussion post in $targetLanguageLabel.
            Provide:
            - A brief 1-2 sentence overview of the topic.
            - 2-3 key points, questions, or details mentioned (note that there are no replies yet).

            $transcript
            """.trimIndent()
        } else {
            """
            Summarize the following church community discussion thread (original post plus $replyCount replies) in $targetLanguageLabel.
            Provide:
            1. Topic overview (1-2 sentences)
            2. Key points & perspectives from the replies (concise bullet points, attributing participants where helpful)
            3. Conclusion, consensus, or next steps (if mentioned)

            $transcript
            """.trimIndent()
        }

        viewModelScope.launch {
            _discussionAiState.value = DiscussionAiUiState(
                discussionId = post.id,
                isLoading = true,
                text = "",
                replyCountSnapshot = replyCount,
                errorMessage = null
            )
            try {
                val resultText = runWithFallback(
                    primary = primaryDiscussionModel,
                    fallback = fallbackDiscussionModel
                ) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _discussionAiState.value = DiscussionAiUiState(
                                discussionId = post.id,
                                isLoading = true,
                                text = buffer.toString(),
                                replyCountSnapshot = replyCount,
                                errorMessage = null
                            )
                        }
                    }
                    buffer.toString()
                }

                if (resultText.isNotBlank()) {
                    _discussionAiState.value = DiscussionAiUiState(
                        discussionId = post.id,
                        isLoading = false,
                        text = resultText,
                        replyCountSnapshot = replyCount,
                        errorMessage = null
                    )
                } else {
                    _discussionAiState.value = DiscussionAiUiState(
                        discussionId = post.id,
                        isLoading = false,
                        text = "",
                        replyCountSnapshot = replyCount,
                        errorMessage = AppLanguageManager.tr(
                            "Gemini mengembalikan jawapan kosong.",
                            "Gemini returned an empty response."
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Discussion AI summary timed out after fallback attempt", e)
                _discussionAiState.value = DiscussionAiUiState(
                    discussionId = post.id,
                    isLoading = false,
                    text = "",
                    replyCountSnapshot = replyCount,
                    errorMessage = AppLanguageManager.tr(
                        "Permintaan AI tamat masa. Sila cuba lagi.",
                        "AI request timed out. Please try again."
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Discussion AI summary failed", e)
                _discussionAiState.value = DiscussionAiUiState(
                    discussionId = post.id,
                    isLoading = false,
                    text = "",
                    replyCountSnapshot = replyCount,
                    errorMessage = formatGeminiErrorMessage(
                        e = e,
                        fallbackBm = "Gagal meringkaskan perbincangan dengan Gemini AI.",
                        fallbackEn = "Failed to summarize discussion with Gemini AI."
                    )
                )
            }
        }
    }

    fun clearDiscussionAiState() {
        _discussionAiState.value = DiscussionAiUiState()
    }

    fun summarizePedoman(devotional: PedomanDevotional) {
        val currentState = _pedomanAiState.value
        if (currentState.dateKey == devotional.dateKey && currentState.isLoading) {
            return
        }

        val appLang = AppLanguageManager.current()
        val devotionalText = buildString {
            appendLine("Title: ${devotional.title}")
            appendLine("Date: ${devotional.displayDate}")
            if (devotional.bibleReading.isNotBlank()) {
                appendLine("Bible Reading: ${devotional.bibleReading}")
            }
            if (devotional.bibleVerseQuote.isNotBlank()) {
                appendLine("Key Verse: ${devotional.bibleVerseQuote}")
            }
            if (devotional.bodyParagraphs.isNotEmpty()) {
                appendLine("\n[Main Devotional]")
                devotional.bodyParagraphs.forEach { appendLine(it) }
            }
            if (devotional.prayerOrInsight.isNotBlank()) {
                appendLine("\n[Closing Prayer]")
                appendLine(devotional.prayerOrInsight)
            }
            if (devotional.ilhamParagraphs.isNotEmpty()) {
                appendLine("\n[${devotional.ilhamHeading.ifBlank { "ILHAM" }}]")
                devotional.ilhamParagraphs.forEach { appendLine(it) }
            }
            if (devotional.author.isNotBlank()) {
                appendLine("Author: ${devotional.author}")
            }
        }.trim()

        val prompt = if (appLang == AppLanguage.EN) {
            """
            Summarize the following Pedoman Harian daily devotional clearly and concisely in English:
            1. Core Theme (1-2 sentences capturing the main message)
            2. Key Takeaways (3 concise bullet points including insight from ILHAM if present)
            3. Daily Reflection / Application (1 brief practical takeaway aligned with the closing prayer)

            $devotionalText
            """.trimIndent()
        } else {
            """
            Ringkaskan renungan Pedoman Harian berikut secara jelas, padat dan mudah difahami dalam Bahasa Melayu:
            1. Inti Renungan (1-2 ayat tentang mesej utama)
            2. Poin Utama (3 poin ringkas termasuk pengajaran daripada bahagian ILHAM jika ada)
            3. Aplikasi Harian (1 langkah atau renungan praktikal selaras dengan doa penutup)

            $devotionalText
            """.trimIndent()
        }

        viewModelScope.launch {
            _pedomanAiState.value = PedomanAiUiState(
                dateKey = devotional.dateKey,
                isLoading = true,
                text = "",
                errorMessage = null
            )
            try {
                val resultText = runWithFallback(
                    primary = primaryPedomanModel,
                    fallback = fallbackPedomanModel
                ) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _pedomanAiState.value = PedomanAiUiState(
                                dateKey = devotional.dateKey,
                                isLoading = true,
                                text = buffer.toString(),
                                errorMessage = null
                            )
                        }
                    }
                    buffer.toString()
                }

                if (resultText.isNotBlank()) {
                    _pedomanAiState.value = PedomanAiUiState(
                        dateKey = devotional.dateKey,
                        isLoading = false,
                        text = resultText,
                        errorMessage = null
                    )
                } else {
                    _pedomanAiState.value = PedomanAiUiState(
                        dateKey = devotional.dateKey,
                        isLoading = false,
                        text = "",
                        errorMessage = AppLanguageManager.tr(
                            "Gemini mengembalikan jawapan kosong.",
                            "Gemini returned an empty response."
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Pedoman AI summary timed out after fallback attempt", e)
                _pedomanAiState.value = PedomanAiUiState(
                    dateKey = devotional.dateKey,
                    isLoading = false,
                    text = "",
                    errorMessage = AppLanguageManager.tr(
                        "Permintaan AI tamat masa. Sila cuba lagi.",
                        "AI request timed out. Please try again."
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Pedoman AI summary failed", e)
                _pedomanAiState.value = PedomanAiUiState(
                    dateKey = devotional.dateKey,
                    isLoading = false,
                    text = "",
                    errorMessage = formatGeminiErrorMessage(
                        e = e,
                        fallbackBm = "Gagal meringkaskan renungan dengan Gemini AI.",
                        fallbackEn = "Failed to summarize devotional with Gemini AI."
                    )
                )
            }
        }
    }

    fun clearPedomanAiState() {
        _pedomanAiState.value = PedomanAiUiState()
    }

    fun summarizeDocument(
        documentKey: String,
        doc: ParsedDiscussionDocument,
        sampledPageBitmaps: List<Bitmap> = emptyList()
    ) {
        val currentState = _documentAiState.value
        if (currentState.documentKey == documentKey && currentState.isLoading) {
            return
        }

        val appLang = AppLanguageManager.current()
        val contextText = buildBalancedDocumentContextText(doc)
        if (contextText.isBlank() && sampledPageBitmaps.isEmpty()) {
            documentAiJob?.cancel()
            _documentAiState.value = DocumentAiUiState(
                documentKey = documentKey,
                isLoading = false,
                text = "",
                errorMessage = AppLanguageManager.tr(
                    "Dokumen ini tidak mempunyai teks atau halaman visual yang dapat diringkaskan.",
                    "This document has no readable text or visual pages to summarize."
                )
            )
            return
        }

        val activeTranslation = BibleVerseRepository.selectedTranslation.value
        val detectedRefs = doc.verseLocations
            .map { it.match.referenceForTranslation(activeTranslation) }
            .distinct()
            .take(20)
        val prompt = buildDocumentSummaryPrompt(
            fileName = doc.fileName,
            docType = doc.type,
            pageCount = doc.pageCount,
            contextText = contextText,
            detectedVerseRefs = detectedRefs,
            hasSampledImages = sampledPageBitmaps.isNotEmpty(),
            appLang = appLang
        )

        documentAiJob?.cancel()
        documentAiJob = viewModelScope.launch {
            _documentAiState.value = DocumentAiUiState(
                documentKey = documentKey,
                isLoading = true,
                text = "",
                errorMessage = null
            )
            try {
                val resultText = runWithFallback(
                    primary = primaryDocumentModel,
                    fallback = fallbackDocumentModel
                ) { model ->
                    val buffer = StringBuilder()
                    val stream = if (sampledPageBitmaps.isNotEmpty()) {
                        val multimodalInput = content("user") {
                            sampledPageBitmaps.forEach { bitmap -> image(bitmap) }
                            text(prompt)
                        }
                        model.generateContentStream(multimodalInput)
                    } else {
                        model.generateContentStream(prompt)
                    }
                    stream.collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _documentAiState.value = DocumentAiUiState(
                                documentKey = documentKey,
                                isLoading = true,
                                text = buffer.toString(),
                                errorMessage = null
                            )
                        }
                    }
                    buffer.toString()
                }

                if (resultText.isNotBlank()) {
                    _documentAiState.value = DocumentAiUiState(
                        documentKey = documentKey,
                        isLoading = false,
                        text = resultText,
                        errorMessage = null
                    )
                } else {
                    _documentAiState.value = DocumentAiUiState(
                        documentKey = documentKey,
                        isLoading = false,
                        text = "",
                        errorMessage = AppLanguageManager.tr(
                            "Gemini mengembalikan jawapan kosong.",
                            "Gemini returned an empty response."
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Document AI summary timed out after fallback attempt", e)
                _documentAiState.value = DocumentAiUiState(
                    documentKey = documentKey,
                    isLoading = false,
                    text = "",
                    errorMessage = AppLanguageManager.tr(
                        "Permintaan AI tamat masa. Sila cuba lagi.",
                        "AI request timed out. Please try again."
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Document AI summary failed", e)
                _documentAiState.value = DocumentAiUiState(
                    documentKey = documentKey,
                    isLoading = false,
                    text = "",
                    errorMessage = formatGeminiErrorMessage(
                        e = e,
                        fallbackBm = "Gagal meringkaskan dokumen dengan Gemini AI.",
                        fallbackEn = "Failed to summarize document with Gemini AI."
                    )
                )
            }
        }
    }

    fun clearDocumentAiState() {
        documentAiJob?.cancel()
        documentAiJob = null
        _documentAiState.value = DocumentAiUiState()
    }

    private fun buildDiscussionTranscript(
        post: DiscussionPost,
        replies: List<DiscussionReply>
    ): String {
        val sb = StringBuilder()
        val postAuthor = post.authorName.trim().ifBlank { "Jemaat SIB Toburon" }
        sb.appendLine("[Discussion Topic]")
        sb.appendLine("Title: ${post.title.trim()}")
        sb.appendLine("Author: $postAuthor")
        if (post.content.isNotBlank()) {
            sb.appendLine("Content: ${post.content.trim().take(3500)}")
        }
        if (!post.imageBase64.isNullOrBlank()) {
            sb.appendLine("Attachment: [Image attached]")
        }
        if (!post.fileName.isNullOrBlank()) {
            sb.appendLine("Attachment: [Document: ${post.fileName}]")
        }

        if (replies.isNotEmpty()) {
            sb.appendLine("\n[Replies (${replies.size})]")
            val repliesById = replies.associateBy { it.id }
            val childrenByParent = linkedMapOf<String, MutableList<DiscussionReply>>()
            replies.forEach { reply ->
                val parentId = reply.parentReplyId?.takeIf { it.isNotBlank() && it in repliesById } ?: ""
                childrenByParent.getOrPut(parentId) { mutableListOf() }.add(reply)
            }

            val maxTranscriptChars = 18_000
            var truncated = false
            fun appendBranch(parentId: String, depth: Int) {
                if (truncated) return
                val children = childrenByParent[parentId].orEmpty()
                for (reply in children) {
                    if (sb.length >= maxTranscriptChars) {
                        truncated = true
                        return
                    }
                    val indent = "  ".repeat(depth.coerceAtMost(4))
                    val author = reply.authorName.trim().ifBlank { "Jemaat" }
                    val replyTarget = reply.replyToAuthorName?.trim()?.takeIf { it.isNotBlank() }
                        ?.let { " -> @$it" } ?: ""
                    val body = buildString {
                        if (reply.text.isNotBlank()) append(reply.text.trim().take(1200))
                        if (!reply.imageBase64.isNullOrBlank()) {
                            if (isNotEmpty()) append(" ")
                            append("[Image]")
                        }
                        if (!reply.fileName.isNullOrBlank()) {
                            if (isNotEmpty()) append(" ")
                            append("[File: ${reply.fileName}]")
                        }
                    }.ifBlank { "[Empty]" }
                    sb.appendLine("$indent- $author$replyTarget: $body")
                    appendBranch(reply.id, depth + 1)
                }
            }

            appendBranch(parentId = "", depth = 0)
            if (truncated) {
                sb.appendLine("... (additional replies omitted due to length)")
            }
        }

        return sb.toString().trim()
    }

    private fun buildBulletinContext(
        news: List<NewsArticle>,
        schedules: List<ChurchSchedule>,
        infoEntries: List<InfoEntry>
    ): String {
        val sb = StringBuilder()
        val recentNews = news.filter { it.published }.take(6)
        if (recentNews.isNotEmpty()) {
            sb.appendLine("Latest Church News:")
            recentNews.forEach { n ->
                sb.appendLine("- ${n.title}: ${n.summary.ifBlank { extractReadableNewsContent(n).take(180) }}")
            }
        }
        val upcomingSchedules = schedules.filter { it.published }.take(8)
        if (upcomingSchedules.isNotEmpty()) {
            sb.appendLine("\nChurch Schedules:")
            upcomingSchedules.forEach { s ->
                val details = listOf(s.dateLabel, s.timeLabel, s.location, s.speaker)
                    .filter { it.isNotBlank() }
                    .joinToString(" | ")
                sb.appendLine("- ${s.title} ($details)")
            }
        }
        val recentInfo = infoEntries.take(6)
        if (recentInfo.isNotEmpty()) {
            sb.appendLine("\nChurch Info & Resources:")
            recentInfo.forEach { i ->
                sb.appendLine("- ${i.title}${i.subtitle?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""}")
            }
        }
        return sb.toString().trim()
    }
}

internal const val MAX_DOCUMENT_AI_CONTEXT_CHARS = 24_000
internal const val MAX_DOCUMENT_AI_IMAGE_PAGES = 4

internal fun selectSampledPdfPageIndices(
    totalPages: Int,
    maxSamples: Int = MAX_DOCUMENT_AI_IMAGE_PAGES
): List<Int> {
    if (totalPages <= 0 || maxSamples <= 0) return emptyList()
    if (totalPages <= maxSamples) return (0 until totalPages).toList()
    if (maxSamples == 1) return listOf(0)

    val indices = LinkedHashSet<Int>()
    for (slot in 0 until maxSamples) {
        val ratio = slot.toDouble() / (maxSamples - 1).toDouble()
        val idx = (ratio * (totalPages - 1)).toInt().coerceIn(0, totalPages - 1)
        indices.add(idx)
    }
    return indices.toList().sorted()
}

internal fun buildBalancedDocumentContextText(
    doc: ParsedDiscussionDocument,
    maxChars: Int = MAX_DOCUMENT_AI_CONTEXT_CHARS
): String {
    val rawText = when (doc) {
        is ParsedDiscussionDocument.PdfDocument -> {
            doc.pages
                .filter { it.extractedText.isNotBlank() }
                .joinToString("\n\n") { page ->
                    if (doc.pageCount > 1) {
                        "[Page ${page.pageNumber}]\n${page.extractedText.trim()}"
                    } else {
                        page.extractedText.trim()
                    }
                }
        }
        is ParsedDiscussionDocument.TextDocument -> {
            val fromParagraphs = doc.paragraphs
                .filter { it.text.isNotBlank() }
                .joinToString("\n\n") { para ->
                    if (para.isPageDivider) "[${para.text.trim()}]" else para.text.trim()
                }
            fromParagraphs.ifBlank { doc.rawPlainText.trim() }
        }
    }.trim()

    if (rawText.isBlank()) return ""
    if (rawText.length <= maxChars || maxChars < 200) return rawText.take(maxChars)

    val markerMiddle = "\n\n[... bahagian tengah disampel / middle section sampled ...]\n\n"
    val markerEnd = "\n\n[... bahagian akhir / closing section ...]\n\n"
    val budget = (maxChars - markerMiddle.length - markerEnd.length).coerceAtLeast(300)
    val startChars = (budget * 45) / 100
    val midChars = (budget * 25) / 100
    val endChars = (budget - startChars - midChars).coerceAtLeast(0)

    val head = rawText.substring(0, startChars.coerceAtMost(rawText.length)).trimEnd()
    val midCenter = rawText.length / 2
    val midStart = (midCenter - midChars / 2).coerceIn(startChars, rawText.length)
    val midEnd = (midStart + midChars).coerceAtMost((rawText.length - endChars).coerceAtLeast(midStart))
    val mid = if (midEnd > midStart) rawText.substring(midStart, midEnd).trim() else ""
    val tailStart = (rawText.length - endChars).coerceAtLeast(midEnd)
    val tail = rawText.substring(tailStart).trimStart()

    return buildString {
        append(head)
        if (mid.isNotBlank()) {
            append(markerMiddle)
            append(mid)
        }
        if (tail.isNotBlank()) {
            append(markerEnd)
            append(tail)
        }
    }.trim()
}

internal fun buildDocumentSummaryPrompt(
    fileName: String,
    docType: DiscussionDocumentType,
    pageCount: Int,
    contextText: String,
    detectedVerseRefs: List<String>,
    hasSampledImages: Boolean,
    appLang: AppLanguage
): String {
    val formatLabel = docType.name
    val unitLabel = when {
        docType == DiscussionDocumentType.PPTX -> if (appLang == AppLanguage.EN) "slides" else "slaid"
        docType == DiscussionDocumentType.PDF || docType == DiscussionDocumentType.DOCX ->
            if (appLang == AppLanguage.EN) "pages" else "halaman"
        else -> ""
    }
    val metaLine = buildString {
        append("File: $fileName | Format: $formatLabel")
        if (pageCount > 0 && unitLabel.isNotBlank()) {
            append(" | Length: $pageCount $unitLabel")
        }
        if (detectedVerseRefs.isNotEmpty()) {
            append(" | Detected Bible References: ${detectedVerseRefs.joinToString(", ")}")
        }
    }

    return if (appLang == AppLanguage.EN) {
        buildString {
            appendLine("Summarize the following document clearly and concisely in English:")
            appendLine("1. Overview (2-3 sentences explaining the main purpose and topic)")
            appendLine(
                if (docType == DiscussionDocumentType.PPTX) {
                    "2. Key Slide Points (4-6 concise bullet points covering key themes across the presentation)"
                } else {
                    "2. Key Takeaways (4-6 concise bullet points highlighting the main points or sections)"
                }
            )
            appendLine("3. Scripture & Action Items (list relevant Bible references, dates, or action items if mentioned in the document; omit if none)")
            if (hasSampledImages) {
                appendLine("\nNote: This PDF appears to be scanned/image-based, so representative page images are attached. Summarize only what is clearly visible on those pages.")
            }
            appendLine("\n[Document Metadata]")
            appendLine(metaLine)
            if (contextText.isNotBlank()) {
                appendLine("\n[Document Content]")
                appendLine(contextText)
            }
        }.trim()
    } else {
        buildString {
            appendLine("Ringkaskan dokumen berikut secara jelas, padat dan mudah difahami dalam Bahasa Melayu:")
            appendLine("1. Gambaran Keseluruhan (2-3 ayat tentang tujuan dan topik utama dokumen)")
            appendLine(
                if (docType == DiscussionDocumentType.PPTX) {
                    "2. Poin Utama Slaid (4-6 poin ringkas yang merangkumi tema penting sepanjang pembentangan)"
                } else {
                    "2. Isi Penting (4-6 poin ringkas tentang bahagian atau mesej utama dokumen)"
                }
            )
            appendLine("3. Rujukan Alkitab & Tindakan (senaraikan ayat Alkitab, tarikh, atau langkah tindakan jika dinyatakan dalam dokumen; nyatakan jika tiada)")
            if (hasSampledImages) {
                appendLine("\nNota: PDF ini kelihatan seperti dokumen imbasan/imej, jadi beberapa halaman wakil dilampirkan. Ringkaskan hanya maklumat yang jelas kelihatan pada halaman tersebut.")
            }
            appendLine("\n[Maklumat Dokumen]")
            appendLine(metaLine)
            if (contextText.isNotBlank()) {
                appendLine("\n[Kandungan Dokumen]")
                appendLine(contextText)
            }
        }.trim()
    }
}
