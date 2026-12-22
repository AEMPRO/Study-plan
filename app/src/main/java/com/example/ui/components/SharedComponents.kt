package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Subject
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.PlannerTheme

@Composable
fun StudioCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color? = null,
    borderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val p = PlannerTheme.palette
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(p.cardRadius),
        color = backgroundColor ?: p.surface,
        border = BorderStroke(p.borderWidth, borderColor ?: p.border),
        tonalElevation = p.cardElevation
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun SubjectChip(
    subject: Subject,
    modifier: Modifier = Modifier
) {
    val p = PlannerTheme.palette
    val c = p.subjectColor(subject)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier
                .clip(RoundedCornerShape(999.dp))
                .background(c.copy(alpha = if (p.isDark) 0.18f else 0.12f))
                .border(1.dp, c.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(c)
            )
            Text(
                text = subject.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = c,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
fun InfoIconButton(
    onClick: () -> Unit,
    contentDescription: String = "معلومات",
    modifier: Modifier = Modifier
) {
    val p = PlannerTheme.palette
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(30.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = contentDescription,
            tint = p.onSurfaceMuted,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    color: Color,
    trackColor: Color? = null,
    size: Dp = 64.dp,
    strokeWidth: Dp = 6.dp,
    centerText: String? = null,
    centerSubText: String? = null,
    modifier: Modifier = Modifier
) {
    val p = PlannerTheme.palette
    val resolvedTrack = trackColor ?: p.surfaceAlt
    val clamped = progress.coerceIn(0f, 1f)
    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(clamped) {
        animProgress.animateTo(
            targetValue = clamped,
            animationSpec = tween(durationMillis = 380, easing = StudioMotion.EaseOut)
        )
    }
    val animColor by animateColorAsState(
        targetValue = color,
        animationSpec = tween(140),
        label = "ringColor"
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = resolvedTrack,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animProgress.value > 0.002f) {
                drawArc(
                    color = animColor,
                    startAngle = -90f,
                    sweepAngle = animProgress.value * 360f,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        if (centerText != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = centerText,
                    style = MonoBadgeStyle.copy(
                        fontSize = if (size >= 84.dp) 18.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.onSurface
                    ),
                    maxLines = 1
                )
                if (centerSubText != null) {
                    Text(
                        text = centerSubText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = p.onSurfaceMuted,
                            fontSize = 9.sp
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Matches the Focus Studio HTML compact KPI card with optional leading tinted rounded-square icon.
 */
@Composable
fun KpiMiniCard(
    label: String,
    value: String,
    subtitle: String,
    accent: Color,
    icon: ImageVector? = null,
    onInfoClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val p = PlannerTheme.palette
    val cardModifier = if (onClick != null) {
        modifier
            .clip(RoundedCornerShape(p.cardRadius))
            .clickable(onClick = onClick)
    } else {
        modifier
    }
    val animAccent by animateColorAsState(targetValue = accent, animationSpec = tween(280), label = "kpiAccent")
    Surface(
        modifier = cardModifier.heightIn(min = 84.dp),
        shape = RoundedCornerShape(p.cardRadius),
        color = p.surface,
        border = BorderStroke(p.borderWidth, p.border),
        tonalElevation = p.cardElevation
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 84.dp)
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(animAccent.copy(alpha = if (p.isDark) 0.18f else 0.13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = animAccent,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (onInfoClick != null) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(22.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onInfoClick),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "شرح $label",
                                tint = p.onSurfaceMuted,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
                AnimatedContent(
                    targetState = value,
                    transitionSpec = {
                        (fadeIn(tween(120)) + slideInVertically { it / 4 }) togetherWith
                            (fadeOut(tween(80)) + slideOutVertically { -it / 4 })
                    },
                    label = "kpiVal"
                ) { v ->
                    Text(
                        text = v,
                        style = MonoBadgeStyle.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = animAccent
                        ),
                        maxLines = 1
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = p.onSurfaceMuted,
                        fontSize = 9.5.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun StudioPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    badgeCount: Int? = null,
    playSound: Boolean = true
) {
    val p = PlannerTheme.palette
    val activeColor = accentColor ?: p.primary
    val bgColor by animateColorAsState(
        targetValue = if (selected) activeColor.copy(alpha = if (p.isDark) 0.20f else 0.13f) else p.surfaceAlt,
        animationSpec = tween(110),
        label = "pillBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) activeColor else p.border,
        animationSpec = tween(110),
        label = "pillBorder"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) activeColor else p.onSurfaceMuted,
        animationSpec = tween(110),
        label = "pillText"
    )
    val pillScale by animateFloatAsState(
        targetValue = if (selected) 1.03f else 1f,
        animationSpec = StudioMotion.bouncySpring(),
        label = "pillScale"
    )
    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = pillScale
                scaleY = pillScale
            }
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .clickable {
                if (playSound && !selected) {
                    com.example.audio.SoundEffects.playTap()
                }
                onClick()
            },
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(
            width = if (selected) 1.3.dp else 1.dp,
            color = borderColor
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = textColor,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                maxLines = 1
            )
            if (badgeCount != null && badgeCount > 0) {
                Spacer(modifier = Modifier.width(5.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) activeColor else p.error)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeCount.toString(),
                        style = MonoBadgeStyle.copy(
                            fontSize = 9.sp,
                            color = if (selected) p.onPrimary else Color.White
                        )
                    )
                }
            }
        }
    }
}

/**
 * Exact Focus Studio HTML inline-flex pill toggle:
 * compact rounded-full capsule (p-0.5), hairline border, solid primary fill on active option.
 */
@Composable
fun <T> WebSegmentedToggle(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
    compact: Boolean = false,
    tagPrefix: String = "seg",
    playSound: Boolean = true
) {
    val p = PlannerTheme.palette
    Row(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .clip(RoundedCornerShape(999.dp))
            .background(p.surface)
            .border(1.dp, p.border, RoundedCornerShape(999.dp))
            .padding(if (compact) 2.dp else 3.dp),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 1.dp else 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { option ->
            val isSel = option == selected
            val segBg by animateColorAsState(
                targetValue = if (isSel) p.primary else Color.Transparent,
                animationSpec = tween(110, easing = StudioMotion.EaseOut),
                label = "segBg"
            )
            val segFg by animateColorAsState(
                targetValue = if (isSel) p.onPrimary else p.onSurfaceMuted,
                animationSpec = tween(110, easing = StudioMotion.EaseOut),
                label = "segFg"
            )
            val segScale by animateFloatAsState(
                targetValue = if (isSel) 1f else 0.96f,
                animationSpec = StudioMotion.snappySpring(),
                label = "segScale"
            )
            Box(
                modifier = Modifier
                    .then(if (fillWidth) Modifier.weight(1f) else Modifier)
                    .graphicsLayer {
                        scaleX = segScale
                        scaleY = segScale
                    }
                    .clip(RoundedCornerShape(999.dp))
                    .background(segBg)
                    .clickable {
                        if (playSound && !isSel) {
                            com.example.audio.SoundEffects.playTap()
                        }
                        onSelect(option)
                    }
                    .padding(
                        horizontal = if (compact) 10.dp else 13.dp,
                        vertical = if (compact) 5.dp else 6.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelOf(option),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = segFg,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        fontSize = if (compact) 10.5.sp else 11.5.sp
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

