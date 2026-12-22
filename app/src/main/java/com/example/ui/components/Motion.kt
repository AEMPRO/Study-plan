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
        dampingRatio = 0.70f,
        stiffness = Spring.StiffnessHigh
    )

    fun <T> smoothSpring() = spring<T>(
        dampingRatio = 0.85f,
        stiffness = Spring.StiffnessMedium
    )

    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.88f,
        stiffness = Spring.StiffnessHigh
    )
}

/**
 * Plays a crisp, snappy 0f -> 1f progress animation every time this composable enters composition
 * or [replayKey] changes (great for charts, bars, curves, and progress rings).
 */
@Composable
fun rememberReplayProgress(
    replayKey: Any? = Unit,
    durationMs: Int = 220,
    delayMs: Int = 0
): Float {
    val cappedDuration = durationMs.coerceAtMost(320)
    val cappedDelay = delayMs.coerceAtMost(30)
    val anim = remember(replayKey) { Animatable(0f) }
    LaunchedEffect(replayKey) {
        anim.snapTo(0f)
        if (cappedDelay > 0) delay(cappedDelay.toLong())
        anim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = cappedDuration, easing = StudioMotion.EaseOut)
        )
    }
    return anim.value
}

/**
 * Ultra-fast zero-delay GPU fade + subtle slide entrance (zero lag on tab/screen switches).
 */
fun Modifier.studioEntrance(
    index: Int = 0,
    replayKey: Any? = Unit,
    offsetYDp: Float = 4f,
    durationMs: Int = 95,
    stepDelayMs: Int = 0
): Modifier = composed {
    val progress = remember(replayKey, index) { Animatable(0.35f) }
    LaunchedEffect(replayKey, index) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs.coerceAtMost(110), easing = StudioMotion.EaseOut)
        )
    }
    this.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * offsetYDp * density
    }
}

/**
 * Linear progress bar that snaps in smoothly and updates rapidly.
 */
@Composable
fun AnimatedLinearProgress(
    progress: Float,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    durationMs: Int = 180
) {
    val anim = remember { Animatable(progress.coerceIn(0f, 1f)) }
    val clamped = progress.coerceIn(0f, 1f)
    LaunchedEffect(clamped) {
        anim.animateTo(
            targetValue = clamped,
            animationSpec = tween(durationMillis = durationMs.coerceAtMost(240), easing = StudioMotion.EaseOut)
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
 * Fast, snappy expand/collapse container used across expandable cards, panels, and drawers.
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
        enter = fadeIn(tween(75)) + expandVertically(
            animationSpec = StudioMotion.snappySpring(),
            expandFrom = Alignment.Top
        ),
        exit = fadeOut(tween(60)) + shrinkVertically(
            animationSpec = tween(75, easing = StudioMotion.EaseInOut),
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
