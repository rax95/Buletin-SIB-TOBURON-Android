package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.BibleTranslation
import com.example.data.BibleVerseRepository
import com.example.data.DetectedBibleVerseMatch
import com.example.ui.components.BibleVersePreviewPopup
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.BuletinSibTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BibleTranslationUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `translation selector lists BDK 172 and switches active translation`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        BibleVerseRepository.setSelectedTranslation(context, BibleTranslation.BM)

        val cacheJson = JSONObject().apply {
            put(
                "402|john 3:16|ms",
                JSONObject().apply {
                    put("reference", "Yohanes 3:16")
                    put("text", "Kerana Allah sangat mengasihi dunia ini...")
                    put("translation", BibleTranslation.BM.bibleComLabel)
                    put("sourceUrl", "https://www.bible.com/bible/402/JHN.3.16.BM")
                }
            )
            put(
                "172|john 3:16|ms",
                JSONObject().apply {
                    put("reference", "Yohanes 3:16")
                    put("text", "Tu ogumu kopio o kosianan do Kinorohingan dotid pomogunan...")
                    put("translation", BibleTranslation.BDK.bibleComLabel)
                    put("sourceUrl", "https://www.bible.com/bible/172/JHN.3.16.BDK")
                }
            )
        }
        context.getSharedPreferences("bible_verse_cache_v5", Context.MODE_PRIVATE)
            .edit()
            .putString("verses_by_key_json", cacheJson.toString())
            .commit()

        val match = DetectedBibleVerseMatch(
            start = 0,
            endExclusive = 12,
            displayText = "Yohanes 3:16",
            canonicalEnglishRef = "John 3:16",
            canonicalMalayRef = "Yohanes 3:16",
            usfmBook = "JHN",
            chapter = 3,
            verseSpec = "16"
        )

        composeRule.setContent {
            BuletinSibTheme {
                CompositionLocalProvider(LocalAppLanguage provides AppLanguage.MS) {
                    BibleVersePreviewPopup(
                        match = match,
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("bible_verse_popup_card").assertIsDisplayed()
        composeRule.onNodeWithTag("bible_verse_translation_selector").performClick()
        composeRule.onNodeWithTag("bible_verse_translation_dropdown").assertIsDisplayed()
        composeRule.onNodeWithTag("bible_verse_translation_option_bdk").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("bible_verse_translation_option_bdk").performClick()
        composeRule.waitForIdle()

        assertEquals(BibleTranslation.BDK, BibleVerseRepository.selectedTranslation.value)
        composeRule.onNodeWithText("Buuk Do Kinorohingan (BDK) • bible.com/172").assertIsDisplayed()
        composeRule.onNodeWithText("Tu ogumu kopio o kosianan do Kinorohingan dotid pomogunan...").assertIsDisplayed()
    }
}
