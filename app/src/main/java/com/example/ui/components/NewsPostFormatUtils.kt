package com.example.ui.components

import com.example.data.NewsArticle
import com.example.data.NewsCategory
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppLanguageManager

enum class NewsPostFormatType(
    val code: String,
    val labelMs: String,
    val labelEn: String,
    val shortLabelMs: String,
    val shortLabelEn: String,
    val subtitleMs: String,
    val subtitleEn: String,
    val headerMarker: String
) {
    NEWS_ANNOUNCEMENT(
        code = "NEWS_ANNOUNCEMENT",
        labelMs = "Berita / Pengumuman",
        labelEn = "News / Announcement",
        shortLabelMs = "Berita & Warta",
        shortLabelEn = "News & Notice",
        subtitleMs = "Warta rasmi, acara & makluman jemaat",
        subtitleEn = "Official bulletin, events & church alerts",
        headerMarker = "📰 *WARTA & PENGUMUMAN*"
    ),
    DEVOTIONAL(
        code = "DEVOTIONAL",
        labelMs = "Renungan",
        labelEn = "Devotional",
        shortLabelMs = "Renungan",
        shortLabelEn = "Devotional",
        subtitleMs = "Ayat Alkitab, renungan & doa penutup",
        subtitleEn = "Scripture reading, reflection & prayer",
        headerMarker = "📖 *RENUNGAN ROHANI*"
    ),
    OTHERS(
        code = "OTHERS",
        labelMs = "Lain-lain",
        labelEn = "Others",
        shortLabelMs = "Sorotan Komuniti",
        shortLabelEn = "Community Post",
        subtitleMs = "Kesaksian, fokus komuniti & info bebas",
        subtitleEn = "Testimonies, highlights & general updates",
        headerMarker = "✨ *SIARAN KOMUNITI*"
    );

    fun localizedLabel(lang: AppLanguage = AppLanguageManager.current()): String =
        if (lang == AppLanguage.EN) labelEn else labelMs

    fun localizedShortLabel(lang: AppLanguage = AppLanguageManager.current()): String =
        if (lang == AppLanguage.EN) shortLabelEn else shortLabelMs

    fun localizedSubtitle(lang: AppLanguage = AppLanguageManager.current()): String =
        if (lang == AppLanguage.EN) subtitleEn else subtitleMs

    fun suggestedCategoryCode(): String = when (this) {
        NEWS_ANNOUNCEMENT -> NewsCategory.PENGUMUMAN.code
        DEVOTIONAL -> NewsCategory.RENUNGAN.code
        OTHERS -> NewsCategory.PELAYANAN.code
    }
}

data class NewsPostStructuredData(
    val formatType: NewsPostFormatType,
    val isStructured: Boolean = false,
    // News / Announcement fields
    val highlightTag: String = "",
    val eventDateTime: String = "",
    val eventLocation: String = "",
    val actionNote: String = "",
    // Devotional fields
    val scriptureRef: String = "",
    val scriptureQuote: String = "",
    val keyTakeaway: String = "",
    val closingPrayer: String = "",
    // Others fields
    val topicTag: String = "",
    val highlightIntro: String = "",
    val keyPoints: List<String> = emptyList(),
    val footnote: String = "",
    // Shared main body
    val body: String = ""
)

private const val PREFIX_HIGHLIGHT_TAG = "🏷️ *Sorotan*:"
private const val PREFIX_EVENT_DATE = "🗓️ *Tarikh / Masa*:"
private const val PREFIX_EVENT_LOCATION = "📍 *Lokasi / Sasaran*:"
private const val PREFIX_ACTION_NOTE = "✅ *Tindakan*:"
private const val PREFIX_SCRIPTURE_REF = "📜 *Bacaan Alkitab*:"
private const val PREFIX_TOPIC_TAG = "🔖 *Topik*:"
private const val PREFIX_FOOTNOTE = "ℹ️ *Nota Tambahan*:"

private const val BLOCK_FOCUS_INTRO = "💬 *Fokus Utama*"
private const val BLOCK_SCRIPTURE_QUOTE = "❝ *Ayat Kunci*"
private const val BLOCK_KEY_POINTS = "📌 *Perkara Penting*"
private const val BLOCK_NEWS_BODY = "📝 *Butiran Penuh*"
private const val BLOCK_DEVOTIONAL_BODY = "🕊️ *Renungan*"
private const val BLOCK_OTHERS_BODY = "📄 *Kandungan*"
private const val BLOCK_KEY_TAKEAWAY = "💡 *Aplikasi Iman*"
private const val BLOCK_CLOSING_PRAYER = "🙏 *Doa Penutup*"

private enum class ParseSection {
    NONE,
    FOCUS_INTRO,
    SCRIPTURE_QUOTE,
    KEY_POINTS,
    BODY,
    KEY_TAKEAWAY,
    CLOSING_PRAYER
}

