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
import com.example.domain.model.AppThemeMode
import com.example.domain.model.SafetyTier

@Immutable
data class PurgeSemanticColors(
    val safe: Color,
    val advanced: Color,
    val expert: Color,
    val unsafe: Color,
    val unlisted: Color,
    val terminalBg: Color,
    val terminalBorder: Color,
    val terminalText: Color,
    val terminalMuted: Color,
    val isDark: Boolean
) {
    fun colorForTier(tier: SafetyTier): Color = when (tier) {
        SafetyTier.RECOMMENDED -> safe
        SafetyTier.ADVANCED -> advanced
        SafetyTier.EXPERT -> expert
        SafetyTier.UNSAFE -> unsafe
        SafetyTier.UNLISTED -> unlisted
    }
}

val LocalPurgeColors = staticCompositionLocalOf {
    PurgeSemanticColors(
        safe = TierSafeDark,
        advanced = TierAdvancedDark,
        expert = TierExpertDark,
        unsafe = TierUnsafeDark,
        unlisted = TierUnlistedDark,
        terminalBg = TerminalBackground,
        terminalBorder = TerminalBorder,
        terminalText = TerminalForeground,
        terminalMuted = TerminalComment,
        isDark = true
    )
}

private val PurgeDarkScheme = darkColorScheme(
    primary = ElectricTeal,
    onPrimary = ElectricTealOnPrimary,
    primaryContainer = ElectricTealContainer,
    onPrimaryContainer = ElectricTeal,
    secondary = CyberCyan,
    onSecondary = Color(0xFF001F2E),
    secondaryContainer = CyberCyanContainer,
    onSecondaryContainer = CyberCyan,
    tertiary = TierAdvancedDark,
    onTertiary = Color(0xFF2B1B00),
    background = ObsidianBackground,
    onBackground = OnObsidianPrimary,
    surface = ObsidianSurface,
    onSurface = OnObsidianPrimary,
    surfaceVariant = ObsidianSurfaceContainer,
    onSurfaceVariant = OnObsidianMuted,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceContainer,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = Color(0xFF253244),
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = TierUnsafeDark,
    onError = Color(0xFF2E0404),
    errorContainer = Color(0xFF451215),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val PurgeLightScheme = lightColorScheme(
    primary = DeepTeal,
    onPrimary = Color.White,
    primaryContainer = DeepTealContainer,
    onPrimaryContainer = Color(0xFF00382D),
    secondary = DeepCyan,
    onSecondary = Color.White,
    secondaryContainer = DeepCyanContainer,
    onSecondaryContainer = Color(0xFF00324E),
    tertiary = TierAdvancedLight,
    onTertiary = Color.White,
    background = AlabasterBackground,
    onBackground = OnAlabasterPrimary,
    surface = AlabasterSurface,
    onSurface = OnAlabasterPrimary,
    surfaceVariant = AlabasterSurfaceContainer,
    onSurfaceVariant = OnAlabasterMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = AlabasterSurface,
    surfaceContainer = AlabasterSurfaceContainer,
    surfaceContainerHigh = AlabasterSurfaceHigh,
    surfaceContainerHighest = Color(0xFFD2DDE9),
    outline = AlabasterOutline,
    outlineVariant = Color(0xFFDCE5EF),
    error = TierUnsafeLight,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val PurgeShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PurgeOSTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDark) PurgeDarkScheme else PurgeLightScheme
    val semanticColors = if (useDark) {
        PurgeSemanticColors(
            safe = TierSafeDark,
            advanced = TierAdvancedDark,
            expert = TierExpertDark,
            unsafe = TierUnsafeDark,
            unlisted = TierUnlistedDark,
            terminalBg = TerminalBackground,
            terminalBorder = TerminalBorder,
            terminalText = TerminalForeground,
            terminalMuted = TerminalComment,
            isDark = true
        )
    } else {
        PurgeSemanticColors(
            safe = TierSafeLight,
            advanced = TierAdvancedLight,
            expert = TierExpertLight,
            unsafe = TierUnsafeLight,
            unlisted = TierUnlistedLight,
            terminalBg = TerminalBackground,
            terminalBorder = TerminalBorder,
            terminalText = TerminalForeground,
            terminalMuted = TerminalComment,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalPurgeColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PurgeTypography,
            shapes = PurgeShapes,
            content = content
        )
    }
}
