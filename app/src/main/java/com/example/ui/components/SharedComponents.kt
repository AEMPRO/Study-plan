package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DateUtils
import com.example.data.DaySchedule
import com.example.data.DayStats
import com.example.data.Subject
import com.example.ui.theme.PlannerTheme

fun openUrlSafely(context: Context, url: String) {
    if (url.isBlank()) return
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        // No browser handler available
    }
}

@Composable
fun AmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val p = PlannerTheme.palette
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(p.bg)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(p.meshTop, Color.Transparent),
                        center = Offset(size.width * 0.5f, 0f),
                        radius = size.width * 0.95f
                    ),
                    center = Offset(size.width * 0.5f, 0f),
                    radius = size.width * 0.95f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(p.meshBottom, Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.9f),
                        radius = size.width * 0.7f
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.9f),
                    radius = size.width * 0.7f
                )
            }
    ) {
        content()
    }
}

@Composable
fun ProgressRing(
    pct: Int,
    size: Dp = 42.dp,
    strokeWidth: Dp = 4.dp,
    color: Color,
    modifier: Modifier = Modifier
) {
    val animPct by animateFloatAsState(
        targetValue = pct.coerceIn(0, 100) / 100f,
        animationSpec = tween(durationMillis = 360),
        label = "ringPct"
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = Color.White.copy(alpha = 0.12f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animPct > 0f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * animPct,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        val fontSp = (size.value * 0.25f).coerceAtLeast(9f).sp
        Text(
            text = "$pct%",
            color = color,
            fontSize = fontSp,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )
    }
}

@Composable
fun ProgressBarTrack(
    pct: Int,
    color: Color,
    height: Dp = 7.dp,
    modifier: Modifier = Modifier
) {
    val fraction by animateFloatAsState(
        targetValue = pct.coerceIn(0, 100) / 100f,
        animationSpec = tween(durationMillis = 350),
        label = "barPct"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.09f))
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(height)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
fun SubjectTag(
    subject: Subject?,
    labelOverride: String? = null,
    modifier: Modifier = Modifier
) {
    val p = PlannerTheme.palette
    val color = p.subjectColor(subject)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .clip(CircleShape)
                .background(color.copy(alpha = 0.18f))
                .padding(horizontal = 10.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = labelOverride ?: subject?.label ?: "",
                color = color,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun MetaPill(
    text: String,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val p = PlannerTheme.palette
    val bg = if (highlighted) p.modeBg else Color.White.copy(alpha = 0.05f)
    val fg = if (highlighted) p.modeColor else p.textSecondary
    val borderCol = if (highlighted) p.modeColor.copy(alpha = 0.35f) else p.border
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, borderCol, CircleShape)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
fun CollapseChevronButton(
    isOpen: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val p = PlannerTheme.palette
    val rotation by animateFloatAsState(
        targetValue = if (isOpen) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 400f),
        label = "chevronRot"
    )
    val cd = stringResource(R.string.cd_expand_collapse)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = cd }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(p.surfaceSoft)
                .border(1.dp, p.borderStrong, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = p.modeColor,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(rotation)
            )
        }
    }
}

@Composable
fun DayNavBar(
    day: DaySchedule,
    dayStats: DayStats,
    dayIndex: Int,
    totalDays: Int,
    onStepDay: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = PlannerTheme.palette
    val isToday = day.date == DateUtils.todayStr()
    val prevEnabled = dayIndex > 0
    val nextEnabled = dayIndex < totalDays - 1

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(p.cardRadius),
        color = p.surface,
        border = BorderStroke(1.dp, p.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            NavStepButton(
                label = "السابق",
                isPrev = true,
                enabled = prevEnabled,
                onClick = { onStepDay(-1) },
                testTag = "prev_day_button"
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = DateUtils.formatDayAr(day.date),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = p.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    if (isToday) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(p.modeBg)
                                .padding(horizontal = 7.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "اليوم",
                                color = p.modeColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                Text(
                    text = if (day.isExamDay) "يوم الامتحان" else "إجمالي المذاكرة: ${DateUtils.fmtDuration(dayStats.mins)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textSecondary,
                    maxLines = 1
                )
            }

            NavStepButton(
                label = "التالي",
                isPrev = false,
                enabled = nextEnabled,
                onClick = { onStepDay(1) },
                testTag = "next_day_button"
            )
        }
    }
}

@Composable
private fun NavStepButton(
    label: String,
    isPrev: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val p = PlannerTheme.palette
    val alpha = if (enabled) 1f else 0.35f
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, p.border, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (isPrev) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_prev_day),
                    tint = p.text.copy(alpha = alpha),
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                color = p.text.copy(alpha = alpha),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            if (!isPrev) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = stringResource(R.string.cd_next_day),
                    tint = p.text.copy(alpha = alpha),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
fun <T> SegmentedOptionBar(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = PlannerTheme.palette
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.28f))
            .border(1.dp, p.border, RoundedCornerShape(12.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEach { (value, label) ->
            val isActive = value == selected
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (isActive) p.modeBg else Color.Transparent)
                    .then(
                        if (isActive) Modifier.border(1.dp, p.borderStrong, RoundedCornerShape(9.dp))
                        else Modifier
                    )
                    .clickable { onSelect(value) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (isActive) p.modeColor else p.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }
    }
}
