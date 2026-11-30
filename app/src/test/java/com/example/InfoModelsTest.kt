package com.example

import com.example.data.ChecklistDraftItem
import com.example.data.InfoChecklistItem
import com.example.data.InfoEntry
import com.example.data.InfoSection
import com.example.data.generateUniqueCategoryCode
import com.example.data.sortChecklistItemsOldToNew
import com.example.data.sortInfoEntriesOldToNew
import com.example.ui.i18n.AppLanguage
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InfoModelsTest {

    @Test
    fun defaultSections_hasTwoRows_withLyricsFirst() {
        val defaults = InfoSection.defaultSections()
        assertEquals(2, defaults.size)
        assertEquals(InfoSection.CODE_LYRICS, defaults[0].resolvedCode())
        assertEquals("Lirik Lagu", defaults[0].localizedTitle(AppLanguage.MS))
        assertEquals("Lyrics", defaults[0].localizedTitle(AppLanguage.EN))
        assertEquals(0, defaults[0].sortOrder)
        assertFalse(defaults[0].isChecklist())
        assertEquals(InfoSection.CODE_CHURCH_INFO, defaults[1].resolvedCode())
        assertEquals(1, defaults[1].sortOrder)
        assertFalse(defaults[1].isChecklist())
    }

    @Test
    fun infoSection_fallsBackToAlternateLanguageAndId() {
        val section = InfoSection(
            id = "RENUNGAN_HARIAN",
            code = "",
            titleMs = "Renungan",
            titleEn = "",
            descriptionMs = "Bahan bacaan",
            descriptionEn = ""
        )
        assertEquals("RENUNGAN_HARIAN", section.resolvedCode())
        assertEquals("Renungan", section.localizedTitle(AppLanguage.EN))
        assertEquals("Bahan bacaan", section.localizedDescription(AppLanguage.EN))
        assertEquals(InfoSection.TYPE_LIST, section.resolvedSectionType())
    }

    @Test
    fun infoSection_detectsChecklistTypeCaseInsensitively() {
        val checklist = InfoSection(
            id = "PERSEDIAAN_IBADAH",
            code = "PERSEDIAAN_IBADAH",
            titleMs = "Persediaan Ibadah",
            titleEn = "Service Prep",
            sectionType = "checklist"
        )
        assertTrue(checklist.isChecklist())
        assertEquals(InfoSection.TYPE_CHECKLIST, checklist.resolvedSectionType())
    }

    @Test
    fun generateUniqueCategoryCode_createsSafeUniqueInfoSectionCodes() {
        val existing = setOf(InfoSection.CODE_LYRICS, InfoSection.CODE_CHURCH_INFO)
        val firstCustom = generateUniqueCategoryCode("Lirik Lagu", existing)
        assertEquals("LIRIK_LAGU", firstCustom)
        val collision = generateUniqueCategoryCode("Lyrics", existing)
        assertEquals("LYRICS_2", collision)
    }

    @Test
    fun infoEntry_preservesManualMultilineLyrics() {
        val multiline = "Bait 1:\nTuhan adalah gembalaku\n\nKorus:\nHaleluya!"
        val entry = InfoEntry(
            id = "e1",
            sectionId = InfoSection.CODE_LYRICS,
            title = "Tuhan Gembalaku",
            subtitle = "Key: G",
            content = multiline,
            pinned = true
        )
        assertEquals(InfoSection.CODE_LYRICS, entry.sectionId)
        assertEquals("Tuhan Gembalaku", entry.title)
        assertEquals("Key: G", entry.subtitle)
        assertTrue(entry.pinned)
        assertFalse(entry.content.isBlank())
        assertEquals(multiline, entry.content)
    }

    @Test
    fun sortInfoEntriesOldToNew_listsNewlyAddedBelow_oldToNewTopToBottom() {
        val oldEntry = InfoEntry(
            id = "old",
            title = "First Song",
            content = "Verse 1",
            pinned = false,
            createdAt = Timestamp(1000L, 0)
        )
        val middleEntry = InfoEntry(
            id = "middle",
            title = "Second Song",
            content = "Verse 2",
            pinned = false,
            createdAt = Timestamp(2000L, 0)
        )
        val newestEntry = InfoEntry(
            id = "newest",
            title = "Third Song",
            content = "Verse 3",
            pinned = false,
            createdAt = Timestamp(3000L, 0)
        )
        val pendingNewest = InfoEntry(
            id = "pending",
            title = "Just Added Song",
            content = "Verse 4",
            pinned = false,
            createdAt = null
        )

        val sorted = sortInfoEntriesOldToNew(listOf(pendingNewest, newestEntry, oldEntry, middleEntry))
        assertEquals(listOf("old", "middle", "newest", "pending"), sorted.map { it.id })
    }

    @Test
    fun sortChecklistItemsOldToNew_preservesOldToNewOrderAndCheckedFlag() {
        val first = InfoChecklistItem(
            id = "c1",
            sectionId = "PREP",
            title = "Buka dewan gereja",
            checked = true,
            createdAt = Timestamp(1000L, 0)
        )
        val second = InfoChecklistItem(
            id = "c2",
            sectionId = "PREP",
            title = "Uji mikrofon",
            note = "Pasukan Teknikal",
            checked = false,
            createdAt = Timestamp(2000L, 0)
        )
        val newestPending = InfoChecklistItem(
            id = "c3",
            sectionId = "PREP",
            title = "Sediakan air minuman",
            checked = false,
            createdAt = null
        )

        val sorted = sortChecklistItemsOldToNew(listOf(newestPending, second, first))
        assertEquals(listOf("c1", "c2", "c3"), sorted.map { it.id })
        assertTrue(sorted[0].checked)
        assertFalse(sorted[1].checked)
        assertEquals("Pasukan Teknikal", sorted[1].note)
    }

    @Test
    fun sortChecklistItemsOldToNew_usesSortOrderWhenBatchTimestampsMatch() {
        val batchTime = Timestamp(5000L, 0)
        val itemZFirst = InfoChecklistItem(
            id = "b1",
            sectionId = "PREP",
            title = "Zebra item",
            sortOrder = 0,
            createdAt = batchTime
        )
        val itemASecond = InfoChecklistItem(
            id = "b2",
            sectionId = "PREP",
            title = "Alpha item",
            sortOrder = 1,
            createdAt = batchTime
        )
        val itemMThird = InfoChecklistItem(
            id = "b3",
            sectionId = "PREP",
            title = "Middle item",
            sortOrder = 2,
            createdAt = batchTime
        )

        val sorted = sortChecklistItemsOldToNew(listOf(itemMThird, itemZFirst, itemASecond))
        assertEquals(listOf("b1", "b2", "b3"), sorted.map { it.id })
    }

    @Test
    fun checklistDraftItem_hasExpectedDefaults() {
        val draft = ChecklistDraftItem(title = "Sediakan projektor")
        assertEquals("Sediakan projektor", draft.title)
        assertEquals(null, draft.note)
        assertFalse(draft.checked)
    }
}
