package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AccentColorOption
import com.example.data.AppThemeStyle
import com.example.data.StepKey
import com.example.data.Subject
import kotlin.math.roundToInt

@Immutable
data class AppPalette(
    val isDark: Boolean,
    val style: AppThemeStyle,
    val accentOption: AccentColorOption,
    val ground: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val surfaceHover: Color,
    val onSurface: Color,
    val onSurfaceMuted: Color,
    val border: Color,
    val borderStrong: Color,
    val primary: Color,
    val onPrimary: Color,
    val primarySoft: Color,
    val secondary: Color,
    val error: Color,
    val success: Color,
    val anatomy: Color,
    val physiology: Color,
    val histology: Color,
    val pathology: Color,
    val revision: Color,
    val other: Color,
    val cardRadius: Dp,
    val buttonRadius: Dp,
    val borderWidth: Dp,
    val cardElevation: Dp
) {
    fun subjectColor(subject: Subject?): Color = when (subject) {
        Subject.ANATOMY -> anatomy
        Subject.PHYSIOLOGY -> physiology
        Subject.HISTOLOGY -> histology
        Subject.PATHOLOGY -> pathology
        Subject.REVISION -> revision
        Subject.OTHER -> other
        null -> primary
    }

    fun stepColor(step: StepKey): Color = Color(step.hex)

    // Backwards-friendly aliases for cleaner UI readability
    val bg: Color get() = ground
    val text: Color get() = onSurface
    val textSecondary: Color get() = onSurfaceMuted
    val modeColor: Color get() = primary
    val accent: Color get() = primary
}

private fun luminance(color: Color): Double {
    return 0.299 * color.red + 0.587 * color.green + 0.114 * color.blue
}

