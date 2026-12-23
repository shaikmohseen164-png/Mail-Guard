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
data class SemanticColors(
    val safe: Color,
    val safeContainer: Color,
    val spam: Color,
    val spamContainer: Color,
    val warn: Color,
    val warnContainer: Color,
    val border: Color,
    val textMuted: Color,
    val heroBase: Color,
    val heroText: Color,
    val heroTextMuted: Color
)

val LocalSemanticColors = staticCompositionLocalOf {
    SemanticColors(
        safe = SafeEmerald,
        safeContainer = SafeContainerLight,
        spam = SpamCrimson,
        spamContainer = SpamContainerLight,
        warn = WarnAmber,
        warnContainer = WarnContainerLight,
        border = BorderLight,
        textMuted = InkMutedLight,
        heroBase = HeroBaseNavy,
        heroText = HeroTextPrimary,
        heroTextMuted = HeroTextMuted
    )
}

private val LightColorScheme = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = IndigoContainer,
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = SafeEmerald,
    onSecondary = Color.White,
    secondaryContainer = SafeContainerLight,
    onSecondaryContainer = Color(0xFF065F46),
    error = SpamCrimson,
    onError = Color.White,
    errorContainer = SpamContainerLight,
    onErrorContainer = Color(0xFF991B1B),
    background = BgLight,
    onBackground = InkLight,
    surface = SurfaceLight,
    onSurface = InkLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = InkMutedLight,
    outline = BorderLight,
    outlineVariant = BorderLight
)

private val DarkColorScheme = darkColorScheme(
    primary = IndigoPrimaryDark,
    onPrimary = Color(0xFF0B1120),
    primaryContainer = IndigoContainerDark,
    onPrimaryContainer = Color(0xFFBFDBFE),
    secondary = SafeEmeraldDark,
    onSecondary = Color(0xFF022C22),
    secondaryContainer = SafeContainerDark,
    onSecondaryContainer = Color(0xFFA7F3D0),
    error = SpamCrimsonDark,
    onError = Color(0xFF450A0A),
    errorContainer = SpamContainerDark,
    onErrorContainer = Color(0xFFFECACA),
    background = BgDark,
    onBackground = InkDark,
    surface = SurfaceDark,
    onSurface = InkDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = InkMutedDark,
    outline = BorderDark,
    outlineVariant = BorderDark
)

private val MailGuardShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MailGuardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) {
        SemanticColors(
            safe = SafeEmeraldDark,
            safeContainer = SafeContainerDark,
            spam = SpamCrimsonDark,
            spamContainer = SpamContainerDark,
            warn = WarnAmberDark,
            warnContainer = WarnContainerDark,
            border = BorderDark,
            textMuted = InkMutedDark,
            heroBase = HeroBaseNavy,
            heroText = HeroTextPrimary,
            heroTextMuted = HeroTextMuted
        )
    } else {
        SemanticColors(
            safe = SafeEmerald,
            safeContainer = SafeContainerLight,
            spam = SpamCrimson,
            spamContainer = SpamContainerLight,
            warn = WarnAmber,
            warnContainer = WarnContainerLight,
            border = BorderLight,
            textMuted = InkMutedLight,
            heroBase = HeroBaseNavy,
            heroText = HeroTextPrimary,
            heroTextMuted = HeroTextMuted
        )
    }

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MailGuardTypography,
            shapes = MailGuardShapes,
            content = content
        )
    }
}

object MailGuardColors {
    val semantic: SemanticColors
        @Composable get() = LocalSemanticColors.current
}
