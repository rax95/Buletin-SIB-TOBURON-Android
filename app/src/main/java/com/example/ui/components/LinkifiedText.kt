package com.example.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink

data class DetectedLinkMatch(
    val start: Int,
    val endExclusive: Int,
    val displayText: String,
    val resolvedUrl: String
)

private val URL_REGEX = Regex(
    """(?i)\b(?:https?://|www\.)[^\s<>"{}|\\^`\[\]]+"""
)

fun extractDetectedLinks(text: String): List<DetectedLinkMatch> {
    if (text.isBlank()) return emptyList()
    return URL_REGEX.findAll(text).mapNotNull { match ->
        var raw = match.value
        var end = match.range.last + 1
        while (raw.isNotEmpty()) {
            val last = raw.last()
            val shouldTrim = when (last) {
                '.', ',', ';', ':', '!', '?' -> true
                ')' -> raw.count { it == '(' } < raw.count { it == ')' }
                else -> false
            }
            if (shouldTrim) {
                raw = raw.dropLast(1)
                end -= 1
            } else {
                break
            }
        }
        if (raw.isBlank()) return@mapNotNull null
        val resolved = if (raw.startsWith("http://", ignoreCase = true) ||
            raw.startsWith("https://", ignoreCase = true)
        ) {
            raw
        } else {
            "https://$raw"
        }
        DetectedLinkMatch(
            start = match.range.first,
            endExclusive = end,
            displayText = raw,
            resolvedUrl = resolved
        )
    }.toList()
}

@Composable
fun LinkifiedText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    linkColor: Color = MaterialTheme.colorScheme.primary,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip
) {
    val uriHandler = LocalUriHandler.current
    val links = remember(text) { extractDetectedLinks(text) }

    if (links.isEmpty()) {
        Text(
            text = text,
            modifier = modifier,
            color = color,
            style = style,
            fontWeight = fontWeight,
            fontFamily = fontFamily,
            maxLines = maxLines,
            overflow = overflow
        )
        return
    }

    val linkStyles = remember(linkColor) {
        TextLinkStyles(
            style = SpanStyle(
                color = linkColor,
                textDecoration = TextDecoration.Underline,
                fontWeight = FontWeight.Medium
            )
        )
    }

    val annotated: AnnotatedString = remember(text, links, linkStyles, uriHandler) {
        buildAnnotatedString {
            var cursor = 0
            links.forEach { link ->
                if (link.start > cursor) {
                    append(text.substring(cursor, link.start))
                }
                val linkAnnotation = LinkAnnotation.Url(
                    url = link.resolvedUrl,
                    styles = linkStyles,
                    linkInteractionListener = {
                        runCatching { uriHandler.openUri(link.resolvedUrl) }
                    }
                )
                withLink(linkAnnotation) {
                    append(link.displayText)
                }
                cursor = link.endExclusive
            }
            if (cursor < text.length) {
                append(text.substring(cursor))
            }
        }
    }

    Text(
        text = annotated,
        modifier = modifier,
        color = color,
        style = style,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        maxLines = maxLines,
        overflow = overflow
    )
}
