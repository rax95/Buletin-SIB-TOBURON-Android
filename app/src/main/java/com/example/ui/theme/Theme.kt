package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

import com.example.data.GlobalUiThemeConfig

val LocalIsChristmasTheme = compositionLocalOf { false }
val LocalIsDarkTheme = compositionLocalOf { false }
val LocalGlobalUiTheme = compositionLocalOf<GlobalUiThemeConfig?> { null }

private val LightColorScheme = lightColorScheme(
    primary = SanctuaryPine,
    onPrimary = Color.White,
    primaryContainer = SanctuaryPineContainer,
    onPrimaryContainer = OnSanctuaryPineContainer,
    secondary = HarvestGold,
    onSecondary = Color.White,
    secondaryContainer = HarvestGoldContainer,
    onSecondaryContainer = OnHarvestGoldContainer,
    tertiary = TerracottaClay,
    onTertiary = Color.White,
    tertiaryContainer = TerracottaContainer,
    onTertiaryContainer = OnTerracottaContainer,
    background = SanctuaryCream,
    onBackground = EspressoInk,
    surface = SanctuaryCream,
    onSurface = EspressoInk,
    surfaceVariant = SanctuaryLinen,
    onSurfaceVariant = StoneMuted,
    surfaceContainerLowest = SanctuaryCardLight,
    surfaceContainerLow = Color(0xFFF6F3EC),
    surfaceContainer = SanctuaryLinen,
    surfaceContainerHigh = SanctuarySurfaceHighLight,
    surfaceContainerHighest = Color(0xFFE1DBD0),
    outline = WarmOutlineLight,
    outlineVariant = Color(0xFFE1DCD0),
    error = DangerCrimson,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = SanctuaryPineLight,
    onPrimary = SanctuaryPineDeep,
    primaryContainer = SanctuaryPine,
    onPrimaryContainer = SanctuaryPineContainer,
    secondary = HarvestGoldLight,
    onSecondary = OnHarvestGoldContainer,
    secondaryContainer = Color(0xFF5A3712),
    onSecondaryContainer = HarvestGoldContainer,
    tertiary = Color(0xFFF4B1A1),
    onTertiary = OnTerracottaContainer,
    tertiaryContainer = Color(0xFF63291C),
    onTertiaryContainer = TerracottaContainer,
    background = CedarNight,
    onBackground = IvoryInk,
    surface = CedarNight,
    onSurface = IvoryInk,
    surfaceVariant = CedarSurface,
    onSurfaceVariant = SageMuted,
    surfaceContainerLowest = Color(0xFF0A100E),
    surfaceContainerLow = CedarSurface,
    surfaceContainer = CedarCardDark,
    surfaceContainerHigh = CedarSurfaceHighDark,
    surfaceContainerHighest = Color(0xFF334942),
    outline = WarmOutlineDark,
    outlineVariant = Color(0xFF2B3A35),
    error = DangerCrimsonDark,
    onError = Color(0xFF601410)
)

private val ChristmasLightColorScheme = lightColorScheme(
    primary = ArtCoralDeep,
    onPrimary = Color.White,
    primaryContainer = ArtPeachGold,
    onPrimaryContainer = Color(0xFF2E1406),
    secondary = ArtSeafoamDeep,
    onSecondary = Color.White,
    secondaryContainer = ArtSeafoamMid,
    onSecondaryContainer = OnChristmasHollyContainer,
    tertiary = ChristmasGold,
    onTertiary = Color.White,
    tertiaryContainer = ArtChampagneSoft,
    onTertiaryContainer = OnChristmasGoldContainer,
    background = ArtSageBg,
    onBackground = ChristmasInk,
    surface = ArtSageBg,
    onSurface = ChristmasInk,
    surfaceVariant = ArtMintSoft,
    onSurfaceVariant = ChristmasMuted,
    surfaceContainerLowest = ArtChampagne,
    surfaceContainerLow = ArtMintSoft,
    surfaceContainer = ArtSageBg,
    surfaceContainerHigh = ArtSeafoamMid,
    surfaceContainerHighest = Color(0xFF6BA380),
    outline = ArtSeafoamDeep,
    outlineVariant = ArtSeafoamMid,
    error = DangerCrimson,
    onError = Color.White
)

private val ChristmasDarkColorScheme = darkColorScheme(
    primary = ChristmasDarkRedPrimary,
    onPrimary = ChristmasDarkRedOnPrimary,
    primaryContainer = ChristmasDarkRedContainer,
    onPrimaryContainer = ChristmasDarkRedOnContainer,
    secondary = ChristmasHollyGreenLight,
    onSecondary = OnChristmasHollyContainer,
    secondaryContainer = Color(0xFF144E33),
    onSecondaryContainer = Color(0xFFB8F1D0),
    tertiary = ChristmasGoldLight,
    onTertiary = OnChristmasGoldContainer,
    tertiaryContainer = Color(0xFF593B07),
    onTertiaryContainer = Color(0xFFFFE0A3),
    background = ChristmasDarkBg,
    onBackground = SnowInkDark,
    surface = ChristmasDarkBg,
    onSurface = SnowInkDark,
    surfaceVariant = ChristmasDarkSurface,
    onSurfaceVariant = ChristmasMutedDark,
    surfaceContainerLowest = Color(0xFF100708),
    surfaceContainerLow = ChristmasDarkSurface,
    surfaceContainer = ChristmasDarkCard,
    surfaceContainerHigh = ChristmasDarkHigh,
    surfaceContainerHighest = Color(0xFF47272B),
    outline = ChristmasOutlineDark,
    outlineVariant = Color(0xFF42282B),
    error = DangerCrimsonDark,
    onError = Color(0xFF601410)
)

val BulletinShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun BuletinSibTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    christmasMode: Boolean = false,
    customTheme: GlobalUiThemeConfig? = null,
    content: @Composable () -> Unit
) {
    val activeCustom = customTheme?.takeIf { it.enabled }
    val colorScheme = when {
        activeCustom != null && darkTheme -> CustomThemeColors.buildDarkColorScheme(activeCustom)
        activeCustom != null -> CustomThemeColors.buildLightColorScheme(activeCustom)
        christmasMode && darkTheme -> ChristmasDarkColorScheme
        christmasMode -> ChristmasLightColorScheme
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(
        LocalIsChristmasTheme provides christmasMode,
        LocalIsDarkTheme provides darkTheme,
        LocalGlobalUiTheme provides activeCustom
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = BulletinShapes,
            content = content
        )
    }
}
