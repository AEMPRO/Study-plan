package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ReadexProFontFamily

/**
 * Custom geometric Focus Studio app mark inspired by a fluid medical pulse wave
 * transitioning into a stylized study arc.
 */
@Composable
fun AppBrandLogo(
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    contentDescriptionText: String = "شعار منظم المذاكرة"
) {
    val secondaryTint = Color(
        red = (accentColor.red * 0.72f + 0.28f).coerceIn(0f, 1f),
        green = (accentColor.green * 0.85f + 0.15f).coerceIn(0f, 1f),
        blue = (accentColor.blue * 0.90f + 0.10f).coerceIn(0f, 1f),
        alpha = 1f
    )

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = contentDescriptionText }
    ) {
        val w = this.size.width
        val h = this.size.height

        // Subtle fluid double-wave focus ribbon (Muse-inspired sculptural stroke energy)
        val path = Path().apply {
            moveTo(w * 0.14f, h * 0.62f)
            cubicTo(
                w * 0.21f, h * 0.24f,
                w * 0.34f, h * 0.22f,
                w * 0.36f, h * 0.56f
            )
            cubicTo(
                w * 0.38f, h * 0.76f,
                w * 0.45f, h * 0.74f,
                w * 0.52f, h * 0.44f
            )
            cubicTo(
                w * 0.58f, h * 0.20f,
                w * 0.67f, h * 0.22f,
                w * 0.69f, h * 0.56f
            )
            cubicTo(
                w * 0.71f, h * 0.76f,
                w * 0.81f, h * 0.70f,
                w * 0.88f, h * 0.36f
            )
        }

        // Soft outer depth pass
        drawPath(
            path = path,
            color = accentColor.copy(alpha = 0.22f),
            style = Stroke(
                width = w * 0.19f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Primary crisp gradient stroke
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(accentColor, secondaryTint, accentColor),
                start = Offset(0f, h * 0.8f),
                end = Offset(w, h * 0.15f)
            ),
            style = Stroke(
                width = w * 0.135f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Minimal inner focus pulse dot above final arc
        drawCircle(
            color = secondaryTint,
            radius = w * 0.048f,
            center = Offset(w * 0.855f, h * 0.22f)
        )
    }
}

/**
 * Custom geometric company emblem for "amebro" — stylized continuous infinity-alpha loop
 * paired with bold lowercase wordmark.
 */
@Composable
fun AmebroMarkIcon(
    accentColor: Color,
    modifier: Modifier = Modifier,
    width: Dp = 28.dp,
    height: Dp = 18.dp
) {
    Canvas(
        modifier = modifier.size(width = width, height = height)
    ) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = h * 0.20f

        val loop = Path().apply {
            // Left rounded lobe curving upward into right loop (abstract 'a' + infinity ribbon)
            moveTo(w * 0.50f, h * 0.50f)
            cubicTo(
                w * 0.36f, h * 0.12f,
                w * 0.10f, h * 0.18f,
                w * 0.10f, h * 0.52f
            )
            cubicTo(
                w * 0.10f, h * 0.84f,
                w * 0.36f, h * 0.88f,
                w * 0.50f, h * 0.50f
            )
            cubicTo(
                w * 0.64f, h * 0.12f,
                w * 0.90f, h * 0.18f,
                w * 0.90f, h * 0.52f
            )
            cubicTo(
                w * 0.90f, h * 0.84f,
                w * 0.64f, h * 0.88f,
                w * 0.50f, h * 0.50f
            )
        }

        drawPath(
            path = loop,
            brush = Brush.linearGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.85f),
                    accentColor,
                    Color(
                        red = (accentColor.red * 0.78f + 0.22f).coerceIn(0f, 1f),
                        green = (accentColor.green * 0.86f + 0.14f).coerceIn(0f, 1f),
                        blue = (accentColor.blue * 0.92f + 0.08f).coerceIn(0f, 1f),
                        alpha = 1f
                    )
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            style = Stroke(
                width = strokeW,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
fun AmebroCompanyLogo(
    accentColor: Color,
    modifier: Modifier = Modifier,
    textColor: Color = accentColor,
    fontSizeSp: Float = 20f
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier.semantics { contentDescription = "شعار شركة amebro" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            AmebroMarkIcon(
                accentColor = accentColor,
                width = (fontSizeSp * 1.45f).dp,
                height = (fontSizeSp * 0.92f).dp
            )
            Text(
                text = "amebro",
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = fontSizeSp.sp,
                letterSpacing = (-0.5).sp,
                color = textColor
            )
        }
    }
}
