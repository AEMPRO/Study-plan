package com.example.ui.screens

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AccentColorOption
import com.example.data.AppThemeStyle
import com.example.data.DateUtils
import com.example.data.PlannerSettings
import com.example.ui.components.AmebroCompanyLogo
import com.example.ui.components.StudioMotion
import com.example.ui.components.StudioPillChip
import com.example.ui.theme.PlannerTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: PlannerSettings,
    hasNotifPermission: Boolean,
    canScheduleExact: Boolean,
    onDismiss: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onToggleSoundMuted: () -> Unit,
    onAddLecture: () -> Unit,
    onSelectThemeStyle: (AppThemeStyle) -> Unit,
    onSelectAccentColor: (AccentColorOption) -> Unit,
    onSaveDates: (startDate: String, examDate: String, normalStart: String, normalEnd: String) -> Unit,
    onSaveNotifications: (
        notificationsEnabled: Boolean,
        leadTimeMinutes: Int,
        alsoAlertAtStart: Boolean,
        morningSummaryEnabled: Boolean,
        morningSummaryHour: Int,
        morningSummaryMinute: Int
    ) -> Unit,
    onRequestNotifPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onTestNotification: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onRestoreSnapshot: () -> Unit,
    onOpenRequirements: () -> Unit,
    onResetAll: () -> Unit
) {
    val p = PlannerTheme.palette
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var startDate by remember(settings.startDate) { mutableStateOf(settings.startDate) }
    var examDate by remember(settings.examDate) { mutableStateOf(settings.examDate) }
    var normalStart by remember(settings.normalStart) { mutableStateOf(settings.normalStart) }
    var normalEnd by remember(settings.normalEnd) { mutableStateOf(settings.normalEnd) }

    var notifEnabled by remember(settings.notificationsEnabled) { mutableStateOf(settings.notificationsEnabled) }
    var leadTime by remember(settings.leadTimeMinutes) { mutableIntStateOf(settings.leadTimeMinutes) }
    var alsoStart by remember(settings.alsoAlertAtStart) { mutableStateOf(settings.alsoAlertAtStart) }
    var morningEnabled by remember(settings.morningSummaryEnabled) { mutableStateOf(settings.morningSummaryEnabled) }
    var morningHour by remember(settings.morningSummaryHour) { mutableIntStateOf(settings.morningSummaryHour) }
    var morningMinute by remember(settings.morningSummaryMinute) { mutableIntStateOf(settings.morningSummaryMinute) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = p.primary,
        unfocusedBorderColor = p.border,
        focusedTextColor = p.onSurface,
        unfocusedTextColor = p.onSurface,
        focusedLabelColor = p.primary,
        unfocusedLabelColor = p.onSurfaceMuted
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.surface,
        contentColor = p.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "الإعدادات والتحكم السريع",
                style = MaterialTheme.typography.headlineSmall.copy(color = p.onSurface)
            )

            // ===== Section 0: Quick Controls (Add Lecture & Sound Effects moved here) =====
            SectionHeader(icon = Icons.Outlined.AutoAwesome, title = "إدارة المحاضرات والصوت")

            Button(
                onClick = onAddLecture,
                colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.onPrimary),
                shape = RoundedCornerShape(p.buttonRadius),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_add_lecture_button")
            ) {
                Icon(imageVector = Icons.Outlined.PostAdd, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("إضافة محاضرة جديدة", style = MaterialTheme.typography.labelLarge)
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = p.surfaceAlt,
                border = BorderStroke(1.dp, p.border)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            imageVector = if (settings.soundMuted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                            contentDescription = null,
                            tint = if (settings.soundMuted) p.onSurfaceMuted else p.primary
                        )
                        Column {
                            Text(
                                text = if (settings.soundMuted) "الصوت مكتوم" else "المؤثرات الصوتية مفعّلة",
                                style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface)
                            )
                            Text(
                                text = "أصوات إنجاز الخطوات والمهام والمؤقت",
                                style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted)
                            )
                        }
                    }
                    Switch(
                        checked = !settings.soundMuted,
                        onCheckedChange = { onToggleSoundMuted() },
                        colors = SwitchDefaults.colors(checkedTrackColor = p.primary, checkedThumbColor = p.onPrimary),
                        modifier = Modifier.testTag("settings_sound_switch")
                    )
                }
            }

            HorizontalDivider(color = p.border)

            // ===== Section 1: Theme Mode + 8 Theme Styles + 8 Accent Swatches =====
            SectionHeader(icon = Icons.Outlined.Palette, title = "المظهر والثيمات (8 ثيمات × 8 ألوان)")

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = p.surfaceAlt,
                border = BorderStroke(1.dp, p.border)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            imageVector = if (settings.isDarkMode) Icons.Outlined.Bedtime else Icons.Outlined.WbSunny,
                            contentDescription = null,
                            tint = p.primary
                        )
                        Text(
                            text = if (settings.isDarkMode) "الوضع الليلي (Dark)" else "الوضع النهاري (Light)",
                            style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface)
                        )
                    }
                    Switch(
                        checked = settings.isDarkMode,
                        onCheckedChange = { onToggleDarkMode() },
                        colors = SwitchDefaults.colors(checkedTrackColor = p.primary, checkedThumbColor = p.onPrimary),
                        modifier = Modifier.testTag("settings_dark_mode_switch")
                    )
                }
            }

            // 8 Accent Color Circular Swatches (2x4 grid matching user screenshot)
            Text(
                text = "لون الثيم الأساسي",
                style = MaterialTheme.typography.labelLarge.copy(color = p.onSurfaceMuted)
            )
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (p.isDark) Color(0xFF1F2024) else p.surfaceAlt,
                border = BorderStroke(1.dp, p.border)
            ) {
                val rows = AccentColorOption.entries.chunked(4)
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            rowItems.forEach { opt ->
                                val selected = settings.accentColor == opt
                                val swatchScale by animateFloatAsState(
                                    targetValue = if (selected) 1.08f else 0.94f,
                                    animationSpec = StudioMotion.bouncySpring(),
                                    label = "swatchScale"
                                )
                                val ringColor by animateColorAsState(
                                    targetValue = if (selected) (if (p.isDark) Color.White else p.onSurface) else Color.Transparent,
                                    animationSpec = tween(220),
                                    label = "swatchRing"
                                )
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(52.dp)
                                        .graphicsLayer {
                                            scaleX = swatchScale
                                            scaleY = swatchScale
                                        }
                                        .clip(CircleShape)
                                        .border(
                                            width = if (selected) 3.dp else 0.dp,
                                            color = ringColor,
                                            shape = CircleShape
                                        )
                                        .clickable { onSelectAccentColor(opt) }
                                        .testTag("accent_swatch_${opt.key}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(Color(opt.swatchHex))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 8 Theme Styles List
            Text(
                text = "نمط الثيم",
                style = MaterialTheme.typography.labelLarge.copy(color = p.onSurfaceMuted)
            )
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = p.surfaceAlt,
                border = BorderStroke(1.dp, p.border)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AppThemeStyle.entries.forEachIndexed { idx, style ->
                        val selected = settings.themeStyle == style
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectThemeStyle(style) }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("theme_style_${style.key}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val rowColor by animateColorAsState(
                                targetValue = if (selected) p.primary else p.onSurface,
                                animationSpec = tween(220),
                                label = "themeStyleText"
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (style == AppThemeStyle.DEFAULT) "Default (Focus Studio)" else style.labelEn,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = rowColor,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                                Text(
                                    text = style.descriptionAr,
                                    style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted)
                                )
                            }
                            AnimatedVisibility(
                                visible = selected,
                                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.5f, animationSpec = StudioMotion.bouncySpring()),
                                exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.5f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "مُفعّل",
                                    tint = p.primary
                                )
                            }
                        }
                        if (idx < AppThemeStyle.entries.lastIndex) {
                            HorizontalDivider(color = p.border.copy(alpha = 0.6f))
                        }
                    }
                }
            }

            HorizontalDivider(color = p.border)

            // ===== Section 2: Custom Notifications =====
            SectionHeader(icon = Icons.Outlined.NotificationsActive, title = "الإشعارات المخصصة (تصميم Focus Studio)")

            if (!hasNotifPermission) {
                Button(
                    onClick = onRequestNotifPermission,
                    colors = ButtonDefaults.buttonColors(containerColor = p.secondary, contentColor = Color.Black),
                    shape = RoundedCornerShape(p.buttonRadius),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("السماح بإرسال الإشعارات")
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = p.surfaceAlt,
                border = BorderStroke(1.dp, p.border)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تذكيرات المحاضرات والمراجعة", style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface))
                            Text("بدون استراحات • بإجراءات سريعة مخصصة", style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted))
                        }
                        Switch(
                            checked = notifEnabled,
                            onCheckedChange = { notifEnabled = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = p.primary, checkedThumbColor = p.onPrimary)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "عند البداية", 10 to "قبل 10 د", 15 to "قبل 15 د").forEach { (mins, label) ->
                            StudioPillChip(
                                label = label,
                                selected = leadTime == mins,
                                onClick = { leadTime = mins },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (leadTime > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("تنبيه إضافي وقت البداية تماماً", style = MaterialTheme.typography.bodySmall.copy(color = p.onSurface))
                            Switch(
                                checked = alsoStart,
                                onCheckedChange = { alsoStart = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = p.primary, checkedThumbColor = p.onPrimary)
                            )
                        }
                    }

                    HorizontalDivider(color = p.border.copy(alpha = 0.6f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("الملخص الصباحي اليومي", style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface))
                            Text(
                                text = "الساعة ${DateUtils.fmtMin(morningHour * 60 + morningMinute)}",
                                style = MaterialTheme.typography.labelSmall.copy(color = p.primary)
                            )
                        }
                        Switch(
                            checked = morningEnabled,
                            onCheckedChange = { morningEnabled = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = p.primary, checkedThumbColor = p.onPrimary)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m ->
                                        morningHour = h
                                        morningMinute = m
                                    },
                                    morningHour,
                                    morningMinute,
                                    false
                                ).show()
                            },
                            border = BorderStroke(1.dp, p.border),
                            shape = RoundedCornerShape(p.buttonRadius),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("تغيير الوقت", color = p.onSurface)
                        }
                        Button(
                            onClick = {
                                onSaveNotifications(notifEnabled, leadTime, alsoStart, morningEnabled, morningHour, morningMinute)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.onPrimary),
                            shape = RoundedCornerShape(p.buttonRadius),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("حفظ التنبيهات")
                        }
                    }

                    if (!canScheduleExact) {
                        OutlinedButton(
                            onClick = onOpenExactAlarmSettings,
                            border = BorderStroke(1.dp, p.secondary),
                            shape = RoundedCornerShape(p.buttonRadius),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Alarm, contentDescription = null, tint = p.secondary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تفعيل المنبهات الدقيقة (اختياري)", color = p.secondary)
                        }
                    }

                    OutlinedButton(
                        onClick = onTestNotification,
                        border = BorderStroke(1.dp, p.primary),
                        shape = RoundedCornerShape(p.buttonRadius),
                        modifier = Modifier.fillMaxWidth().testTag("test_custom_notification_button")
                    ) {
                        Text("إرسال إشعار تجريبي بالتصميم الجديد", color = p.primary)
                    }
                }
            }

            HorizontalDivider(color = p.border)

            // ===== Section 3: Dates & Study Hours =====
            SectionHeader(icon = Icons.Outlined.CalendarToday, title = "تواريخ الموديول وساعات الوضع العادي")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = startDate,
                    onValueChange = { startDate = it },
                    label = { Text("البداية") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = examDate,
                    onValueChange = { examDate = it },
                    label = { Text("الامتحان") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = normalStart,
                    onValueChange = { normalStart = it },
                    label = { Text("من الساعة") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = normalEnd,
                    onValueChange = { normalEnd = it },
                    label = { Text("إلى الساعة") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }
            Button(
                onClick = { onSaveDates(startDate, examDate, normalStart, normalEnd) },
                colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.onPrimary),
                shape = RoundedCornerShape(p.buttonRadius),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("حفظ وإعادة بناء الجدول")
            }

            HorizontalDivider(color = p.border)

            // ===== Section 4: Backup, Requirements & Reset =====
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onExportBackup,
                    border = BorderStroke(1.dp, p.border),
                    shape = RoundedCornerShape(p.buttonRadius),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("تصدير JSON", color = p.onSurface)
                }
                OutlinedButton(
                    onClick = onImportBackup,
                    border = BorderStroke(1.dp, p.border),
                    shape = RoundedCornerShape(p.buttonRadius),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("استيراد JSON", color = p.onSurface)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onRestoreSnapshot,
                    border = BorderStroke(1.dp, p.border),
                    shape = RoundedCornerShape(p.buttonRadius),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("آخر نسخة", color = p.onSurface)
                }
                OutlinedButton(
                    onClick = onOpenRequirements,
                    border = BorderStroke(1.dp, p.border),
                    shape = RoundedCornerShape(p.buttonRadius),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("المتطلبات", color = p.onSurface)
                }
            }

            OutlinedButton(
                onClick = onResetAll,
                border = BorderStroke(1.dp, p.error.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(p.buttonRadius),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.RestartAlt, contentDescription = null, tint = p.error, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("إعادة ضبط كل التقدم", color = p.error)
            }

            Spacer(modifier = Modifier.height(6.dp))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                AmebroCompanyLogo(accentColor = p.primary, textColor = p.onSurfaceMuted, fontSizeSp = 14f)
            }
        }
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
    val p = PlannerTheme.palette
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(imageVector = icon, contentDescription = null, tint = p.primary, modifier = Modifier.size(19.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium.copy(color = p.onSurface))
    }
}
