package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.StudyMode

val LocalPlannerPalette = staticCompositionLocalOf { NormalPalette }

object PlannerTheme {
    val palette: PlannerPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalPlannerPalette.current
}

@Composable
fun ReproPlannerTheme(
    mode: StudyMode = StudyMode.NORMAL,
    content: @Composable () -> Unit
) {
    val palette = paletteForMode(mode)
    val colorScheme = darkColorScheme(
        primary = palette.modeColor,
        onPrimary = palette.watchText,
        primaryContainer = palette.modeBg,
        onPrimaryContainer = palette.modeColor,
        secondary = palette.accent,
        onSecondary = palette.watchText,
        secondaryContainer = palette.surfaceSoft,
        onSecondaryContainer = palette.text,
        background = palette.bg,
        onBackground = palette.text,
        surface = palette.surface,
        onSurface = palette.text,
        surfaceVariant = palette.surfaceSoft,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.border,
        outlineVariant = palette.borderStrong
    )

    val shapes = Shapes(
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(palette.cardRadius),
        large = RoundedCornerShape(22.dp)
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
