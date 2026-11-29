package com.example

import com.example.data.CoverPreset
import com.example.data.MainThemeConfig
import com.example.data.NewsCoverPresetItem
import com.example.ui.i18n.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceModelsTest {

    @Test
    fun mainThemeConfig_hasCustomImage_reflectsUrlAndBase64() {
        assertFalse(MainThemeConfig(id = "main_theme").hasCustomImage())
        assertFalse(MainThemeConfig(id = "main_theme", imageUrl = "   ", imageBase64 = "").hasCustomImage())
        assertTrue(MainThemeConfig(id = "main_theme", imageUrl = "https://example.com/theme.jpg").hasCustomImage())
        assertTrue(MainThemeConfig(id = "main_theme", imageBase64 = "abc123").hasCustomImage())
    }

    @Test
    fun newsCoverPresetItem_resolvesCodeLabelsFallbackAndEffectivePreset() {
        val defaultItems = CoverPreset.defaultPresetItems()
        assertEquals(3, defaultItems.size)
        assertEquals(CoverPreset.SANCTUARY, defaultItems[0].effectiveCoverPreset())

        val customImagePreset = NewsCoverPresetItem(
            id = "NATAL",
            code = "",
            labelMs = "Krismas",
            labelEn = "Christmas",
            fallbackPreset = "WORSHIP",
            imageUrl = "https://example.com/christmas.jpg"
        )
        assertEquals("NATAL", customImagePreset.resolvedCode())
        assertEquals("Krismas", customImagePreset.localizedLabel(AppLanguage.MS))
        assertEquals("Christmas", customImagePreset.localizedLabel(AppLanguage.EN))
        assertEquals(CoverPreset.WORSHIP, customImagePreset.resolvedFallbackPreset())
        assertEquals(CoverPreset.CUSTOM, customImagePreset.effectiveCoverPreset())

        val fallbackOnlyPreset = NewsCoverPresetItem(
            id = "PERSEKUTUAN_KHAS",
            code = "PERSEKUTUAN_KHAS",
            labelMs = "Persekutuan Khas",
            labelEn = "",
            fallbackPreset = "FELLOWSHIP"
        )
        assertEquals("Persekutuan Khas", fallbackOnlyPreset.localizedLabel(AppLanguage.EN))
        assertEquals(CoverPreset.FELLOWSHIP, fallbackOnlyPreset.effectiveCoverPreset())
    }
}
