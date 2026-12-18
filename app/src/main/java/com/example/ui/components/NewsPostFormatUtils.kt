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

data class NewsInlineImage(
    val id: String,
    val imageBase64: String? = null,
    val imageUrl: String? = null,
    val caption: String = ""
) {
    fun hasVisualSource(): Boolean = !imageBase64.isNullOrBlank() || !imageUrl.isNullOrBlank()
}

sealed interface NewsBodyBlock {
    val id: String

    data class Paragraph(
        override val id: String,
        val text: String
    ) : NewsBodyBlock

    data class ImageRow(
        override val id: String,
        val images: List<NewsInlineImage>
    ) : NewsBodyBlock
}

const val MAX_INLINE_IMAGES_PER_ROW = 3
const val MAX_TOTAL_INLINE_IMAGES = 8
const val MAX_NEWS_TOTAL_BASE64_CHARS = 720_000

private const val INLINE_ROW_PREFIX = "[[IMG_ROW:"
private const val INLINE_ROW_SUFFIX = "]]"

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
) {
    val bodyBlocks: List<NewsBodyBlock>
        get() = parseNewsBodyBlocks(body)

    val readableBody: String
        get() = extractReadableBodyText(body)
}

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

fun parseNewsBodyBlocks(rawBody: String): List<NewsBodyBlock> {
    val normalized = rawBody.replace("\r\n", "\n")
    if (normalized.isBlank()) {
        return listOf(NewsBodyBlock.Paragraph(id = "p_0", text = ""))
    }

    val blocks = mutableListOf<NewsBodyBlock>()
    val currentPara = StringBuilder()
    var paraCounter = 0
    var rowCounter = 0

    fun flushParagraph() {
        val text = currentPara.toString().trim('\n')
        if (text.isNotBlank()) {
            blocks.add(NewsBodyBlock.Paragraph(id = "p_${paraCounter++}", text = text))
        }
        currentPara.clear()
    }

    for (rawLine in normalized.split('\n')) {
        val trimmed = rawLine.trim()
        if (trimmed.startsWith(INLINE_ROW_PREFIX) && trimmed.endsWith(INLINE_ROW_SUFFIX)) {
            val images = decodeInlineImageRow(trimmed, rowCounter)
            if (images.isNotEmpty()) {
                flushParagraph()
                blocks.add(NewsBodyBlock.ImageRow(id = "imgrow_${rowCounter++}", images = images))
                continue
            }
        }
        if (currentPara.isNotEmpty()) {
            currentPara.append('\n')
        }
        currentPara.append(rawLine.trimEnd())
    }
    flushParagraph()

    return blocks.ifEmpty { listOf(NewsBodyBlock.Paragraph(id = "p_0", text = "")) }
}

fun encodeNewsBodyBlocks(blocks: List<NewsBodyBlock>): String {
    return blocks.mapNotNull { block ->
        when (block) {
            is NewsBodyBlock.Paragraph -> block.text.trim().takeIf { it.isNotEmpty() }
            is NewsBodyBlock.ImageRow -> {
                val validImages = block.images.filter { it.hasVisualSource() }
                if (validImages.isEmpty()) null else encodeInlineImageRow(validImages)
            }
        }
    }.joinToString("\n\n")
}

fun extractReadableBodyText(rawBody: String): String {
    val blocks = parseNewsBodyBlocks(rawBody)
    return blocks.mapNotNull { block ->
        when (block) {
            is NewsBodyBlock.Paragraph -> block.text.trim().takeIf { it.isNotEmpty() }
            is NewsBodyBlock.ImageRow -> {
                val captions = block.images.mapNotNull { img ->
                    img.caption.trim().takeIf { it.isNotEmpty() }?.let { "[$it]" }
                }
                if (captions.isEmpty()) null else captions.joinToString(" ")
            }
        }
    }.joinToString("\n\n")
}