fun buildStructuredNewsContent(data: NewsPostStructuredData): String {
    val cleanBody = data.body.trim()
    return when (data.formatType) {
        NewsPostFormatType.NEWS_ANNOUNCEMENT -> buildList {
            add(NewsPostFormatType.NEWS_ANNOUNCEMENT.headerMarker)
            val metaLines = buildList {
                data.highlightTag.trim().takeIf { it.isNotEmpty() }?.let { add("$PREFIX_HIGHLIGHT_TAG $it") }
                data.eventDateTime.trim().takeIf { it.isNotEmpty() }?.let { add("$PREFIX_EVENT_DATE $it") }
                data.eventLocation.trim().takeIf { it.isNotEmpty() }?.let { add("$PREFIX_EVENT_LOCATION $it") }
                data.actionNote.trim().takeIf { it.isNotEmpty() }?.let { add("$PREFIX_ACTION_NOTE $it") }
            }
            if (metaLines.isNotEmpty()) add(metaLines.joinToString("\n"))
            if (cleanBody.isNotEmpty()) add("$BLOCK_NEWS_BODY\n$cleanBody")
        }.joinToString("\n\n")

        NewsPostFormatType.DEVOTIONAL -> buildList {
            add(NewsPostFormatType.DEVOTIONAL.headerMarker)
            data.scriptureRef.trim().takeIf { it.isNotEmpty() }?.let {
                add("$PREFIX_SCRIPTURE_REF $it")
            }
            data.scriptureQuote.trim().takeIf { it.isNotEmpty() }?.let {
                add("$BLOCK_SCRIPTURE_QUOTE\n$it")
            }
            if (cleanBody.isNotEmpty()) {
                add("$BLOCK_DEVOTIONAL_BODY\n$cleanBody")
            }
            data.keyTakeaway.trim().takeIf { it.isNotEmpty() }?.let {
                add("$BLOCK_KEY_TAKEAWAY\n$it")
            }
            data.closingPrayer.trim().takeIf { it.isNotEmpty() }?.let {
                add("$BLOCK_CLOSING_PRAYER\n$it")
            }
        }.joinToString("\n\n")

        NewsPostFormatType.OTHERS -> buildList {
            add(NewsPostFormatType.OTHERS.headerMarker)
            data.topicTag.trim().takeIf { it.isNotEmpty() }?.let {
                add("$PREFIX_TOPIC_TAG $it")
            }
            data.highlightIntro.trim().takeIf { it.isNotEmpty() }?.let {
                add("$BLOCK_FOCUS_INTRO\n$it")
            }
            val cleanPoints = data.keyPoints.map { it.trim().removePrefix("•").removePrefix("-").trim() }.filter { it.isNotEmpty() }
            if (cleanPoints.isNotEmpty()) {
                add("$BLOCK_KEY_POINTS\n${cleanPoints.joinToString("\n") { "• $it" }}")
            }
            if (cleanBody.isNotEmpty()) {
                add("$BLOCK_OTHERS_BODY\n$cleanBody")
            }
            data.footnote.trim().takeIf { it.isNotEmpty() }?.let {
                add("$PREFIX_FOOTNOTE $it")
            }
        }.joinToString("\n\n")
    }
}

fun inferLegacyPostFormat(categoryCode: String): NewsPostFormatType {
    val normalized = categoryCode.trim().uppercase()
    return when {
        normalized == NewsCategory.RENUNGAN.code || normalized.contains("DEVOTIONAL") || normalized.contains("RENUNGAN") ->
            NewsPostFormatType.DEVOTIONAL
        normalized == NewsCategory.WARTA.code || normalized == NewsCategory.PENGUMUMAN.code ||
            normalized.contains("NEWS") || normalized.contains("ANNOUNCEMENT") ->
            NewsPostFormatType.NEWS_ANNOUNCEMENT
        else -> NewsPostFormatType.OTHERS
    }
}

fun parseNewsPostFormat(article: NewsArticle): NewsPostStructuredData =
    parseNewsPostContent(
        rawContent = article.content,
        categoryFallback = article.category
    )

