package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.ChurchSchedule
import com.example.ui.components.AdminScheduleEditorScreen
import com.example.ui.components.IbadahAhadSibttField
import com.example.ui.components.NameSuggestionSource
import com.example.ui.components.RememberedScheduleNameRecord
import com.example.ui.components.SCHEDULE_ROLE_SPEAKER
import com.example.ui.components.ScheduleFormatType
import com.example.ui.components.ScheduleNameHistoryStore
import com.example.ui.components.ScheduleNameSuggestionEngine
import com.example.ui.components.buildIbadahAhadSibttDescription
import com.example.ui.theme.BuletinSibTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScheduleNameSuggestionsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        ScheduleNameHistoryStore.clear(context)
    }

    @Test
    fun `extracts multiple individual names and ignores non-names`() {
        val names = ScheduleNameSuggestionEngine.extractIndividualNames(
            "Sdr. Daniel, Sdri. Grace & Mark / RM 250.00 / -"
        )
        assertEquals(listOf("Sdr. Daniel", "Sdri. Grace", "Mark"), names)
    }

    @Test
    fun `suggests similar and role-related names including honorific-stripped and fuzzy matches`() {
        val remembered = listOf(
            RememberedScheduleNameRecord(
                name = "Pdt. Markus",
                roleCounts = mapOf(IbadahAhadSibttField.PENGKHOTBAH.name to 4),
                totalCount = 4,
                lastUsedAt = 5000L
            ),
            RememberedScheduleNameRecord(
                name = "Sdr. Daniel",
                roleCounts = mapOf(IbadahAhadSibttField.MC.name to 3),
                totalCount = 3,
                lastUsedAt = 4000L
            )
        )
        val pastSchedule = ChurchSchedule(
            id = "sched-1",
            title = "Ibadah Ahad",
            description = buildIbadahAhadSibttDescription(
                mapOf(
                    IbadahAhadSibttField.MC to "Sdri. Grace, En. Lukas",
                    IbadahAhadSibttField.PEMUZIK to "John Lim"
                )
            )
        )

        // Empty query on MC prioritizes MC role history & past MC entries
        val mcDefaultSuggestions = ScheduleNameSuggestionEngine.suggestNames(
            currentInput = "",
            targetRoleKey = IbadahAhadSibttField.MC.name,
            rememberedRecords = remembered,
            existingSchedules = listOf(pastSchedule),
            memberNames = listOf("Rachel Tan")
        )
        assertEquals("Sdr. Daniel", mcDefaultSuggestions.first().name)
        assertEquals(NameSuggestionSource.ROLE_HISTORY, mcDefaultSuggestions.first().source)
        assertTrue(mcDefaultSuggestions.any { it.name == "Sdri. Grace" && it.source == NameSuggestionSource.ROLE_HISTORY })

        // Typing without honorific matches "Pdt. Markus"
        val strippedPrefix = ScheduleNameSuggestionEngine.suggestNames(
            currentInput = "Mar",
            targetRoleKey = IbadahAhadSibttField.PENGKHOTBAH.name,
            rememberedRecords = remembered,
            existingSchedules = listOf(pastSchedule),
            memberNames = listOf("Rachel Tan")
        )
        assertEquals("Pdt. Markus", strippedPrefix.first().name)

        // Fuzzy typo tolerance ("Markis" -> "Pdt. Markus")
        val fuzzyMatches = ScheduleNameSuggestionEngine.suggestNames(
            currentInput = "Markis",
            targetRoleKey = SCHEDULE_ROLE_SPEAKER,
            rememberedRecords = remembered,
            existingSchedules = listOf(pastSchedule),
            memberNames = listOf("Rachel Tan")
        )
        assertTrue(fuzzyMatches.any { it.name == "Pdt. Markus" })

        // Initials match ("jl" -> "John Lim")
        val initialsMatches = ScheduleNameSuggestionEngine.suggestNames(
            currentInput = "jl",
            targetRoleKey = IbadahAhadSibttField.PEMUZIK.name,
            rememberedRecords = remembered,
            existingSchedules = listOf(pastSchedule),
            memberNames = emptyList()
        )
        assertEquals("John Lim", initialsMatches.first().name)

        // Multi-person token replacement preserves already typed names
        val applied = ScheduleNameSuggestionEngine.applySuggestedName("Sdr. Daniel, Gr", "Sdri. Grace")
        assertEquals("Sdr. Daniel, Sdri. Grace", applied)
    }

    @Test
    fun `standard schedule remembers saved speaker and suggests on subsequent edit`() {
        var savedSpeaker = ""

        composeRule.setContent {
            BuletinSibTheme {
                AdminScheduleEditorScreen(
                    initial = null,
                    initialFormatType = ScheduleFormatType.STANDARD,
                    existingSchedules = listOf(
                        ChurchSchedule(
                            id = "s-old",
                            title = "Doa Malam",
                            speaker = "Pdt. Markus",
                            description = "Kebaktian doa"
                        )
                    ),
                    memberNames = listOf("Rachel Tan"),
                    isBusy = false,
                    onBack = {},
                    onSave = { _, _, _, _, _, _, speaker, _, _, _, _ ->
                        savedSpeaker = speaker
                    }
                )
            }
        }

        // Focus speaker field and type partial name, verify suggestion bar appears and fills input
        composeRule.onNodeWithTag("schedule_speaker_input").performScrollTo().performClick()
        composeRule.onNodeWithTag("schedule_speaker_input").performTextInput("Rach")
        composeRule.onNodeWithTag("schedule_speaker_suggestions").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Rachel Tan").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("schedule_speaker_input").assertTextContains("Rachel Tan")

        // Save schedule so Rachel Tan is persisted in ScheduleNameHistoryStore
        composeRule.onNodeWithTag("schedule_title_input").performScrollTo().performTextInput("Persekutuan Belia")
        composeRule.onNodeWithTag("schedule_description_input").performScrollTo().performTextInput("Perkongsian firman.")
        composeRule.onNodeWithTag("save_schedule_button").performClick()
        composeRule.waitForIdle()

        assertEquals("Rachel Tan", savedSpeaker)
        val stored = ScheduleNameHistoryStore.loadRecords(context)
        assertTrue(stored.any { it.name == "Rachel Tan" && (it.roleCounts[SCHEDULE_ROLE_SPEAKER] ?: 0) >= 1 })
    }

    @Test
    fun `ibadah ahad roster grid shows contextual role suggestions and fills active field`() {
        ScheduleNameHistoryStore.recordNamesForRole(
            context = context,
            roleKey = IbadahAhadSibttField.MC.name,
            rawInput = "Sdr. Daniel, Sdri. Grace"
        )

        composeRule.setContent {
            BuletinSibTheme {
                AdminScheduleEditorScreen(
                    initial = null,
                    initialFormatType = ScheduleFormatType.IBADAH_AHAD_SIBTT,
                    isBusy = false,
                    onBack = {},
                    onSave = { _, _, _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("sibtt_field_mc").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("sibtt_name_suggestions_bar").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Sdr. Daniel").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("sibtt_field_mc").assertTextContains("Sdr. Daniel")

        // Adding ", " reveals the remaining remembered MC name and appends it
        composeRule.onNodeWithTag("sibtt_field_mc").performTextInput(", Gr")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sdri. Grace").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("sibtt_field_mc").assertTextContains("Sdr. Daniel, Sdri. Grace")
    }
}
