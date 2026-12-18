package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CoverPreset
import com.example.data.DynamicCategoryItem
import com.example.data.NewsArticle
import com.example.data.resolveNewsCategoryLabel
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.PlayfairDisplayFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewsEditorPreviewDialog(
    draft: NewsEditorDraftState,
    categories: List<DynamicCategoryItem>,
    defaultAuthorName: String,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val clipboard = LocalClipboardManager.current
    var showZoomedHeaderImage by remember { mutableStateOf(false) }

    val resolvedTitle = draft.title.trim().ifBlank {
        tr("Tajuk Siaran (Pratonton)", "Post Title (Preview)")
    }
    val resolvedAuthor = draft.authorName.trim().ifBlank {
        defaultAuthorName.trim().ifBlank { tr("Pentadbir Gereja", "Church Admin") }
    }
    val structuredContent = draft.buildStructuredContent()
    val resolvedSummary = if (draft.summary.trim().isNotEmpty()) {
        draft.summary.trim()
    } else if (draft.hasValidContentForSave()) {
        draft.resolvedSummaryForSave()
    } else {
        ""
    }

    val previewArticle = NewsArticle(
        id = "preview-draft",
        title = resolvedTitle,
        summary = resolvedSummary,
        content = structuredContent,
        category = draft.categoryCode,
        authorName = resolvedAuthor,
        coverPreset = CoverPreset.CUSTOM.name,
        imageUrl = draft.imageUrl.trim().takeIf { it.isNotBlank() },
        imageBase64 = draft.imageBase64,
        pinned = draft.pinned,
        published = draft.published
    )

    val parsedFormat = parseNewsPostFormat(previewArticle)
    val customBadgeTag = when (parsedFormat.formatType) {
        NewsPostFormatType.NEWS_ANNOUNCEMENT -> parsedFormat.highlightTag
        NewsPostFormatType.OTHERS -> parsedFormat.topicTag
        NewsPostFormatType.DEVOTIONAL -> ""
    }
    val hasHeaderImage = previewArticle.hasCustomHeaderImage()
    val titleFontFamily = if (parsedFormat.formatType == NewsPostFormatType.DEVOTIONAL) {
        PlayfairDisplayFontFamily
    } else {
        MaterialTheme.typography.headlineMedium.fontFamily
    }
    val authorByline = tr("Oleh $resolvedAuthor • Pratonton", "By $resolvedAuthor • Preview")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler { onDismiss() }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .testTag("news_post_preview_dialog")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("close_news_preview_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = tr("Tutup pratonton", "Close preview")
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.Visibility,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Pratonton Siaran", "Post Preview"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tr(
                                    "Paparan sebagaimana dibaca oleh jemaat",
                                    "Reader view as seen by congregation"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (draft.published) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            }
                        ) {
                            Text(
                                text = if (draft.published) {
                                    tr("Akan Terbit", "Ready")
                                } else {
                                    tr("Draf", "Draft")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (draft.published) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onErrorContainer
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(tr("Edit", "Edit"))
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 28.dp)
                ) {
                    @Composable
                    fun PreviewBadgesRow() {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NewsPostFormatBadge(
                                formatType = parsedFormat.formatType,
                                customTag = customBadgeTag
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = resolveNewsCategoryLabel(previewArticle.category, categories, lang),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                            if (draft.pinned) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        text = tr("Berita Utama", "Pinned"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (hasHeaderImage) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp)
                                .testTag("news_preview_header_image")
                        ) {
                            BulletinCoverImage(
                                coverPreset = CoverPreset.CUSTOM,
                                imageUrl = previewArticle.imageUrl,
                                imageBase64 = previewArticle.imageBase64,
                                contentDescription = previewArticle.title,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable { showZoomedHeaderImage = true }
                            )
                        }
                    } else {
                        val headerTint = parsedFormat.formatType.containerColor().copy(alpha = 0.62f)
                        val headerBottom = MaterialTheme.colorScheme.surface
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.verticalGradient(listOf(headerTint, headerBottom)))
                                .testTag("news_preview_title_header")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 18.dp)
                            ) {
                                PreviewBadgesRow()
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = previewArticle.title,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = titleFontFamily,
                                        fontSize = 26.sp,
                                        lineHeight = 33.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("news_preview_title_text")
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = authorByline,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        HorizontalDivider(
                            color = parsedFormat.formatType.accentColor().copy(alpha = 0.24f)
                        )
                    }

                    Column(modifier = Modifier.padding(20.dp)) {
                        if (hasHeaderImage) {
                            PreviewBadgesRow()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = previewArticle.title,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = titleFontFamily,
                                    fontSize = 24.sp,
                                    lineHeight = 30.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("news_preview_title_text")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = authorByline,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        val hasPreviewBodyOrExtras = draft.hasValidContentForSave() ||
                            draft.summary.trim().isNotEmpty() ||
                            parsedFormat.highlightTag.isNotBlank() ||
                            parsedFormat.eventDateTime.isNotBlank() ||
                            parsedFormat.eventLocation.isNotBlank() ||
                            parsedFormat.actionNote.isNotBlank() ||
                            parsedFormat.scriptureRef.isNotBlank() ||
                            parsedFormat.scriptureQuote.isNotBlank() ||
                            parsedFormat.keyTakeaway.isNotBlank() ||
                            parsedFormat.closingPrayer.isNotBlank() ||
                            parsedFormat.topicTag.isNotBlank() ||
                            parsedFormat.highlightIntro.isNotBlank() ||
                            parsedFormat.keyPoints.isNotEmpty() ||
                            parsedFormat.footnote.isNotBlank()

                        if (hasPreviewBodyOrExtras) {
                            NewsDetailFormattedContent(
                                article = previewArticle,
                                parsed = parsedFormat,
                                fontScale = 1f,
                                isBoldText = false,
                                onCopyVerse = { verse ->
                                    clipboard.setText(AnnotatedString(verse))
                                }
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = tr(
                                        "Belum ada isi kandungan atau gambar ditambah lagi.",
                                        "No body content or inline images added yet."
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showZoomedHeaderImage) {
        ZoomableNewsImageDialog(
            imageUrl = previewArticle.imageUrl,
            imageBase64 = previewArticle.imageBase64,
            caption = previewArticle.title,
            onDismiss = { showZoomedHeaderImage = false }
        )
    }
}
