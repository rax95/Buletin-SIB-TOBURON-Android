package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.AppVersionConfig
import com.example.data.CoverPreset
import com.example.data.MainThemeConfig
import com.example.data.UiState
import com.example.ui.screens.AdminScreen
import com.example.ui.theme.BuletinSibTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdminOverflowMenuTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setAdminContent() {
        composeRule.setContent {
            BuletinSibTheme {
                AdminScreen(
                    newsCount = 4,
                    schedulesCount = 2,
                    galleryCount = 6,
                    membersCount = 12,
                    membersState = UiState.Success(emptyList()),
                    searchQuery = "",
                    isBusy = false,
                    selectedMemberDetail = null,
                    isLoadingDetail = false,
                    adminMembers = emptyList(),
                    registeredUsers = emptyList(),
                    currentAdminUid = "admin-uid",
                    appVersionConfig = AppVersionConfig(
                        latestVersionCode = 15,
                        latestVersionName = "1.6.5"
                    ),
                    memberRegistrationConfig = null,
                    mainThemeConfig = MainThemeConfig(),
                    newsCoverPresets = CoverPreset.defaultPresetItems(),
                    onSearchQueryChange = {},
                    onMemberClick = {},
                    onDismissMemberDetail = {},
                    onAddMember = {},
                    onEditMember = {},
                    onDeleteMember = {},
                    onScanMemberQrClick = {},
                    onExportMembersClick = {},
                    onSaveMainTheme = { _, _, _, _, _ -> },
                    onToggleChristmasMode = {},
                    onResetMainTheme = { it() },
                    onSaveNewsCoverPreset = { _, _, _, _, _, _, onDone -> onDone() },
                    onDeleteNewsCoverPreset = { _, onDone -> onDone() },
                    onOpenAddAdminDialog = {},
                    onRemoveAdminMember = { _, onDone -> onDone() },
                    onCopyUid = {},
                    onManageAppVersionClick = {},
                    onEnsureMemberRegistrationConfig = {},
                    onSaveMemberRegistrationConfig = { _, _, _ -> },
                    onRegenerateMemberRegistrationToken = {},
                    onCopyRegistrationLink = {}
                )
            }
        }
    }

    @Test
    fun `moved items are absent from main admin list and present in top right 3 dot menu`() {
        setAdminContent()

        composeRule.onNodeWithTag("admin_church_members_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("admin_manage_administrator_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("admin_google_users_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("admin_more_menu_button").performScrollTo().assertIsDisplayed()

        assertEquals(0, composeRule.onAllNodesWithTag("admin_main_theme_card").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("admin_news_presets_card").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("admin_version_manager_card").fetchSemanticsNodes().size)

        composeRule.onNodeWithTag("admin_more_menu_button").performClick()

        composeRule.onNodeWithTag("admin_more_menu").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_menu_main_theme").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_menu_news_presets").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_menu_version_manager").assertIsDisplayed()
    }

    @Test
    fun `clicking each 3 dot menu item opens its subpage and navigates back`() {
        setAdminContent()

        composeRule.onNodeWithTag("admin_more_menu_button").performClick()
        composeRule.onNodeWithTag("admin_menu_main_theme").performClick()
        composeRule.onNodeWithTag("admin_main_theme_page").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_subpage_back_button").performClick()

        composeRule.onNodeWithTag("admin_more_menu_button").performClick()
        composeRule.onNodeWithTag("admin_menu_news_presets").performClick()
        composeRule.onNodeWithTag("admin_news_presets_page").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_subpage_back_button").performClick()

        composeRule.onNodeWithTag("admin_more_menu_button").performClick()
        composeRule.onNodeWithTag("admin_menu_version_manager").performClick()
        composeRule.onNodeWithTag("admin_version_manager_page").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_subpage_back_button").performClick()

        composeRule.onNodeWithTag("admin_tab_list").assertIsDisplayed()
    }
}
