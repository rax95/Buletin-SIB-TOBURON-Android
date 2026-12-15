package com.example

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.NewsArticle
import com.example.data.NewsCategory
import com.example.ui.components.AdminNewsEditorDialog
import com.example.ui.components.NewsAdminFabWithMenu
import com.example.ui.components.NewsCardFormatMetadataStrip
import com.example.ui.components.NewsCreateFabState
import com.example.ui.components.NewsDetailFormattedContent
import com.example.ui.components.NewsPostFormatType
import com.example.ui.components.NewsPostStructuredData
import com.example.ui.components.buildNewsShareText
import com.example.ui.components.buildStructuredNewsContent
import com.example.ui.components.inferLegacyPostFormat
import com.example.ui.components.parseNewsPostContent
import com.example.ui.components.parseNewsPostFormat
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
class NewsPostFormatTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `structured round trip preserves News Announcement fields`() {
        val original = NewsPostStructuredData(
            formatType = NewsPostFormatType.NEWS_ANNOUNCEMENT,
            isStructured = true,
            highlightTag = "Penting",
            eventDateTime = "Ahad, 21 Dis • 8:00 AM",
            eventLocation = "Gereja SIB Toburon Tengah",
            actionNote = "Sila daftar di kaunter selepas kebaktian",
            body = "Semua ahli keluarga dijemput hadir untuk kebaktian kesyukuran.\nPendaftaran dibuka awal."
        )
        val encoded = buildStructuredNewsContent(original)
        val decoded = parseNewsPostContent(encoded, NewsCategory.PENGUMUMAN.code)

