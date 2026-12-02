package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val KiteDarkColorScheme = darkColorScheme(
    primary = KiteSky,
    onPrimary = KiteObsidian,
    primaryContainer = KiteSkySoft,
    onPrimaryContainer = KiteSkyOnSoft,
    secondary = KiteShieldGreenDark,
    onSecondary = KiteObsidian,
    secondaryContainer = KiteObsidianContainerHigh,
    onSecondaryContainer = KiteSnow,
    tertiary = KitePrivateAccent,
    onTertiary = KiteObsidian,
    background = KiteObsidian,
    onBackground = KiteSnow,
    surface = KiteObsidian,
    onSurface = KiteSnow,
    surfaceVariant = KiteObsidianContainer,
    onSurfaceVariant = KiteSnowMuted,
    surfaceContainerLowest = KiteObsidian,
    surfaceContainerLow = KiteObsidianElevated,
    surfaceContainer = KiteObsidianContainer,
    surfaceContainerHigh = KiteObsidianContainerHigh,
    outline = KiteOutlineDark,
    outlineVariant = KiteOutlineDark,
    error = KiteDangerDark,
    onError = KiteObsidian
)

private val KiteLightColorScheme = lightColorScheme(
    primary = KiteCobalt,
    onPrimary = Color.White,
    primaryContainer = KiteCobaltSoft,
    onPrimaryContainer = KiteCobaltOnSoft,
    secondary = KiteShieldGreenLight,
    onSecondary = Color.White,
    secondaryContainer = KitePaperContainerHigh,
    onSecondaryContainer = KiteInk,
    tertiary = KitePrivateAccent,
    onTertiary = Color.White,
    background = KitePaper,
    onBackground = KiteInk,
    surface = KitePaper,
    onSurface = KiteInk,
    surfaceVariant = KitePaperContainer,
    onSurfaceVariant = KiteInkMuted,
    surfaceContainerLowest = KitePaperElevated,
    surfaceContainerLow = KitePaper,
    surfaceContainer = KitePaperContainer,
    surfaceContainerHigh = KitePaperContainerHigh,
    outline = KiteOutlineLight,
    outlineVariant = KiteOutlineLight,
    error = KiteDangerLight,
    onError = Color.White
)

val KiteShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun KiteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> KiteDarkColorScheme
        else -> KiteLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = KiteTypography,
        shapes = KiteShapes,
        content = content
    )
}
