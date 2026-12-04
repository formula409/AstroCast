package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class AstroExtendedColors(
    val cardBorder: Color,
    val cardElevated: Color,
    val cardHighest: Color,
    val statusPrime: Color,
    val statusFair: Color,
    val statusPoor: Color,
    val cyanAccent: Color,
    val goldAccent: Color,
    val violetAccent: Color,
    val isNightVision: Boolean
)

val LocalAstroColors = staticCompositionLocalOf {
    AstroExtendedColors(
        cardBorder = CosmicBorder,
        cardElevated = TwilightCardElevated,
        cardHighest = TwilightCardHighest,
        statusPrime = SkyPrimeGreen,
        statusFair = SkyFairAmber,
        statusPoor = SkyPoorCoral,
        cyanAccent = NebulaCyan,
        goldAccent = StarlightGold,
        violetAccent = AuroraViolet,
        isNightVision = false
    )
}

/** Material 3 Expressive generous shape system */
val ExpressiveMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

private val ObservatoryExpressiveDarkScheme = darkColorScheme(
    primary = StarlightGold,
    onPrimary = ObsidianNight,
    primaryContainer = StarlightGoldContainer,
    onPrimaryContainer = StarlightGold,
    secondary = NebulaCyan,
    onSecondary = ObsidianNight,
    secondaryContainer = NebulaCyanContainer,
    onSecondaryContainer = NebulaCyan,
    tertiary = AuroraViolet,
    onTertiary = ObsidianNight,
    tertiaryContainer = AuroraVioletContainer,
    onTertiaryContainer = AuroraViolet,
    background = ObsidianNight,
    onBackground = CrispStarWhite,
    surface = DeepSpaceSurface,
    onSurface = CrispStarWhite,
    surfaceVariant = TwilightCard,
    onSurfaceVariant = SilverMist,
    surfaceContainerLowest = ObsidianNight,
    surfaceContainerLow = DeepSpaceSurface,
    surfaceContainer = TwilightCard,
    surfaceContainerHigh = TwilightCardElevated,
    surfaceContainerHighest = TwilightCardHighest,
    outline = CosmicBorder,
    outlineVariant = Color(0xFF1F2B46),
    error = SkyPoorCoral,
    onError = ObsidianNight
)

private val NightVisionExpressiveScheme = darkColorScheme(
    primary = NightVisionPrimary,
    onPrimary = NightVisionBg,
    primaryContainer = Color(0xFF3A0C0C),
    onPrimaryContainer = NightVisionText,
    secondary = NightVisionSecondary,
    onSecondary = NightVisionBg,
    secondaryContainer = Color(0xFF2B0707),
    onSecondaryContainer = NightVisionText,
    tertiary = NightVisionText,
    onTertiary = NightVisionBg,
    tertiaryContainer = Color(0xFF2F0A0A),
    onTertiaryContainer = NightVisionText,
    background = NightVisionBg,
    onBackground = NightVisionText,
    surface = NightVisionSurface,
    onSurface = NightVisionText,
    surfaceVariant = NightVisionCard,
    onSurfaceVariant = NightVisionMuted,
    surfaceContainerLowest = NightVisionBg,
    surfaceContainerLow = NightVisionSurface,
    surfaceContainer = NightVisionCard,
    surfaceContainerHigh = NightVisionCardElevated,
    surfaceContainerHighest = NightVisionCardHighest,
    outline = NightVisionBorder,
    outlineVariant = Color(0xFF380D0D),
    error = NightVisionPrimary,
    onError = NightVisionBg
)

@Composable
fun AstroCastTheme(
    redNightMode: Boolean = false,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val useDynamic = dynamicColor && !redNightMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val colorScheme = when {
        redNightMode -> NightVisionExpressiveScheme
        useDynamic -> {
            // Adopt Android 12–17 wallpaper Dynamic Color while preserving deep nocturnal legibility
            val dyn = dynamicDarkColorScheme(context)
            dyn.copy(
                background = dyn.surfaceContainerLowest,
                surface = dyn.surfaceContainerLow,
                surfaceVariant = dyn.surfaceContainer
            )
        }
        else -> ObservatoryExpressiveDarkScheme
    }

    val extendedColors = when {
        redNightMode -> AstroExtendedColors(
            cardBorder = NightVisionBorder,
            cardElevated = NightVisionCardElevated,
            cardHighest = NightVisionCardHighest,
            statusPrime = NightVisionPrimary,
            statusFair = NightVisionSecondary,
            statusPoor = NightVisionMuted,
            cyanAccent = NightVisionText,
            goldAccent = NightVisionPrimary,
            violetAccent = NightVisionSecondary,
            isNightVision = true
        )
        useDynamic -> AstroExtendedColors(
            cardBorder = colorScheme.outlineVariant,
            cardElevated = colorScheme.surfaceContainerHigh,
            cardHighest = colorScheme.surfaceContainerHighest,
            statusPrime = SkyPrimeGreen,
            statusFair = SkyFairAmber,
            statusPoor = SkyPoorCoral,
            cyanAccent = colorScheme.secondary,
            goldAccent = colorScheme.primary,
            violetAccent = colorScheme.tertiary,
            isNightVision = false
        )
        else -> AstroExtendedColors(
            cardBorder = CosmicBorder,
            cardElevated = TwilightCardElevated,
            cardHighest = TwilightCardHighest,
            statusPrime = SkyPrimeGreen,
            statusFair = SkyFairAmber,
            statusPoor = SkyPoorCoral,
            cyanAccent = NebulaCyan,
            goldAccent = StarlightGold,
            violetAccent = AuroraViolet,
            isNightVision = false
        )
    }

    CompositionLocalProvider(LocalAstroColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AstroTypography,
            shapes = ExpressiveMaterialShapes,
            content = content
        )
    }
}
