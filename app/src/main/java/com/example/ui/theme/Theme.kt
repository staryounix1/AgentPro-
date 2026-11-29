package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class StudioSemanticColors(
    val isDark: Boolean,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val success: Color,
    val warning: Color,
    val highlight: Color,
    val hairline: Color,
    val subtleSurface: Color,
    val buttonGradientStart: Color,
    val buttonGradientEnd: Color,
    val secondaryGradientStart: Color,
    val secondaryGradientEnd: Color,
    val successGradientStart: Color,
    val successGradientEnd: Color,
    val cinemaBackdrop: Color
)

private val LightStudioSemantics = StudioSemanticColors(
    isDark = false,
    accentPrimary = IndigoPrimary,
    accentSecondary = TealSecondary,
    success = EmeraldSuccess,
    warning = AmberTertiary,
    highlight = RoseHighlight,
    hairline = AtelierHairline,
    subtleSurface = AtelierPearlSurfaceElevated,
    buttonGradientStart = IndigoPrimary,
    buttonGradientEnd = IndigoVibrant,
    secondaryGradientStart = TealSecondary,
    secondaryGradientEnd = TealVibrant,
    successGradientStart = EmeraldSuccess,
    successGradientEnd = EmeraldSuccessAlt,
    cinemaBackdrop = CinemaStageBackdrop
)

private val DarkStudioSemantics = StudioSemanticColors(
    isDark = true,
    accentPrimary = IndigoDarkPrimary,
    accentSecondary = TealDarkSecondary,
    success = EmeraldDarkSuccess,
    warning = AmberDarkTertiary,
    highlight = RoseDarkHighlight,
    hairline = SlateDarkHairline,
    subtleSurface = SlateDarkSurfaceHigh,
    buttonGradientStart = IndigoPrimary,
    buttonGradientEnd = IndigoVibrant,
    secondaryGradientStart = TealSecondary,
    secondaryGradientEnd = TealVibrant,
    successGradientStart = Color(0xFF047857),
    successGradientEnd = EmeraldSuccessAlt,
    cinemaBackdrop = CinemaStageBackdrop
)

val LocalStudioSemanticColors = staticCompositionLocalOf { LightStudioSemantics }

val MaterialTheme.studioColors: StudioSemanticColors
    @Composable
    @ReadOnlyComposable
    get() = LocalStudioSemanticColors.current

private val StudioLightColorScheme = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = IndigoSoftContainer,
    onPrimaryContainer = IndigoOnContainer,
    secondary = TealSecondary,
    onSecondary = Color.White,
    secondaryContainer = TealSoftContainer,
    onSecondaryContainer = TealOnContainer,
    tertiary = AmberTertiary,
    onTertiary = Color.White,
    tertiaryContainer = AmberSoftContainer,
    onTertiaryContainer = AmberOnContainer,
    background = AtelierPearlBg,
    onBackground = AtelierTextPrimary,
    surface = AtelierPearlSurface,
    onSurface = AtelierTextPrimary,
    surfaceVariant = AtelierPearlSurfaceElevated,
    onSurfaceVariant = AtelierTextSecondary,
    surfaceContainerLowest = AtelierPearlSurface,
    surfaceContainerLow = AtelierPearlSurfaceLow,
    surfaceContainer = AtelierPearlSurfaceElevated,
    surfaceContainerHigh = AtelierPearlSurfaceHigh,
    outline = AtelierOutline,
    outlineVariant = AtelierHairline,
    error = LightError,
    onError = Color.White,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer
)

private val StudioDarkColorScheme = darkColorScheme(
    primary = IndigoDarkPrimary,
    onPrimary = Color(0xFF0F141E),
    primaryContainer = IndigoDarkContainer,
    onPrimaryContainer = IndigoDarkOnContainer,
    secondary = TealDarkSecondary,
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = TealDarkContainer,
    onSecondaryContainer = TealDarkOnContainer,
    tertiary = AmberDarkTertiary,
    onTertiary = Color(0xFF422E09),
    tertiaryContainer = AmberDarkContainer,
    onTertiaryContainer = AmberDarkOnContainer,
    background = SlateDarkBg,
    onBackground = SlateDarkTextPrimary,
    surface = SlateDarkSurface,
    onSurface = SlateDarkTextPrimary,
    surfaceVariant = SlateDarkSurfaceElevated,
    onSurfaceVariant = SlateDarkTextSecondary,
    surfaceContainerLowest = SlateDarkBg,
    surfaceContainerLow = SlateDarkSurface,
    surfaceContainer = SlateDarkSurfaceElevated,
    surfaceContainerHigh = SlateDarkSurfaceHigh,
    outline = SlateDarkOutline,
    outlineVariant = SlateDarkHairline,
    error = DarkError,
    onError = Color(0xFF450A0A),
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

private val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ClipAgentTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) StudioDarkColorScheme else StudioLightColorScheme
    val semantics = if (darkTheme) DarkStudioSemantics else LightStudioSemantics

    CompositionLocalProvider(LocalStudioSemanticColors provides semantics) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = StudioShapes,
            content = content
        )
    }
}
