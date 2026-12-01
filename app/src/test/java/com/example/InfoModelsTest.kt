package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import com.example.data.ChecklistDraftItem
import com.example.data.InfoChecklistItem
import com.example.data.InfoEntry
import com.example.data.InfoSection
import com.example.data.generateUniqueCategoryCode
import com.example.data.moveListItem
import com.example.data.sortChecklistItemsOldToNew
import com.example.data.sortInfoEntriesOldToNew
import com.example.data.sortInfoSections
import com.example.ui.components.extractDetectedLinks
import com.example.ui.i18n.AppLanguage
import com.example.ui.screens.InfoReaderPreferences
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
    fun sortInfoEntriesOldToNew_respectsPinnedThenCustomSortOrderThenCreatedAt() {
        val pinnedSecond = InfoEntry(
            id = "p2",
            title = "Pinned Two",
            content = "P2",
            pinned = true,
            sortOrder = 1,
            createdAt = Timestamp(1000L, 0)
        )
        val pinnedFirst = InfoEntry(
            id = "p1",
            title = "Pinned One",
            content = "P1",
            pinned = true,
            sortOrder = 0,
            createdAt = Timestamp(2000L, 0)
        )
        val customSecond = InfoEntry(
            id = "e2",
            title = "Custom Two",
            content = "C2",
            pinned = false,
            sortOrder = 1,
            createdAt = Timestamp(500L, 0)
        )
        val customFirst = InfoEntry(
            id = "e1",
            title = "Custom One",
            content = "C1",
            pinned = false,
            sortOrder = 0,
            createdAt = Timestamp(3000L, 0)
        )
        val unordered = InfoEntry(
            id = "e3",
            title = "Unordered New",
            content = "C3",
            pinned = false,
            sortOrder = null,
            createdAt = Timestamp(400L, 0)
        )

        val sorted = sortInfoEntriesOldToNew(
            listOf(unordered, customSecond, pinnedSecond, customFirst, pinnedFirst)
        )
        assertEquals(listOf("p1", "p2", "e1", "e2", "e3"), sorted.map { it.id })
    }

    @Test
    fun sortInfoSections_ordersBySortOrderThenTitleMs() {
        val alphaLate = InfoSection(id = "ALPHA", code = "ALPHA", titleMs = "Alpha", sortOrder = 2)
        val church = InfoSection(id = "CHURCH_INFO", code = "CHURCH_INFO", titleMs = "Maklumat Gereja", sortOrder = 0)
        val lyrics = InfoSection(id = "LYRICS", code = "LYRICS", titleMs = "Lirik Lagu", sortOrder = 1)

        val sorted = sortInfoSections(listOf(alphaLate, lyrics, church))
        assertEquals(listOf("CHURCH_INFO", "LYRICS", "ALPHA"), sorted.map { it.resolvedCode() })
    }

    @Test
    fun moveListItem_reordersForwardBackwardAndIgnoresInvalidIndices() {
        val initial = listOf("LYRICS", "CHURCH_INFO", "CHECKLIST")
        assertEquals(listOf("CHURCH_INFO", "CHECKLIST", "LYRICS"), moveListItem(initial, 0, 2))
        assertEquals(listOf("CHECKLIST", "LYRICS", "CHURCH_INFO"), moveListItem(initial, 2, 0))
        assertEquals(initial, moveListItem(initial, 1, 1))
        assertEquals(initial, moveListItem(initial, -1, 1))
        assertEquals(initial, moveListItem(initial, 0, 5))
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

    @Test
    fun infoReaderPreferences_defaultsBoldEnabledAndPersistsChanges() {
        val store = mutableMapOf<String, Any?>()
        val prefs = object : SharedPreferences {
            override fun getAll(): MutableMap<String, *> = store
            override fun getString(key: String?, defValue: String?): String? = store[key] as? String ?: defValue
            override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = defValues
            override fun getInt(key: String?, defValue: Int): Int = store[key] as? Int ?: defValue
            override fun getLong(key: String?, defValue: Long): Long = store[key] as? Long ?: defValue
            override fun getFloat(key: String?, defValue: Float): Float = store[key] as? Float ?: defValue
            override fun getBoolean(key: String?, defValue: Boolean): Boolean = store[key] as? Boolean ?: defValue
            override fun contains(key: String?): Boolean = store.containsKey(key)
            override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
            override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
            override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
                private val pending = mutableMapOf<String, Any?>()
                override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }
                override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = apply { if (key != null) pending[key] = values }
                override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }
                override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }
                override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }
                override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }
                override fun remove(key: String?): SharedPreferences.Editor = apply { if (key != null) pending[key] = null }
                override fun clear(): SharedPreferences.Editor = apply { store.clear(); pending.clear() }
                override fun commit(): Boolean { apply(); return true }
                override fun apply() {
                    pending.forEach { (k, v) -> if (v == null) store.remove(k) else store[k] = v }
                }
            }
        }
        val context = object : ContextWrapper(null) {
            override fun getApplicationContext(): Context = this
            override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences = prefs
        }

        assertFalse(InfoReaderPreferences.isBoldTextEnabled(context))

        InfoReaderPreferences.setBoldTextEnabled(context, true)
        assertTrue(InfoReaderPreferences.isBoldTextEnabled(context))

        InfoReaderPreferences.setBoldTextEnabled(context, false)
        assertFalse(InfoReaderPreferences.isBoldTextEnabled(context))

        assertEquals(InfoReaderPreferences.DEFAULT_FONT_SCALE, InfoReaderPreferences.getFontScale(context), 0.001f)

        InfoReaderPreferences.setFontScale(context, 1.36f)
        assertEquals(1.36f, InfoReaderPreferences.getFontScale(context), 0.001f)

        InfoReaderPreferences.setFontScale(context, 2.5f)
        assertEquals(InfoReaderPreferences.MAX_FONT_SCALE, InfoReaderPreferences.getFontScale(context), 0.001f)

        InfoReaderPreferences.setFontScale(context, 0.5f)
        assertEquals(InfoReaderPreferences.MIN_FONT_SCALE, InfoReaderPreferences.getFontScale(context), 0.001f)
    }

    @Test
    fun extractDetectedLinks_parsesHttpHttpsWwwAndTrimsPunctuation() {
        val sample = "Lokasi: https://maps.app.goo.gl/abc123, atau layari www.sibtoburon.org/ibadah! " +
            "(lihat http://example.com/info)."
        val links = extractDetectedLinks(sample)

        assertEquals(3, links.size)
        assertEquals("https://maps.app.goo.gl/abc123", links[0].displayText)
        assertEquals("https://maps.app.goo.gl/abc123", links[0].resolvedUrl)

        assertEquals("www.sibtoburon.org/ibadah", links[1].displayText)
        assertEquals("https://www.sibtoburon.org/ibadah", links[1].resolvedUrl)

        assertEquals("http://example.com/info", links[2].displayText)
        assertEquals("http://example.com/info", links[2].resolvedUrl)
    }
}
