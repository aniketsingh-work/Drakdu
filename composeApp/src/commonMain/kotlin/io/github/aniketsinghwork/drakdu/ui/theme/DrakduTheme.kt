package io.github.aniketsinghwork.drakdu.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.aniketsinghwork.drakdu.core.ThemeMode
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.plusjakartasans_bold
import io.github.aniketsinghwork.drakdu.resources.plusjakartasans_medium
import io.github.aniketsinghwork.drakdu.resources.plusjakartasans_regular
import io.github.aniketsinghwork.drakdu.resources.plusjakartasans_semibold
import org.jetbrains.compose.resources.Font

val LocalCalmColors = staticCompositionLocalOf { CalmPalette.Light }
val LocalCalmSpacing = staticCompositionLocalOf { CalmSpacing() }
val LocalCalmRadii = staticCompositionLocalOf { CalmRadii() }
val LocalCalmTypography = staticCompositionLocalOf { CalmTypography.fromFamily(FontFamily.SansSerif) }
val LocalReducedMotion = staticCompositionLocalOf { false }

object DrakduTheme {
    val colors: CalmColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCalmColors.current

    val spacing: CalmSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalCalmSpacing.current

    val radii: CalmRadii
        @Composable
        @ReadOnlyComposable
        get() = LocalCalmRadii.current

    val typography: CalmTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalCalmTypography.current

    val reducedMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalReducedMotion.current
}

@Composable
private fun rememberPlusJakartaSans(): FontFamily {
    val regular = Font(Res.font.plusjakartasans_regular, weight = FontWeight.Normal)
    val medium = Font(Res.font.plusjakartasans_medium, weight = FontWeight.Medium)
    val semiBold = Font(Res.font.plusjakartasans_semibold, weight = FontWeight.SemiBold)
    val bold = Font(Res.font.plusjakartasans_bold, weight = FontWeight.Bold)
    return remember(regular, medium, semiBold, bold) {
        FontFamily(regular, medium, semiBold, bold)
    }
}

@Composable
fun DrakduTheme(
    themeMode: ThemeMode,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val calmColors = if (useDark) CalmPalette.Dark else CalmPalette.Light
    val fontFamily = rememberPlusJakartaSans()
    val calmTypography = remember(fontFamily) { CalmTypography.fromFamily(fontFamily) }

    val materialScheme = if (useDark) {
        darkColorScheme(
            primary = calmColors.primary,
            onPrimary = calmColors.onPrimary,
            primaryContainer = calmColors.primaryContainer,
            onPrimaryContainer = calmColors.onPrimaryContainer,
            background = calmColors.canvas,
            onBackground = calmColors.textPrimary,
            surface = calmColors.surfaceCard,
            onSurface = calmColors.textPrimary,
            surfaceVariant = calmColors.surfaceSubtle,
            onSurfaceVariant = calmColors.textSecondary,
            outline = calmColors.outlineSoft,
            error = calmColors.danger,
            errorContainer = calmColors.dangerContainer,
        )
    } else {
        lightColorScheme(
            primary = calmColors.primary,
            onPrimary = calmColors.onPrimary,
            primaryContainer = calmColors.primaryContainer,
            onPrimaryContainer = calmColors.onPrimaryContainer,
            background = calmColors.canvas,
            onBackground = calmColors.textPrimary,
            surface = calmColors.surfaceCard,
            onSurface = calmColors.textPrimary,
            surfaceVariant = calmColors.surfaceSubtle,
            onSurfaceVariant = calmColors.textSecondary,
            outline = calmColors.outlineSoft,
            error = calmColors.danger,
            errorContainer = calmColors.dangerContainer,
        )
    }

    val materialTypography = Typography(
        headlineLarge = calmTypography.displayTitle,
        headlineMedium = calmTypography.screenTitle,
        titleMedium = calmTypography.cardTitle,
        titleSmall = calmTypography.sectionTitle,
        bodyLarge = calmTypography.body,
        bodyMedium = calmTypography.bodySmall,
        labelLarge = calmTypography.label,
        labelSmall = calmTypography.caption,
    )

    CompositionLocalProvider(
        LocalCalmColors provides calmColors,
        LocalCalmSpacing provides CalmSpacing(),
        LocalCalmRadii provides CalmRadii(),
        LocalCalmTypography provides calmTypography,
        LocalReducedMotion provides reducedMotion,
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = materialTypography,
            content = content,
        )
    }
}
