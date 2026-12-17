package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CoverPreset
import com.example.data.NewsArticle
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.PlayfairDisplayFontFamily

fun NewsPostFormatType.icon(): ImageVector = when (this) {
    NewsPostFormatType.NEWS_ANNOUNCEMENT -> Icons.Filled.Campaign
    NewsPostFormatType.DEVOTIONAL -> Icons.Filled.AutoStories
    NewsPostFormatType.OTHERS -> Icons.Filled.AutoAwesome
}

@Composable
fun NewsPostFormatType.containerColor(): Color = when (this) {
    NewsPostFormatType.NEWS_ANNOUNCEMENT -> MaterialTheme.colorScheme.primaryContainer
    NewsPostFormatType.DEVOTIONAL -> MaterialTheme.colorScheme.secondaryContainer
    NewsPostFormatType.OTHERS -> MaterialTheme.colorScheme.tertiaryContainer
}

@Composable
fun NewsPostFormatType.onContainerColor(): Color = when (this) {
    NewsPostFormatType.NEWS_ANNOUNCEMENT -> MaterialTheme.colorScheme.onPrimaryContainer
    NewsPostFormatType.DEVOTIONAL -> MaterialTheme.colorScheme.onSecondaryContainer
    NewsPostFormatType.OTHERS -> MaterialTheme.colorScheme.onTertiaryContainer
}

@Composable
fun NewsPostFormatType.accentColor(): Color = when (this) {
    NewsPostFormatType.NEWS_ANNOUNCEMENT -> MaterialTheme.colorScheme.primary
    NewsPostFormatType.DEVOTIONAL -> MaterialTheme.colorScheme.secondary
    NewsPostFormatType.OTHERS -> MaterialTheme.colorScheme.tertiary
}

fun isUrgentHighlightTag(tag: String): Boolean {
    val upper = tag.trim().uppercase()
    return upper.contains("PENTING") || upper.contains("URGENT") || upper.contains("SEGERA")
}

