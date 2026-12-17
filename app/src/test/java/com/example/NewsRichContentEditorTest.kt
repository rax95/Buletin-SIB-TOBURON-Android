package com.example

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.NewsArticle
import com.example.data.NewsCategory
import com.example.ui.components.AdminNewsEditorScreen
import com.example.ui.components.NewsBodyBlock
import com.example.ui.components.NewsBodyRichContentRenderer
import com.example.ui.components.NewsDetailFormattedContent
import com.example.ui.components.NewsInlineImage
import com.example.ui.components.NewsPostFormatType
import com.example.ui.components.NewsPostStructuredData
import com.example.ui.components.addImageNextToRow
import com.example.ui.components.buildAutoNewsSummaryPreview
import com.example.ui.components.buildNewsShareText
import com.example.ui.components.buildStructuredNewsContent
import com.example.ui.components.encodeNewsBodyBlocks
import com.example.ui.components.extractReadableNewsContent
import com.example.ui.components.parseNewsBodyBlocks
import com.example.ui.components.parseNewsPostContent
import com.example.ui.components.removeInlineImageFromBlocks
import com.example.ui.components.resolveNewsSummaryPreview
import com.example.ui.components.splitParagraphBlockForInlineImage
import com.example.ui.components.updateInlineImageCaptionInBlocks
import com.example.ui.theme.BuletinSibTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NewsRichContentEditorTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `body blocks encode and decode round trip preserves multi-paragraph and side-by-side images with special characters`() {
        val blocks = listOf(
            NewsBodyBlock.Paragraph(id = "p1", text = "First paragraph of the bulletin story."),
            NewsBodyBlock.ImageRow(
                id = "r1",
                images = listOf(
                    NewsInlineImage(
                        id = "i1",
                        imageUrl = "https://example.com/sky.jpg?w=800&tag=a;b",
                        caption = "Nice photograph of sky; bright [morning] | 100%"
                    )
                )
            ),
            NewsBodyBlock.Paragraph(id = "p2", text = "Second paragraph continues below the image."),
            NewsBodyBlock.ImageRow(
                id = "r2",
                images = listOf(
                    NewsInlineImage(id = "i2", imageBase64 = "QUJDREVGRw==", caption = "Left church hall"),
                    NewsInlineImage(id = "i3", imageUrl = "https://example.com/fellowship.jpg", caption = "Right fellowship")
                )
            )
        )

        val encoded = encodeNewsBodyBlocks(blocks)
        val decoded = parseNewsBodyBlocks(encoded)

        assertEquals(4, decoded.size)
        assertEquals("First paragraph of the bulletin story.", (decoded[0] as NewsBodyBlock.Paragraph).text)

        val row1 = decoded[1] as NewsBodyBlock.ImageRow
        assertEquals(1, row1.images.size)
        assertEquals("https://example.com/sky.jpg?w=800&tag=a;b", row1.images[0].imageUrl)
        assertEquals("Nice photograph of sky; bright [morning] | 100%", row1.images[0].caption)

        assertEquals("Second paragraph continues below the image.", (decoded[2] as NewsBodyBlock.Paragraph).text)

        val row2 = decoded[3] as NewsBodyBlock.ImageRow
        assertEquals(2, row2.images.size)
        assertEquals("QUJDREVGRw==", row2.images[0].imageBase64)
        assertEquals("Left church hall", row2.images[0].caption)
        assertEquals("Right fellowship", row2.images[1].caption)
    }

    @Test
    fun `extractReadableNewsContent and buildNewsShareText strip raw Base64 while keeping readable captions`() {
        val body = encodeNewsBodyBlocks(
            listOf(
                NewsBodyBlock.Paragraph("p1", "Opening paragraph."),
                NewsBodyBlock.ImageRow(
                    "r1",
                    listOf(
                        NewsInlineImage("i1", imageBase64 = "VERYLONGBASE64DATA123456", caption = "Sanctuary morning")
                    )
                ),
                NewsBodyBlock.Paragraph("p2", "Closing paragraph.")
            )
        )
        val structured = buildStructuredNewsContent(
            NewsPostStructuredData(
                formatType = NewsPostFormatType.NEWS_ANNOUNCEMENT,
                isStructured = true,
                highlightTag = "Rasmi",
                body = body
            )
        )
        val article = NewsArticle(
            id = "rich-1",
            title = "Sunday Bulletin",
            summary = "Brief lead caption",
            content = structured,
            category = NewsCategory.PENGUMUMAN.code,
            authorName = "Editorial"
        )

        val readable = extractReadableNewsContent(article)
        assertFalse(readable.contains("VERYLONGBASE64DATA123456"))
        assertFalse(readable.contains("[[IMG_ROW:"))
        assertTrue(readable.contains("Opening paragraph."))
        assertTrue(readable.contains("[Sanctuary morning]"))
        assertTrue(readable.contains("Closing paragraph."))

        val shared = buildNewsShareText(article)
        assertFalse(shared.contains("VERYLONGBASE64DATA123456"))
        assertTrue(shared.contains("Sunday Bulletin"))
        assertTrue(shared.contains("Closing paragraph."))
    }

    @Test
    fun `block mutation helpers split paragraph, add beside, update caption, and remove cleanly`() {
        var seq = 1
        val initial = listOf(NewsBodyBlock.Paragraph("p0", "Para One\nPara Two"))

        val split = splitParagraphBlockForInlineImage(
            blocks = initial,
            paragraphId = "p0",
            cursorPosition = "Para One\n".length,
            newImage = NewsInlineImage("img1", imageUrl = "https://example.com/1.jpg", caption = "Sky"),
            nextBlockIdProvider = { "gen_${seq++}" }
        )

        assertEquals(3, split.size)
        assertEquals("Para One", (split[0] as NewsBodyBlock.Paragraph).text)
        val row = split[1] as NewsBodyBlock.ImageRow
        assertEquals(1, row.images.size)
        assertEquals("Para Two", (split[2] as NewsBodyBlock.Paragraph).text)

        val withSecondBeside = addImageNextToRow(
            blocks = split,
            rowId = row.id,
            newImage = NewsInlineImage("img2", imageUrl = "https://example.com/2.jpg", caption = "Garden")
        )
        assertEquals(2, (withSecondBeside[1] as NewsBodyBlock.ImageRow).images.size)

        val updatedCaption = updateInlineImageCaptionInBlocks(
            blocks = withSecondBeside,
            rowId = row.id,
            imageId = "img2",
            newCaption = "Church garden"
        )
        assertEquals("Church garden", (updatedCaption[1] as NewsBodyBlock.ImageRow).images[1].caption)

        val afterRemoveOne = removeInlineImageFromBlocks(
            blocks = updatedCaption,
            rowId = row.id,
            imageId = "img1",
            fallbackBlockIdProvider = { "fb_${seq++}" }
        )
        assertEquals(1, (afterRemoveOne[1] as NewsBodyBlock.ImageRow).images.size)
        assertEquals("Church garden", (afterRemoveOne[1] as NewsBodyBlock.ImageRow).images[0].caption)
    }

    @Test
    fun `in-tab news editor inserts multiple inline images between paragraphs and beside existing image then renders captions`() {
        var savedContent = ""

        composeRule.setContent {
            BuletinSibTheme {
                AdminNewsEditorScreen(
                    initial = null,
                    initialFormatType = NewsPostFormatType.NEWS_ANNOUNCEMENT,
                    defaultAuthorName = "Admin",
                    isBusy = false,
                    onBack = {},
                    onSave = { _, _, content, _, _, _, _, _, _, _, _ ->
                        savedContent = content
                    }
                )
            }
        }

        // Tap Header Image card opens Header Image dialog and closes
        composeRule.onNodeWithTag("news_header_image_picker").performClick()
        composeRule.onNodeWithTag("news_header_image_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("news_header_image_done_button").performClick()

        composeRule.onNodeWithTag("news_title_input").performScrollTo().performTextInput("Community Search Update")
        composeRule.onNodeWithTag("news_summary_input").performScrollTo().performTextInput("Neighbors helping search for Ciko.")

        // Type multi-line content in Full Content -> triggers "Add image here?" prompt
        composeRule.onNodeWithTag("news_content_input").performScrollTo().performTextInput("First paragraph updates.\n")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("inline_add_image_here_prompt_button").performScrollTo().assertIsDisplayed()

        // Accept prompt -> opens "Add image here?" popup dialog
        composeRule.onNodeWithTag("inline_add_image_here_prompt_button").performClick()
        composeRule.onNodeWithTag("news_inline_image_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("inline_image_url_input").performScrollTo().performTextInput("https://example.com/sky.jpg")
        composeRule.onNodeWithTag("inline_image_caption_input").performScrollTo().performTextInput("Nice photograph of sky")
        composeRule.onNodeWithTag("confirm_insert_inline_image_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("news_inline_image_dialog").assertDoesNotExist()

        // Caption rendered below inline image inside editor
        composeRule.onNodeWithText("Nice photograph of sky").performScrollTo().assertIsDisplayed()

        // Add another image right next to the first image (side-by-side)
        composeRule.onNodeWithTag("add_image_beside_blk_101").performScrollTo().performClick()
        composeRule.onNodeWithTag("news_inline_image_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("inline_image_url_input").performScrollTo().performTextInput("https://example.com/park.jpg")
        composeRule.onNodeWithTag("inline_image_caption_input").performScrollTo().performTextInput("Second angle photo")
        composeRule.onNodeWithTag("confirm_insert_inline_image_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("news_inline_image_dialog").assertDoesNotExist()

        // Continue typing in the paragraph below the images
        composeRule.onNodeWithTag("news_content_input_2").performScrollTo().performTextInput("Second paragraph continues here.")
        composeRule.onNodeWithTag("save_news_button").performClick()
        composeRule.waitForIdle()

        val parsed = parseNewsPostContent(savedContent, NewsCategory.PENGUMUMAN.code)
        assertTrue(parsed.isStructured)
        val blocks = parsed.bodyBlocks
        assertEquals(3, blocks.size)
        assertEquals("First paragraph updates.", (blocks[0] as NewsBodyBlock.Paragraph).text)
        val imageRow = blocks[1] as NewsBodyBlock.ImageRow
        assertEquals(2, imageRow.images.size)
        assertEquals("Nice photograph of sky", imageRow.images[0].caption)
        assertEquals("Second angle photo", imageRow.images[1].caption)
        assertEquals("Second paragraph continues here.", (blocks[2] as NewsBodyBlock.Paragraph).text)
    }

    @Test
    fun `rich content renderer displays paragraphs, inline images, and italic captions`() {
        val rawBody = encodeNewsBodyBlocks(
            listOf(
                NewsBodyBlock.Paragraph("p0", "Beloved German Shepherd story paragraph one."),
                NewsBodyBlock.ImageRow(
                    "r0",
                    listOf(
                        NewsInlineImage(
                            id = "img_sky",
                            imageUrl = "https://example.com/sky.jpg",
                            caption = "Nice photograph of sky"
                        )
                    )
                ),
                NewsBodyBlock.Paragraph("p1", "Volunteers continue organizing search parties.")
            )
        )
        val article = NewsArticle(
            id = "render-1",
            title = "Local Search",
            summary = "Community effort",
            content = buildStructuredNewsContent(
                NewsPostStructuredData(
                    formatType = NewsPostFormatType.NEWS_ANNOUNCEMENT,
                    isStructured = true,
                    body = rawBody
                )
            ),
            category = NewsCategory.PENGUMUMAN.code
        )
        val parsed = parseNewsPostContent(article.content, article.category)

        composeRule.setContent {
            BuletinSibTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    NewsDetailFormattedContent(
                        article = article,
                        parsed = parsed,
                        fontScale = 1f,
                        isBoldText = false,
                        onCopyVerse = {}
                    )
                    NewsBodyRichContentRenderer(
                        rawBody = rawBody,
                        fontScale = 1f,
                        contentWeight = FontWeight.Normal,
                        lineHeightSp = 24f
                    )
                }
            }
        }

        assertTrue(composeRule.onAllNodesWithText("Nice photograph of sky").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("Beloved German Shepherd story paragraph one.").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("Volunteers continue organizing search parties.").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun `touching between paragraphs pops up small add image button nested on the very right of touched location`() {
        var savedContent = ""
        val initialArticle = NewsArticle(
            id = "multi-para-1",
            title = "Multi Paragraph Draft",
            summary = "Existing draft",
            content = buildStructuredNewsContent(
                NewsPostStructuredData(
                    formatType = NewsPostFormatType.NEWS_ANNOUNCEMENT,
                    isStructured = true,
                    body = "Paragraph one story text.\n\nParagraph two continuation."
                )
            ),
            category = NewsCategory.PENGUMUMAN.code
        )

        composeRule.setContent {
            BuletinSibTheme {
                AdminNewsEditorScreen(
                    initial = initialArticle,
                    initialFormatType = NewsPostFormatType.NEWS_ANNOUNCEMENT,
                    defaultAuthorName = "Admin",
                    isBusy = false,
                    onBack = {},
                    onSave = { _, _, content, _, _, _, _, _, _, _, _ ->
                        savedContent = content
                    }
                )
            }
        }

        // Initially not popped up until user clicks/touches between paragraphs or presses Enter
        composeRule.onNodeWithTag("inline_add_image_here_prompt_button").assertDoesNotExist()

        val contentNode = composeRule.onNodeWithTag("news_content_input").performScrollTo()
        val layoutResults = mutableListOf<TextLayoutResult>()
        contentNode.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layoutResults)
        assertTrue(layoutResults.isNotEmpty())
        val layout = layoutResults.first()

        // Tap inside the middle of line 0 ("one") -> should NOT pop up prompt
        val midLineX = ((layout.getLineLeft(0) + layout.getLineRight(0)) / 2f).coerceAtLeast(12f)
        val midLineY = (layout.getLineTop(0) + layout.getLineBottom(0)) / 2f
        contentNode.performTouchInput {
            click(Offset(midLineX, midLineY))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("inline_add_image_here_prompt_button").assertDoesNotExist()

        // Tap on the blank line (index of second '\n') between Paragraph 1 and Paragraph 2
        val gapIndex = "Paragraph one story text.\n".length
        val gapRect = layout.getCursorRect(gapIndex)
        contentNode.performTouchInput {
            click(Offset(x = 24f, y = gapRect.center.y))
        }
        composeRule.waitForIdle()

        val promptNode = composeRule.onNodeWithTag("inline_add_image_here_prompt_button")
        promptNode.performScrollTo().assertIsDisplayed()

        // Verify small button nests flush to the very right and vertically aligned to the touched gap
        val contentBounds = contentNode.getUnclippedBoundsInRoot()
        val promptBounds = promptNode.getUnclippedBoundsInRoot()
        assertTrue(
            "Expected prompt button right (${promptBounds.right}) near content right (${contentBounds.right})",
            promptBounds.right >= contentBounds.right - 2.dp
        )
        assertTrue(
            "Expected prompt button left (${promptBounds.left}) on the right side of content (${contentBounds.left})",
            promptBounds.left > contentBounds.left + ((contentBounds.right - contentBounds.left) * 0.3f)
        )
        assertTrue(
            "Expected prompt button vertically overlapping content area (${promptBounds.top}..${promptBounds.bottom} vs ${contentBounds.top}..${contentBounds.bottom})",
            promptBounds.top >= contentBounds.top - 2.dp && promptBounds.bottom <= contentBounds.bottom + 14.dp
        )

        // Tap the popped-up small button to insert an image right between Paragraph 1 and Paragraph 2
        promptNode.performClick()
        composeRule.onNodeWithTag("news_inline_image_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("inline_image_url_input").performScrollTo().performTextInput("https://example.com/between.jpg")
        composeRule.onNodeWithTag("inline_image_caption_input").performScrollTo().performTextInput("Between paragraphs")
        composeRule.onNodeWithTag("confirm_insert_inline_image_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("save_news_button").performClick()
        composeRule.waitForIdle()

        val parsed = parseNewsPostContent(savedContent, NewsCategory.PENGUMUMAN.code)
        val blocks = parsed.bodyBlocks
        assertEquals(3, blocks.size)
        assertEquals("Paragraph one story text.", (blocks[0] as NewsBodyBlock.Paragraph).text)
        assertEquals("Between paragraphs", (blocks[1] as NewsBodyBlock.ImageRow).images.first().caption)
        assertEquals("Paragraph two continuation.", (blocks[2] as NewsBodyBlock.Paragraph).text)
    }

    @Test
    fun `optional brief summary auto-generates clean preview from full content when left blank`() {
        val multiSentenceBody = encodeNewsBodyBlocks(
            listOf(
                NewsBodyBlock.Paragraph(
                    "p0",
                    "Residents of Maplewood are rallying together to help locate Ciko this weekend. Please check backyards and neighborhood parks carefully."
                ),
                NewsBodyBlock.ImageRow(
                    "r0",
                    listOf(NewsInlineImage("img0", imageBase64 = "LONGBASE64PAYLOAD", caption = "Neighborhood flyer"))
                )
            )
        )
        val sentencePreview = buildAutoNewsSummaryPreview(multiSentenceBody)
        assertEquals(
            "Residents of Maplewood are rallying together to help locate Ciko this weekend.",
            sentencePreview
        )
        assertFalse(sentencePreview.contains("LONGBASE64PAYLOAD"))

        val longUnpunctuated = "This community bulletin shares full details about the upcoming youth retreat at Kundasang with families and friends joining from every cell group across Sabah this month"
        val wordClipped = buildAutoNewsSummaryPreview(longUnpunctuated, maxChars = 90)
        assertTrue(wordClipped.length <= 90)
        assertTrue(wordClipped.endsWith("…"))

        val blankSummaryArticle = NewsArticle(
            id = "auto-sum-1",
            title = "Youth Retreat",
            summary = "",
            content = multiSentenceBody,
            category = NewsCategory.PENGUMUMAN.code
        )
        assertEquals(
            "Residents of Maplewood are rallying together to help locate Ciko this weekend.",
            resolveNewsSummaryPreview(blankSummaryArticle)
        )

        var savedSummary = ""
        var savedContent = ""
        composeRule.setContent {
            BuletinSibTheme {
                AdminNewsEditorScreen(
                    initial = null,
                    initialFormatType = NewsPostFormatType.NEWS_ANNOUNCEMENT,
                    defaultAuthorName = "Admin",
                    isBusy = false,
                    onBack = {},
                    onSave = { _, summary, content, _, _, _, _, _, _, _, _ ->
                        savedSummary = summary
                        savedContent = content
                    }
                )
            }
        }

        // Leave news_summary_input completely blank -> still saves without validation error
        composeRule.onNodeWithTag("news_title_input").performScrollTo().performTextInput("Neighborhood Prayer Walk")
        composeRule.onNodeWithTag("news_content_input").performScrollTo().performTextInput(
            "Everyone is invited to join our Saturday morning prayer walk around the parish grounds. Light breakfast follows at 9 AM."
        )
        composeRule.onNodeWithTag("save_news_button").performClick()
        composeRule.waitForIdle()

        assertEquals(
            "Everyone is invited to join our Saturday morning prayer walk around the parish grounds.",
            savedSummary
        )
        assertTrue(savedContent.contains("Light breakfast follows at 9 AM."))
    }
}