fun extractReadableNewsContent(article: NewsArticle): String {
    val parsed = parseNewsPostFormat(article)
    val sanitizedData = parsed.copy(body = extractReadableBodyText(parsed.body))
    return if (parsed.isStructured) {
        buildStructuredNewsContent(sanitizedData)
    } else {
        sanitizedData.body
    }
}

fun buildAutoNewsSummaryPreview(
    rawContentOrBody: String,
    fallbackTitle: String = "",
    maxChars: Int = 150
): String {
    val parsed = parseNewsPostContent(rawContentOrBody, "")
    val bodySource = if (parsed.isStructured) parsed.body else rawContentOrBody
    val blocks = parseNewsBodyBlocks(bodySource)

    val paragraphText = blocks
        .filterIsInstance<NewsBodyBlock.Paragraph>()
        .map { it.text.trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" ")

    val captionFallback = if (paragraphText.isBlank()) {
        blocks
            .filterIsInstance<NewsBodyBlock.ImageRow>()
            .flatMap { it.images }
            .mapNotNull { it.caption.trim().takeIf(String::isNotEmpty) }
            .joinToString(" ")
    } else {
        ""
    }

    val structuredFallback = if (paragraphText.isBlank() && captionFallback.isBlank() && parsed.isStructured) {
        listOf(parsed.highlightIntro, parsed.scriptureQuote, parsed.keyTakeaway)
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
    } else {
        ""
    }

    val rawCandidate = paragraphText
        .ifBlank { captionFallback }
        .ifBlank { structuredFallback }
        .ifBlank { fallbackTitle.trim() }
        .replace(Regex("\\s+"), " ")
        .trim()

    if (rawCandidate.isEmpty()) return ""
    if (rawCandidate.length <= maxChars) {
        val sentences = Regex("[^.!?]+[.!?]+(?:\\s+|$)")
            .findAll(rawCandidate)
            .map { it.value.trim() }
            .toList()
        if (sentences.size >= 2) {
            val first = sentences[0]
            if (first.length >= 45) return first
            val two = "$first ${sentences[1]}".trim()
            if (two.length <= maxChars) return two
        }
        return rawCandidate
    }

    val prefix = rawCandidate.substring(0, maxChars)
    val sentenceMatches = Regex("[^.!?]+[.!?]+(?=\\s|$)").findAll(prefix).toList()
    if (sentenceMatches.isNotEmpty()) {
        val firstEnd = sentenceMatches[0].range.last + 1
        if (firstEnd >= 45) {
            return rawCandidate.substring(0, firstEnd).trim()
        }
        if (sentenceMatches.size >= 2) {
            val secondEnd = sentenceMatches[1].range.last + 1
            if (secondEnd <= maxChars) {
                return rawCandidate.substring(0, secondEnd).trim()
            }
        }
    }

    val hardLimit = (maxChars - 1).coerceAtLeast(16)
    val slice = rawCandidate.substring(0, hardLimit.coerceAtMost(rawCandidate.length))
    val lastSpace = slice.lastIndexOf(' ')
    val clipped = if (lastSpace >= hardLimit / 2) {
        slice.substring(0, lastSpace)
    } else {
        slice
    }.trimEnd(',', ';', ':', '-', ' ')
    return "${clipped}…"
}

fun resolveNewsSummaryPreview(article: NewsArticle, maxChars: Int = 150): String {
    return article.summary.trim().ifBlank {
        buildAutoNewsSummaryPreview(article.content, fallbackTitle = article.title, maxChars = maxChars)
    }
}