fun parseNewsPostContent(
    rawContent: String,
    categoryFallback: String = NewsCategory.WARTA.code
): NewsPostStructuredData {
    val normalized = rawContent.replace("\r\n", "\n").trim()
    if (normalized.isEmpty()) {
        return NewsPostStructuredData(
            formatType = inferLegacyPostFormat(categoryFallback),
            isStructured = false,
            body = ""
        )
    }

    val lines = normalized.split('\n')
    val firstNonEmpty = lines.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
    val detectedFormat = NewsPostFormatType.entries.firstOrNull { it.headerMarker == firstNonEmpty }
        ?: return NewsPostStructuredData(
            formatType = inferLegacyPostFormat(categoryFallback),
            isStructured = false,
            body = normalized
        )

    var highlightTag = ""
    var eventDateTime = ""
    var eventLocation = ""
    var actionNote = ""
    var scriptureRef = ""
    var topicTag = ""
    var footnote = ""

    val focusIntroBuilder = StringBuilder()
    val scriptureQuoteBuilder = StringBuilder()
    val keyPointsRaw = mutableListOf<String>()
    val bodyBuilder = StringBuilder()
    val keyTakeawayBuilder = StringBuilder()
    val closingPrayerBuilder = StringBuilder()

    var activeSection = ParseSection.NONE

    fun appendLine(builder: StringBuilder, line: String) {
        if (builder.isNotEmpty() || line.isNotBlank()) {
            if (builder.isNotEmpty()) builder.append('\n')
            builder.append(line.trimEnd())
        }
    }

    val startIndex = lines.indexOfFirst { it.trim() == firstNonEmpty } + 1
    for (i in startIndex until lines.size) {
        val rawLine = lines[i]
        val trimmed = rawLine.trim()

        when {
            trimmed == BLOCK_FOCUS_INTRO -> {
                activeSection = ParseSection.FOCUS_INTRO
            }
            trimmed == BLOCK_SCRIPTURE_QUOTE -> {
                activeSection = ParseSection.SCRIPTURE_QUOTE
            }
            trimmed == BLOCK_KEY_POINTS -> {
                activeSection = ParseSection.KEY_POINTS
            }
            trimmed == BLOCK_NEWS_BODY || trimmed == BLOCK_DEVOTIONAL_BODY || trimmed == BLOCK_OTHERS_BODY -> {
                activeSection = ParseSection.BODY
            }
            trimmed == BLOCK_KEY_TAKEAWAY -> {
                activeSection = ParseSection.KEY_TAKEAWAY
            }
            trimmed == BLOCK_CLOSING_PRAYER -> {
                activeSection = ParseSection.CLOSING_PRAYER
            }
            trimmed.startsWith(PREFIX_HIGHLIGHT_TAG) -> {
                activeSection = ParseSection.NONE
                highlightTag = trimmed.removePrefix(PREFIX_HIGHLIGHT_TAG).trim()
            }
            trimmed.startsWith(PREFIX_EVENT_DATE) -> {
                activeSection = ParseSection.NONE
                eventDateTime = trimmed.removePrefix(PREFIX_EVENT_DATE).trim()
            }
            trimmed.startsWith(PREFIX_EVENT_LOCATION) -> {
                activeSection = ParseSection.NONE
                eventLocation = trimmed.removePrefix(PREFIX_EVENT_LOCATION).trim()
            }
            trimmed.startsWith(PREFIX_ACTION_NOTE) -> {
                activeSection = ParseSection.NONE
                actionNote = trimmed.removePrefix(PREFIX_ACTION_NOTE).trim()
            }
            trimmed.startsWith(PREFIX_SCRIPTURE_REF) -> {
                activeSection = ParseSection.NONE
                scriptureRef = trimmed.removePrefix(PREFIX_SCRIPTURE_REF).trim()
            }
            trimmed.startsWith(PREFIX_TOPIC_TAG) -> {
                activeSection = ParseSection.NONE
                topicTag = trimmed.removePrefix(PREFIX_TOPIC_TAG).trim()
            }
            trimmed.startsWith(PREFIX_FOOTNOTE) -> {
                activeSection = ParseSection.NONE
                footnote = trimmed.removePrefix(PREFIX_FOOTNOTE).trim()
            }
            else -> {
                when (activeSection) {
                    ParseSection.FOCUS_INTRO -> appendLine(focusIntroBuilder, rawLine)
                    ParseSection.SCRIPTURE_QUOTE -> appendLine(scriptureQuoteBuilder, rawLine)
                    ParseSection.KEY_POINTS -> {
                        val cleaned = trimmed.removePrefix("•").removePrefix("-").trim()
                        if (cleaned.isNotEmpty()) keyPointsRaw.add(cleaned)
                    }
                    ParseSection.BODY -> appendLine(bodyBuilder, rawLine)
                    ParseSection.KEY_TAKEAWAY -> appendLine(keyTakeawayBuilder, rawLine)
                    ParseSection.CLOSING_PRAYER -> appendLine(closingPrayerBuilder, rawLine)
                    ParseSection.NONE -> {
                        if (trimmed.isNotEmpty()) appendLine(bodyBuilder, rawLine)
                    }
                }
            }
        }
    }

    return NewsPostStructuredData(
        formatType = detectedFormat,
        isStructured = true,
        highlightTag = highlightTag,
        eventDateTime = eventDateTime,
        eventLocation = eventLocation,
        actionNote = actionNote,
        scriptureRef = scriptureRef,
        scriptureQuote = scriptureQuoteBuilder.toString().trim(),
        keyTakeaway = keyTakeawayBuilder.toString().trim(),
        closingPrayer = closingPrayerBuilder.toString().trim(),
        topicTag = topicTag,
        highlightIntro = focusIntroBuilder.toString().trim(),
        keyPoints = keyPointsRaw,
        footnote = footnote,
        body = bodyBuilder.toString().trim()
    )
}

fun buildNewsShareText(article: NewsArticle): String = buildString {
    appendLine(article.title.trim())
    if (article.summary.isNotBlank()) {
        appendLine()
        appendLine(article.summary.trim())
    }
    if (article.content.isNotBlank()) {
        appendLine()
        appendLine(article.content.trim())
    }
    val author = article.authorName.trim()
    if (author.isNotBlank()) {
        appendLine()
        append("— $author")
    }
}.trim()
