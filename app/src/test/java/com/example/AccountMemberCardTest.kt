package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.BaptismStatus
import com.example.data.ChurchMemberDetail
import com.example.data.UserProfile
import com.example.ui.components.OwnMemberIdCard
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.BuletinSibTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AccountMemberCardTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `populated member card renders horizontal portrait and tabbed tiles with bottom action buttons`() {
        var viewDetailsClicked = false
        var updateDetailsClicked = false

        val member = ChurchMemberDetail(
            id = "m-1",
            fullName = "Raxx Kunang",
            birthDate = "1995-04-30",
            baptismStatus = BaptismStatus.DIBAPTIS.code,
            sibMembershipNumber = null,
            memberEmail = "raxx@example.com"
        )
        val profile = UserProfile(
            id = "u-1",
            displayName = "Raxx Kunang",
            email = "raxx@example.com"
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.EN) {
                BuletinSibTheme {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        OwnMemberIdCard(
                            ownMemberDetail = member,
                            userProfile = profile,
                            currentUserDisplayName = "Raxx Kunang",
                            currentUserEmail = "raxx@example.com",
                            onFillOrEditMemberDetails = { updateDetailsClicked = true },
                            onViewFullDetails = { viewDetailsClicked = true }
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("account_member_id_card").assertIsDisplayed()
        composeRule.onNodeWithText("GEREJA SIB TOBURON").assertIsDisplayed()
        composeRule.onNodeWithText("CONGREGATION MEMBER CARD").assertIsDisplayed()
        composeRule.onNodeWithText("Raxx Kunang").assertIsDisplayed()

        val photoNode = composeRule.onNodeWithTag("member_id_passport_photo").assertIsDisplayed()
        val dobNode = composeRule.onNodeWithTag("kad_ahli_dob_value").assertIsDisplayed()
        composeRule.onNodeWithTag("kad_ahli_baptism_value").assertIsDisplayed()
        val sibNoNode = composeRule.onNodeWithTag("kad_ahli_sib_number_value").assertIsDisplayed()

        val photoBounds = photoNode.getUnclippedBoundsInRoot()
        val dobBounds = dobNode.getUnclippedBoundsInRoot()
        val sibBounds = sibNoNode.getUnclippedBoundsInRoot()

        // Passport photo sits on the left while stacked info strips sit to its right
        assertTrue(
            "Expected photo right (${photoBounds.right}) <= dob left (${dobBounds.left})",
            photoBounds.right <= dobBounds.left
        )
        assertTrue(
            "Expected SIB strip below DOB strip",
            sibBounds.top >= dobBounds.bottom
        )

        val viewBtn = composeRule.onNodeWithTag("account_view_full_member_details_button")
            .performScrollTo()
        viewBtn.assertIsDisplayed()
        val updateBtn = composeRule.onNodeWithTag("account_edit_member_details_button")
            .performScrollTo()
        updateBtn.assertIsDisplayed()
        val qrBtn = composeRule.onNodeWithTag("member_card_qr_code")
            .performScrollTo()
        qrBtn.assertIsDisplayed()

        // Bottom action buttons sit below the ID card body (measure both at the same scroll position)
        val cardBounds = composeRule.onNodeWithTag("account_member_id_card").getUnclippedBoundsInRoot()
        val viewBounds = viewBtn.getUnclippedBoundsInRoot()
        assertTrue(
            "Expected View details button (${viewBounds.top}) below card (${cardBounds.bottom})",
            viewBounds.top >= cardBounds.bottom
        )

        viewBtn.performClick()
        assertTrue(viewDetailsClicked)

        updateBtn.performClick()
        assertTrue(updateDetailsClicked)

        qrBtn.performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("member_qr_enlarged_dialog").assertIsDisplayed()
    }

    @Test
    fun `unfilled member card renders fill details button and linking notice`() {
        var fillClicked = false

        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.EN) {
                BuletinSibTheme {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        OwnMemberIdCard(
                            ownMemberDetail = null,
                            userProfile = null,
                            currentUserDisplayName = "Grace",
                            currentUserEmail = "grace@example.com",
                            onFillOrEditMemberDetails = { fillClicked = true },
                            onViewFullDetails = {}
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("Grace").assertIsDisplayed()
        composeRule.onNodeWithText("Fill in member details to link your Member Card.")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("account_fill_member_details_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertTrue(fillClicked)
    }

    @Test
    fun `member card keeps layout and readability when dark mode is enabled`() {
        val member = ChurchMemberDetail(
            id = "m-dark",
            fullName = "Raxx Kunang",
            birthDate = "1995-04-30",
            baptismStatus = BaptismStatus.DIBAPTIS.code,
            sibMembershipNumber = "SIB-0042",
            memberEmail = "raxx@example.com"
        )
        val profile = UserProfile(
            id = "u-dark",
            displayName = "Raxx Kunang",
            email = "raxx@example.com"
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.MS) {
                BuletinSibTheme(darkTheme = true, christmasMode = true) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        OwnMemberIdCard(
                            ownMemberDetail = member,
                            userProfile = profile,
                            currentUserDisplayName = "Raxx Kunang",
                            currentUserEmail = "raxx@example.com",
                            onFillOrEditMemberDetails = {},
                            onViewFullDetails = {}
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("account_member_id_card").assertIsDisplayed()
        composeRule.onNodeWithText("KAD AHLI JEMAAT").assertIsDisplayed()
        composeRule.onNodeWithText("Raxx Kunang").assertIsDisplayed()
        composeRule.onNodeWithTag("kad_ahli_dob_value").assertIsDisplayed()
        composeRule.onNodeWithTag("kad_ahli_baptism_value").assertIsDisplayed()
        composeRule.onNodeWithTag("kad_ahli_sib_number_value").assertIsDisplayed()
        composeRule.onNodeWithTag("account_view_full_member_details_button")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("account_edit_member_details_button")
            .performScrollTo()
            .assertIsDisplayed()
    }
}