fun buildAppPalette(
    style: AppThemeStyle,
    accent: AccentColorOption,
    isDark: Boolean
): AppPalette {
    val primary = if (isDark) Color(accent.darkPrimaryHex) else Color(accent.lightPrimaryHex)
    val onPrimary = if (luminance(primary) > 0.58) Color(0xFF0A1018) else Color(0xFFFFFFFF)
    val primarySoft = primary.copy(alpha = if (isDark) 0.18f else 0.12f)

    // Base tokens per Theme Style (8 themes total) × Light/Dark
    data class ThemeSurfaces(
        val ground: Color,
        val surface: Color,
        val surfaceAlt: Color,
        val surfaceHover: Color,
        val onSurface: Color,
        val onSurfaceMuted: Color,
        val border: Color,
        val borderStrong: Color,
        val secondary: Color,
        val error: Color,
        val cardRadius: Dp,
        val buttonRadius: Dp,
        val borderWidth: Dp,
        val cardElevation: Dp
    )

    val s = when (style) {
        // Exact Focus Studio tokens from user's HTML
        AppThemeStyle.DEFAULT -> if (isDark) ThemeSurfaces(
            ground = Color(0xFF0B0F17),
            surface = Color(0xFF111827),
            surfaceAlt = Color(0xFF1A2234),
            surfaceHover = Color(0xFF243047),
            onSurface = Color(0xFFF1F5F9),
            onSurfaceMuted = Color(0xFF94A3B8),
            border = Color(0xFF273248),
            borderStrong = Color(0xFF3A4966),
            secondary = Color(0xFFFBBF24),
            error = Color(0xFFF87171),
            cardRadius = 16.dp,
            buttonRadius = 12.dp,
            borderWidth = 1.dp,
            cardElevation = 0.dp
        ) else ThemeSurfaces(
            ground = Color(0xFFF8FAFC),
            surface = Color(0xFFFFFFFF),
            surfaceAlt = Color(0xFFF1F5F9),
            surfaceHover = Color(0xFFE2E8F0),
            onSurface = Color(0xFF0F172A),
            onSurfaceMuted = Color(0xFF475569),
            border = Color(0xFFCBD5E1),
            borderStrong = Color(0xFF94A3B8),
            secondary = Color(0xFFB45309),
            error = Color(0xFFDC2626),
            cardRadius = 16.dp,
            buttonRadius = 12.dp,
            borderWidth = 1.dp,
            cardElevation = 0.dp
        )

        AppThemeStyle.WIREFRAME -> if (isDark) ThemeSurfaces(
            ground = Color(0xFF0A0A0A),
            surface = Color(0xFF121212),
            surfaceAlt = Color(0xFF1C1C1C),
            surfaceHover = Color(0xFF2A2A2A),
            onSurface = Color(0xFFFAFAFA),
            onSurfaceMuted = Color(0xFFA3A3A3),
            border = Color(0xFF404040),
            borderStrong = Color(0xFF737373),
            secondary = Color(0xFFD4D4D4),
            error = Color(0xFFF87171),
            cardRadius = 6.dp,
            buttonRadius = 6.dp,
            borderWidth = 1.5.dp,
            cardElevation = 0.dp
        ) else ThemeSurfaces(
            ground = Color(0xFFFFFFFF),
            surface = Color(0xFFFFFFFF),
            surfaceAlt = Color(0xFFF5F5F5),
            surfaceHover = Color(0xFFE5E5E5),
            onSurface = Color(0xFF0A0A0A),
            onSurfaceMuted = Color(0xFF525252),
            border = Color(0xFF262626),
            borderStrong = Color(0xFF0A0A0A),
            secondary = Color(0xFF404040),
            error = Color(0xFFDC2626),
            cardRadius = 6.dp,
            buttonRadius = 6.dp,
            borderWidth = 1.5.dp,
            cardElevation = 0.dp
        )

        AppThemeStyle.BREEZE -> if (isDark) ThemeSurfaces(
            ground = Color(0xFF07131B),
            surface = Color(0xFF0D202C),
            surfaceAlt = Color(0xFF132D3D),
            surfaceHover = Color(0xFF1A3A4E),
            onSurface = Color(0xFFEFF9FF),
            onSurfaceMuted = Color(0xFF8FB7CC),
            border = Color(0xFF1E445A),
            borderStrong = Color(0xFF2D607D),
            secondary = Color(0xFF38BDF8),
            error = Color(0xFFFB7185),
            cardRadius = 22.dp,
            buttonRadius = 16.dp,
            borderWidth = 1.dp,
            cardElevation = 2.dp
        ) else ThemeSurfaces(
            ground = Color(0xFFF0F9FF),
            surface = Color(0xFFFFFFFF),
            surfaceAlt = Color(0xFFE0F2FE),
            surfaceHover = Color(0xFFBAE6FD),
            onSurface = Color(0xFF0C4A6E),
            onSurfaceMuted = Color(0xFF3A6F8E),
            border = Color(0xFFBAE6FD),
            borderStrong = Color(0xFF7DD3FC),
            secondary = Color(0xFF0284C7),
            error = Color(0xFFE11D48),
            cardRadius = 22.dp,
            buttonRadius = 16.dp,
            borderWidth = 1.dp,
            cardElevation = 1.dp
        )

        AppThemeStyle.HEARTH -> if (isDark) ThemeSurfaces(
            ground = Color(0xFF16110D),
            surface = Color(0xFF211A14),
            surfaceAlt = Color(0xFF2E241C),
            surfaceHover = Color(0xFF3C2F24),
            onSurface = Color(0xFFFAF3EB),
            onSurfaceMuted = Color(0xFFC2AE99),
            border = Color(0xFF47372B),
            borderStrong = Color(0xFF664F3E),
            secondary = Color(0xFFF59E0B),
            error = Color(0xFFF87171),
            cardRadius = 18.dp,
            buttonRadius = 14.dp,
            borderWidth = 1.dp,
            cardElevation = 1.dp
        ) else ThemeSurfaces(
            ground = Color(0xFFFAF5EE),
            surface = Color(0xFFFFFCF7),
            surfaceAlt = Color(0xFFF2E9DC),
            surfaceHover = Color(0xFFE5D7C3),
            onSurface = Color(0xFF2C1E14),
            onSurfaceMuted = Color(0xFF6E5644),
            border = Color(0xFFDDCBB6),
            borderStrong = Color(0xFFC2A98E),
            secondary = Color(0xFFD97706),
            error = Color(0xFFDC2626),
            cardRadius = 18.dp,
            buttonRadius = 14.dp,
            borderWidth = 1.dp,
            cardElevation = 1.dp
        )

        AppThemeStyle.SLATE -> if (isDark) ThemeSurfaces(
            ground = Color(0xFF0F1419),
            surface = Color(0xFF171E26),
            surfaceAlt = Color(0xFF202A36),
            surfaceHover = Color(0xFF2A3747),
            onSurface = Color(0xFFE7EDF3),
            onSurfaceMuted = Color(0xFF8B9BAE),
            border = Color(0xFF303E4E),
            borderStrong = Color(0xFF44566B),
            secondary = Color(0xFF60A5FA),
            error = Color(0xFFF87171),
            cardRadius = 12.dp,
            buttonRadius = 10.dp,
            borderWidth = 1.dp,
            cardElevation = 0.dp
        ) else ThemeSurfaces(
            ground = Color(0xFFEEF2F6),
            surface = Color(0xFFFCFDFF),
            surfaceAlt = Color(0xFFE2E8F0),
            surfaceHover = Color(0xFFCBD5E1),
            onSurface = Color(0xFF1E293B),
            onSurfaceMuted = Color(0xFF516177),
            border = Color(0xFFC3CFDC),
            borderStrong = Color(0xFF94A3B8),
            secondary = Color(0xFF3B82F6),
            error = Color(0xFFDC2626),
            cardRadius = 12.dp,
            buttonRadius = 10.dp,
            borderWidth = 1.dp,
            cardElevation = 0.dp
        )

        AppThemeStyle.ZEST -> if (isDark) ThemeSurfaces(
            ground = Color(0xFF100E18),
            surface = Color(0xFF191526),
            surfaceAlt = Color(0xFF241E36),
            surfaceHover = Color(0xFF312849),
            onSurface = Color(0xFFF8F5FF),
            onSurfaceMuted = Color(0xFFB1A6CC),
            border = Color(0xFF392F54),
            borderStrong = Color(0xFF524379),
            secondary = Color(0xFFFACC15),
            error = Color(0xFFFB7185),
            cardRadius = 20.dp,
            buttonRadius = 14.dp,
            borderWidth = 1.dp,
            cardElevation = 2.dp
        ) else ThemeSurfaces(
            ground = Color(0xFFFFFBEB),
            surface = Color(0xFFFFFFFF),
            surfaceAlt = Color(0xFFFEF3C7),
            surfaceHover = Color(0xFFFDE68A),
            onSurface = Color(0xFF1F172A),
            onSurfaceMuted = Color(0xFF5C506E),
            border = Color(0xFFEADAA2),
            borderStrong = Color(0xFFD4BA64),
            secondary = Color(0xFFEA580C),
            error = Color(0xFFE11D48),
            cardRadius = 20.dp,
            buttonRadius = 14.dp,
            borderWidth = 1.dp,
            cardElevation = 1.dp
        )

        AppThemeStyle.ONYX -> if (isDark) ThemeSurfaces(
            ground = Color(0xFF000000),
            surface = Color(0xFF0D0D10),
            surfaceAlt = Color(0xFF18181D),
            surfaceHover = Color(0xFF23232A),
            onSurface = Color(0xFFF8FAFC),
            onSurfaceMuted = Color(0xFF8C8C9A),
            border = Color(0xFF27272F),
            borderStrong = Color(0xFF3F3F4A),
            secondary = Color(0xFFFBBF24),
            error = Color(0xFFF87171),
            cardRadius = 14.dp,
            buttonRadius = 12.dp,
            borderWidth = 1.dp,
            cardElevation = 0.dp
        ) else ThemeSurfaces(
            ground = Color(0xFFF4F4F5),
            surface = Color(0xFFFFFFFF),
            surfaceAlt = Color(0xFFE4E4E7),
            surfaceHover = Color(0xFFD4D4D8),
            onSurface = Color(0xFF09090B),
            onSurfaceMuted = Color(0xFF52525B),
            border = Color(0xFFD4D4D8),
            borderStrong = Color(0xFFA1A1AA),
            secondary = Color(0xFF18181B),
            error = Color(0xFFDC2626),
            cardRadius = 14.dp,
            buttonRadius = 12.dp,
            borderWidth = 1.dp,
            cardElevation = 0.dp
        )

        AppThemeStyle.MATERIAL_3 -> if (isDark) ThemeSurfaces(
            ground = Color(0xFF121318),
            surface = Color(0xFF1E2028),
            surfaceAlt = Color(0xFF282B36),
            surfaceHover = Color(0xFF333745),
            onSurface = Color(0xFFE6E6F0),
            onSurfaceMuted = Color(0xFFA0A3B8),
            border = Color(0xFF363A4A),
            borderStrong = Color(0xFF4D5268),
            secondary = Color(0xFFFBBF24),
            error = Color(0xFFFFB4AB),
            cardRadius = 24.dp,
            buttonRadius = 20.dp,
            borderWidth = 0.5.dp,
            cardElevation = 3.dp
        ) else ThemeSurfaces(
            ground = Color(0xFFF6F7FC),
            surface = Color(0xFFFFFFFF),
            surfaceAlt = Color(0xFFECEDF7),
            surfaceHover = Color(0xFFE0E2F0),
            onSurface = Color(0xFF1A1B24),
            onSurfaceMuted = Color(0xFF53566B),
            border = Color(0xFFD5D7E6),
            borderStrong = Color(0xFFB5B8CE),
            secondary = Color(0xFF9C6600),
            error = Color(0xFFBA1A1A),
            cardRadius = 24.dp,
            buttonRadius = 20.dp,
            borderWidth = 0.5.dp,
            cardElevation = 2.dp
        )
    }

    return AppPalette(
        isDark = isDark,
        style = style,
        accentOption = accent,
        ground = s.ground,
        surface = s.surface,
        surfaceAlt = s.surfaceAlt,
        surfaceHover = s.surfaceHover,
        onSurface = s.onSurface,
        onSurfaceMuted = s.onSurfaceMuted,
        border = s.border,
        borderStrong = s.borderStrong,
        primary = primary,
        onPrimary = onPrimary,
        primarySoft = primarySoft,
        secondary = s.secondary,
        error = s.error,
        success = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
        anatomy = Color(Subject.ANATOMY.hex),
        physiology = Color(Subject.PHYSIOLOGY.hex),
        histology = Color(Subject.HISTOLOGY.hex),
        pathology = Color(Subject.PATHOLOGY.hex),
        revision = Color(Subject.REVISION.hex),
        other = Color(Subject.OTHER.hex),
        cardRadius = s.cardRadius,
        buttonRadius = s.buttonRadius,
        borderWidth = s.borderWidth,
        cardElevation = s.cardElevation
    )
}

