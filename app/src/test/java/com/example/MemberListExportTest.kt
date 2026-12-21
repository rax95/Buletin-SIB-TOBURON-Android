package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.ChurchMemberDetail
import com.example.data.MemberExportField
import com.example.data.MemberExportFormat
import com.example.data.MemberExportUtils
import com.example.ui.components.AdminMemberExportDialog
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppLanguageManager
import com.example.ui.theme.BuletinSibTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MemberListExportTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun samplePhotoBase64(): String {
        val bmp = Bitmap.createBitmap(60, 80, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.rgb(27, 94, 78))
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
        bmp.recycle()
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun readZipEntries(bytes: ByteArray): Map<String, ByteArray> {
        val map = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val out = ByteArrayOutputStream()
                zip.copyTo(out)
                map[entry.name] = out.toByteArray()
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return map
    }

    @Test
    fun `excel export embeds profile picture via OOXML drawing when PROFILE_PHOTO is selected`() {
        val members = listOf(
            ChurchMemberDetail(
                id = "m1",
                fullName = "Johanes bin Lukas",
                myKadNumber = "950614-12-5431",
                phoneNumber = "012-3456789",
                birthDate = "1995-06-14",
                gender = "LELAKI",
                maritalStatus = "BUJANG",
                baptismStatus = "DIBAPTIS",
                sibMembershipNumber = "SIB-001",
                memberEmail = "johanes@gmail.com",
                passportPhotoBase64 = samplePhotoBase64()
            ),
            ChurchMemberDetail(
                id = "m2",
                fullName = "Maria binti Petrus",
                birthDate = "1998-03-10",
                gender = "PEREMPUAN",
                passportPhotoBase64 = null
            )
        )

        val bytes = MemberExportUtils.buildExcelWorkbookBytes(
            members = members,
            selectedFields = MemberExportField.defaultSet()
        )
        val entries = readZipEntries(bytes)

        assertTrue("Expected embedded JPEG image", entries.containsKey("xl/media/image1.jpeg"))
        assertFalse("Member without photo should not emit second image", entries.containsKey("xl/media/image2.jpeg"))
        assertTrue(entries.containsKey("xl/drawings/drawing1.xml"))
        assertTrue(entries.containsKey("xl/drawings/_rels/drawing1.xml.rels"))
        assertTrue(entries.containsKey("xl/worksheets/_rels/sheet1.xml.rels"))

        val sheetXml = entries.getValue("xl/worksheets/sheet1.xml").toString(Charsets.UTF_8)
        assertTrue(sheetXml.contains("""<drawing r:id="rId1"/>"""))
        assertTrue(sheetXml.contains("""<mergeCell ref="A1:M1"/>"""))
        assertTrue(sheetXml.contains("Johanes bin Lukas"))
        assertTrue(sheetXml.contains("johanes@gmail.com"))

        val contentTypes = entries.getValue("[Content_Types].xml").toString(Charsets.UTF_8)
        assertTrue(contentTypes.contains("""ContentType="image/jpeg""""))
        assertTrue(contentTypes.contains("""/xl/drawings/drawing1.xml"""))

        val drawingXml = entries.getValue("xl/drawings/drawing1.xml").toString(Charsets.UTF_8)
        assertTrue(drawingXml.contains("""<xdr:col>1</xdr:col>"""))
        assertTrue(drawingXml.contains("""<xdr:row>4</xdr:row>"""))
    }

    @Test
    fun `excel export excludes unselected columns and omits drawing entries when photo disabled`() {
        val members = listOf(
            ChurchMemberDetail(
                id = "m1",
                fullName = "Johanes bin Lukas",
                myKadNumber = "950614-12-5431",
                phoneNumber = "012-3456789",
                memberEmail = "secret@example.com",
                passportPhotoBase64 = samplePhotoBase64()
            )
        )

        val selected = setOf(
            MemberExportField.FULL_NAME,
            MemberExportField.PHONE
        )
        val bytes = MemberExportUtils.buildExcelWorkbookBytes(members, selected)
        val entries = readZipEntries(bytes)

        assertFalse(entries.keys.any { it.startsWith("xl/media/") })
        assertFalse(entries.containsKey("xl/drawings/drawing1.xml"))
        assertFalse(entries.containsKey("xl/worksheets/_rels/sheet1.xml.rels"))

        val sheetXml = entries.getValue("xl/worksheets/sheet1.xml").toString(Charsets.UTF_8)
        // A = Bil, B = Full Name, C = Phone
        assertTrue(sheetXml.contains("""<mergeCell ref="A1:C1"/>"""))
        assertTrue(sheetXml.contains("Johanes bin Lukas"))
        assertTrue(sheetXml.contains("012-3456789"))
        assertFalse(sheetXml.contains("950614-12-5431"))
        assertFalse(sheetXml.contains("secret@example.com"))
    }

    @Test
    fun `pdf table layout adapts row height and column widths for photo and non-photo selections`() {
        val tableWidth = 778f
        val withPhoto = MemberExportUtils.computePdfTableLayout(
            selectedFields = MemberExportField.defaultSet(),
            tableWidth = tableWidth,
            lang = AppLanguage.EN
        )
        assertTrue(withPhoto.includePhoto)
        assertEquals(54f, withPhoto.rowHeight, 0.01f)
        assertEquals("No", withPhoto.colTitles[0])
        assertEquals("Photo", withPhoto.colTitles[1])
        assertEquals(13, withPhoto.colWidths.size)
        assertEquals(tableWidth, withPhoto.colWidths.sum(), 0.5f)
        assertEquals(46f, withPhoto.colWidths[1], 0.01f)

        val withoutPhoto = MemberExportUtils.computePdfTableLayout(
            selectedFields = setOf(MemberExportField.FULL_NAME, MemberExportField.PHONE),
            tableWidth = tableWidth,
            lang = AppLanguage.EN
        )
        assertFalse(withoutPhoto.includePhoto)
        assertEquals(24f, withoutPhoto.rowHeight, 0.01f)
        assertEquals(listOf("No", "Full Name", "Phone"), withoutPhoto.colTitles)
        assertEquals(tableWidth, withoutPhoto.colWidths.sum(), 0.5f)
    }

    @Test
    fun `export dialog allows preset selection, clearing, toggling photo, and submits chosen fields`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AppLanguageManager.setLanguage(context, AppLanguage.EN)
        var capturedFormat: MemberExportFormat? = null
        var capturedFields: Set<MemberExportField>? = null

        composeRule.setContent {
            BuletinSibTheme {
                AdminMemberExportDialog(
                    membersCount = 8,
                    isBusy = false,
                    onDismiss = {},
                    onSelectFormat = { format, fields ->
                        capturedFormat = format
                        capturedFields = fields
                    }
                )
            }
        }
        composeRule.waitForIdle()

        // Default shows all fields selected
        composeRule.onNodeWithTag("export_field_profile_photo").assertIsDisplayed()
        composeRule.onNodeWithTag("export_preset_clear").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_empty_selection_error").performScrollTo().assertIsDisplayed()

        // Select Basic preset, then uncheck Profile Photo and export PDF
        composeRule.onNodeWithTag("export_preset_basic").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_field_profile_photo").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_pdf_option").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(MemberExportFormat.PDF, capturedFormat)
        assertNotNull(capturedFields)
        assertFalse("Expected PROFILE_PHOTO unchecked, got: $capturedFields", MemberExportField.PROFILE_PHOTO in capturedFields!!)
        assertEquals(
            setOf(
                MemberExportField.FULL_NAME,
                MemberExportField.PHONE,
                MemberExportField.GENDER,
                MemberExportField.AGE
            ),
            capturedFields
        )
    }
}
