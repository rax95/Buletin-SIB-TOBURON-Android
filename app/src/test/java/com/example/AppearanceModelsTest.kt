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
    fun mainThemeConfig_christmasMode_reflectsInHasCustomTheme() {
        val defaultTheme = MainThemeConfig(id = "main_theme")
        assertFalse(defaultTheme.christmasMode)
        assertFalse(defaultTheme.hasCustomTheme())

        val christmasTheme = MainThemeConfig(id = "main_theme", christmasMode = true)
        assertTrue(christmasTheme.christmasMode)
        assertTrue(christmasTheme.hasCustomTheme())
    }

    @Test
    fun mainThemeConfig_resolvedTagline_supportsCustomCrossLanguageAndDefaultFallbacks() {
        val defaultConfig = MainThemeConfig(id = "main_theme")
        assertFalse(defaultConfig.hasCustomTagline())
        assertFalse(defaultConfig.hasCustomTheme())
        assertEquals(MainThemeConfig.DEFAULT_TAGLINE_MS, defaultConfig.resolvedTagline(AppLanguage.MS))
        assertEquals(MainThemeConfig.DEFAULT_TAGLINE_EN, defaultConfig.resolvedTagline(AppLanguage.EN))

        val englishOnlyConfig = MainThemeConfig(
            id = "main_theme",
            taglineMs = "   ",
            taglineEn = "Walking in Grace Together"
        )
        assertTrue(englishOnlyConfig.hasCustomTagline())
        assertTrue(englishOnlyConfig.hasCustomTheme())
        assertEquals("Walking in Grace Together", englishOnlyConfig.resolvedTagline(AppLanguage.EN))
        assertEquals("Walking in Grace Together", englishOnlyConfig.resolvedTagline(AppLanguage.MS))

        val bilingualConfig = MainThemeConfig(
            id = "main_theme",
            taglineMs = "  Bertumbuh Bersama Kristus  ",
            taglineEn = "  Growing Together in Christ  "
        )
        assertEquals("Bertumbuh Bersama Kristus", bilingualConfig.resolvedTagline(AppLanguage.MS))
        assertEquals("Growing Together in Christ", bilingualConfig.resolvedTagline(AppLanguage.EN))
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