val DefaultDarkPalette = buildAppPalette(AppThemeStyle.DEFAULT, AccentColorOption.TEAL, true)

val NeutralMutedSlate = Color(0xFF64748B)
val TimelineBreakGray = Color(0xFF94A3B8)

fun progressColor(pct: Int): Color {
    if (pct <= 0) return NeutralMutedSlate
    val stops = listOf(
        25 to Triple(248, 113, 113),
        50 to Triple(251, 191, 36),
        75 to Triple(249, 115, 22),
        100 to Triple(16, 185, 129)
    )
    if (pct <= stops[0].first) {
        val (r, g, b) = stops[0].second
        return Color(r, g, b)
    }
    for (i in 1 until stops.size) {
        val (p0, c0) = stops[i - 1]
        val (p1, c1) = stops[i]
        if (pct <= p1) {
            val t = (pct - p0).toFloat() / (p1 - p0).toFloat()
            val r = (c0.first + (c1.first - c0.first) * t).roundToInt().coerceIn(0, 255)
            val g = (c0.second + (c1.second - c0.second) * t).roundToInt().coerceIn(0, 255)
            val b = (c0.third + (c1.third - c0.third) * t).roundToInt().coerceIn(0, 255)
            return Color(r, g, b)
        }
    }
    val (r, g, b) = stops.last().second
    return Color(r, g, b)
}
