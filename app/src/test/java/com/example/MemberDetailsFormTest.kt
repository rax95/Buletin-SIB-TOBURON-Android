package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.data.BaptismStatus
import com.example.data.ChurchMemberDetail
import com.example.data.UserProfile
import com.example.data.formatMyKadDigits
import com.example.data.isValidOptionalMyKad
import com.example.ui.components.AdminMemberEditorDialog
import com.example.ui.components.AdminMemberIdCardDialog
import com.example.ui.components.OwnMemberFullDetailsOverlay
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.BuletinSibTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MemberDetailsFormTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `mykad formatter auto-hyphenates 12 digits and validation makes mykad optional`() {
        assertEquals("", formatMyKadDigits(""))
        assertEquals("950614", formatMyKadDigits("950614"))
        assertEquals("950614-1", formatMyKadDigits("9506141"))
        assertEquals("950614-12-5431", formatMyKadDigits("950614125431"))
        assertEquals("950614-12-5431", formatMyKadDigits("950614-12-543199abc"))

        assertTrue(isValidOptionalMyKad(null))
        assertTrue(isValidOptionalMyKad(""))
        assertTrue(isValidOptionalMyKad("   "))
        assertTrue(isValidOptionalMyKad("950614-12-5431"))
        assertFalse(isValidOptionalMyKad("950614125431"))
        assertFalse(isValidOptionalMyKad("950614-12-543"))
        assertFalse(isValidOptionalMyKad("950614-12"))
    }

    @Test
    fun `member editor hides denomination and enforces optional xxxxxx-xx-xxxx mykad`() {
        var savedMyKad: String? = "UNSET"
        var savedDenomination = "UNSET"

        val initialMember = ChurchMemberDetail(
            id = "m-edit-1",
            fullName = "Daniel Tan",
            myKadNumber = null,
            birthDate = "1995-06-14",
            baptismStatus = BaptismStatus.DIBAPTIS.code,
            denomination = "SIB"
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.EN) {
                BuletinSibTheme {
                    AdminMemberEditorDialog(
                        initial = initialMember,
                        isBusy = false,
                        onDismiss = {},
                        onSave = { _, myKad, _, _, _, _, denom, _, _, _, _, _ ->
                            savedMyKad = myKad
                            savedDenomination = denom
                        }
                    )
                }
            }
        }

        // Church Denomination input is completely removed even when Baptized is selected
        composeRule.onNodeWithTag("member_baptism_dibaptis").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("member_denomination_input").assertDoesNotExist()
        composeRule.onNodeWithText("Church Denomination", substring = true).assertDoesNotExist()

        // Leaving MyKad blank allows saving cleanly since MyKad is optional
        composeRule.onNodeWithTag("save_member_button").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertNull(savedMyKad)
        assertEquals("", savedDenomination)

        // Entering incomplete MyKad shows format validation and disables Save
        val myKadNode = composeRule.onNodeWithTag("member_mykad_input").performScrollTo()
        myKadNode.performTextInput("95061412")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("MyKad must be 12 digits in xxxxxx-xx-xxxx format").assertIsDisplayed()
        composeRule.onNodeWithTag("save_member_button").assertIsNotEnabled()

        // Entering full 12 digits auto-formats to xxxxxx-xx-xxxx and allows Save
        myKadNode.performTextClearance()
        myKadNode.performTextInput("950614125431")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("950614-12-5431").assertIsDisplayed()
        composeRule.onNodeWithTag("save_member_button").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals("950614-12-5431", savedMyKad)
    }

    @Test
    fun `member detail overlays omit church denomination even on legacy records`() {
        val legacyMember = ChurchMemberDetail(
            id = "m-legacy",
            fullName = "Grace Liew",
            myKadNumber = "960101-12-5000",
            birthDate = "1996-01-01",
            baptismStatus = BaptismStatus.DIBAPTIS.code,
            denomination = "Katolik"
        )
        val profile = UserProfile(id = "u-1", displayName = "Grace Liew", email = "grace@example.com")

        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.EN) {
                BuletinSibTheme {
                    OwnMemberFullDetailsOverlay(
                        ownMemberDetail = legacyMember,
                        userProfile = profile,
                        currentUserDisplayName = "Grace Liew",
                        currentUserEmail = "grace@example.com",
                        onDismiss = {},
                        onFillOrEditDetails = null
                    )
                }
            }
        }

        composeRule.onNodeWithTag("own_member_full_details_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Church Denomination").assertDoesNotExist()
        composeRule.onNodeWithText("Katolik").assertDoesNotExist()
    }

    @Test
    fun `admin member detail dialog uses individual data list interface and omits church denomination`() {
        val legacyMember = ChurchMemberDetail(
            id = "m-legacy-admin",
            fullName = "Peter John",
            myKadNumber = "920303-12-4321",
            phoneNumber = "012-3456789",
            birthDate = "1992-03-03",
            baptismStatus = BaptismStatus.DIBAPTIS.code,
            denomination = "Anglikan",
            memberEmail = "peter@example.com"
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.EN) {
                BuletinSibTheme {
                    AdminMemberIdCardDialog(
                        detail = legacyMember,
                        isBusy = false,
                        onDismiss = {},
                        onEdit = {},
                        onRequestDelete = {},
                        onExportCvPdf = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("member_detail_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("INDIVIDUAL DATA LIST").assertIsDisplayed()
        composeRule.onNodeWithTag("member_full_details_passport_photo").assertIsDisplayed()
        composeRule.onNodeWithText("PERSONAL DETAILS").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("member_detail_phone_value").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("SPIRITUAL & MEMBERSHIP RECORD").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Registered in Members Directory").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("MEMBERSHIP QR CODE").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("member_card_qr_code").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("member_detail_export_pdf_button").assertIsDisplayed()
        composeRule.onNodeWithTag("member_detail_delete_button").assertIsDisplayed()
        composeRule.onNodeWithTag("member_detail_edit_button").assertIsDisplayed()

        composeRule.onNodeWithText("Church Denomination").assertDoesNotExist()
        composeRule.onNodeWithText("Anglikan").assertDoesNotExist()
    }
}