fun buildNewsFullContentExcerpt(article: NewsArticle, maxChars: Int = 200): String {
    val parsed = parseNewsPostFormat(article)
    val bodySource = if (parsed.isStructured) parsed.body else article.content
    val blocks = parseNewsBodyBlocks(bodySource)

    val paragraphText = blocks
        .filterIsInstance<NewsBodyBlock.Paragraph>()
        .map { it.text.trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" ")

    val structuredFallback = if (paragraphText.isBlank() && parsed.isStructured) {
        listOf(
            parsed.highlightIntro,
            parsed.scriptureQuote,
            parsed.keyTakeaway,
            parsed.keyPoints.joinToString(" "),
            parsed.closingPrayer,
            parsed.footnote
        ).firstOrNull { it.isNotBlank() }.orEmpty()
    } else {
        ""
    }

    val captionFallback = if (paragraphText.isBlank() && structuredFallback.isBlank()) {
        blocks
            .filterIsInstance<NewsBodyBlock.ImageRow>()
            .flatMap { it.images }
            .mapNotNull { it.caption.trim().takeIf(String::isNotEmpty) }
            .joinToString(" ")
    } else {
        ""
    }

    val rawCandidate = paragraphText
        .ifBlank { structuredFallback }
        .ifBlank { captionFallback }
        .ifBlank { article.summary.trim() }
        .replace(Regex("\\s+"), " ")
        .trim()

    if (rawCandidate.isEmpty() || rawCandidate.length <= maxChars) return rawCandidate

    val hardLimit = (maxChars - 1).coerceAtLeast(16)
    val slice = rawCandidate.substring(0, hardLimit.coerceAtMost(rawCandidate.length))
    val lastSpace = slice.lastIndexOf(' ')
    val clipped = if (lastSpace >= hardLimit / 2) {
        slice.substring(0, lastSpace)
    } else {
        slice
    }.trimEnd(',', ';', ':', '-', ' ')
    return "${clipped}…"
}

fun buildNewsShareText(article: NewsArticle): String = buildString {
    appendLine(article.title.trim())
    val summaryPreview = resolveNewsSummaryPreview(article)
    if (article.summary.isNotBlank()) {
        appendLine()
        appendLine(article.summary.trim())
    }
    val readableContent = extractReadableNewsContent(article).trim()
    if (readableContent.isNotBlank()) {
        appendLine()
        appendLine(readableContent)
    } else if (summaryPreview.isNotBlank() && article.summary.isBlank()) {
        appendLine()
        appendLine(summaryPreview)
    }
    val author = article.authorName.trim()
    if (author.isNotBlank()) {
        appendLine()
        append("— $author")
    }
}.trim()

fun splitParagraphBlockForInlineImage(
    blocks: List<NewsBodyBlock>,
    paragraphId: String,
    cursorPosition: Int,
    newImage: NewsInlineImage,
    nextBlockIdProvider: () -> String
): List<NewsBodyBlock> {
    val index = blocks.indexOfFirst { it.id == paragraphId && it is NewsBodyBlock.Paragraph }
    if (index < 0) {
        val next = blocks.toMutableList()
        next.add(NewsBodyBlock.ImageRow(id = nextBlockIdProvider(), images = listOf(newImage)))
        next.add(NewsBodyBlock.Paragraph(id = nextBlockIdProvider(), text = ""))
        return next
    }
    val target = blocks[index] as NewsBodyBlock.Paragraph
    val safeCursor = cursorPosition.coerceIn(0, target.text.length)
    val before = target.text.substring(0, safeCursor).trimEnd()
    val after = target.text.substring(safeCursor).trimStart()

    val result = mutableListOf<NewsBodyBlock>()
    blocks.forEachIndexed { i, block ->
        if (i != index) {
            result.add(block)
        } else {
            if (before.isNotEmpty()) {
                result.add(NewsBodyBlock.Paragraph(id = target.id, text = before))
            }
            result.add(NewsBodyBlock.ImageRow(id = nextBlockIdProvider(), images = listOf(newImage)))
            val hasTrailingParagraph = index + 1 < blocks.size && blocks[index + 1] is NewsBodyBlock.Paragraph
            if (after.isNotEmpty() || !hasTrailingParagraph) {
                result.add(NewsBodyBlock.Paragraph(id = nextBlockIdProvider(), text = after))
            }
        }
    }
    return result
}

fun addImageNextToRow(
    blocks: List<NewsBodyBlock>,
    rowId: String,
    newImage: NewsInlineImage
): List<NewsBodyBlock> = blocks.map { block ->
    if (block is NewsBodyBlock.ImageRow && block.id == rowId && block.images.size < MAX_INLINE_IMAGES_PER_ROW) {
        block.copy(images = block.images + newImage)
    } else {
        block
    }
}

