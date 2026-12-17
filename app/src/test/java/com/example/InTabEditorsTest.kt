package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.NewsCategory
import com.example.data.ScheduleCategory
import com.example.ui.components.AdminNewsEditorScreen
import com.example.ui.components.AdminScheduleEditorScreen
import com.example.ui.components.IBADAH_AHAD_SIBTT_TITLE
import com.example.ui.components.NewsPostFormatType
import com.example.ui.components.ScheduleFormatType
import com.example.ui.components.parseIbadahAhadSibttDescription
import com.example.ui.components.parseNewsPostContent
import com.example.ui.theme.BuletinSibTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InTabEditorsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `in-tab news editor opens without dialog, switches formats, supports back and save`() {
        var backClicks = 0
        var savedTitle = ""
        var savedContent = ""
        var savedCategory = ""

        composeRule.setContent {
            BuletinSibTheme {
                AdminNewsEditorScreen(
                    initial = null,
                    initialFormatType = NewsPostFormatType.DEVOTIONAL,
                    defaultAuthorName = "Pdt. Markus",
                    isBusy = false,
                    onBack = { backClicks++ },
                    onSave = { title, _, content, category, _, _, _, _, _, _, _ ->
                        savedTitle = title
                        savedContent = content
                        savedCategory = category
                    }
                )
            }
        }

        // Verify in-tab screen is shown and popup dialog is not used
        composeRule.onNodeWithTag("admin_news_editor_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_news_editor_dialog").assertDoesNotExist()
        composeRule.onNodeWithTag("news_format_structured_card_devotional").performScrollTo().assertIsDisplayed()

        // Switch to Others and then to News/Announcement
        composeRule.onNodeWithTag("news_format_tab_others").performScrollTo().performClick()
        composeRule.onNodeWithTag("news_format_structured_card_others").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("news_format_tab_news_announcement").performScrollTo().performClick()
        composeRule.onNodeWithTag("news_format_structured_card_news_announcement").assertDoesNotExist()
        composeRule.onNodeWithTag("add_inline_image_button").assertDoesNotExist()

        // Back button invokes onBack
        composeRule.onNodeWithTag("news_editor_back_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, backClicks)

        // Fill required fields and save
        composeRule.onNodeWithTag("news_title_input").performScrollTo().performTextInput("Gotong-Royong Jemaat")
        composeRule.onNodeWithTag("news_summary_input").performScrollTo().performTextInput("Kerja amal membersihkan kawasan gereja.")
        composeRule.onNodeWithTag("news_content_input").performScrollTo().performTextInput("Semua anggota dijemput hadir jam 8 pagi.")
        composeRule.onNodeWithTag("save_news_button").performClick()
        composeRule.waitForIdle()

        assertEquals("Gotong-Royong Jemaat", savedTitle)
        assertEquals(NewsCategory.PENGUMUMAN.code, savedCategory)
        val parsed = parseNewsPostContent(savedContent, savedCategory)
        assertTrue(parsed.isStructured)
        assertEquals(NewsPostFormatType.NEWS_ANNOUNCEMENT, parsed.formatType)
    }

    @Test
    fun `in-tab standard schedule editor renders directly in tab, handles back and save`() {
        var backClicks = 0
        var savedTitle = ""
        var savedDesc = ""
        var savedCategory = ""

        composeRule.setContent {
            BuletinSibTheme {
                AdminScheduleEditorScreen(
                    initial = null,
                    initialFormatType = ScheduleFormatType.STANDARD,
                    isBusy = false,
                    onBack = { backClicks++ },
                    onSave = { title, desc, category, _, _, _, _, _, _, _, _ ->
                        savedTitle = title
                        savedDesc = desc
                        savedCategory = category
                    }
                )
            }
        }

        composeRule.onNodeWithTag("admin_schedule_editor_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("schedule_editor_title").assertIsDisplayed()

        // Back button invokes onBack
        composeRule.onNodeWithTag("schedule_editor_back_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, backClicks)

        composeRule.onNodeWithTag("schedule_title_input").performScrollTo().performTextInput("Persekutuan Doa Tengah Minggu")
        composeRule.onNodeWithTag("schedule_description_input").performScrollTo().performTextInput("Doa syafaat bersama di ruang utama.")
        composeRule.onNodeWithTag("save_schedule_button").performClick()
        composeRule.waitForIdle()

        assertEquals("Persekutuan Doa Tengah Minggu", savedTitle)
        assertEquals("Doa syafaat bersama di ruang utama.", savedDesc)
        assertEquals(ScheduleCategory.IBADAH.code, savedCategory)
    }

    @Test
    fun `in-tab Ibadah Ahad schedule editor saves structured ministry roster`() {
        var savedTitle = ""
        var savedDesc = ""

        composeRule.setContent {
            BuletinSibTheme {
                AdminScheduleEditorScreen(
                    initial = null,
                    initialFormatType = ScheduleFormatType.IBADAH_AHAD_SIBTT,
                    isBusy = false,
                    onBack = {},
                    onSave = { title, desc, _, _, _, _, _, _, _, _, _ ->
                        savedTitle = title
                        savedDesc = desc
                    }
                )
            }
        }

        composeRule.onNodeWithTag("admin_schedule_editor_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("sibtt_field_mc").performScrollTo().performTextInput("Sdr. Daniel")
        composeRule.onNodeWithTag("save_schedule_button").performClick()
        composeRule.waitForIdle()

        assertEquals(IBADAH_AHAD_SIBTT_TITLE, savedTitle)
        val parsed = parseIbadahAhadSibttDescription(savedDesc)
        assertNotNull(parsed)
    }
}
