package com.example.ui.theme

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.example.data.CustomUiThemePreset
import com.example.data.GlobalUiThemeConfig
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object CustomThemeColors {
    val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

    const val DEFAULT_LIGHT_PRIMARY = "#165B50"
    const val DEFAULT_LIGHT_SECONDARY = "#B8732A"
    const val DEFAULT_LIGHT_TERTIARY = "#9C4A38"
    const val DEFAULT_LIGHT_BACKGROUND = "#FAF8F3"
    const val DEFAULT_LIGHT_SURFACE = "#FFFFFF"

    const val DEFAULT_DARK_PRIMARY = "#7AD7C7"
    const val DEFAULT_DARK_SECONDARY = "#F2B86B"
    const val DEFAULT_DARK_TERTIARY = "#F4B1A1"
    const val DEFAULT_DARK_BACKGROUND = "#0F1715"
    const val DEFAULT_DARK_SURFACE = "#16211E"

    fun normalizeHex(raw: String?, fallback: String): String {
        val trimmed = raw?.trim().orEmpty()
        val withHash = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
        val upper = withHash.uppercase(Locale.US)
        return if (HEX_COLOR_REGEX.matches(upper)) upper else fallback
    }

    fun isValidHex(raw: String): Boolean {
        val trimmed = raw.trim()
        val withHash = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
        return HEX_COLOR_REGEX.matches(withHash)
    }

    fun parseColor(hex: String?, fallback: Color): Color {
        val normalized = normalizeHex(hex, "")
        if (normalized.isEmpty()) return fallback
        return runCatching {
            val rgb = normalized.removePrefix("#").toInt(16)
            Color(0xFF000000.toInt() or rgb)
        }.getOrDefault(fallback)
    }

    fun toHex(color: Color): String {
        val argb = color.toArgb() and 0x00FFFFFF
        return String.format(Locale.US, "#%06X", argb)
    }

    fun contrastOn(background: Color): Color =
        if (background.luminance() > 0.42f) Color(0xFF141817) else Color.White

    fun blend(from: Color, to: Color, fraction: Float): Color {
        val f = fraction.coerceIn(0f, 1f)
        return Color(
            red = from.red + (to.red - from.red) * f,
            green = from.green + (to.green - from.green) * f,
            blue = from.blue + (to.blue - from.blue) * f,
            alpha = 1f
        )
    }

    /**
     * Converts Color to HSL triplet: H in [0..360), S in [0..1], L in [0..1].
     */
    fun colorToHsl(color: Color): FloatArray {
        val r = color.red.coerceIn(0f, 1f)
        val g = color.green.coerceIn(0f, 1f)
        val b = color.blue.coerceIn(0f, 1f)
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC
        val l = (maxC + minC) / 2f
        val s = if (delta == 0f) {
            0f
        } else {
            delta / (1f - abs(2f * l - 1f))
        }.coerceIn(0f, 1f)
        val h = when {
            delta == 0f -> 0f
            maxC == r -> 60f * (((g - b) / delta) % 6f)
            maxC == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }
        return floatArrayOf(if (h < 0f) h + 360f else h, s, l)
    }

    fun hslToColor(hue: Float, saturation: Float, lightness: Float): Color {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val l = lightness.coerceIn(0f, 1f)
        val c = (1f - abs(2f * l - 1f)) * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = l - c / 2f
        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return Color(
            red = (r1 + m).coerceIn(0f, 1f),
            green = (g1 + m).coerceIn(0f, 1f),
            blue = (b1 + m).coerceIn(0f, 1f),
            alpha = 1f
        )
    }

    /**
     * Derives harmonious dark-mode hex colors from a light palette.
     */
    fun deriveDarkColor(lightHex: String, isAccent: Boolean): String {
        val c = parseColor(lightHex, Color(0xFF165B50))
        val hsl = colorToHsl(c)
        return if (isAccent) {
            val darkAccent = hslToColor(
                hue = hsl[0],
                saturation = (hsl[1] * 0.85f).coerceIn(0.28f, 0.78f),
                lightness = 0.70f
            )
            toHex(darkAccent)
        } else {
            val darkBg = hslToColor(
                hue = hsl[0],
                saturation = (hsl[1] * 0.35f).coerceIn(0.06f, 0.24f),
                lightness = 0.08f
            )
            toHex(darkBg)
        }
    }

    fun deriveDarkSurface(lightPrimaryHex: String, darkBgHex: String): String {
        val bg = parseColor(darkBgHex, Color(0xFF0F1715))
        val p = parseColor(lightPrimaryHex, Color(0xFF165B50))
        return toHex(blend(bg, p, 0.10f))
    }

    fun buildLightColorScheme(config: GlobalUiThemeConfig): ColorScheme {
        val primary = parseColor(config.lightPrimaryHex, SanctuaryPine)
        val secondary = parseColor(config.lightSecondaryHex, HarvestGold)
        val tertiary = parseColor(config.lightTertiaryHex, TerracottaClay)
        val background = parseColor(config.lightBackgroundHex, SanctuaryCream)
        val surface = parseColor(config.lightSurfaceHex, SanctuaryCardLight)

        val onBackground = if (background.luminance() > 0.45f) {
            blend(Color(0xFF141817), primary, 0.08f)
        } else {
            Color(0xFFF5F7F6)
        }
        val onSurface = if (surface.luminance() > 0.45f) {
            blend(Color(0xFF141817), primary, 0.06f)
        } else {
            Color(0xFFF5F7F6)
        }
        val primaryContainer = blend(surface, primary, 0.16f)
        val secondaryContainer = blend(surface, secondary, 0.18f)
        val tertiaryContainer = blend(surface, tertiary, 0.18f)
        val surfaceLow = blend(background, onBackground, 0.03f)
        val surfaceMid = blend(background, onBackground, 0.06f)
        val surfaceHigh = blend(background, onBackground, 0.10f)
        val surfaceHighest = blend(background, onBackground, 0.14f)
        val outline = blend(background, onBackground, 0.30f)
        val outlineVariant = blend(background, onBackground, 0.16f)
        val muted = blend(onSurface, background, 0.36f)

        return lightColorScheme(
            primary = primary,
            onPrimary = contrastOn(primary),
            primaryContainer = primaryContainer,
            onPrimaryContainer = blend(Color(0xFF0A0D0C), primary, 0.25f).let {
                if (primaryContainer.luminance() > 0.4f) it else Color.White
            },
            secondary = secondary,
            onSecondary = contrastOn(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = if (secondaryContainer.luminance() > 0.4f) {
                blend(Color(0xFF0D0B09), secondary, 0.28f)
            } else {
                Color.White
            },
            tertiary = tertiary,
            onTertiary = contrastOn(tertiary),
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = if (tertiaryContainer.luminance() > 0.4f) {
                blend(Color(0xFF0E0909), tertiary, 0.28f)
            } else {
                Color.White
            },
            background = background,
            onBackground = onBackground,
            surface = background,
            onSurface = onSurface,
            surfaceVariant = surfaceMid,
            onSurfaceVariant = muted,
            surfaceContainerLowest = surface,
            surfaceContainerLow = surfaceLow,
            surfaceContainer = surfaceMid,
            surfaceContainerHigh = surfaceHigh,
            surfaceContainerHighest = surfaceHighest,
            outline = outline,
            outlineVariant = outlineVariant,
            error = DangerCrimson,
            onError = Color.White
        )
    }

    fun buildDarkColorScheme(config: GlobalUiThemeConfig): ColorScheme {
        val primary = parseColor(config.darkPrimaryHex, SanctuaryPineLight)
        val secondary = parseColor(config.darkSecondaryHex, HarvestGoldLight)
        val tertiary = parseColor(config.darkTertiaryHex, Color(0xFFF4B1A1))
        val background = parseColor(config.darkBackgroundHex, CedarNight)
        val surface = parseColor(config.darkSurfaceHex, CedarSurface)

        val onBackground = if (background.luminance() < 0.5f) {
            blend(Color(0xFFF1F5F3), primary, 0.05f)
        } else {
            Color(0xFF141817)
        }
        val onSurface = if (surface.luminance() < 0.5f) {
            blend(Color(0xFFF1F5F3), primary, 0.05f)
        } else {
            Color(0xFF141817)
        }
        val primaryContainer = blend(surface, primary, 0.28f)
        val secondaryContainer = blend(surface, secondary, 0.24f)
        val tertiaryContainer = blend(surface, tertiary, 0.24f)
        val lowest = blend(background, Color.Black, 0.35f)
        val card = blend(surface, onSurface, 0.05f)
        val high = blend(surface, onSurface, 0.11f)
        val highest = blend(surface, onSurface, 0.18f)
        val outline = blend(surface, onSurface, 0.32f)
        val outlineVariant = blend(surface, onSurface, 0.18f)
        val muted = blend(onSurface, background, 0.34f)

        return darkColorScheme(
            primary = primary,
            onPrimary = contrastOn(primary),
            primaryContainer = primaryContainer,
            onPrimaryContainer = blend(Color.White, primary, 0.28f),
            secondary = secondary,
            onSecondary = contrastOn(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = blend(Color.White, secondary, 0.26f),
            tertiary = tertiary,
            onTertiary = contrastOn(tertiary),
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = blend(Color.White, tertiary, 0.26f),
            background = background,
            onBackground = onBackground,
            surface = background,
            onSurface = onSurface,
            surfaceVariant = surface,
            onSurfaceVariant = muted,
            surfaceContainerLowest = lowest,
            surfaceContainerLow = surface,
            surfaceContainer = card,
            surfaceContainerHigh = high,
            surfaceContainerHighest = highest,
            outline = outline,
            outlineVariant = outlineVariant,
            error = DangerCrimsonDark,
            onError = Color(0xFF601410)
        )
    }

    fun sanitizePresetId(rawName: String): String {
        val cleaned = rawName.trim()
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(36)
        return "theme_${cleaned.ifBlank { "custom" }}"
    }

    fun starterPresets(): List<CustomUiThemePreset> = listOf(
        CustomUiThemePreset(
            id = "starter_sanctuary",
            name = "Sanctuary Pine",
            lightPrimaryHex = "#165B50",
            lightSecondaryHex = "#B8732A",
            lightTertiaryHex = "#9C4A38",
            lightBackgroundHex = "#FAF8F3",
            lightSurfaceHex = "#FFFFFF",
            darkPrimaryHex = "#7AD7C7",
            darkSecondaryHex = "#F2B86B",
            darkTertiaryHex = "#F4B1A1",
            darkBackgroundHex = "#0F1715",
            darkSurfaceHex = "#16211E"
        ),
        CustomUiThemePreset(
            id = "starter_ocean",
            name = "Ocean Sapphire",
            lightPrimaryHex = "#0F4C81",
            lightSecondaryHex = "#0D9488",
            lightTertiaryHex = "#D97706",
            lightBackgroundHex = "#F4F8FB",
            lightSurfaceHex = "#FFFFFF",
            darkPrimaryHex = "#7CC4FA",
            darkSecondaryHex = "#5EEAD4",
            darkTertiaryHex = "#FCD34D",
            darkBackgroundHex = "#0B1520",
            darkSurfaceHex = "#132233"
        ),
        CustomUiThemePreset(
            id = "starter_indigo",
            name = "Royal Indigo",
            lightPrimaryHex = "#3730A3",
            lightSecondaryHex = "#B45309",
            lightTertiaryHex = "#BE185D",
            lightBackgroundHex = "#F6F6FC",
            lightSurfaceHex = "#FFFFFF",
            darkPrimaryHex = "#A5B4FC",
            darkSecondaryHex = "#FBBF24",
            darkTertiaryHex = "#F9A8D4",
            darkBackgroundHex = "#101022",
            darkSurfaceHex = "#1A1A33"
        ),
        CustomUiThemePreset(
            id = "starter_terracotta",
            name = "Sunset Terracotta",
            lightPrimaryHex = "#9A3412",
            lightSecondaryHex = "#0F766E",
            lightTertiaryHex = "#A16207",
            lightBackgroundHex = "#FDF7F2",
            lightSurfaceHex = "#FFFFFF",
            darkPrimaryHex = "#FDBA74",
            darkSecondaryHex = "#5EEAD4",
            darkTertiaryHex = "#FDE047",
            darkBackgroundHex = "#1B110D",
            darkSurfaceHex = "#291A14"
        ),
        CustomUiThemePreset(
            id = "starter_olive",
            name = "Olive Harvest",
            lightPrimaryHex = "#4D5D2A",
            lightSecondaryHex = "#9A6324",
            lightTertiaryHex = "#6B4E71",
            lightBackgroundHex = "#F8F8F1",
            lightSurfaceHex = "#FFFFFF",
            darkPrimaryHex = "#BBD18A",
            darkSecondaryHex = "#E9C07A",
            darkTertiaryHex = "#D2B2D8",
            darkBackgroundHex = "#13160E",
            darkSurfaceHex = "#1E2216"
        ),
        CustomUiThemePreset(
            id = "starter_burgundy",
            name = "Grace Burgundy",
            lightPrimaryHex = "#7A1C33",
            lightSecondaryHex = "#A16207",
            lightTertiaryHex = "#355C7D",
            lightBackgroundHex = "#FCF6F7",
            lightSurfaceHex = "#FFFFFF",
            darkPrimaryHex = "#F4A3B4",
            darkSecondaryHex = "#F4C96B",
            darkTertiaryHex = "#9BC4E2",
            darkBackgroundHex = "#190E11",
            darkSurfaceHex = "#26161B"
        )
    )

    val quickSwatches: List<String> = listOf(
        "#165B50", "#0F766E", "#0F4C81", "#1D4ED8", "#3730A3", "#6D28D9",
        "#7A1C33", "#BE123C", "#9A3412", "#B8732A", "#A16207", "#4D5D2A",
        "#1E293B", "#475569", "#FAF8F3", "#F4F8FB", "#FFFFFF", "#0F1715"
    )
}

/**
 * Local SharedPreferences cache for the globally pushed UI theme so cold starts
 * render immediately with zero flash of default colors.
 */
object GlobalUiThemePrefs {
    private const val PREFS_NAME = "bulletin_theme_prefs"
    private const val KEY_ENABLED = "global_ui_theme_enabled"
    private const val KEY_ID = "global_ui_theme_id"
    private const val KEY_NAME = "global_ui_theme_name"
    private const val KEY_LP = "global_ui_lp"
    private const val KEY_LS = "global_ui_ls"
    private const val KEY_LT = "global_ui_lt"
    private const val KEY_LB = "global_ui_lb"
    private const val KEY_LSF = "global_ui_lsf"
    private const val KEY_DP = "global_ui_dp"
    private const val KEY_DS = "global_ui_ds"
    private const val KEY_DT = "global_ui_dt"
    private const val KEY_DB = "global_ui_db"
    private const val KEY_DSF = "global_ui_dsf"

    fun load(context: Context): GlobalUiThemeConfig? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_ENABLED)) return null
        val enabled = prefs.getBoolean(KEY_ENABLED, false)
        return GlobalUiThemeConfig(
            activeThemeId = prefs.getString(KEY_ID, "default").orEmpty(),
            activeThemeName = prefs.getString(KEY_NAME, "Sanctuary Pine").orEmpty(),
            enabled = enabled,
            lightPrimaryHex = prefs.getString(KEY_LP, CustomThemeColors.DEFAULT_LIGHT_PRIMARY).orEmpty(),
            lightSecondaryHex = prefs.getString(KEY_LS, CustomThemeColors.DEFAULT_LIGHT_SECONDARY).orEmpty(),
            lightTertiaryHex = prefs.getString(KEY_LT, CustomThemeColors.DEFAULT_LIGHT_TERTIARY).orEmpty(),
            lightBackgroundHex = prefs.getString(KEY_LB, CustomThemeColors.DEFAULT_LIGHT_BACKGROUND).orEmpty(),
            lightSurfaceHex = prefs.getString(KEY_LSF, CustomThemeColors.DEFAULT_LIGHT_SURFACE).orEmpty(),
            darkPrimaryHex = prefs.getString(KEY_DP, CustomThemeColors.DEFAULT_DARK_PRIMARY).orEmpty(),
            darkSecondaryHex = prefs.getString(KEY_DS, CustomThemeColors.DEFAULT_DARK_SECONDARY).orEmpty(),
            darkTertiaryHex = prefs.getString(KEY_DT, CustomThemeColors.DEFAULT_DARK_TERTIARY).orEmpty(),
            darkBackgroundHex = prefs.getString(KEY_DB, CustomThemeColors.DEFAULT_DARK_BACKGROUND).orEmpty(),
            darkSurfaceHex = prefs.getString(KEY_DSF, CustomThemeColors.DEFAULT_DARK_SURFACE).orEmpty()
        )
    }

    fun save(context: Context, config: GlobalUiThemeConfig) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_ENABLED, config.enabled)
            .putString(KEY_ID, config.activeThemeId)
            .putString(KEY_NAME, config.activeThemeName)
            .putString(KEY_LP, config.lightPrimaryHex)
            .putString(KEY_LS, config.lightSecondaryHex)
            .putString(KEY_LT, config.lightTertiaryHex)
            .putString(KEY_LB, config.lightBackgroundHex)
            .putString(KEY_LSF, config.lightSurfaceHex)
            .putString(KEY_DP, config.darkPrimaryHex)
            .putString(KEY_DS, config.darkSecondaryHex)
            .putString(KEY_DT, config.darkTertiaryHex)
            .putString(KEY_DB, config.darkBackgroundHex)
            .putString(KEY_DSF, config.darkSurfaceHex)
            .apply()
    }
}

fun Float.roundPercent(): Int = (this.coerceIn(0f, 1f) * 100f).roundToInt()
