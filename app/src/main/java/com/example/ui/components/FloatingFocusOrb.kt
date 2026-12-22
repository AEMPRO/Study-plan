package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.PlannerTheme
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun FloatingFocusOrb(
    visible: Boolean,
    secondsLeft: Int,
    totalSeconds: Int,
    isRunning: Boolean,
    onToggleRun: () -> Unit,
    onOpenFocus: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = PlannerTheme.palette
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current

    val orbSizeDp = 72.dp
    val orbSizePx = with(density) { orbSizeDp.toPx() }
    val marginPx = with(density) { 14.dp.toPx() }
    val topSafePx = with(density) { 80.dp.toPx() }
    val bottomSafePx = with(density) { 88.dp.toPx() }
    val trashBottomPaddingDp = 104.dp
    val trashBaseSizeDp = 56.dp
    val trashActiveSizeDp = 68.dp
    val trashCenterOffsetFromBottomPx = with(density) { (trashBottomPaddingDp + trashBaseSizeDp / 2).toPx() }
    val dismissRadiusPx = with(density) { 82.dp.toPx() }

    val pulse = rememberInfiniteTransition(label = "orbPulse")
    val pulseAlpha by pulse.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulseAlpha"
    )

    // Keep drag coordinates in physical LTR space so right drag always moves right even in RTL app UI.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(220)) + scaleIn(
                initialScale = 0.65f,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow)
            ),
            exit = fadeOut(tween(180)) + scaleOut(
                targetScale = 0.65f,
                animationSpec = tween(180)
            ),
            modifier = modifier.fillMaxSize()
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val maxW = with(density) { maxWidth.toPx() }
                val maxH = with(density) { maxHeight.toPx() }

                val latestMaxW by rememberUpdatedState(maxW)
                val latestMaxH by rememberUpdatedState(maxH)
                val latestOnToggleRun by rememberUpdatedState(onToggleRun)
                val latestOnDismiss by rememberUpdatedState(onDismiss)

                val defaultX = (maxW - orbSizePx - marginPx).coerceAtLeast(marginPx)
                val defaultY = (maxH - orbSizePx - bottomSafePx - with(density) { 78.dp.toPx() })
                    .coerceIn(topSafePx, (maxH - orbSizePx - bottomSafePx).coerceAtLeast(topSafePx))

                var rawX by remember { mutableFloatStateOf(-1f) }
                var rawY by remember { mutableFloatStateOf(-1f) }
                var isDragging by remember { mutableStateOf(false) }
                var inTrashZone by remember { mutableStateOf(false) }

                val resolvedX = if (rawX < 0f) defaultX else rawX
                val resolvedY = if (rawY < 0f) defaultY else rawY

                val trashCenterX = maxW / 2f
                val trashCenterY = maxH - trashCenterOffsetFromBottomPx

                // Subtle magnetic pull when hovering inside the X dismiss target
                val drawTargetX = if (isDragging && inTrashZone) {
                    resolvedX + (trashCenterX - orbSizePx / 2f - resolvedX) * 0.42f
                } else {
                    resolvedX
                }
                val drawTargetY = if (isDragging && inTrashZone) {
                    resolvedY + (trashCenterY - orbSizePx / 2f - resolvedY) * 0.42f
                } else {
                    resolvedY
                }

                // Follow finger 1:1 while dragging; spring smoothly when snapping to an edge
                val animatedX by animateFloatAsState(
                    targetValue = drawTargetX,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                    label = "orbSnapX"
                )
                val animatedY by animateFloatAsState(
                    targetValue = drawTargetY,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                    label = "orbSnapY"
                )
                val displayX = if (isDragging && !inTrashZone) resolvedX else animatedX
                val displayY = if (isDragging && !inTrashZone) resolvedY else animatedY

                LaunchedEffect(inTrashZone) {
                    if (inTrashZone) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }

                val trashSize by animateDpAsState(
                    targetValue = if (inTrashZone) trashActiveSizeDp else trashBaseSizeDp,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                    label = "trashSize"
                )
                val trashColor by animateColorAsState(
                    targetValue = if (inTrashZone) p.error else p.error.copy(alpha = 0.88f),
                    animationSpec = tween(160),
                    label = "trashColor"
                )

                // Trash drop target shown while dragging
                AnimatedVisibility(
                    visible = isDragging,
                    enter = fadeIn(tween(180)) + scaleIn(
                        initialScale = 0.6f,
                        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium)
                    ),
                    exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.6f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = trashBottomPaddingDp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = trashColor,
                        shadowElevation = if (inTrashZone) 14.dp else 6.dp,
                        modifier = Modifier
                            .size(trashSize)
                            .testTag("floating_orb_trash_target")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "إسقاط لإغلاق وإعادة ضبط البومودورو",
                                tint = Color.White,
                                modifier = Modifier.size(if (inTrashZone) 32.dp else 26.dp)
                            )
                        }
                    }
                }

                val mins = secondsLeft / 60
                val secs = secondsLeft % 60
                val clockText = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
                val progress = if (totalSeconds > 0) (1f - secondsLeft.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f) else 0f

                val orbScale by animateFloatAsState(
                    targetValue = when {
                        inTrashZone -> 0.86f
                        isDragging -> 1.07f
                        else -> 1f
                    },
                    animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
                    label = "orbScale"
                )
                val borderColor by animateColorAsState(
                    targetValue = when {
                        inTrashZone -> p.error
                        isRunning -> p.primary.copy(alpha = 0.9f)
                        else -> p.secondary.copy(alpha = 0.8f)
                    },
                    animationSpec = tween(180),
                    label = "orbBorder"
                )
                val accentColor = if (inTrashZone) p.error else if (isRunning) p.primary else p.secondary

                Box(
                    modifier = Modifier
                        .offset { IntOffset(displayX.roundToInt(), displayY.roundToInt()) }
                        .graphicsLayer {
                            scaleX = orbScale
                            scaleY = orbScale
                        }
                        .size(orbSizeDp)
                        .shadow(elevation = if (isDragging) 14.dp else 10.dp, shape = CircleShape)
                        .clip(CircleShape)
                        .background(if (p.isDark) Color(0xF00F172A) else Color(0xF8FFFFFF))
                        .border(2.dp, borderColor, CircleShape)
                        .semantics {
                            role = Role.Button
                            contentDescription = if (isRunning) {
                                "مؤقت البومودورو قيد التشغيل، اضغط للإيقاف المؤقت أو اسحب إلى X للإعادة"
                            } else {
                                "مؤقت البومودورو متوقف مؤقتاً، اضغط للاستئناف أو اسحب إلى X للإعادة"
                            }
                        }
                        .pointerInput(Unit) {
                            val touchSlop = viewConfiguration.touchSlop
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val pointerId = down.id
                                var startedDrag = false
                                var totalDx = 0f
                                var totalDy = 0f

                                if (rawX < 0f) rawX = defaultX
                                if (rawY < 0f) rawY = defaultY

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == pointerId }
                                        ?: event.changes.firstOrNull()
                                        ?: break

                                    if (!change.pressed) {
                                        change.consume()
                                        if (startedDrag) {
                                            val w = latestMaxW
                                            val h = latestMaxH
                                            val tcX = w / 2f
                                            val tcY = h - trashCenterOffsetFromBottomPx
                                            val dist = hypot(
                                                (rawX + orbSizePx / 2f) - tcX,
                                                (rawY + orbSizePx / 2f) - tcY
                                            )
                                            val droppedOnTrash = dist <= dismissRadiusPx
                                            isDragging = false
                                            inTrashZone = false
                                            if (droppedOnTrash) {
                                                // Reset coordinates for next session and trigger reset/dismiss
                                                rawX = -1f
                                                rawY = -1f
                                                latestOnDismiss()
                                            } else {
                                                // Snap cleanly to nearest physical edge
                                                rawX = if (rawX + orbSizePx / 2f < w / 2f) {
                                                    marginPx
                                                } else {
                                                    (w - orbSizePx - marginPx).coerceAtLeast(marginPx)
                                                }
                                                rawY = rawY.coerceIn(
                                                    topSafePx,
                                                    (h - orbSizePx - bottomSafePx).coerceAtLeast(topSafePx)
                                                )
                                            }
                                        } else {
                                            // Clean tap: toggle pause/resume while keeping the orb visible
                                            latestOnToggleRun()
                                        }
                                        break
                                    }

                                    val delta = change.positionChange()
                                    totalDx += delta.x
                                    totalDy += delta.y

                                    if (!startedDrag && hypot(totalDx, totalDy) > touchSlop) {
                                        startedDrag = true
                                        isDragging = true
                                    }

                                    if (startedDrag) {
                                        change.consume()
                                        val w = latestMaxW
                                        val h = latestMaxH
                                        val nextX = (rawX + delta.x).coerceIn(0f, (w - orbSizePx).coerceAtLeast(0f))
                                        val nextY = (rawY + delta.y).coerceIn(
                                            topSafePx * 0.7f,
                                            (h - orbSizePx - with(density) { 40.dp.toPx() }).coerceAtLeast(topSafePx)
                                        )
                                        rawX = nextX
                                        rawY = nextY

                                        val tcX = w / 2f
                                        val tcY = h - trashCenterOffsetFromBottomPx
                                        val dist = hypot(
                                            (nextX + orbSizePx / 2f) - tcX,
                                            (nextY + orbSizePx / 2f) - tcY
                                        )
                                        inTrashZone = dist <= dismissRadiusPx
                                    }
                                }
                            }
                        }
                        .testTag("floating_focus_orb"),
                    contentAlignment = Alignment.Center
                ) {
                    // Progress ring
                    Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                        drawArc(
                            color = p.surfaceAlt,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = progress * 360f,
                            useCenter = false,
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .alpha(if (isRunning && !inTrashZone) pulseAlpha else 0.85f)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                        Text(
                            text = clockText,
                            style = MonoBadgeStyle.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = p.onSurface
                            ),
                            maxLines = 1
                        )
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedContent(
                                targetState = isRunning,
                                transitionSpec = {
                                    (fadeIn(tween(150)) + scaleIn(initialScale = 0.6f)) togetherWith
                                        (fadeOut(tween(100)) + scaleOut(targetScale = 0.6f))
                                },
                                label = "orbIcon"
                            ) { running ->
                                Icon(
                                    imageVector = if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