        assertTrue(decoded.isStructured)
        assertEquals(NewsPostFormatType.NEWS_ANNOUNCEMENT, decoded.formatType)
        assertEquals("Penting", decoded.highlightTag)
        assertEquals("Ahad, 21 Dis • 8:00 AM", decoded.eventDateTime)
        assertEquals("Gereja SIB Toburon Tengah", decoded.eventLocation)
        assertEquals("Sila daftar di kaunter selepas kebaktian", decoded.actionNote)
        assertEquals(original.body, decoded.body)
    }

    @Test
    fun `structured round trip preserves Devotional fields`() {
        val original = NewsPostStructuredData(
            formatType = NewsPostFormatType.DEVOTIONAL,
            isStructured = true,
            scriptureRef = "Mazmur 23:1–3",
            scriptureQuote = "TUHAN adalah gembalaku, takkan kekurangan aku.",
            keyTakeaway = "Serahkan kebimbangan minggu ini dalam doa pagi.",
            closingPrayer = "Tuhan Yesus, pimpin langkah kami hari ini. Amin.",
            body = "Gembala yang baik mengenal setiap domba-Nya dengan nama.\nKita dipanggil untuk percaya."
        )
        val encoded = buildStructuredNewsContent(original)
        val decoded = parseNewsPostContent(encoded, NewsCategory.RENUNGAN.code)

        assertTrue(decoded.isStructured)
        assertEquals(NewsPostFormatType.DEVOTIONAL, decoded.formatType)
        assertEquals("Mazmur 23:1–3", decoded.scriptureRef)
        assertEquals("TUHAN adalah gembalaku, takkan kekurangan aku.", decoded.scriptureQuote)
        assertEquals("Serahkan kebimbangan minggu ini dalam doa pagi.", decoded.keyTakeaway)
        assertEquals("Tuhan Yesus, pimpin langkah kami hari ini. Amin.", decoded.closingPrayer)
        assertEquals(original.body, decoded.body)
    }

    @Test
    fun `structured round trip preserves Others fields and cleans keyPoints`() {
        val original = NewsPostStructuredData(
            formatType = NewsPostFormatType.OTHERS,
            isStructured = true,
            topicTag = "Komuniti",
            highlightIntro = "Gotong-royong membersihkan dewan gereja berjaya dilaksanakan.",
            keyPoints = listOf("35 belia hadir", "- Peralatan selesai disusun"),
            footnote = "Hubungi En. Lukas untuk jadual minggu depan.",
            body = "Terima kasih kepada semua sukarelawan yang menyumbang masa dan tenaga."
        )
        val encoded = buildStructuredNewsContent(original)
        val decoded = parseNewsPostContent(encoded, NewsCategory.PELAYANAN.code)

        assertTrue(decoded.isStructured)
        assertEquals(NewsPostFormatType.OTHERS, decoded.formatType)
        assertEquals("Komuniti", decoded.topicTag)
        assertEquals("Gotong-royong membersihkan dewan gereja berjaya dilaksanakan.", decoded.highlightIntro)
        assertEquals(listOf("35 belia hadir", "Peralatan selesai disusun"), decoded.keyPoints)
        assertEquals("Hubungi En. Lukas untuk jadual minggu depan.", decoded.footnote)
        assertEquals(original.body, decoded.body)
    }

    @Test
    fun `legacy plain article infers format from category without marking structured`() {
        assertEquals(NewsPostFormatType.DEVOTIONAL, inferLegacyPostFormat(NewsCategory.RENUNGAN.code))
        assertEquals(NewsPostFormatType.NEWS_ANNOUNCEMENT, inferLegacyPostFormat(NewsCategory.WARTA.code))
        assertEquals(NewsPostFormatType.NEWS_ANNOUNCEMENT, inferLegacyPostFormat(NewsCategory.PENGUMUMAN.code))
        assertEquals(NewsPostFormatType.OTHERS, inferLegacyPostFormat(NewsCategory.PELAYANAN.code))

        val legacyArticle = NewsArticle(
            id = "legacy-1",
            title = "Renungan Pagi",
            summary = "Ringkasan lama",
            content = "Teks renungan biasa tanpa penanda struktur.",
            category = NewsCategory.RENUNGAN.code
        )
        val parsed = parseNewsPostFormat(legacyArticle)
        assertFalse(parsed.isStructured)
        assertEquals(NewsPostFormatType.DEVOTIONAL, parsed.formatType)
        assertEquals("Teks renungan biasa tanpa penanda struktur.", parsed.body)

        val shareText = buildNewsShareText(legacyArticle.copy(authorName = "Pdt. Markus"))
        assertTrue(shareText.contains("Renungan Pagi"))
        assertTrue(shareText.contains("Teks renungan biasa"))
        assertTrue(shareText.contains("— Pdt. Markus"))
    }

    @Test
    fun `plus icon FAB has no Write News label and reveals three format menu choices on click`() {
        val fabState = NewsCreateFabState()
        val chosenFormats = mutableListOf<NewsPostFormatType>()

        composeRule.setContent {
            BuletinSibTheme {
                NewsAdminFabWithMenu(
                    fabState = fabState,
                    onCreatePost = { chosenFormats += it }
                )
            }
        }

        // FAB shows only icon initially; no "Write News" / "Tulis Berita" text, menu collapsed
        composeRule.onNodeWithTag("admin_fab_news").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("Write News").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Tulis Berita").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("admin_fab_news_menu").assertDoesNotExist()

        // Tap + opens 3-item menu
        composeRule.onNodeWithTag("admin_fab_news").performClick()
        composeRule.onNodeWithTag("admin_fab_news_menu").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_fab_news_announcement").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_fab_news_devotional").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_fab_news_others").assertIsDisplayed()

        // Selecting Devotional triggers callback with DEVOTIONAL format and closes menu
        composeRule.onNodeWithTag("admin_fab_news_devotional").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(NewsPostFormatType.DEVOTIONAL), chosenFormats)
        assertEquals(NewsPostFormatType.DEVOTIONAL, fabState.formatToCreate)
        composeRule.onNodeWithTag("admin_fab_news_menu").assertDoesNotExist()
    }

    @Test
    fun `admin editor dialog opens in requested format switches formats and saves structured content`() {
        var savedTitle = ""
        var savedContent = ""
        var savedCategory = ""

        composeRule.setContent {
            BuletinSibTheme {
                AdminNewsEditorDialog(
                    initial = null,
                    initialFormatType = NewsPostFormatType.DEVOTIONAL,
                    defaultAuthorName = "Pdt. Markus",
                    isBusy = false,
                    onDismiss = {},
                    onSave = { title, _, content, category, _, _, _, _, _, _, _ ->
                        savedTitle = title
                        savedContent = content
                        savedCategory = category
                    }
                )
            }
        }

        // Starts on Devotional structured card
        composeRule.onNodeWithTag("news_format_structured_card_devotional").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("news_devotional_scripture_ref_input").performScrollTo().assertIsDisplayed()

        // Switch to Others format tab and inspect Others fields
        composeRule.onNodeWithTag("news_format_tab_others").performScrollTo().performClick()
        composeRule.onNodeWithTag("news_format_structured_card_others").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("news_others_topic_input").performScrollTo().assertIsDisplayed()

        // Switch back to News/Announcement format tab and save
        composeRule.onNodeWithTag("news_format_tab_news_announcement").performScrollTo().performClick()
        composeRule.onNodeWithTag("news_format_structured_card_news_announcement").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("news_title_input").performScrollTo().performTextInput("Mesyuarat Agung Tahunan")
        composeRule.onNodeWithTag("news_summary_input").performScrollTo().performTextInput("Semua anggota baptisan dijemput hadir.")
        composeRule.onNodeWithTag("news_announcement_datetime_input").performScrollTo().performTextInput("Ahad, 11 Jan • 10:30 AM")
        composeRule.onNodeWithTag("news_content_input").performScrollTo().performTextInput("Agenda merangkumi laporan kewangan dan pelan tahunan.")
        composeRule.onNodeWithTag("save_news_button").performClick()

        composeRule.waitForIdle()
        assertEquals("Mesyuarat Agung Tahunan", savedTitle)
        assertEquals(NewsCategory.PENGUMUMAN.code, savedCategory)
        val parsedSaved = parseNewsPostContent(savedContent, savedCategory)
        assertTrue(parsedSaved.isStructured)
        assertEquals(NewsPostFormatType.NEWS_ANNOUNCEMENT, parsedSaved.formatType)
        assertEquals("Ahad, 11 Jan • 10:30 AM", parsedSaved.eventDateTime)
        assertTrue(parsedSaved.body.contains("Agenda merangkumi laporan kewangan"))
    }

    @Test
    fun `reader and card metadata render modern structured layout blocks for each post type`() {
        val announcementStructured = NewsPostStructuredData(
            formatType = NewsPostFormatType.NEWS_ANNOUNCEMENT,
            isStructured = true,
            highlightTag = "Penting",
            eventDateTime = "Sabtu, 27 Dis • 9:00 AM",
            eventLocation = "Dewan Utama",
            actionNote = "Sila daftar awal",
            body = "Warta mesyuarat jemaat hujung tahun."
        )
        val announcementArticle = NewsArticle(
            id = "ann-1",
            title = "Taklimat Akhir Tahun",
            summary = "Taklimat khas bersama pemimpin sel.",
            content = buildStructuredNewsContent(announcementStructured),
            category = NewsCategory.PENGUMUMAN.code
        )

        val devotionalStructured = NewsPostStructuredData(
            formatType = NewsPostFormatType.DEVOTIONAL,
            isStructured = true,
            scriptureRef = "Yohanes 3:16",
            scriptureQuote = "Karena begitu besar kasih Allah akan dunia ini.",
            keyTakeaway = "Kongsi kasih Kristus dengan seorang jiran hari ini.",
            closingPrayer = "Terima kasih Tuhan untuk kasih-Mu. Amin.",
            body = "Kasih Allah dinyatakan melalui pengorbanan yang nyata."
        )
        val devotionalArticle = NewsArticle(
            id = "dev-1",
            title = "Kasih Yang Mengubahkan",
            summary = "Renungan tentang anugerah penyelamatan.",
            content = buildStructuredNewsContent(devotionalStructured),
            category = NewsCategory.RENUNGAN.code
        )

        val othersStructured = NewsPostStructuredData(
            formatType = NewsPostFormatType.OTHERS,
            isStructured = true,
            topicTag = "Komuniti",
            highlightIntro = "Gotong-royong gereja berjalan lancar.",
            keyPoints = listOf("35 belia hadir", "Dewan kemas dan bersih"),
            footnote = "Terima kasih kepada semua sukarelawan.",
            body = "Perkongsian komuniti SIB Toburon."
        )
        val othersArticle = NewsArticle(
            id = "oth-1",
            title = "Gotong-Royong Komuniti",
            summary = "Laporan ringkas aktiviti komuniti.",
            content = buildStructuredNewsContent(othersStructured),
            category = NewsCategory.PELAYANAN.code
        )

        composeRule.setContent {
            BuletinSibTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                    NewsCardFormatMetadataStrip(
                        parsed = announcementStructured,
                        cardScale = 1f,
                        isGridCard = false
                    )
                    NewsDetailFormattedContent(
                        article = announcementArticle,
                        parsed = announcementStructured,
                        fontScale = 1f,
                        isBoldText = false,
                        onCopyVerse = {}
                    )
                    NewsCardFormatMetadataStrip(
                        parsed = devotionalStructured,
                        cardScale = 1f,
                        isGridCard = false
                    )
                    NewsDetailFormattedContent(
                        article = devotionalArticle,
                        parsed = devotionalStructured,
                        fontScale = 1f,
                        isBoldText = false,
                        onCopyVerse = {}
                    )
                    NewsCardFormatMetadataStrip(
                        parsed = othersStructured,
                        cardScale = 1f,
                        isGridCard = false
                    )
                    NewsDetailFormattedContent(
                        article = othersArticle,
                        parsed = othersStructured,
                        fontScale = 1f,
                        isBoldText = false,
                        onCopyVerse = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("news_card_announcement_meta").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("news_detail_announcement_brief").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("news_card_devotional_meta").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("news_detail_devotional_scripture_ref").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("news_detail_devotional_quote").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("news_detail_devotional_takeaway").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("news_detail_devotional_prayer").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("news_card_others_meta").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("news_detail_others_spotlight").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("news_detail_others_keypoints").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("news_detail_others_footnote").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Yohanes 3:16").performScrollTo().assertIsDisplayed()
    }
}
