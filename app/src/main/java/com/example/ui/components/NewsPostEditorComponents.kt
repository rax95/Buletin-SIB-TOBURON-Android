package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CoverPreset
import com.example.data.DynamicCategoryItem
import com.example.data.NewsArticle
import com.example.data.NewsCategory
import com.example.data.NewsCoverPresetItem
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.expressivePressScale

@Stable
class NewsCreateFabState(
    initialFormat: NewsPostFormatType = NewsPostFormatType.NEWS_ANNOUNCEMENT
) {
    var isMenuExpanded by mutableStateOf(false)
    var formatToCreate by mutableStateOf(initialFormat)
}

@Composable
fun NewsAdminFabWithMenu(
    fabState: NewsCreateFabState,
    onCreatePost: (NewsPostFormatType) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val fabRotation by animateFloatAsState(
        targetValue = if (fabState.isMenuExpanded) 45f else 0f,
        animationSpec = ExpressiveMotion.spatialFast(),
        label = "newsFabIconRotation"
    )
    Box(modifier = modifier) {
        FloatingActionButton(
            onClick = { fabState.isMenuExpanded = !fabState.isMenuExpanded },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
            modifier = Modifier
                .expressivePressScale()
                .testTag("admin_fab_news")
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = if (fabState.isMenuExpanded) {
                    tr("Tutup menu siaran", "Close post menu")
                } else {
                    tr("Tambah siaran baharu", "Add new post")
                },
                modifier = Modifier.rotate(fabRotation)
            )
        }

        DropdownMenu(
            expanded = fabState.isMenuExpanded,
            onDismissRequest = { fabState.isMenuExpanded = false },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier
                .widthIn(min = 248.dp, max = 300.dp)
                .testTag("admin_fab_news_menu")
        ) {
            val menuItems = listOf(
                Triple(
                    NewsPostFormatType.NEWS_ANNOUNCEMENT,
                    tr("Tambah Berita / Pengumuman", "Add News / Announcement"),
                    "admin_fab_news_announcement"
                ),
                Triple(
                    NewsPostFormatType.DEVOTIONAL,
                    tr("Renungan", "Devotional"),
                    "admin_fab_news_devotional"
                ),
                Triple(
                    NewsPostFormatType.OTHERS,
                    tr("Lain-lain", "Others"),
                    "admin_fab_news_others"
                )
            )
            menuItems.forEachIndexed { index, (format, label, tag) ->
                if (index > 0) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                }
                DropdownMenuItem(
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = format.localizedSubtitle(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    leadingIcon = {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = format.containerColor(),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = format.icon(),
                                    contentDescription = null,
                                    tint = format.onContainerColor(),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    onClick = {
                        fabState.isMenuExpanded = false
                        fabState.formatToCreate = format
                        onCreatePost(format)
                    },
                    modifier = Modifier.testTag(tag)
                )
            }
        }
    }
}

