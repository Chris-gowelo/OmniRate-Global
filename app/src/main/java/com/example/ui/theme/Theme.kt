package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class OmniSemanticColors(
    val gain: Color,
    val gainContainer: Color,
    val loss: Color,
    val lossContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val accentCyan: Color,
    val accentCyanContainer: Color,
    val cardSurface: Color,
    val cardElevated: Color,
    val hairlineBorder: Color,
    val textMuted: Color,
    val isDark: Boolean
)

val LocalOmniColors = staticCompositionLocalOf {
    OmniSemanticColors(
        gain = InstitutionalEmerald,
        gainContainer = InstitutionalEmeraldMuted,
        loss = CrimsonLoss,
        lossContainer = CrimsonLossMuted,
        warning = AmberWarning,
        warningContainer = AmberWarningMuted,
        accentCyan = TerminalCyan,
        accentCyanContainer = TerminalCyanMuted,
        cardSurface = SlateCard,
        cardElevated = SlateElevated,
        hairlineBorder = HairlineDark,
        textMuted = TextSecondaryDark,
        isDark = true
    )
}

private val DarkOmniColorScheme = darkColorScheme(
    primary = InstitutionalEmerald,
    onPrimary = Color(0xFF022C22),
    primaryContainer = InstitutionalEmeraldMuted,
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = TerminalCyan,
    onSecondary = Color(0xFF082F49),
    secondaryContainer = TerminalCyanMuted,
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = AmberWarning,
    onTertiary = Color(0xFF451A03),
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = NavySurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateCard,
    onSurfaceVariant = TextSecondaryDark,
    outline = HairlineDark,
    outlineVariant = SlateElevated,
    error = CrimsonLoss,
    onError = Color.White
)

private val LightOmniColorScheme = lightColorScheme(
    primary = EmeraldLightPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldLightContainer,
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = CyanLightAccent,
    onSecondary = Color.White,
    secondaryContainer = CyanLightContainer,
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = AmberLightWarning,
    onTertiary = Color.White,
    background = AlabasterBg,
    onBackground = TextPrimaryLight,
    surface = CrispWhiteSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = SoftSlateCard,
    onSurfaceVariant = TextSecondaryLight,
    outline = HairlineLight,
    outlineVariant = Color(0xFFCBD5E1),
    error = CrimsonLightLoss,
    onError = Color.White
)

private val DarkSemantic = OmniSemanticColors(
    gain = InstitutionalEmerald,
    gainContainer = InstitutionalEmeraldMuted,
    loss = CrimsonLoss,
    lossContainer = CrimsonLossMuted,
    warning = AmberWarning,
    warningContainer = AmberWarningMuted,
    accentCyan = TerminalCyan,
    accentCyanContainer = TerminalCyanMuted,
    cardSurface = SlateCard,
    cardElevated = SlateElevated,
    hairlineBorder = HairlineDark,
    textMuted = TextSecondaryDark,
    isDark = true
)

private val LightSemantic = OmniSemanticColors(
    gain = EmeraldLightPrimary,
    gainContainer = EmeraldLightContainer,
    loss = CrimsonLightLoss,
    lossContainer = CrimsonLightContainer,
    warning = AmberLightWarning,
    warningContainer = AmberLightContainer,
    accentCyan = CyanLightAccent,
    accentCyanContainer = CyanLightContainer,
    cardSurface = CrispWhiteSurface,
    cardElevated = SoftSlateCard,
    hairlineBorder = HairlineLight,
    textMuted = TextSecondaryLight,
    isDark = false
)

val OmniShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun OmniRateTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkOmniColorScheme else LightOmniColorScheme
    val semanticColors = if (darkTheme) DarkSemantic else LightSemantic

    CompositionLocalProvider(LocalOmniColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = OmniTypography,
            shapes = OmniShapes,
            content = content
        )
    }
}
