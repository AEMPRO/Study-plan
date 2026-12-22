package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DefaultCatalog
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.StudioCard
import com.example.ui.components.studioEntrance
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.PlannerTheme
import kotlin.math.roundToInt

@Composable
fun RequirementsScreen(
    checkedIds: Set<String>,
    onToggleReq: (String) -> Unit,
    onBack: () -> Unit
) {
    val p = PlannerTheme.palette
    BackHandler(onBack = onBack)

    val items = DefaultCatalog.REQUIREMENTS
    val doneCount = items.count { it.id in checkedIds }
    val pct = ((doneCount / items.size.toDouble()) * 100.0).roundToInt()

    Scaffold(
        containerColor = p.ground,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "رجوع",
                        tint = p.onSurface
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "متطلبات التنفيذ وخارطة الطريق",
                        style = MaterialTheme.typography.titleLarge.copy(color = p.onSurface)
                    )
                    Text(
                        text = "حالة تجهيز التطبيق وبيانات الموديول",
                        style = MaterialTheme.typography.bodySmall.copy(color = p.onSurfaceMuted)
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                StudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("نسبة الجاهزية", style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface))
                        Text("$pct%", style = MonoBadgeStyle.copy(color = p.primary))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    AnimatedLinearProgress(
                        progress = pct / 100f,
                        color = p.primary,
                        trackColor = p.surfaceAlt,
                        height = 8.dp,
                        durationMs = 750
                    )
                }
            }

            itemsIndexed(items, key = { _, it -> it.id }) { idx, req ->
                val checked = req.id in checkedIds
                val reqBorder by animateColorAsState(
                    targetValue = if (checked) p.primary.copy(alpha = 0.55f) else p.border,
                    animationSpec = tween(220),
                    label = "reqBorder"
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .studioEntrance(idx, stepDelayMs = 30)
                        .clip(RoundedCornerShape(p.cardRadius))
                        .clickable { onToggleReq(req.id) },
                    shape = RoundedCornerShape(p.cardRadius),
                    color = p.surface,
                    border = BorderStroke(p.borderWidth, reqBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggleReq(req.id) },
                            colors = CheckboxDefaults.colors(checkedColor = p.primary, checkmarkColor = p.onPrimary)
                        )
                        Column(modifier = Modifier.weight(1f).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = req.title,
                                    style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface),
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = req.status,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = p.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Text(
                                text = req.desc,
                                style = MaterialTheme.typography.bodySmall.copy(color = p.onSurfaceMuted)
                            )
                        }
                    }
                }
            }
        }
    }
}
