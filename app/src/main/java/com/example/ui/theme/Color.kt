package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.StepKey
import com.example.data.StudyMode
import com.example.data.Subject
import kotlin.math.roundToInt

@Immutable
data class PlannerPalette(
    val bg: Color,
    val meshTop: Color,
    val meshBottom: Color,
    val surface: Color,
    val surfaceSoft: Color,
    val text: Color,
    val textSecondary: Color,
    val border: Color,
    val borderStrong: Color,
    val modeColor: Color,
    val modeGlow: Color,
    val modeBg: Color,
    val accent: Color,
    val watchStart: Color,
    val watchEnd: Color,
    val watchText: Color,
    val success: Color,
    val doneTitleText: Color,
    val doneHeaderBg: Color,
    val doneHeaderBorder: Color,
    val doneHeaderText: Color,
    val anatomy: Color,
    val physiology: Color,
    val histology: Color,
    val pathology: Color,
    val revision: Color,
    val cardRadius: Dp
) {
    fun subjectColor(subject: Subject?): Color = when (subject) {
        Subject.ANATOMY -> anatomy
        Subject.PHYSIOLOGY -> physiology
        Subject.HISTOLOGY -> histology
        Subject.PATHOLOGY -> pathology
        Subject.REVISION -> revision
        null -> modeColor
    }
}

val NormalPalette = PlannerPalette(
    bg = Color(0xFF040D10),
    meshTop = Color(0x3810B981),
    meshBottom = Color(0x1F14B8A6),
    surface = Color(0xE60B1A1E),
    surfaceSoft = Color(0x1710B981),
    text = Color(0xFFECFDF5),
    textSecondary = Color(0xFF86B3A5),
    border = Color(0x3334D399),
    borderStrong = Color(0x6B34D399),
    modeColor = Color(0xFF10B981),
    modeGlow = Color(0x4710B981),
    modeBg = Color(0x2910B981),
    accent = Color(0xFF2DD4BF),
    watchStart = Color(0xFF059669),
    watchEnd = Color(0xFF10B981),
    watchText = Color(0xFF022C22),
    success = Color(0xFF10B981),
    doneTitleText = Color(0xFF6EE7B7),
    doneHeaderBg = Color(0x1F10B981),
    doneHeaderBorder = Color(0x6610B981),
    doneHeaderText = Color(0xFFA7F3D0),
    anatomy = Color(0xFF38BDF8),
    physiology = Color(0xFFA78BFA),
    histology = Color(0xFFF472B6),
    pathology = Color(0xFFFB923C),
    revision = Color(0xFF34D399),
    cardRadius = 18.dp
)

val CompressedPalette = PlannerPalette(
    bg = Color(0xFF110B04),
    meshTop = Color(0x42F59E0B),
    meshBottom = Color(0x24EA580C),
    surface = Color(0xEB1F150A),
    surfaceSoft = Color(0x1CF59E0B),
    text = Color(0xFFFFFBEB),
    textSecondary = Color(0xFFCBB084),
    border = Color(0x38FBBF24),
    borderStrong = Color(0x73FBBF24),
    modeColor = Color(0xFFF59E0B),
    modeGlow = Color(0x52F59E0B),
    modeBg = Color(0x29F59E0B),
    accent = Color(0xFFFB923C),
    watchStart = Color(0xFFD97706),
    watchEnd = Color(0xFFF59E0B),
    watchText = Color(0xFF1C1100),
    success = Color(0xFF22C55E),
    doneTitleText = Color(0xFF6EE7B7),
    doneHeaderBg = Color(0x1F10B981),
    doneHeaderBorder = Color(0x6610B981),
    doneHeaderText = Color(0xFFA7F3D0),
    anatomy = Color(0xFF60A5FA),
    physiology = Color(0xFFC084FC),
    histology = Color(0xFFFB7185),
    pathology = Color(0xFFFDBA74),
    revision = Color(0xFF4ADE80),
    cardRadius = 14.dp
)

val UltraPalette = PlannerPalette(
    bg = Color(0xFF120508),
    meshTop = Color(0x4CEF4444),
    meshBottom = Color(0x2EBE185D),
    surface = Color(0xF0220B12),
    surfaceSoft = Color(0x1FEF4444),
    text = Color(0xFFFFF1F2),
    textSecondary = Color(0xFFD49BA4),
    border = Color(0x3DF87171),
    borderStrong = Color(0x80F87171),
    modeColor = Color(0xFFEF4444),
    modeGlow = Color(0x61EF4444),
    modeBg = Color(0x2EEF4444),
    accent = Color(0xFFFB7185),
    watchStart = Color(0xFFDC2626),
    watchEnd = Color(0xFFF43F5E),
    watchText = Color(0xFFFFFFFF),
    success = Color(0xFF10B981),
    doneTitleText = Color(0xFF6EE7B7),
    doneHeaderBg = Color(0x1F10B981),
    doneHeaderBorder = Color(0x6610B981),
    doneHeaderText = Color(0xFFA7F3D0),
    anatomy = Color(0xFF38BDF8),
    physiology = Color(0xFFE879F9),
    histology = Color(0xFFFDA4AF),
    pathology = Color(0xFFFBBF24),
    revision = Color(0xFF34D399),
    cardRadius = 12.dp
)

fun paletteForMode(mode: StudyMode): PlannerPalette = when (mode) {
    StudyMode.NORMAL -> NormalPalette
    StudyMode.COMPRESSED -> CompressedPalette
    StudyMode.ULTRA -> UltraPalette
}

val StepVideoColor = Color(0xFF22D3EE)
val StepSummaryColor = Color(0xFF818CF8)
val StepBookColor = Color(0xFFE879F9)
val StepMcqColor = Color(0xFFA3E635)

val NeutralMutedSlate = Color(0xFF64748B)
val TimelineStartGreen = Color(0xFF22C55E)
val TimelineEndRose = Color(0xFFF43F5E)
val TimelineBreakGray = Color(0xFF94A3B8)

fun stepColor(step: StepKey): Color = when (step) {
    StepKey.VIDEO -> StepVideoColor
    StepKey.SUMMARY -> StepSummaryColor
    StepKey.BOOK -> StepBookColor
    StepKey.MCQ -> StepMcqColor
}

/** Smoothly matches the HTML `progressColor(pct)` gradient stops. */
fun progressColor(pct: Int): Color {
    if (pct <= 0) return NeutralMutedSlate
    val stops = listOf(
        25 to Triple(240, 128, 128),
        50 to Triple(250, 204, 21),
        75 to Triple(251, 146, 60),
        100 to Triple(34, 197, 94)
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