@Composable
fun NewsPostFormatBadge(
    formatType: NewsPostFormatType,
    customTag: String = "",
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val urgent = formatType == NewsPostFormatType.NEWS_ANNOUNCEMENT && isUrgentHighlightTag(customTag)
    val bgColor = if (urgent) {
        DangerCrimson.copy(alpha = 0.94f)
    } else {
        formatType.containerColor().copy(alpha = 0.94f)
    }
    val fgColor = if (urgent) {
        Color.White
    } else {
        formatType.onContainerColor()
    }
    val labelText = buildString {
        append(formatType.localizedShortLabel(lang))
        val tag = customTag.trim()
        if (tag.isNotEmpty()) {
            append(" • ")
            append(tag)
        }
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(
            width = 0.75.dp,
            color = fgColor.copy(alpha = 0.18f)
        ),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 3.dp else 4.dp
            )
        ) {
            Icon(
                imageVector = formatType.icon(),
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(if (compact) 11.dp else 13.dp)
            )
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun NewsCardFormatMetadataStrip(
    parsed: NewsPostStructuredData,
    cardScale: Float,
    isGridCard: Boolean,
    modifier: Modifier = Modifier
) {
    when (parsed.formatType) {
        NewsPostFormatType.NEWS_ANNOUNCEMENT -> {
            val hasDate = parsed.eventDateTime.isNotBlank()
            val hasLoc = parsed.eventLocation.isNotBlank()
            if (hasDate || hasLoc) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = modifier
                        .fillMaxWidth()
                        .testTag("news_card_announcement_meta")
                ) {
                    if (hasDate) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f),
                            modifier = Modifier.weight(1f, fill = !hasLoc)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = parsed.eventDateTime,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = (if (isGridCard) 10f else 11f * cardScale.coerceAtMost(1.15f)).sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (hasLoc && !isGridCard) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                            modifier = Modifier.weight(1f, fill = !hasDate)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = parsed.eventLocation,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        NewsPostFormatType.DEVOTIONAL -> {
            if (parsed.scriptureRef.isNotBlank() || parsed.scriptureQuote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.34f),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    modifier = modifier
                        .fillMaxWidth()
                        .testTag("news_card_devotional_meta")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.height(IntrinsicSize.Min)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            if (parsed.scriptureRef.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MenuBook,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = parsed.scriptureRef,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (parsed.scriptureQuote.isNotBlank() && !isGridCard) {
                                Text(
                                    text = "“${parsed.scriptureQuote}”",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = PlayfairDisplayFontFamily,
                                        fontStyle = FontStyle.Italic,
                                        fontSize = (11.5f * cardScale.coerceAtMost(1.15f)).sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        NewsPostFormatType.OTHERS -> {
            val hasPoints = parsed.keyPoints.isNotEmpty()
            val hasHighlight = parsed.highlightIntro.isNotBlank()
            if (hasPoints || hasHighlight) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.34f),
                    modifier = modifier
                        .fillMaxWidth()
                        .testTag("news_card_others_meta")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bookmark,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (hasPoints) {
                                val count = parsed.keyPoints.size
                                val firstPoint = parsed.keyPoints.first()
                                if (isGridCard) {
                                    tr("$count sorotan", "$count highlights")
                                } else {
                                    "$firstPoint (+${(count - 1).coerceAtLeast(0)})".removeSuffix(" (+0)")
                                }
                            } else {
                                parsed.highlightIntro
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewsDetailFormattedContent(
    article: NewsArticle,
    parsed: NewsPostStructuredData,
    fontScale: Float,
    isBoldText: Boolean,
    onCopyVerse: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val summaryWeight = if (isBoldText) FontWeight.Bold else FontWeight.Medium
    val contentWeight = if (isBoldText) FontWeight.Bold else FontWeight.Normal

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        when (parsed.formatType) {
            NewsPostFormatType.NEWS_ANNOUNCEMENT -> {
                // Quick Brief Bento Card if structured dispatch details exist
                val hasBriefMeta = parsed.highlightTag.isNotBlank() ||
                    parsed.eventDateTime.isNotBlank() ||
                    parsed.eventLocation.isNotBlank() ||
                    parsed.actionNote.isNotBlank()
                if (hasBriefMeta) {
                    NewsAnnouncementDetailBriefCard(
                        parsed = parsed,
                        fontScale = fontScale,
                        modifier = Modifier.testTag("news_detail_announcement_brief")
                    )
                }

                if (article.summary.isNotBlank()) {
                    // Editorial Lead Deck with sharp left accent rail
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            LinkifiedText(
                                text = article.summary,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = summaryWeight,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = FontFamily.SansSerif,
                                    fontSize = (16f * fontScale).sp,
                                    lineHeight = (24f * fontScale).sp,
                                    fontWeight = summaryWeight
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(14.dp)
                                    .testTag("news_detail_summary_text")
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                NewsBodyRichContentRenderer(
                    rawBody = parsed.body.ifBlank { article.content },
                    fontScale = fontScale,
                    contentWeight = contentWeight,
                    lineHeightSp = 27f * fontScale,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("news_detail_content_text")
                )
            }

            NewsPostFormatType.DEVOTIONAL -> {
                // Scripture Reading Reference Chip
                if (parsed.scriptureRef.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
                        modifier = Modifier.testTag("news_detail_devotional_scripture_ref")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${tr("Bacaan Alkitab", "Scripture Reading")}: ${parsed.scriptureRef}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                // Sacred Scripture Pull-Quote Card
                if (parsed.scriptureQuote.isNotBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.30f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.30f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("news_detail_devotional_quote")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.38f),
                                            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.6f)
                                        )
                                    )
                                )
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "❝  ${tr("AYAT KUNCI", "KEY VERSE")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                IconButton(
                                    onClick = {
                                        val copyPayload = buildString {
                                            append("“${parsed.scriptureQuote}”")
                                            if (parsed.scriptureRef.isNotBlank()) {
                                                append(" (${parsed.scriptureRef})")
                                            }
                                        }
                                        onCopyVerse(copyPayload)
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = tr("Salin ayat kunci", "Copy key verse"),
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Text(
                                text = "“${parsed.scriptureQuote}”",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = if (isBoldText) FontFamily.SansSerif else PlayfairDisplayFontFamily,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = (18f * fontScale).sp,
                                    lineHeight = (27f * fontScale).sp,
                                    fontWeight = if (isBoldText) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (article.summary.isNotBlank()) {
                    // Contemplative Theme Intro
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LinkifiedText(
                            text = article.summary,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = summaryWeight,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = FontFamily.SansSerif,
                                fontSize = (15.5f * fontScale).sp,
                                lineHeight = (23.5f * fontScale).sp,
                                fontWeight = summaryWeight
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(14.dp)
                                .testTag("news_detail_summary_text")
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                // Main Reflection Body
                NewsBodyRichContentRenderer(
                    rawBody = parsed.body.ifBlank { article.content },
                    fontScale = fontScale,
                    contentWeight = contentWeight,
                    lineHeightSp = 28f * fontScale,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("news_detail_content_text")
                )

                // Faith Application Insight Card
                if (parsed.keyTakeaway.isNotBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("news_detail_devotional_takeaway")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Lightbulb,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = tr("Aplikasi Iman", "Faith Application"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                LinkifiedText(
                                    text = parsed.keyTakeaway,
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = contentWeight,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = (15f * fontScale).sp,
                                        lineHeight = (22f * fontScale).sp,
                                        fontWeight = contentWeight
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Closing Prayer Sanctuary Footer
                if (parsed.closingPrayer.isNotBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.26f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("news_detail_devotional_prayer")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VolunteerActivism,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = tr("Doa Penutup", "Closing Prayer"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            LinkifiedText(
                                text = parsed.closingPrayer,
                                fontFamily = if (isBoldText) FontFamily.SansSerif else PlayfairDisplayFontFamily,
                                fontWeight = if (isBoldText) FontWeight.Bold else FontWeight.Normal,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = if (isBoldText) FontFamily.SansSerif else PlayfairDisplayFontFamily,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = (16f * fontScale).sp,
                                    lineHeight = (25f * fontScale).sp,
                                    fontWeight = if (isBoldText) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            NewsPostFormatType.OTHERS -> {
                // Spotlight Topic + Intro Bento Card
                if (parsed.topicTag.isNotBlank() || parsed.highlightIntro.isNotBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.30f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.26f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("news_detail_others_spotlight")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            if (parsed.topicTag.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        text = parsed.topicTag.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (parsed.highlightIntro.isNotBlank()) {
                                LinkifiedText(
                                    text = parsed.highlightIntro,
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = (16.5f * fontScale).sp,
                                        lineHeight = (24f * fontScale).sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                if (article.summary.isNotBlank()) {
                    // Summary Lead
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LinkifiedText(
                            text = article.summary,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = summaryWeight,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = FontFamily.SansSerif,
                                fontSize = (16f * fontScale).sp,
                                lineHeight = (24f * fontScale).sp,
                                fontWeight = summaryWeight
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .padding(14.dp)
                                .testTag("news_detail_summary_text")
                        )
                    }
                }

                // Key Highlights Numbered Bento Block
                if (parsed.keyPoints.isNotEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("news_detail_others_keypoints")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text(
                                text = tr("Perkara Penting", "Key Highlights"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            parsed.keyPoints.forEachIndexed { index, point ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = (index + 1).toString().padStart(2, '0'),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }
                                    LinkifiedText(
                                        text = point,
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = contentWeight,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = (15f * fontScale).sp,
                                            lineHeight = (22f * fontScale).sp,
                                            fontWeight = contentWeight
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                NewsBodyRichContentRenderer(
                    rawBody = parsed.body.ifBlank { article.content },
                    fontScale = fontScale,
                    contentWeight = contentWeight,
                    lineHeightSp = 27f * fontScale,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("news_detail_content_text")
                )

                // Optional Footnote / Contact Card
                if (parsed.footnote.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("news_detail_others_footnote")
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            LinkifiedText(
                                text = parsed.footnote,
                                fontFamily = FontFamily.SansSerif,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = (13.5f * fontScale).sp,
                                    lineHeight = (20f * fontScale).sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewsAnnouncementDetailBriefCard(
    parsed: NewsPostStructuredData,
    fontScale: Float,
    modifier: Modifier = Modifier
) {
    val urgent = isUrgentHighlightTag(parsed.highlightTag)
    val accent = if (urgent) DangerCrimson else MaterialTheme.colorScheme.primary

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp)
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
                        imageVector = Icons.Filled.Campaign,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = tr("Ringkasan Maklumat", "Quick Dispatch Brief"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
                if (parsed.highlightTag.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (urgent) DangerCrimson else MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = parsed.highlightTag.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = if (urgent) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (parsed.eventDateTime.isNotBlank()) {
                AnnouncementBriefRow(
                    icon = Icons.Filled.CalendarMonth,
                    label = tr("Tarikh & Masa", "Date & Time"),
                    value = parsed.eventDateTime,
                    tint = MaterialTheme.colorScheme.primary,
                    fontScale = fontScale
                )
            }
            if (parsed.eventLocation.isNotBlank()) {
                AnnouncementBriefRow(
                    icon = Icons.Filled.LocationOn,
                    label = tr("Lokasi / Sasaran", "Location / Audience"),
                    value = parsed.eventLocation,
                    tint = MaterialTheme.colorScheme.secondary,
                    fontScale = fontScale
                )
            }
            if (parsed.actionNote.isNotBlank()) {
                AnnouncementBriefRow(
                    icon = Icons.Filled.CheckCircle,
                    label = tr("Tindakan / Nota", "Action / Note"),
                    value = parsed.actionNote,
                    tint = accent,
                    fontScale = fontScale
                )
            }
        }
    }
}

@Composable
private fun AnnouncementBriefRow(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    fontScale: Float
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = CircleShape,
            color = tint.copy(alpha = 0.14f),
            modifier = Modifier.size(30.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LinkifiedText(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = (14.5f * fontScale).sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun NewsBodyRichContentRenderer(
    rawBody: String,
    fontScale: Float,
    contentWeight: FontWeight,
    lineHeightSp: Float,
    modifier: Modifier = Modifier
) {
    val blocks = remember(rawBody) { parseNewsBodyBlocks(rawBody) }
    var zoomedImage by remember { mutableStateOf<NewsInlineImage?>(null) }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
    ) {
        blocks.forEachIndexed { index, block ->
            when (block) {
                is NewsBodyBlock.Paragraph -> {
                    if (block.text.isNotBlank()) {
                        LinkifiedText(
                            text = block.text,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = contentWeight,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = FontFamily.SansSerif,
                                fontSize = (17f * fontScale).sp,
                                lineHeight = lineHeightSp.sp,
                                fontWeight = contentWeight
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("news_detail_paragraph_$index")
                        )
                    }
                }

                is NewsBodyBlock.ImageRow -> {
                    if (block.images.size == 1) {
                        val img = block.images.first()
                        NewsInlineFigure(
                            image = img,
                            fontScale = fontScale,
                            isSideBySide = false,
                            onImageClick = { zoomedImage = img },
                            modifier = Modifier
                                .fillMaxWidth(0.76f)
                                .widthIn(max = 360.dp)
                                .testTag("news_detail_image_row_$index")
                        )
                    } else if (block.images.size >= 2) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("news_detail_image_row_$index")
                        ) {
                            block.images.forEach { img ->
                                NewsInlineFigure(
                                    image = img,
                                    fontScale = fontScale,
                                    isSideBySide = true,
                                    onImageClick = { zoomedImage = img },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    zoomedImage?.let { activeImg ->
        Dialog(
            onDismissRequest = { zoomedImage = null },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.92f),
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp)
                    ) {
                        BulletinCoverImage(
                            coverPreset = CoverPreset.CUSTOM,
                            imageUrl = activeImg.imageUrl,
                            imageBase64 = activeImg.imageBase64,
                            contentDescription = activeImg.caption.ifBlank { tr("Gambar artikel", "Article photo") },
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .heightIn(max = 540.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        if (activeImg.caption.isNotBlank()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = activeImg.caption,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontStyle = FontStyle.Italic
                                ),
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                    IconButton(
                        onClick = { zoomedImage = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = tr("Tutup pratonton gambar", "Close image preview"),
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NewsInlineFigure(
    image: NewsInlineImage,
    fontScale: Float,
    isSideBySide: Boolean,
    onImageClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onImageClick)
        ) {
            BulletinCoverImage(
                coverPreset = CoverPreset.CUSTOM,
                imageUrl = image.imageUrl,
                imageBase64 = image.imageBase64,
                contentDescription = image.caption.ifBlank { tr("Gambar dalam kandungan", "Inline content photo") },
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (isSideBySide) 1.25f else 1.48f)
            )
        }
        if (image.caption.isNotBlank()) {
            Text(
                text = image.caption,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontStyle = FontStyle.Italic,
                    fontSize = ((if (isSideBySide) 13f else 14f) * fontScale).sp,
                    lineHeight = ((if (isSideBySide) 18f else 20f) * fontScale).sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("news_detail_image_caption_${image.id}")
            )
        }
    }
}
