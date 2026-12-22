package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.AccentColorOption
import com.example.data.AppThemeStyle

val LocalPlannerPalette = staticCompositionLocalOf { DefaultDarkPalette }

object PlannerTheme {
    val palette: AppPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalPlannerPalette.current
}

@Composable
fun ReproPlannerTheme(
    themeStyle: AppThemeStyle = AppThemeStyle.DEFAULT,
    accentColor: AccentColorOption = AccentColorOption.TEAL,
    isDarkMode: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = remember(themeStyle, accentColor, isDarkMode) {
        buildAppPalette(themeStyle, accentColor, isDarkMode)
    }

    val colorScheme = if (isDarkMode) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primarySoft,
            onPrimaryContainer = palette.primary,
            secondary = palette.secondary,
            onSecondary = palette.ground,
            secondaryContainer = palette.surfaceAlt,
            onSecondaryContainer = palette.onSurface,
            background = palette.ground,
            onBackground = palette.onSurface,
            surface = palette.surface,
            onSurface = palette.onSurface,
            surfaceVariant = palette.surfaceAlt,
            onSurfaceVariant = palette.onSurfaceMuted,
            outline = palette.border,
            outlineVariant = palette.borderStrong,
            error = palette.error
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primarySoft,
            onPrimaryContainer = palette.primary,
            secondary = palette.secondary,
            onSecondary = palette.surface,
            secondaryContainer = palette.surfaceAlt,
            onSecondaryContainer = palette.onSurface,
            background = palette.ground,
            onBackground = palette.onSurface,
            surface = palette.surface,
            onSurface = palette.onSurface,
            surfaceVariant = palette.surfaceAlt,
            onSurfaceVariant = palette.onSurfaceMuted,
            outline = palette.border,
            outlineVariant = palette.borderStrong,
            error = palette.error
        )
    }

    val shapes = Shapes(
        small = RoundedCornerShape(palette.buttonRadius),
        medium = RoundedCornerShape(palette.cardRadius),
        large = RoundedCornerShape((palette.cardRadius + 4.dp))
    )

    CompositionLocalProvider(
        LocalPlannerPalette provides palette,
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = shapes,
            content = content
        )
    }
}
