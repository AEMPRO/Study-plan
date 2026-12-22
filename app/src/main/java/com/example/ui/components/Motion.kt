package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

object StudioMotion {
    val EaseOut = CubicBezierEasing(0.18f, 0.90f, 0.25f, 1.0f)
    val EaseInOut = FastOutSlowInEasing

    fun <T> bouncySpring() = spring<T>(
        dampingRatio = 0.62f,
        stiffness = Spring.StiffnessMedium
    )

    fun <T> smoothSpring() = spring<T>(
        dampingRatio = 0.80f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessHigh
    )
}

/**
 * Plays a smooth 0f -> 1f progress animation every time this composable enters composition
 * or [replayKey] changes (great for charts, bars, curves, and progress rings).
 */
@Composable
fun rememberReplayProgress(
    replayKey: Any? = Unit,
    durationMs: Int = 850,
    delayMs: Int = 0
): Float {
    val anim = remember(replayKey) { Animatable(0f) }
    LaunchedEffect(replayKey) {
        anim.snapTo(0f)
        if (delayMs > 0) delay(delayMs.toLong())
        anim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = StudioMotion.EaseOut)
        )
    }
    return anim.value
}

/**
 * Subtle staggered fade + upward slide entrance executed purely on GPU graphicsLayer.
 */
fun Modifier.studioEntrance(
    index: Int = 0,
    replayKey: Any? = Unit,
    offsetYDp: Float = 16f,
    durationMs: Int = 340,
    stepDelayMs: Int = 40
): Modifier = composed {
    val progress = remember(replayKey, index) { Animatable(0f) }
    LaunchedEffect(replayKey, index) {
        val wait = (index.coerceIn(0, 8) * stepDelayMs).toLong()
        if (wait > 0L) delay(wait)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = StudioMotion.EaseOut)
        )
    }
    val p = progress.value
    this.graphicsLayer {
        alpha = p
        translationY = (1f - p) * offsetYDp * density
    }
}

/**
 * Linear progress bar that smoothly builds from 0 on first appearance and animates subsequent changes.
 */
@Composable
fun AnimatedLinearProgress(
    progress: Float,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    durationMs: Int = 750
) {
    val anim = remember { Animatable(0f) }
    val clamped = progress.coerceIn(0f, 1f)
    LaunchedEffect(clamped) {
        anim.animateTo(
            targetValue = clamped,
            animationSpec = tween(durationMillis = durationMs, easing = StudioMotion.EaseOut)
        )
    }
    LinearProgressIndicator(
        progress = { anim.value },
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp)),
        color = color,
        trackColor = trackColor,
        strokeCap = StrokeCap.Round
    )
}

/**
 * Cohesive expand/collapse container used across expandable cards, panels, and drawers.
 */
@Composable
fun StudioExpandSection(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable AnimatedVisibilityScope.() -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(240)) + expandVertically(
            animationSpec = StudioMotion.smoothSpring(),
            expandFrom = Alignment.Top
        ),
        exit = fadeOut(tween(180)) + shrinkVertically(
            animationSpec = tween(220, easing = StudioMotion.EaseInOut),
            shrinkTowards = Alignment.Top
        ),
        content = content
    )
}

/**
 * Soft pulsing status dot (used for running Pomodoro timer and live timeline "now" marker).
 */
@Composable
fun StudioPulseDot(
    color: Color,
    active: Boolean,
    dotSize: Dp = 9.dp,
    haloSize: Dp = 17.dp,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "pulseDot")
    val haloScale by infinite.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloScale"
    )
    val haloAlpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloAlpha"
    )
    Box(
        modifier = modifier.size(haloSize),
        contentAlignment = Alignment.Center
    ) {
        if (active) {
            Box(
                modifier = Modifier
                    .size(haloSize)
                    .graphicsLayer {
                        scaleX = haloScale
                        scaleY = haloScale
                        alpha = haloAlpha
                    }
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Box(
            modifier = Modifier
                .size(dotSize)
                .clip(CircleShape)
                .background(color)
        )
    }
}
