package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SoundEffects
import com.example.ui.theme.PlannerTheme
import com.example.ui.theme.ReadexProFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Ultra-smooth 60fps animated splash screen (Screen 2):
 * - Caches Path, PathMeasure, Brushes, and Strokes in drawWithCache (zero per-frame allocations)
 * - Fast, snappy logo formation (~1.15s total) with synced procedural sound effects
 * - Fully reactive to the active PlannerTheme (isDark, themeStyle.ground, accent primary/secondary)
 */
@Composable
fun SplashScreen(
    accentColor: Color = PlannerTheme.palette.primary,
    soundMuted: Boolean = false,
    onFinished: () -> Unit
) {
    val p = PlannerTheme.palette
    val primaryTint = p.primary
    val waveDrawProgress = remember { Animatable(0f) }
    val dotScale = remember { Animatable(0f) }
    val logoShiftY = remember { Animatable(12f) }
    val auraAlpha = remember { Animatable(0f) }

    val beamScaleX = remember { Animatable(0f) }
    val amebroDrawProgress = remember { Animatable(0f) }
    val companyAlpha = remember { Animatable(0f) }
    val companyShiftY = remember { Animatable(12f) }
    val density = LocalDensity.current

    val secondaryTint = remember(primaryTint, accentColor, p.isDark) {
        if (p.isDark) {
            Color(
                red = (primaryTint.red * 0.65f + 0.35f).coerceIn(0f, 1f),
                green = (primaryTint.green * 0.82f + 0.18f).coerceIn(0f, 1f),
                blue = (primaryTint.blue * 0.88f + 0.12f).coerceIn(0f, 1f),
                alpha = 1f
            )
        } else {
            Color(
                red = (primaryTint.red * 0.78f + accentColor.red * 0.22f).coerceIn(0f, 1f),
                green = (primaryTint.green * 0.78f + accentColor.green * 0.22f).coerceIn(0f, 1f),
                blue = (primaryTint.blue * 0.78f + accentColor.blue * 0.22f).coerceIn(0f, 1f),
                alpha = 1f
            )
        }
    }

    LaunchedEffect(Unit) {
        val gracefulEase = CubicBezierEasing(0.19f, 0.88f, 0.28f, 1f)

        // Stage 1: Balanced graceful wave trace + active sound pack startup chime
        SoundEffects.playSplashStartup(soundMuted)
        launch {
            auraAlpha.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
        }
        launch {
            waveDrawProgress.animateTo(1f, tween(640, easing = gracefulEase))
        }
        launch {
            delay(440)
            SoundEffects.playSplashDotSoft(soundMuted)
            dotScale.animateTo(
                1f,
                spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }

        // Stage 2: Smooth lift + divider beam + amebro emblem & wordmark
        delay(580)
        launch {
            logoShiftY.animateTo(-8f, tween(380, easing = gracefulEase))
        }
        launch {
            beamScaleX.animateTo(1f, tween(360, easing = gracefulEase))
        }
        launch {
            amebroDrawProgress.animateTo(1f, tween(440, easing = gracefulEase))
        }
        launch {
            companyAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        }
        launch {
            companyShiftY.animateTo(0f, tween(380, easing = gracefulEase))
        }

        delay(820)
        onFinished()
    }

    val logoDesc = stringResource(R.string.cd_brand_logo)
    val haloColor = remember(primaryTint, p.isDark) {
        primaryTint.copy(alpha = if (p.isDark) 0.22f else 0.14f)
    }
    val sparkHaloColor = remember(secondaryTint) { secondaryTint.copy(alpha = 0.45f) }
    val sparkCoreColor = remember(p.isDark, p.ground) {
        if (p.isDark) Color.White.copy(alpha = 0.92f) else p.ground.copy(alpha = 0.95f)
    }
    val beamBrush = remember(primaryTint) {
        Brush.horizontalGradient(listOf(Color.Transparent, primaryTint, Color.Transparent))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.ground)
            .testTag("splash_screen")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            ),
        contentAlignment = Alignment.Center
    ) {
        // Cached ambient radial glow drawn directly on GPU canvas
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = auraAlpha.value }
                .drawWithCache {
                    val auraBrush = Brush.radialGradient(
                        colors = listOf(
                            primaryTint.copy(alpha = if (p.isDark) 0.22f else 0.14f),
                            p.secondary.copy(alpha = if (p.isDark) 0.05f else 0.04f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.46f),
                        radius = size.minDimension * 0.62f
                    )
                    onDrawBehind {
                        drawRect(brush = auraBrush)
                    }
                }
        )

        Column(
            modifier = Modifier
                .graphicsLayer {
                    translationY = with(density) { logoShiftY.value.dp.toPx() }
                }
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(134.dp)
                    .semantics { contentDescription = logoDesc }
                    .drawWithCache {
                        val w = size.width
                        val h = size.height

                        val wavePath = Path().apply {
                            moveTo(w * 0.14f, h * 0.62f)
                            cubicTo(w * 0.21f, h * 0.24f, w * 0.34f, h * 0.22f, w * 0.36f, h * 0.56f)
                            cubicTo(w * 0.38f, h * 0.76f, w * 0.45f, h * 0.74f, w * 0.52f, h * 0.44f)
                            cubicTo(w * 0.58f, h * 0.20f, w * 0.67f, h * 0.22f, w * 0.69f, h * 0.56f)
                            cubicTo(w * 0.71f, h * 0.76f, w * 0.81f, h * 0.70f, w * 0.88f, h * 0.36f)
                        }
                        val wavePm = PathMeasure().apply { setPath(wavePath, forceClosed = false) }
                        val totalLen = wavePm.length
                        val waveSeg = Path()
                        val mainBrush = Brush.linearGradient(
                            colors = listOf(primaryTint, secondaryTint, primaryTint),
                            start = Offset(0f, h * 0.8f),
                            end = Offset(w, h * 0.15f)
                        )
                        val haloStroke = Stroke(width = w * 0.20f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        val mainStroke = Stroke(width = w * 0.132f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        val dotCenter = Offset(w * 0.855f, h * 0.22f)
                        val dotBaseRadius = w * 0.048f

                        onDrawBehind {
                            val prog = waveDrawProgress.value.coerceIn(0f, 1f)
                            val stopLen = totalLen * prog

                            if (stopLen > 1f) {
                                waveSeg.reset()
                                wavePm.getSegment(0f, stopLen, waveSeg, startWithMoveTo = true)

                                drawPath(path = waveSeg, color = haloColor, style = haloStroke)
                                drawPath(path = waveSeg, brush = mainBrush, style = mainStroke)

                                if (prog in 0.04f..0.96f) {
                                    val tip = wavePm.getPosition(stopLen)
                                    if (tip != Offset.Unspecified) {
                                        drawCircle(color = sparkHaloColor, radius = w * 0.09f, center = tip)
                                        drawCircle(color = sparkCoreColor, radius = dotBaseRadius, center = tip)
                                    }
                                }
                            }

                            val ds = dotScale.value
                            if (ds > 0.01f) {
                                drawCircle(
                                    color = secondaryTint,
                                    radius = dotBaseRadius * ds,
                                    center = dotCenter
                                )
                            }
                        }
                    }
            )

            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .width(64.dp)
                    .height(1.5.dp)
                    .graphicsLayer {
                        val s = beamScaleX.value.coerceIn(0f, 1f)
                        scaleX = s
                        alpha = s * 0.78f
                    }
                    .background(beamBrush)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.graphicsLayer {
                    alpha = companyAlpha.value
                    translationY = with(density) { companyShiftY.value.dp.toPx() }
                }
            ) {
                Text(
                    text = stringResource(R.string.company_from),
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.sp,
                    letterSpacing = 1.6.sp,
                    color = p.onSurfaceMuted
                )

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 34.dp, height = 21.dp)
                                .drawWithCache {
                                    val w = size.width
                                    val h = size.height
                                    val loopPath = Path().apply {
                                        moveTo(w * 0.50f, h * 0.50f)
                                        cubicTo(w * 0.36f, h * 0.12f, w * 0.10f, h * 0.18f, w * 0.10f, h * 0.52f)
                                        cubicTo(w * 0.10f, h * 0.84f, w * 0.36f, h * 0.88f, w * 0.50f, h * 0.50f)
                                        cubicTo(w * 0.64f, h * 0.12f, w * 0.90f, h * 0.18f, w * 0.90f, h * 0.52f)
                                        cubicTo(w * 0.90f, h * 0.84f, w * 0.64f, h * 0.88f, w * 0.50f, h * 0.50f)
                                    }
                                    val loopPm = PathMeasure().apply { setPath(loopPath, forceClosed = false) }
                                    val loopLen = loopPm.length
                                    val loopSeg = Path()
                                    val loopBrush = Brush.linearGradient(
                                        colors = listOf(primaryTint, secondaryTint, primaryTint),
                                        start = Offset(0f, 0f),
                                        end = Offset(w, h)
                                    )
                                    val loopStroke = Stroke(
                                        width = h * 0.20f,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                    onDrawBehind {
                                        val stopLen = loopLen * amebroDrawProgress.value.coerceIn(0f, 1f)
                                        if (stopLen > 1f) {
                                            loopSeg.reset()
                                            loopPm.getSegment(0f, stopLen, loopSeg, startWithMoveTo = true)
                                            drawPath(path = loopSeg, brush = loopBrush, style = loopStroke)
                                        }
                                    }
                                }
                        )

                        Text(
                            text = "amebro",
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 25.sp,
                            letterSpacing = (-0.4).sp,
                            color = primaryTint
                        )
                    }
                }
            }
        }
    }
}