@Stable
class NewsEditorDraftState(
    initial: NewsArticle?,
    initialFormatType: NewsPostFormatType,
    selectableCategories: List<DynamicCategoryItem>,
    selectablePresets: List<NewsCoverPresetItem>,
    defaultAuthorName: String
) {
    private val parsedInitial = initial?.let { parseNewsPostFormat(it) }
    private var nextBlockSeq = 100

    var selectedFormat by mutableStateOf(parsedInitial?.formatType ?: initialFormatType)
    var title by mutableStateOf(initial?.title ?: "")
    var summary by mutableStateOf(initial?.summary ?: "")
    var bodyBlocks by mutableStateOf(
        parseNewsBodyBlocks(parsedInitial?.body ?: initial?.content ?: "")
    )
    var bodyContent by mutableStateOf(parsedInitial?.body ?: initial?.content ?: "")
    var activeParagraphId by mutableStateOf<String?>(
        bodyBlocks.filterIsInstance<NewsBodyBlock.Paragraph>().firstOrNull()?.id
    )
    var activeParagraphCursor by mutableIntStateOf(0)
    var promptInsertAfterParagraphId by mutableStateOf<String?>(null)
    var promptAnchorYInBlockPx by mutableStateOf<Float?>(null)

    var hasCustomCategoryChoice by mutableStateOf(initial != null)
    var categoryCode by mutableStateOf(
        initial?.category?.takeIf { it.isNotBlank() }
            ?: defaultCategoryFor(parsedInitial?.formatType ?: initialFormatType, selectableCategories)
    )

    // News / Announcement fields
    var highlightTag by mutableStateOf(parsedInitial?.highlightTag.orEmpty())
    var eventDateTime by mutableStateOf(parsedInitial?.eventDateTime.orEmpty())
    var eventLocation by mutableStateOf(parsedInitial?.eventLocation.orEmpty())
    var actionNote by mutableStateOf(parsedInitial?.actionNote.orEmpty())

    // Devotional fields
    var scriptureRef by mutableStateOf(parsedInitial?.scriptureRef.orEmpty())
    var scriptureQuote by mutableStateOf(parsedInitial?.scriptureQuote.orEmpty())
    var keyTakeaway by mutableStateOf(parsedInitial?.keyTakeaway.orEmpty())
    var closingPrayer by mutableStateOf(parsedInitial?.closingPrayer.orEmpty())

    // Others fields
    var topicTag by mutableStateOf(parsedInitial?.topicTag.orEmpty())
    var highlightIntro by mutableStateOf(parsedInitial?.highlightIntro.orEmpty())
    var keyPointsText by mutableStateOf(parsedInitial?.keyPoints?.joinToString("\n").orEmpty())
    var footnote by mutableStateOf(parsedInitial?.footnote.orEmpty())

    // Cover & publication fields
    var hasCustomCoverChoice by mutableStateOf(initial != null)
    var coverPreset by mutableStateOf(
        initial?.resolvedCoverPreset() ?: defaultCoverPresetFor(parsedInitial?.formatType ?: initialFormatType)
    )
    var imageUrl by mutableStateOf(initial?.imageUrl ?: "")
    var imageBase64 by mutableStateOf(initial?.imageBase64)
    var selectedPresetCode by mutableStateOf(
        resolveInitialPresetCode(initial, initialFormatType, selectablePresets)
    )
    var authorName by mutableStateOf(initial?.authorName?.ifBlank { defaultAuthorName } ?: defaultAuthorName)
    var pinned by mutableStateOf(initial?.pinned ?: false)
    var published by mutableStateOf(initial?.published ?: true)
    var notifyOnUpdate by mutableStateOf(true)
    var validationError by mutableStateOf<String?>(null)
    var isEncodingPhoto by mutableStateOf(false)
    var photoStatusNote by mutableStateOf<String?>(null)

    private fun allocateBlockId(prefix: String = "blk"): String = "${prefix}_${nextBlockSeq++}"

    private fun syncEncodedBody() {
        bodyContent = encodeNewsBodyBlocks(bodyBlocks)
    }

    fun isCursorBetweenParagraphs(
        paragraphId: String,
        text: String,
        cursorPos: Int
    ): Boolean {
        if (text.isBlank()) return false
        val safe = cursorPos.coerceIn(0, text.length)
        val charBefore = if (safe > 0) text[safe - 1] else null
        val charAfter = if (safe < text.length) text[safe] else null
        if (charBefore == '\n' || charAfter == '\n') {
            return true
        }
        val blockIdx = bodyBlocks.indexOfFirst { it.id == paragraphId }
        val hasBlockBefore = blockIdx > 0
        val hasBlockAfter = blockIdx >= 0 && blockIdx < bodyBlocks.lastIndex
        if (safe == 0 && hasBlockBefore) return true
        if (safe == text.length && hasBlockAfter) return true
        return safe == text.length && text.contains('\n')
    }

    fun handleParagraphTap(paragraphId: String, tappedOffset: Int, tapYPx: Float?) {
        val para = bodyBlocks.firstOrNull { it.id == paragraphId } as? NewsBodyBlock.Paragraph ?: return
        val safeCursor = tappedOffset.coerceIn(0, para.text.length)
        activeParagraphId = paragraphId
        activeParagraphCursor = safeCursor
        if (isCursorBetweenParagraphs(paragraphId, para.text, safeCursor)) {
            promptInsertAfterParagraphId = paragraphId
            promptAnchorYInBlockPx = tapYPx
        } else {
            promptInsertAfterParagraphId = null
            promptAnchorYInBlockPx = null
        }
    }

    fun updateActiveParagraphCursor(paragraphId: String, cursorPos: Int) {
        val para = bodyBlocks.firstOrNull { it.id == paragraphId } as? NewsBodyBlock.Paragraph ?: return
        val safeCursor = cursorPos.coerceIn(0, para.text.length)
        activeParagraphId = paragraphId
        activeParagraphCursor = safeCursor
        if (!isCursorBetweenParagraphs(paragraphId, para.text, safeCursor) && promptInsertAfterParagraphId == paragraphId) {
            promptInsertAfterParagraphId = null
            promptAnchorYInBlockPx = null
        }
    }

    fun updateParagraphText(paragraphId: String, newText: String, cursorPos: Int) {
        val oldText = (bodyBlocks.firstOrNull { it.id == paragraphId } as? NewsBodyBlock.Paragraph)?.text.orEmpty()
        bodyBlocks = bodyBlocks.map { block ->
            if (block is NewsBodyBlock.Paragraph && block.id == paragraphId) {
                block.copy(text = newText)
            } else {
                block
            }
        }
        activeParagraphId = paragraphId
        activeParagraphCursor = cursorPos.coerceIn(0, newText.length)
        // When writer adds a new line inside non-empty prose, offer "Add image here?" prompt
        val addedNewline = newText.count { it == '\n' } > oldText.count { it == '\n' } &&
            newText.substring(0, activeParagraphCursor).isNotBlank()
        if (addedNewline) {
            promptInsertAfterParagraphId = paragraphId
            promptAnchorYInBlockPx = null
        } else if (promptInsertAfterParagraphId == paragraphId) {
            promptInsertAfterParagraphId = null
            promptAnchorYInBlockPx = null
        }
        validationError = null
        syncEncodedBody()
    }

    fun insertImageAtParagraphCursor(
        paragraphId: String,
        cursorPosition: Int,
        imageBase64: String?,
        imageUrl: String?,
        caption: String
    ) {
        val newImage = NewsInlineImage(
            id = allocateBlockId("img"),
            imageBase64 = imageBase64?.takeIf { it.isNotBlank() },
            imageUrl = imageUrl?.trim()?.takeIf { it.isNotBlank() },
            caption = caption.trim()
        )
        val updated = splitParagraphBlockForInlineImage(
            blocks = bodyBlocks,
            paragraphId = paragraphId,
            cursorPosition = cursorPosition,
            newImage = newImage,
            nextBlockIdProvider = { allocateBlockId("blk") }
        )
        bodyBlocks = updated
        val insertedRowIdx = updated.indexOfFirst { block ->
            block is NewsBodyBlock.ImageRow && block.images.any { it.id == newImage.id }
        }
        val nextParagraph = if (insertedRowIdx >= 0) {
            updated.drop(insertedRowIdx + 1).filterIsInstance<NewsBodyBlock.Paragraph>().firstOrNull()
        } else {
            updated.filterIsInstance<NewsBodyBlock.Paragraph>().lastOrNull()
        }
        if (nextParagraph != null) {
            activeParagraphId = nextParagraph.id
            activeParagraphCursor = 0
        }
        promptInsertAfterParagraphId = null
        promptAnchorYInBlockPx = null
        validationError = null
        syncEncodedBody()
    }

    fun addImageNextToRow(
        rowId: String,
        imageBase64: String?,
        imageUrl: String?,
        caption: String
    ) {
        val newImage = NewsInlineImage(
            id = allocateBlockId("img"),
            imageBase64 = imageBase64?.takeIf { it.isNotBlank() },
            imageUrl = imageUrl?.trim()?.takeIf { it.isNotBlank() },
            caption = caption.trim()
        )
        bodyBlocks = addImageNextToRow(
            blocks = bodyBlocks,
            rowId = rowId,
            newImage = newImage
        )
        validationError = null
        syncEncodedBody()
    }

    fun updateInlineImageCaption(rowId: String, imageId: String, caption: String) {
        bodyBlocks = updateInlineImageCaptionInBlocks(
            blocks = bodyBlocks,
            rowId = rowId,
            imageId = imageId,
            newCaption = caption
        )
        syncEncodedBody()
    }

    fun removeInlineImage(rowId: String, imageId: String) {
        bodyBlocks = removeInlineImageFromBlocks(
            blocks = bodyBlocks,
            rowId = rowId,
            imageId = imageId,
            fallbackBlockIdProvider = { allocateBlockId("p") }
        )
        syncEncodedBody()
    }

    fun inlineImagesCount(): Int = bodyBlocks
        .filterIsInstance<NewsBodyBlock.ImageRow>()
        .sumOf { it.images.size }

    fun totalBase64CharLength(): Int {
        val coverLen = imageBase64?.length ?: 0
        val inlineLen = bodyBlocks
            .filterIsInstance<NewsBodyBlock.ImageRow>()
            .sumOf { row -> row.images.sumOf { it.imageBase64?.length ?: 0 } }
        return coverLen + inlineLen
    }

    fun hasValidContentForSave(): Boolean {
        val hasText = bodyBlocks.any { it is NewsBodyBlock.Paragraph && it.text.trim().isNotEmpty() }
        val hasInlineImage = bodyBlocks.any { it is NewsBodyBlock.ImageRow && it.images.any { img -> img.hasVisualSource() } }
        return hasText || hasInlineImage
    }

    fun switchFormat(
        format: NewsPostFormatType,
        selectableCategories: List<DynamicCategoryItem>,
        selectablePresets: List<NewsCoverPresetItem>
    ) {
        selectedFormat = format
        if (!hasCustomCategoryChoice) {
            categoryCode = defaultCategoryFor(format, selectableCategories)
        }
        if (!hasCustomCoverChoice && imageBase64.isNullOrBlank() && imageUrl.isBlank()) {
            val nextFallback = defaultCoverPresetFor(format)
            coverPreset = nextFallback
            selectedPresetCode = selectablePresets.firstOrNull { preset ->
                preset.resolvedFallbackPreset() == nextFallback &&
                    preset.imageBase64.isNullOrBlank() &&
                    preset.imageUrl.isNullOrBlank()
            }?.resolvedCode()
        }
    }

    fun resolvedSummaryForSave(): String {
        val explicit = summary.trim()
        if (explicit.isNotEmpty()) return explicit
        return buildAutoNewsSummaryPreview(
            rawContentOrBody = buildStructuredContent(),
            fallbackTitle = title
        )
    }

    fun buildStructuredContent(): String {
        val encodedBody = encodeNewsBodyBlocks(bodyBlocks).trim()
        bodyContent = encodedBody
        return buildStructuredNewsContent(
            NewsPostStructuredData(
                formatType = selectedFormat,
                isStructured = true,
                highlightTag = highlightTag,
                eventDateTime = eventDateTime,
                eventLocation = eventLocation,
                actionNote = actionNote,
                scriptureRef = scriptureRef,
                scriptureQuote = scriptureQuote,
                keyTakeaway = keyTakeaway,
                closingPrayer = closingPrayer,
                topicTag = topicTag,
                highlightIntro = highlightIntro,
                keyPoints = keyPointsText
                    .split('\n')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() },
                footnote = footnote,
                body = encodedBody
            )
        )
    }

    companion object {
        fun defaultCategoryFor(
            format: NewsPostFormatType,
            categories: List<DynamicCategoryItem>
        ): String {
            val preferred = format.suggestedCategoryCode()
            return categories.firstOrNull {
                it.resolvedCode().equals(preferred, ignoreCase = true)
            }?.resolvedCode()
                ?: categories.firstOrNull()?.resolvedCode()
                ?: NewsCategory.WARTA.code
        }

        fun defaultCoverPresetFor(format: NewsPostFormatType): CoverPreset = when (format) {
            NewsPostFormatType.NEWS_ANNOUNCEMENT -> CoverPreset.SANCTUARY
            NewsPostFormatType.DEVOTIONAL -> CoverPreset.WORSHIP
            NewsPostFormatType.OTHERS -> CoverPreset.FELLOWSHIP
        }

        private fun resolveInitialPresetCode(
            initial: NewsArticle?,
            initialFormatType: NewsPostFormatType,
            selectablePresets: List<NewsCoverPresetItem>
        ): String? {
            val targetFallback = defaultCoverPresetFor(initialFormatType)
            return selectablePresets.firstOrNull { preset ->
                when {
                    !initial?.imageBase64.isNullOrBlank() -> preset.imageBase64 == initial?.imageBase64
                    !initial?.imageUrl.isNullOrBlank() -> preset.imageUrl == initial?.imageUrl
                    initial != null -> initial.resolvedCoverPreset() != CoverPreset.CUSTOM &&
                        preset.effectiveCoverPreset() == initial.resolvedCoverPreset() &&
                        preset.imageBase64.isNullOrBlank() &&
                        preset.imageUrl.isNullOrBlank()
                    else -> preset.resolvedFallbackPreset() == targetFallback &&
                        preset.imageBase64.isNullOrBlank() &&
                        preset.imageUrl.isNullOrBlank()
                }
            }?.resolvedCode()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewsFormatSelectorRow(
    selectedFormat: NewsPostFormatType,
    lang: AppLanguage,
    onSelectFormat: (NewsPostFormatType) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        NewsPostFormatType.entries.forEach { format ->
            val isSelected = selectedFormat == format
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelectFormat(format) }
                    .testTag("news_format_tab_${format.code.lowercase()}")
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    },
                    border = if (isSelected) {
                        null
                    } else {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    },
                    modifier = Modifier.heightIn(min = 34.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = format.icon(),
                            contentDescription = null,
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = format.localizedShortLabel(lang),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NewsFormatStructuredEditorCard(
    draft: NewsEditorDraftState,
    modifier: Modifier = Modifier
) {
    val selectedFormat = draft.selectedFormat
    if (selectedFormat == NewsPostFormatType.NEWS_ANNOUNCEMENT) return

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = selectedFormat.containerColor().copy(alpha = 0.24f),
        border = BorderStroke(1.dp, selectedFormat.accentColor().copy(alpha = 0.28f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("news_format_structured_card_${selectedFormat.code.lowercase()}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = selectedFormat.icon(),
                    contentDescription = null,
                    tint = selectedFormat.accentColor(),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = when (selectedFormat) {
                        NewsPostFormatType.DEVOTIONAL -> tr("Format Renungan Rohani", "Devotional Format")
                        NewsPostFormatType.OTHERS -> tr("Format Sorotan & Lain-lain", "Spotlight & Others Format")
                        NewsPostFormatType.NEWS_ANNOUNCEMENT -> ""
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = selectedFormat.accentColor()
                )
            }

            when (selectedFormat) {
                NewsPostFormatType.DEVOTIONAL -> NewsDevotionalStructuredFields(draft)
                NewsPostFormatType.OTHERS -> NewsOthersStructuredFields(draft)
                NewsPostFormatType.NEWS_ANNOUNCEMENT -> Unit
            }
        }
    }
}

@Composable
private fun NewsDevotionalStructuredFields(draft: NewsEditorDraftState) {
    OutlinedTextField(
        value = draft.scriptureRef,
        onValueChange = { draft.scriptureRef = it },
        label = { Text(tr("Rujukan Bacaan Alkitab (Pilihan)", "Scripture Reference (Optional)")) },
        placeholder = { Text(tr("cth. Mazmur 23:1–6", "e.g. Psalm 23:1–6")) },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("news_devotional_scripture_ref_input")
    )
    OutlinedTextField(
        value = draft.scriptureQuote,
        onValueChange = { draft.scriptureQuote = it },
        label = { Text(tr("Petikan Ayat Kunci (Pilihan)", "Highlighted Bible Verse (Optional)")) },
        placeholder = { Text(tr("Tulis ayat Alkitab utama untuk kad sorotan…", "Enter the key Bible verse for the quote card…")) },
        minLines = 2,
        maxLines = 4,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("news_devotional_quote_input")
    )
    OutlinedTextField(
        value = draft.keyTakeaway,
        onValueChange = { draft.keyTakeaway = it },
        label = { Text(tr("Aplikasi Iman / Pengajaran (Pilihan)", "Faith Application / Takeaway (Optional)")) },
        placeholder = { Text(tr("Langkah iman atau intipati renungan…", "Practical reflection or takeaway…")) },
        maxLines = 3,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("news_devotional_takeaway_input")
    )
    OutlinedTextField(
        value = draft.closingPrayer,
        onValueChange = { draft.closingPrayer = it },
        label = { Text(tr("Doa Penutup (Pilihan)", "Closing Prayer (Optional)")) },
        placeholder = { Text(tr("Tuhan Yesus, pimpinlah kami…", "Lord Jesus, guide us today…")) },
        minLines = 2,
        maxLines = 4,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("news_devotional_prayer_input")
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewsOthersStructuredFields(draft: NewsEditorDraftState) {
    val quickTopics = listOf(
        tr("Kesaksian", "Testimony"),
        tr("Komuniti", "Community"),
        tr("Laporan", "Report"),
        tr("Perkongsian", "Sharing")
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        quickTopics.forEach { topicLabel ->
            FilterChip(
                selected = draft.topicTag.equals(topicLabel, ignoreCase = true),
                onClick = {
                    draft.topicTag = if (draft.topicTag.equals(topicLabel, ignoreCase = true)) "" else topicLabel
                },
                label = { Text(topicLabel, style = MaterialTheme.typography.labelSmall) }
            )
        }
    }
    OutlinedTextField(
        value = draft.topicTag,
        onValueChange = { draft.topicTag = it },
        label = { Text(tr("Tag Topik (Pilihan)", "Topic Tag (Optional)")) },
        placeholder = { Text(tr("cth. Kesaksian / Laporan Pelayanan", "e.g. Testimony / Ministry Report")) },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("news_others_topic_input")
    )
    OutlinedTextField(
        value = draft.highlightIntro,
        onValueChange = { draft.highlightIntro = it },
        label = { Text(tr("Fokus Utama / Sorotan Pembuka (Pilihan)", "Spotlight Intro (Optional)")) },
        maxLines = 3,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("news_others_highlight_input")
    )
    OutlinedTextField(
        value = draft.keyPointsText,
        onValueChange = { draft.keyPointsText = it },
        label = { Text(tr("Perkara Penting — satu setiap baris (Pilihan)", "Key Highlights — one per line (Optional)")) },
        placeholder = { Text(tr("Perkara pertama\nPerkara kedua", "First highlight\nSecond highlight")) },
        minLines = 2,
        maxLines = 5,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("news_others_keypoints_input")
    )
    OutlinedTextField(
        value = draft.footnote,
        onValueChange = { draft.footnote = it },
        label = { Text(tr("Nota / Pautan Hubungan (Pilihan)", "Footnote / Contact Info (Optional)")) },
        maxLines = 2,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("news_others_footnote_input")
    )
}