fun updateInlineImageCaptionInBlocks(
    blocks: List<NewsBodyBlock>,
    rowId: String,
    imageId: String,
    newCaption: String
): List<NewsBodyBlock> = blocks.map { block ->
    if (block is NewsBodyBlock.ImageRow && block.id == rowId) {
        block.copy(
            images = block.images.map { img ->
                if (img.id == imageId) img.copy(caption = newCaption) else img
            }
        )
    } else {
        block
    }
}

fun removeInlineImageFromBlocks(
    blocks: List<NewsBodyBlock>,
    rowId: String,
    imageId: String,
    fallbackBlockIdProvider: () -> String
): List<NewsBodyBlock> {
    val updated = blocks.mapNotNull { block ->
        if (block is NewsBodyBlock.ImageRow && block.id == rowId) {
            val remaining = block.images.filterNot { it.id == imageId }
            if (remaining.isEmpty()) null else block.copy(images = remaining)
        } else {
            block
        }
    }
    if (updated.isEmpty()) {
        return listOf(NewsBodyBlock.Paragraph(id = fallbackBlockIdProvider(), text = ""))
    }
    // Ensure there is always at least one paragraph block so the writer can keep typing
    if (updated.none { it is NewsBodyBlock.Paragraph }) {
        return updated + NewsBodyBlock.Paragraph(id = fallbackBlockIdProvider(), text = "")
    }
    return updated
}

private fun encodeInlineImageRow(images: List<NewsInlineImage>): String {
    val encodedItems = images.joinToString("||") { img ->
        val b64 = img.imageBase64.orEmpty().trim()
        val url = escapeInlineField(img.imageUrl.orEmpty().trim())
        val cap = escapeInlineField(img.caption.trim())
        "b64=$b64;url=$url;cap=$cap"
    }
    return "$INLINE_ROW_PREFIX$encodedItems$INLINE_ROW_SUFFIX"
}

private fun decodeInlineImageRow(line: String, rowIndex: Int): List<NewsInlineImage> {
    val payload = line.removePrefix(INLINE_ROW_PREFIX).removeSuffix(INLINE_ROW_SUFFIX)
    if (payload.isBlank()) return emptyList()
    return payload.split("||").mapIndexedNotNull { imgIndex, rawItem ->
        var b64 = ""
        var url = ""
        var cap = ""
        rawItem.split(';').forEach { part ->
            val eq = part.indexOf('=')
            if (eq > 0) {
                val key = part.substring(0, eq)
                val value = part.substring(eq + 1)
                when (key) {
                    "b64" -> b64 = value.trim()
                    "url" -> url = unescapeInlineField(value).trim()
                    "cap" -> cap = unescapeInlineField(value).trim()
                }
            }
        }
        if (b64.isBlank() && url.isBlank()) {
            null
        } else {
            NewsInlineImage(
                id = "img_${rowIndex}_$imgIndex",
                imageBase64 = b64.takeIf { it.isNotBlank() },
                imageUrl = url.takeIf { it.isNotBlank() },
                caption = cap
            )
        }
    }
}

private fun escapeInlineField(raw: String): String = buildString(raw.length) {
    raw.forEach { ch ->
        when (ch) {
            '%' -> append("%25")
            '\\' -> append("%5C")
            ';' -> append("%3B")
            '|' -> append("%7C")
            '[' -> append("%5B")
            ']' -> append("%5D")
            '\n' -> append("%0A")
            '\r' -> append("%0D")
            else -> append(ch)
        }
    }
}

private fun unescapeInlineField(encoded: String): String {
    if ('%' !in encoded) return encoded
    return encoded
        .replace("%0D", "\r")
        .replace("%0A", "\n")
        .replace("%5D", "]")
        .replace("%5B", "[")
        .replace("%7C", "|")
        .replace("%3B", ";")
        .replace("%5C", "\\")
        .replace("%25", "%")
}
