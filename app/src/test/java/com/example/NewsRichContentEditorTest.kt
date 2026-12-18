package com.example

import android.graphics.Bitmap
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import com.example.data.CoverPreset
import com.example.data.NewsArticle
import com.example.data.NewsCategory
import com.example.data.UiState
import com.example.ui.components.AdminNewsEditorScreen
import com.example.ui.components.NewsBodyBlock
import com.example.ui.components.NewsBodyRichContentRenderer
import com.example.ui.components.NewsDetailFormattedContent
import com.example.ui.components.NewsInlineImage
import com.example.ui.components.NewsPostFormatType
import com.example.ui.components.NewsPostStructuredData
import com.example.ui.screens.NewsScreen
import com.example.ui.components.addImageNextToRow
import com.example.ui.components.buildAutoNewsSummaryPreview
import com.example.ui.components.buildNewsFullContentExcerpt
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
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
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
        val pickerRegistryOwner = fakeImagePickerRegistryOwner(createTempImageUri())

        composeRule.setContent {
            BuletinSibTheme {
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides pickerRegistryOwner) {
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
        }

        // Tap Header Image card opens Header Image dialog and closes
        composeRule.onNodeWithTag("news_header_image_picker").performClick()
        composeRule.onNodeWithTag("news_header_image_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("news_header_image_url_input").assertDoesNotExist()
        composeRule.onNodeWithTag("news_header_image_done_button").performClick()

        composeRule.onNodeWithTag("news_title_input").performScrollTo().performTextInput("Community Search Update")
        composeRule.onNodeWithTag("news_summary_input").performScrollTo().performTextInput("Neighbors helping search for Ciko.")

        // Type multi-line content in Full Content -> triggers "Add image here?" prompt
        composeRule.onNodeWithTag("news_content_input").performScrollTo().performTextInput("First paragraph updates.\n")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("inline_add_image_here_prompt_button").performScrollTo().assertIsDisplayed()

        // Accept prompt -> opens "Add image here?" popup dialog without URL field
        composeRule.onNodeWithTag("inline_add_image_here_prompt_button").performClick()
        composeRule.onNodeWithTag("news_inline_image_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("inline_image_url_input").assertDoesNotExist()
        composeRule.onNodeWithTag("inline_image_gallery_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("KB •", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("inline_image_caption_input").performScrollTo().performTextInput("Nice photograph of sky")
        composeRule.onNodeWithTag("confirm_insert_inline_image_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("news_inline_image_dialog").assertDoesNotExist()

        // Caption rendered below inline image inside editor
        composeRule.onNodeWithText("Nice photograph of sky").performScrollTo().assertIsDisplayed()

        // Add another image right next to the first image (side-by-side) via File picker
        composeRule.onNodeWithTag("add_image_beside_blk_101").performScrollTo().performClick()
        composeRule.onNodeWithTag("news_inline_image_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("inline_image_url_input").assertDoesNotExist()
        composeRule.onNodeWithTag("inline_image_file_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("KB •", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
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
        assertTrue(!imageRow.images[0].imageBase64.isNullOrBlank())
        assertTrue(!imageRow.images[1].imageBase64.isNullOrBlank())
        assertEquals(null, imageRow.images[0].imageUrl)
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

        val pickerRegistryOwner = fakeImagePickerRegistryOwner(createTempImageUri())

        composeRule.setContent {
            BuletinSibTheme {
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides pickerRegistryOwner) {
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
        composeRule.onNodeWithTag("inline_image_url_input").assertDoesNotExist()
        composeRule.onNodeWithTag("inline_image_gallery_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("KB •", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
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
        val fullContentExcerpt = buildNewsFullContentExcerpt(
            blankSummaryArticle.copy(summary = "Short summary"),
            maxChars = 120
        )
        assertTrue(fullContentExcerpt.startsWith("Residents of Maplewood are rallying together to help locate Ciko this weekend."))
        assertTrue(fullContentExcerpt.length <= 120)
        assertTrue(fullContentExcerpt.endsWith("…"))
        assertFalse(fullContentExcerpt.contains("LONGBASE64PAYLOAD"))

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

    private fun createTempImageUri(width: Int = 120, height: Int = 80): Uri {
        val file = File.createTempFile("test_bulletin_photo_", ".png")
        file.deleteOnExit()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return Uri.fromFile(file)
    }

    private fun fakeImagePickerRegistryOwner(imageUri: Uri): ActivityResultRegistryOwner =
        object : ActivityResultRegistryOwner {
            override val activityResultRegistry: ActivityResultRegistry =
                object : ActivityResultRegistry() {
                    @Suppress("UNCHECKED_CAST")
                    override fun <I, O> onLaunch(
                        requestCode: Int,
                        contract: ActivityResultContract<I, O>,
                        input: I,
                        options: ActivityOptionsCompat?
                    ) {
                        dispatchResult(requestCode, imageUri as O)
                    }
                }
        }

    private fun encodeTestBitmapBase64(width: Int, height: Int): String {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    @Test
    fun `post editor preserves original image aspect ratio without cropping and supports click pinch-to-zoom`() {
        val portraitBase64 = encodeTestBitmapBase64(100, 200)
        val landscapeBase64 = encodeTestBitmapBase64(200, 100)

        val encodedBody = encodeNewsBodyBlocks(
            listOf(
                NewsBodyBlock.Paragraph("p0", "Story opening paragraph."),
                NewsBodyBlock.ImageRow(
                    "r0",
                    listOf(
                        NewsInlineImage(
                            id = "portrait_img",
                            imageBase64 = portraitBase64,
                            caption = "Tall portrait sky"
                        )
                    )
                ),
                NewsBodyBlock.ImageRow(
                    "r1",
                    listOf(
                        NewsInlineImage(
                            id = "landscape_img",
                            imageBase64 = landscapeBase64,
                            caption = "Wide landscape view"
                        )
                    )
                )
            )
        )
        val article = NewsArticle(
            id = "ratio-1",
            title = "Original Ratio Story",
            summary = "",
            content = buildStructuredNewsContent(
                NewsPostStructuredData(
                    formatType = NewsPostFormatType.NEWS_ANNOUNCEMENT,
                    isStructured = true,
                    body = encodedBody
                )
            ),
            category = NewsCategory.PENGUMUMAN.code
        )

        composeRule.setContent {
            BuletinSibTheme {
                AdminNewsEditorScreen(
                    initial = article,
                    initialFormatType = NewsPostFormatType.NEWS_ANNOUNCEMENT,
                    defaultAuthorName = "Admin",
                    isBusy = false,
                    onBack = {},
                    onSave = { _, _, _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }

        val portraitNode = composeRule.onNodeWithTag("editor_inline_image_clickable_img_0_0")
            .performScrollTo()
        portraitNode.assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            val b = portraitNode.getUnclippedBoundsInRoot()
            val w = (b.right - b.left).value
            val h = (b.bottom - b.top).value
            h > w * 1.5f
        }
        val pBounds = portraitNode.getUnclippedBoundsInRoot()
        val pWidth = (pBounds.right - pBounds.left).value
        val pHeight = (pBounds.bottom - pBounds.top).value
        assertTrue("Expected portrait height ($pHeight) > width ($pWidth) without landscape crop", pHeight > pWidth * 1.5f)

        val landscapeNode = composeRule.onNodeWithTag("editor_inline_image_clickable_img_1_0")
            .performScrollTo()
        landscapeNode.assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            val b = landscapeNode.getUnclippedBoundsInRoot()
            val w = (b.right - b.left).value
            val h = (b.bottom - b.top).value
            w > h * 1.5f
        }
        val lBounds = landscapeNode.getUnclippedBoundsInRoot()
        val lWidth = (lBounds.right - lBounds.left).value
        val lHeight = (lBounds.bottom - lBounds.top).value
        assertTrue("Expected landscape width ($lWidth) > height ($lHeight) in ~2:1 ratio", lWidth > lHeight * 1.5f)

        // Clicking image in post editor opens pinch-zoomable lightbox
        portraitNode.performClick()
        composeRule.onNodeWithTag("news_image_zoom_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("news_image_zoom_content").assertIsDisplayed()
        composeRule.onNodeWithTag("news_image_zoom_badge").assertIsDisplayed()

        // Pinch out (two fingers moving apart) zooms in (> 100%)
        val viewport = composeRule.onNodeWithTag("news_image_zoom_viewport")
        viewport.performTouchInput {
            pinch(
                start0 = center - Offset(20f, 0f),
                end0 = center - Offset(120f, 0f),
                start1 = center + Offset(20f, 0f),
                end1 = center + Offset(120f, 0f)
            )
        }
        composeRule.waitForIdle()
        val zoomedBadgeText = composeRule.onNodeWithTag("news_image_zoom_badge", useUnmergedTree = false)
            .fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
        assertTrue("Expected zoomed percentage badge after pinch out, got: $zoomedBadgeText", zoomedBadgeText.contains("%"))

        // Pinch back in reduces zoom back down
        viewport.performTouchInput {
            pinch(
                start0 = center - Offset(120f, 0f),
                end0 = center - Offset(15f, 0f),
                start1 = center + Offset(120f, 0f),
                end1 = center + Offset(15f, 0f)
            )
        }
        composeRule.waitForIdle()
        val resetBadgeText = composeRule.onNodeWithTag("news_image_zoom_badge", useUnmergedTree = false)
            .fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
        assertTrue(
            "Expected pinch-in to reset or reduce zoom from '$zoomedBadgeText', got '$resetBadgeText'",
            !resetBadgeText.contains("%") || resetBadgeText != zoomedBadgeText
        )

        // Close lightbox returns to editor
        composeRule.onNodeWithTag("news_image_zoom_close_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("news_image_zoom_dialog").assertDoesNotExist()
    }

    @Test
    fun `post editor removes preset images and defaults to title header when no header image chosen`() {
        var savedPreset: CoverPreset? = null
        var savedImageUrl: String? = "unexpected"
        var savedImageBase64: String? = "unexpected"
        val pickerRegistryOwner = fakeImagePickerRegistryOwner(createTempImageUri())

        composeRule.setContent {
            BuletinSibTheme {
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides pickerRegistryOwner) {
                    AdminNewsEditorScreen(
                        initial = null,
                        initialFormatType = NewsPostFormatType.NEWS_ANNOUNCEMENT,
                        defaultAuthorName = "Admin",
                        isBusy = false,
                        onBack = {},
                        onSave = { _, _, _, _, _, coverPreset, imageUrl, imageBase64, _, _, _ ->
                            savedPreset = coverPreset
                            savedImageUrl = imageUrl
                            savedImageBase64 = imageBase64
                        }
                    )
                }
            }
        }

        // Empty header card indicates adding header image or falling back to Title header
        composeRule.onNodeWithTag("news_header_image_picker").performScrollTo()
        composeRule.onNodeWithTag("news_header_empty_state", useUnmergedTree = true).assertIsDisplayed()

        // Type title first so Title preview inside header dialog reflects it
        composeRule.onNodeWithTag("news_title_input").performScrollTo().performTextInput("Sunday Thanksgiving Gathering")
        composeRule.onNodeWithTag("news_header_image_picker").performClick()
        composeRule.onNodeWithTag("news_header_image_dialog").assertIsDisplayed()

        // Preset image chips and URL field are completely removed
        composeRule.onNodeWithTag("news_cover_preset_chip_SANCTUARY").assertDoesNotExist()
        composeRule.onNodeWithTag("news_cover_preset_chip_WORSHIP").assertDoesNotExist()
        composeRule.onNodeWithTag("news_cover_preset_chip_FELLOWSHIP").assertDoesNotExist()
        composeRule.onNodeWithTag("news_header_image_url_input").assertDoesNotExist()

        // Title header preview is shown while no header image is selected
        composeRule.onNodeWithTag("news_header_title_preview").assertIsDisplayed()
        composeRule.onNode(
            hasText("Sunday Thanksgiving Gathering") and hasAnyAncestor(hasTestTag("news_header_title_preview"))
        ).assertIsDisplayed()

        // Picking a photo switches preview cleanly and enables clear button; clearing returns Title header preview
        composeRule.onNodeWithTag("news_header_gallery_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasTestTag("news_header_image_clear_button")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("news_header_title_preview").assertDoesNotExist()
        composeRule.onNodeWithTag("news_header_image_clear_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("news_header_title_preview").assertIsDisplayed()

        composeRule.onNodeWithTag("news_header_image_done_button").performClick()
        composeRule.onNodeWithTag("news_content_input").performScrollTo().performTextInput("Join us this Sunday at 9 AM.")
        composeRule.onNodeWithTag("save_news_button").performClick()
        composeRule.waitForIdle()

        assertEquals(CoverPreset.CUSTOM, savedPreset)
        assertEquals(null, savedImageUrl)
        assertEquals(null, savedImageBase64)
    }

    @Test
    fun `main tab post cards show custom header image when present and display full content opening words with title header when no custom header photo`() {
        val noImageArticle = NewsArticle(
            id = "no-img-1",
            title = "Annual Church Cleaning Day",
            summary = "Separate short summary label",
            content = "Everyone is welcome to serve together at the church hall this Saturday morning.",
            category = NewsCategory.PENGUMUMAN.code,
            coverPreset = CoverPreset.SANCTUARY.code,
            imageUrl = null,
            imageBase64 = null
        )
        val imageArticle = NewsArticle(
            id = "with-img-1",
            title = "Youth Camp Photos",
            summary = "Highlights from the weekend retreat.",
            content = "Thank you for praying for our youth campers.",
            category = NewsCategory.WARTA.code,
            coverPreset = CoverPreset.CUSTOM.code,
            imageBase64 = encodeTestBitmapBase64(160, 100)
        )

        val inlineImagePayload = encodeNewsBodyBlocks(
            listOf(
                NewsBodyBlock.Paragraph(id = "p1", text = "Read our mission team report below with testimonies from the village."),
                NewsBodyBlock.ImageRow(
                    id = "r1",
                    images = listOf(
                        com.example.ui.components.NewsInlineImage(
                            id = "img1",
                            imageBase64 = encodeTestBitmapBase64(160, 120),
                            caption = "Mission team photo"
                        )
                    )
                )
            )
        )
        val inlineImageArticle = NewsArticle(
            id = "inline-img-1",
            title = "Mission Trip Update",
            summary = "Brief outreach summary",
            content = inlineImagePayload,
            category = NewsCategory.RENUNGAN.code,
            coverPreset = CoverPreset.CUSTOM.code,
            imageUrl = null,
            imageBase64 = null
        )

        composeRule.setContent {
            BuletinSibTheme {
                NewsScreen(
                    newsState = UiState.Success(listOf(noImageArticle, inlineImageArticle, imageArticle)),
                    featuredSchedules = emptyList(),
                    newsCategories = NewsCategory.defaultCategoryItems(),
                    scheduleCategories = emptyList(),
                    mainThemeConfig = null,
                    searchQuery = "",
                    selectedCategory = null,
                    bookmarkedIds = emptySet(),
                    commentsState = UiState.Success(emptyList()),
                    isPostingComment = false,
                    currentUserId = "u1",
                    isGuest = false,
                    isAdmin = false,
                    isExpandedScreen = false,
                    focusedNewsId = null,
                    onConsumeFocusedNews = {},
                    onSearchQueryChange = {},
                    onSelectCategory = {},
                    onToggleBookmark = {},
                    onObserveComments = {},
                    onPostComment = { _, _, _, _, onComplete -> onComplete() },
                    onDeleteComment = { _, _, onDone -> onDone() },
                    onDetailVisibilityChange = {},
                    onOpenFeaturedSchedule = {},
                    onRemoveFeaturedSchedule = { _, onDone -> onDone() },
                    onTogglePinNews = {},
                    onEditNews = {},
                    onDeleteNews = { _, onDone -> onDone() },
                    onAddNews = {}
                )
            }
        }

        // 1. Cards WITHOUT a custom header photo convert title into header and display opening words of full content
        listOf(
            "no-img-1" to "Everyone is welcome to serve together at the church hall this Saturday morning.",
            "inline-img-1" to "Read our mission team report below with testimonies from the village."
        ).forEach { (articleId, expectedExcerpt) ->
            composeRule.onNodeWithTag("news_feed_lazy_column")
                .performScrollToNode(hasTestTag("news_card_$articleId"))
            composeRule.onNodeWithTag("news_card_$articleId").assertIsDisplayed()
            val cardBounds = composeRule.onNodeWithTag("news_card_$articleId").getUnclippedBoundsInRoot()
            val cardRatio = (cardBounds.right - cardBounds.left).value /
                (cardBounds.bottom - cardBounds.top).value
            assertEquals(4f / 3f, cardRatio, 0.03f)
            composeRule.onNodeWithTag("news_card_title_header_$articleId", useUnmergedTree = true).assertIsDisplayed()
            composeRule.onNodeWithTag("news_card_header_image_$articleId", useUnmergedTree = true).assertDoesNotExist()
            composeRule.onNode(
                hasText(expectedExcerpt) and hasAnyAncestor(hasTestTag("news_card_$articleId")),
                useUnmergedTree = true
            ).assertIsDisplayed()
        }

        // 2. Cards WITH a custom header photo show a visible (non-collapsed) header image and keep 4:3 card ratio
        composeRule.onNodeWithTag("news_feed_lazy_column")
            .performScrollToNode(hasTestTag("news_card_with-img-1"))
        composeRule.onNodeWithTag("news_card_with-img-1").assertIsDisplayed()
        val withImageBounds = composeRule.onNodeWithTag("news_card_with-img-1").getUnclippedBoundsInRoot()
        val withImageRatio = (withImageBounds.right - withImageBounds.left).value /
            (withImageBounds.bottom - withImageBounds.top).value
        assertEquals(4f / 3f, withImageRatio, 0.03f)
        val headerNode = composeRule.onNodeWithTag("news_card_header_image_with-img-1", useUnmergedTree = true)
        val headerBounds = headerNode.getUnclippedBoundsInRoot()
        assertTrue(
            "Expected visible custom header image height on Main tab post card; card=$withImageBounds header=$headerBounds",
            (headerBounds.bottom - headerBounds.top).value > 70f
        )
        headerNode.assertIsDisplayed()
        composeRule.onNodeWithTag("news_card_title_header_with-img-1", useUnmergedTree = true).assertDoesNotExist()

        // 3. Clicking no-image card opens detail reader with Title converted into hero header
        composeRule.onNodeWithTag("news_feed_lazy_column")
            .performScrollToNode(hasTestTag("news_card_no-img-1"))
        composeRule.onNodeWithTag("news_card_no-img-1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("news_detail_title_header").assertIsDisplayed()
        composeRule.onNodeWithTag("news_detail_title_text").assertIsDisplayed()
    }

    @Test
    fun `post editor preview button opens reader preview with title header fallback and closes intact`() {
        var savedTitle = ""
        var savedContent = ""

        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.EN) {
                BuletinSibTheme {
                    AdminNewsEditorScreen(
                        initial = null,
                        initialFormatType = NewsPostFormatType.NEWS_ANNOUNCEMENT,
                        defaultAuthorName = "Pastor Amos",
                        isBusy = false,
                        onBack = {},
                        onSave = { title, _, content, _, _, _, _, _, _, _, _ ->
                            savedTitle = title
                            savedContent = content
                        }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("news_title_input").performScrollTo().performTextInput("Easter Fellowship Lunch")
        composeRule.onNodeWithTag("news_summary_input").performScrollTo().performTextInput("All families are invited.")
        composeRule.onNodeWithTag("news_content_input").performScrollTo().performTextInput("Main hall opens at 11:30 AM.")

        composeRule.onNodeWithTag("news_editor_preview_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("news_post_preview_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("news_preview_title_header").assertIsDisplayed()
        composeRule.onNode(
            hasTestTag("news_preview_title_text") and hasText("Easter Fellowship Lunch")
        ).assertIsDisplayed()
        composeRule.onNode(
            hasText("All families are invited.") and hasAnyAncestor(hasTestTag("news_post_preview_dialog"))
        ).performScrollTo().assertIsDisplayed()
        composeRule.onNode(
            hasText("Main hall opens at 11:30 AM.") and hasAnyAncestor(hasTestTag("news_post_preview_dialog"))
        ).performScrollTo().assertIsDisplayed()

        // Closing preview preserves the draft and lets the user save normally
        composeRule.onNodeWithTag("close_news_preview_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("news_post_preview_dialog").assertDoesNotExist()

        composeRule.onNodeWithTag("save_news_button").performClick()
        composeRule.waitForIdle()

        assertEquals("Easter Fellowship Lunch", savedTitle)
        assertTrue(savedContent.contains("Main hall opens at 11:30 AM."))
    }

    @Test
    fun `post editor preview renders hero header image when custom header photo is added`() {
        val pickerRegistryOwner = fakeImagePickerRegistryOwner(createTempImageUri())

        composeRule.setContent {
            CompositionLocalProvider(
                LocalAppLanguage provides AppLanguage.EN,
                LocalActivityResultRegistryOwner provides pickerRegistryOwner
            ) {
                BuletinSibTheme {
                    AdminNewsEditorScreen(
                        initial = null,
                        initialFormatType = NewsPostFormatType.DEVOTIONAL,
                        defaultAuthorName = "Pastor Amos",
                        isBusy = false,
                        onBack = {},
                        onSave = { _, _, _, _, _, _, _, _, _, _, _ -> }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("news_header_image_picker").performClick()
        composeRule.onNodeWithTag("news_header_gallery_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasTestTag("news_header_image_clear_button")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("news_header_image_done_button").performClick()

        composeRule.onNodeWithTag("news_title_input").performScrollTo().performTextInput("Morning Hope Devotional")
        composeRule.onNodeWithTag("news_content_input").performScrollTo().performTextInput("Trust in His peace today.")

        composeRule.onNodeWithTag("news_editor_preview_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("news_post_preview_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("news_preview_header_image").assertIsDisplayed()
        composeRule.onNodeWithTag("news_preview_title_header").assertDoesNotExist()
        composeRule.onNode(
            hasTestTag("news_preview_title_text") and hasText("Morning Hope Devotional")
        ).performScrollTo().assertIsDisplayed()
    }
}
